# AI 个人知识库 SaaS 系统消息队列与定时任务设计文档 v1.0

## 1. 设计目标

本文档定义第一版系统中 RocketMQ 与 ElasticJob 的使用边界、消息模型、消费者职责、幂等策略、失败重试和定时任务规则。

设计目标：

- 文档上传接口快速返回，文档解析、切片、向量化通过 RocketMQ 异步处理。
- AI 调用日志和用户用量统计从主链路剥离，降低问答接口延迟。
- 文档处理消费者支持重复消费、失败重试和横向扩容。
- ElasticJob 负责兜底补偿和周期性任务，不替代 RocketMQ 的实时处理。
- 所有异步任务都有可观测记录，便于管理后台查询和人工重试。

## 2. RocketMQ 总体设计

### 2.1 Topic 与 Tag

| Topic | Tag | 生产时机 | 消费者 | 说明 |
| --- | --- | --- | --- | --- |
| `doc_process` | `uploaded` | 用户上传文档成功后 | `DocProcessConsumer` | 触发文档解析、切片、Embedding、ES 索引；业务事件名为 `doc.uploaded` |
| `doc_process` | `rebuild` | 用户或管理员手动重试失败文档 | `DocProcessConsumer` | 重新处理失败文档；业务事件名为 `doc.rebuild` |
| `ai_log` | `chat_completed` | AI 问答完成后 | `AiCallLogConsumer` | 异步写入 AI 调用日志；业务事件名为 `ai.chat.completed` |
| `kb_usage` | `usage.question` | AI 问答完成后 | `UsageConsumer` | 异步统计用户提问和 Token 用量 |

实现说明：

- RocketMQ Topic 和 Tag 只允许 `%|a-zA-Z0-9_-` 等字符，不能直接使用带点号的 `doc.uploaded` 作为 Topic 或 Tag。
- 当前代码中实际发送 destination 为 `doc_process:uploaded`、`doc_process:rebuild` 和 `ai_log:chat_completed`。
- 文档中的 `doc.uploaded` / `doc.rebuild` 保留为业务事件名。

### 2.2 消息发送原则

- 业务主数据先写 MySQL，再发送 MQ 消息。
- 消息体必须包含 `eventId`，用于消费幂等。
- 生产者发送失败时，主链路需要记录错误日志。
- 文档上传场景中，如果 MQ 发送失败，文档保持 `UPLOADED` 状态，由 ElasticJob 后续扫描补偿。
- AI 日志和用量统计消息发送失败不影响问答结果返回。

### 2.3 消息通用字段

所有消息建议包含以下基础字段：

```json
{
  "eventId": "唯一事件 ID",
  "eventType": "doc.uploaded",
  "traceId": "请求链路 ID",
  "userId": 10001,
  "occurredAt": "2026-05-13T10:00:00"
}
```

字段说明：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `eventId` | String | 是 | 唯一事件 ID，推荐雪花 ID 或 UUID |
| `eventType` | String | 是 | 事件类型，对应 Tag |
| `traceId` | String | 否 | 链路追踪 ID |
| `userId` | Long | 是 | 用户 ID |
| `occurredAt` | String | 是 | 事件发生时间 |

## 3. 文档处理消息设计

### 3.1 `doc.uploaded` 消息

Topic：`doc_process`

Tag：`uploaded`

生产时机：

- 用户上传文档成功。
- 系统写入 `kb_document`，状态为 `UPLOADED`。

消息体：

```json
{
  "eventId": "evt_1000001",
  "eventType": "doc.uploaded",
  "traceId": "trace_abc",
  "userId": 10001,
  "knowledgeBaseId": 20001,
  "documentId": 30001,
  "storageKey": "original/10001/30001/springboot-notes.pdf",
  "filename": "springboot-notes.pdf",
  "fileExt": "pdf",
  "retryCount": 0,
  "occurredAt": "2026-05-13T10:00:00"
}
```

### 3.2 `doc.rebuild` 消息

Topic：`doc_process`

Tag：`rebuild`

生产时机：

- 用户手动重试失败文档。
- 管理员手动重试失败文档。
- ElasticJob 扫描失败文档后补偿投递。

消息体：

```json
{
  "eventId": "evt_1000002",
  "eventType": "doc.rebuild",
  "traceId": "trace_def",
  "userId": 10001,
  "knowledgeBaseId": 20001,
  "documentId": 30001,
  "retryCount": 1,
  "triggerBy": "USER",
  "occurredAt": "2026-05-13T10:10:00"
}
```

`triggerBy` 可选值：

- `USER`
- `ADMIN`
- `JOB`

### 3.3 `DocProcessConsumer` 消费流程

消费流程：

```text
接收 doc.uploaded / doc.rebuild
 -> 校验 eventId 幂等
 -> 查询文档记录
 -> 校验文档归属和状态
 -> 获取 lock:doc:{documentId}
 -> 写入 task_doc_process_log，状态 PROCESSING
 -> 更新文档状态 PARSING
 -> 解析文档
 -> 更新文档状态 PARSED
 -> 文本清洗和切片
 -> 保存 kb_document_chunk 元数据
 -> 更新文档状态 EMBEDDING
 -> 调用 Embedding 模型生成向量
 -> 写入 Elasticsearch 切片索引
 -> 更新文档状态 INDEXED
 -> 更新任务日志 SUCCESS
 -> 释放文档处理锁
```

失败流程：

```text
任一阶段失败
 -> 记录异常
 -> 更新 kb_document.status = FAILED
 -> 更新 kb_document.last_error
 -> 更新 kb_document.retry_count
 -> 更新 task_doc_process_log = FAILED
 -> 抛出异常交给 RocketMQ 重试，或按业务判断吞掉异常
```

第一版建议：

- 业务异常，如文件不存在、类型不支持：记录失败后不再依赖 MQ 无限重试。
- 短暂依赖异常，如 AI Provider 超时、ES 短暂不可用：允许 RocketMQ 重试。
- 达到最大重试次数后由 ElasticJob 或管理员手动补偿。

### 3.4 文档处理幂等规则

幂等维度：

- 消息级幂等：`eventId` 唯一。
- 文档级幂等：`lock:doc:{documentId}` 防止同一文档并发处理。
- 状态级幂等：如果文档已是 `INDEXED`，重复消息直接标记成功。

幂等处理：

1. 消费开始前，尝试插入 `task_doc_process_log.event_id`。
2. 如果唯一索引冲突，说明该事件已被处理或正在处理，直接跳过。
3. 获取 Redis 文档锁失败时，延迟重试或返回稍后消费。
4. 处理完成后更新任务日志为 `SUCCESS`。

## 4. AI 日志消息设计

### 4.1 `ai.chat.completed` 消息

Topic：`ai_log`

Tag：`chat_completed`

生产时机：

- AI 问答接口完成后，无论成功还是失败都可以发送。

消息体：

```json
{
  "eventId": "evt_2000001",
  "eventType": "ai.chat.completed",
  "traceId": "trace_ai",
  "userId": 10001,
  "knowledgeBaseId": 20001,
  "sessionId": 40001,
  "messageId": 50002,
  "callType": "CHAT",
  "provider": "openai-compatible",
  "modelName": "mock-chat",
  "promptTokens": 1200,
  "completionTokens": 300,
  "totalTokens": 1500,
  "latencyMs": 3200,
  "success": true,
  "errorCode": null,
  "errorMessage": null,
  "occurredAt": "2026-05-13T10:30:03"
}
```

### 4.2 `AiCallLogConsumer` 消费规则

职责：

- 将消息写入 `log_ai_call`。
- 保留 Provider、模型名、Token、耗时、成功状态和错误信息。
- 写入失败时允许 MQ 重试。

幂等策略：

- 第一版可用 `eventId` 在日志扩展字段或独立消费记录中保证幂等。
- 如果未扩展 `log_ai_call.event_id`，则要求消费者保证同一消息重复写入影响可接受；推荐后续在表结构中补充 `event_id` 唯一索引。

## 5. 用户用量消息设计

### 5.1 `usage.question` 消息

Topic：`kb_usage`

Tag：`usage.question`

生产时机：

- AI 问答成功后。
- 命中缓存返回答案时也应统计一次提问次数，但 Token 可记为 0。

消息体：

```json
{
  "eventId": "evt_3000001",
  "eventType": "usage.question",
  "traceId": "trace_usage",
  "userId": 10001,
  "knowledgeBaseId": 20001,
  "sessionId": 40001,
  "questionCount": 1,
  "promptTokens": 1200,
  "completionTokens": 300,
  "totalTokens": 1500,
  "cached": false,
  "occurredAt": "2026-05-13T10:30:03"
}
```

### 5.2 `UsageConsumer` 消费规则

职责：

- 更新 `kb_user_daily_usage`。
- 更新 `kb_knowledge_base.question_count`。
- 可同步 Redis 中的日级计数。

更新规则：

- 以 `userId + statDate` 为唯一维度做累计。
- 统计更新使用数据库原子递增。
- 重复消息需要通过 `eventId` 幂等，避免重复扣额度或重复统计。

第一版建议：

- 主链路中的 Redis 限流计数只负责限制。
- `kb_user_daily_usage` 负责最终统计展示。
- 如果用量消息失败，ElasticJob 可按 `kb_chat_message` 和 `log_ai_call` 做每日校准。

## 6. RocketMQ 重试与死信策略

### 6.1 重试分类

可重试异常：

- Elasticsearch 短暂不可用。
- AI Provider 超时。
- 网络抖动。
- 数据库瞬时连接异常。
- Redis 文档锁竞争失败。

不可重试异常：

- 文档文件不存在。
- 文件类型不支持。
- 文档内容为空。
- 文档归属异常。
- 文档已被删除。

### 6.2 最大重试次数

第一版建议：

| 消息类型 | 最大业务重试次数 | 说明 |
| --- | --- | --- |
| `doc.uploaded` | 3 | 超过后文档保持 `FAILED`，等待补偿或人工处理 |
| `doc.rebuild` | 3 | 超过后等待管理员处理 |
| `ai.chat.completed` | 5 | 日志写入失败可多次重试 |
| `usage.question` | 5 | 统计失败可多次重试 |

### 6.3 死信处理

第一版不单独实现复杂死信后台，但需要保留处理策略：

- 文档处理类死信以 `kb_document.status = FAILED` 和 `task_doc_process_log.status = FAILED` 为准。
- AI 日志和用量统计死信需要记录应用错误日志。
- 管理后台优先展示文档失败任务。
- 后续可增加死信消息巡检任务。

## 7. ElasticJob 总体设计

ElasticJob 负责周期性和兜底任务。

第一版任务列表：

| Job | 默认频率 | 职责 |
| --- | --- | --- |
| `failedDocRetryJob` | 每 5 分钟 | 扫描失败文档并补偿投递 `doc_process:rebuild` |
| `staleDocCompensateJob` | 每 5 分钟错峰 | 扫描长时间停留在上传或处理中状态的文档并补投 `doc_process:rebuild` |
| `tempFileCleanJob` | 每小时 | 清理过期临时文件 |
| `dailyUsageStatJob` | 每天 00:10 | 汇总和校准用户每日用量 |

当前实现采用 `application-dev.yml` 的 `elasticjob.jobs` 配置式注册，已验证 ZooKeeper `/ai-kb-dev` 下存在以上 4 个任务节点。

## 8. 定时任务详细设计

### 8.1 `failedDocRetryJob`

职责：

- 扫描 `kb_document.status = FAILED` 的文档。
- 仅处理 `retry_count < 3` 的文档。
- 投递 `doc.rebuild` 消息。
- 更新文档 `retry_count` 或记录补偿日志。

执行规则：

```text
每 5 分钟执行
 -> 查询 FAILED 且 retry_count < 3 的文档
 -> 分批处理，默认每批 50 条
 -> 将文档状态重置为 UPLOADED
 -> 为每个文档投递 doc_process:rebuild
 -> triggerBy = JOB
```

注意事项：

- 必须避免和用户手动重试并发冲突。
- 投递前尝试获取 `lock:doc:{documentId}` 或检查任务日志。
- 已删除文档不处理。

### 8.2 `staleDocCompensateJob`

职责：

- 兜底处理“文档已上传但 MQ 发送失败”或“处理链路异常停滞”的情况。
- 扫描长时间停留在 `UPLOADED / PARSING / PARSED / CHUNKING / EMBEDDING` 的文档。
- 文档没有 Redis 处理锁时，重新投递 `doc_process:rebuild` 消息。

执行规则：

```text
每 5 分钟错峰执行
 -> 查询停滞状态且 updated_at 早于当前时间 30 分钟的文档
 -> 跳过仍持有 lock:doc:{documentId} 的文档
 -> 分批投递 doc_process:rebuild
```

适用场景：

- 上传接口写 MySQL 成功，但发送 RocketMQ 失败。
- 应用重启导致上传链路中断。

### 8.3 `tempFileCleanJob`

职责：

- 清理本地 `storage/temp` 下过期临时文件。
- 不清理 `storage/original` 原始文件。
- 可清理已完成解析后的临时中间文件。

执行规则：

```text
每天凌晨执行
 -> 扫描 temp 目录
 -> 删除超过 24 小时的临时文件
 -> 记录删除数量和失败数量
```

安全规则：

- 只允许清理配置的临时目录。
- 删除前校验目标路径在 `storage/temp` 下。
- 不递归删除非预期目录。

### 8.4 `dailyUsageStatJob`

职责：

- 汇总和校准用户每日用量。
- 修复 MQ 统计消息丢失或重复导致的偏差。

执行规则：

```text
每天凌晨执行
 -> 统计前一天 kb_document 中上传数量
 -> 统计前一天 log_ai_call 中成功 CHAT 调用数量和 Token 消耗
 -> upsert 到 kb_user_daily_usage
```

统计口径：

- `upload_count`：文档创建数量。
- `question_count`：成功 CHAT 调用数量。
- `prompt_tokens`：AI 调用日志中 Prompt Token 总和。
- `completion_tokens`：AI 调用日志中 Completion Token 总和。
- `total_tokens`：AI 调用日志中总 Token 总和。

## 9. 限流与异步任务协作

问答限流：

- 主链路先检查 Redis 分钟级和日级限流。
- 通过限流后再执行 AI 问答。
- 问答完成后发送 `usage.question` 统计消息。

上传限流：

- 上传接口先检查 Redis 日级上传限流。
- 通过限流后保存文件和文档记录。
- 上传成功后发送 `doc.uploaded`。

限流 Key：

| Key | 用途 |
| --- | --- |
| `rate:question:{userId}:{yyyyMMddHHmm}` | 用户分钟级提问限流 |
| `rate:question:day:{userId}:{yyyyMMdd}` | 用户每日提问限流 |
| `rate:upload:day:{userId}:{yyyyMMdd}` | 用户每日上传限流 |

## 10. 可观测性设计

日志要求：

- 生产者发送消息时记录 Topic、Tag、eventId、业务 ID。
- 消费者开始和结束时记录 eventId、耗时、结果。
- 消费失败时记录异常栈、业务 ID、重试次数。
- ElasticJob 每次执行记录扫描数量、成功数量、失败数量和耗时。

管理后台可见数据：

- 文档当前处理状态。
- 文档最近失败原因。
- 文档处理任务日志。
- AI 调用日志。
- 用户每日用量统计。

关键指标：

- 文档处理成功率。
- 文档平均处理耗时。
- MQ 消费失败次数。
- MQ 消息积压量。
- AI 调用成功率。
- AI 平均响应耗时。
- 定时任务补偿成功数量。

## 11. 验收标准

消息队列与定时任务设计满足以下条件视为通过：

1. 文档上传成功后能投递 `doc.uploaded`，接口不等待文档处理完成。
2. `DocProcessConsumer` 能完成解析、切片、Embedding、ES 索引和状态更新。
3. 文档处理重复消费不会重复写入错误数据。
4. 文档处理失败会写入失败状态和失败原因。
5. 用户或管理员可通过 `doc.rebuild` 重试失败文档。
6. AI 问答完成后能异步写入 AI 日志和用户用量统计。
7. `failedDocRetryJob` 能补偿可重试失败文档。
8. `uploadedDocCompensateJob` 能补偿 MQ 发送失败导致的未处理上传文档。
9. `tempFileCleanJob` 只清理安全目录下的临时文件。
10. `dailyUsageStatJob` 能校准用户每日用量统计。
