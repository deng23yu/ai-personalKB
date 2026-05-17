# AI 个人知识库 SaaS 系统项目开发计划 / 迭代排期 v1.0

## 1. 计划目标

本文档基于以下设计文档制定第一版开发计划：

- `requirements-analysis-v1.md`
- `system-architecture-v1.md`
- `database-design-v1.md`
- `api-design-v1.md`
- `mq-job-design-v1.md`

第一版采用模块化单体架构，目标是完成 **MVP 闭环 + 高并发基础能力**：

```text
注册登录 -> 创建知识库 -> 上传文档 -> 异步解析处理 -> 向量检索 -> AI 问答
-> 保存会话历史 -> Redis 限流缓存 -> RocketMQ 异步削峰 -> ElasticJob 定时补偿和清理
```

开发策略：

- 先跑通核心业务闭环，再补齐高并发和可观测能力。
- 先用 Mock AI Provider 保证流程可测，再接真实大模型。
- 先完成模块化单体，再按成熟边界拆微服务。
- 每个阶段都要有可演示、可验证的交付物。

## 2. 版本范围

### 2.1 v1.0 必须完成

- Spring Boot 模块化单体工程。
- MySQL、Redis、RocketMQ、Elasticsearch、ElasticJob 基础接入。
- Sa-Token 登录认证。
- 用户注册、登录、退出、当前用户信息。
- 知识库创建、查询、修改、删除。
- PDF / TXT / Markdown 文档上传。
- 文档异步解析、切片、Embedding、ES 索引。
- AI 知识库问答。
- AI 回答引用来源。
- 会话历史保存和查询。
- Redis 问答限流、上传限流、知识库缓存、热点问答缓存。
- RocketMQ 文档任务、AI 日志、用量统计。
- ElasticJob 失败文档补偿、上传补偿、临时文件清理、每日用量校准。
- 管理后台基础查询。

### 2.2 v1.0 暂不做

- 支付会员。
- 团队协作。
- 公开知识库分享。
- 图片 OCR。
- 视频 / 音频解析。
- 浏览器插件。
- 移动端 App。
- 多模型市场。
- 复杂知识图谱。
- 真正微服务拆分。

## 3. 迭代总览

建议按 6 个阶段推进，每个阶段都能独立验收。

| 阶段 | 名称 | 目标 | 建议耗时 |
| --- | --- | --- | --- |
| Phase 0 | 工程脚手架与基础设施 | 项目能启动，依赖能连通 | 2-3 天 |
| Phase 1 | 用户与知识库基础闭环 | 完成登录和知识库 CRUD | 3-5 天 |
| Phase 2 | 文档上传与本地处理闭环 | 文档能上传、解析、切片 | 5-7 天 |
| Phase 3 | AI 问答与会话闭环 | 能基于知识库问答并保存历史 | 5-7 天 |
| Phase 4 | 高并发基础能力 | 接入 Redis、RocketMQ、ElasticJob 完整策略 | 5-8 天 |
| Phase 5 | 管理后台、测试与压测 | 补齐管理、自动化测试、压测和文档 | 5-7 天 |

总周期建议：4-6 周。个人学习开发可放宽到 6-8 周。

## 4. Phase 0：工程脚手架与基础设施

### 4.1 目标

建立可运行的后端工程和本地开发环境，为后续业务开发打基础。

### 4.2 开发任务

- 创建 Spring Boot 项目。
- 建立模块化包结构：
  - `common`
  - `infrastructure`
  - `user`
  - `kb`
  - `doc`
  - `ai`
  - `chat`
  - `mq`
  - `job`
  - `admin`
- 配置统一响应结构。
- 配置全局异常处理。
- 配置参数校验。
- 配置日志和 TraceId。
- 配置 MySQL 数据源。
- 配置 Redis 客户端。
- 配置 RocketMQ 客户端。
- 配置 Elasticsearch 客户端。
- 配置 ElasticJob 基础依赖。
- 编写 Docker Compose：
  - MySQL
  - Redis
  - RocketMQ NameServer
  - RocketMQ Broker
  - Elasticsearch
  - Kibana，可选

### 4.3 交付物

- 可启动的 Spring Boot 应用。
- `/api/health` 健康检查接口。
- 本地 Docker Compose 依赖环境。
- 基础配置文件。
- 数据库初始化脚本目录。

### 4.4 验收标准

- 应用能正常启动。
- `/api/health` 返回成功。
- 应用能连接 MySQL、Redis、RocketMQ、Elasticsearch。
- 全局异常返回结构符合 `api-design-v1.md`。

## 5. Phase 1：用户与知识库基础闭环

### 5.1 目标

完成用户认证和知识库管理，让系统具备最小业务入口。

### 5.2 开发任务

用户模块：

- 实现 `sys_user` 表和实体。
- 实现用户注册。
- 实现用户登录。
- 实现退出登录。
- 实现当前用户信息查询。
- 接入 Sa-Token。
- 接入 BCrypt 密码加密。
- 实现用户状态校验。

知识库模块：

- 实现 `kb_knowledge_base` 表和实体。
- 实现创建知识库。
- 实现知识库列表查询。
- 实现知识库详情查询。
- 实现知识库修改。
- 实现知识库逻辑删除。
- 实现用户数据隔离。

### 5.3 交付物

- 认证接口：
  - `POST /api/auth/register`
  - `POST /api/auth/login`
  - `POST /api/auth/logout`
  - `GET /api/users/me`
- 知识库接口：
  - `POST /api/kbs`
  - `GET /api/kbs`
  - `GET /api/kbs/{kbId}`
  - `PUT /api/kbs/{kbId}`
  - `DELETE /api/kbs/{kbId}`

### 5.4 验收标准

- 用户可以注册并登录。
- 登录后可以获取当前用户信息。
- 未登录访问知识库接口被拒绝。
- 用户只能看到自己的知识库。
- 用户不能访问其他用户的知识库。
- 禁用用户不能登录。

## 6. Phase 2：文档上传与本地处理闭环

### 6.1 目标

先不依赖完整 MQ 流水线，完成文档上传、解析、切片和状态流转的本地闭环，为异步化做准备。

### 6.2 开发任务

文档管理：

- 实现 `kb_document` 表和实体。
- 实现 `kb_document_chunk` 表和实体。
- 实现文档上传接口。
- 校验文件扩展名、MIME 类型和大小。
- 本地保存原始文件。
- 创建文档记录，状态为 `UPLOADED`。
- 实现文档列表查询。
- 实现文档详情查询。
- 实现文档逻辑删除。

文档处理：

- 定义 `DocumentProcessor` 接口。
- 实现 TXT 解析。
- 实现 Markdown 解析。
- 实现 PDF 解析。
- 实现文本清洗。
- 实现固定长度或按段落切片。
- 保存切片元数据。
- Mock Embedding 生成向量。
- Mock 写入 Elasticsearch 或先写入真实 ES。
- 完成文档状态流转。

### 6.3 交付物

- 文档接口：
  - `POST /api/kbs/{kbId}/documents`
  - `GET /api/kbs/{kbId}/documents`
  - `GET /api/kbs/{kbId}/documents/{documentId}`
  - `DELETE /api/kbs/{kbId}/documents/{documentId}`
- 文档处理服务。
- 本地文件存储服务。
- 文档切片服务。

### 6.4 验收标准

- 用户能上传 PDF / TXT / Markdown。
- 非法类型文件会被拒绝。
- 文档上传后能查询到记录。
- 文档能被解析和切片。
- 文档状态能从 `UPLOADED` 流转到 `INDEXED`。
- 文档处理失败时能进入 `FAILED` 并记录失败原因。

## 7. Phase 3：AI 问答与会话闭环

### 7.1 目标

完成 RAG 问答主链路，用户可以基于知识库提问，并查看历史会话。

### 7.2 开发任务

AI 模块：

- 定义 `AiClient` 抽象接口。
- 实现 Mock AI Provider。
- 预留 OpenAI Compatible Provider 配置。
- 实现 Embedding 调用适配。
- 实现 Chat 调用适配。
- 实现 Prompt 组装。
- 实现 ES TopK 检索。
- 实现引用来源构造。

会话模块：

- 实现 `kb_chat_session` 表和实体。
- 实现 `kb_chat_message` 表和实体。
- 实现自动创建会话。
- 实现用户消息保存。
- 实现 AI 回答保存。
- 实现会话列表查询。
- 实现会话消息查询。
- 实现会话删除。

问答接口：

- 实现 `POST /api/kbs/{kbId}/chat/ask`。
- 支持传入 `sessionId`。
- 不传 `sessionId` 时自动创建会话。
- 返回答案、引用来源、Token 用量、耗时。

### 7.3 交付物

- AI 问答接口。
- 会话接口：
  - `GET /api/chats`
  - `GET /api/chats/{sessionId}/messages`
  - `DELETE /api/chats/{sessionId}`
- Mock AI Provider。
- ES 检索服务。

### 7.4 验收标准

- 用户可以对已索引知识库提问。
- 系统能检索当前用户当前知识库下的文档切片。
- AI 回答包含引用来源。
- 问答消息能保存到会话历史。
- 用户不能访问其他用户的会话。
- AI 调用失败时返回友好错误。

## 8. Phase 4：高并发基础能力

### 8.1 目标

将文档处理、AI 日志和用量统计异步化，并接入 Redis 限流、缓存、锁和 ElasticJob 补偿任务。

### 8.2 开发任务

Redis：

- 实现用户分钟级提问限流。
- 实现用户日级提问限流。
- 实现用户日级上传限流。
- 实现知识库基础信息缓存。
- 实现热点问答缓存。
- 实现文档处理锁 `lock:doc:{documentId}`。

RocketMQ：

- 实现消息发送封装。
- 实现 `doc.uploaded` 消息生产。
- 实现 `doc.rebuild` 消息生产。
- 实现 `DocProcessConsumer`。
- 实现 `ai.chat.completed` 消息生产。
- 实现 `AiLogConsumer`。
- 实现 `usage.question` 消息生产。
- 实现 `UsageConsumer`。
- 实现消费幂等。
- 实现 `task_doc_process_log` 写入。

ElasticJob：

- 实现 `failedDocRetryJob`。
- 实现 `uploadedDocCompensateJob`。
- 实现 `tempFileCleanJob`。
- 实现 `dailyUsageStatJob`。

AI 日志与用量：

- 实现 `log_ai_call` 写入。
- 实现 `kb_user_daily_usage` 更新。
- 实现知识库问答次数统计。

### 8.3 交付物

- Redis 限流与缓存能力。
- RocketMQ 生产者和消费者。
- ElasticJob 定时任务。
- AI 调用日志。
- 用户每日用量统计。
- 文档失败重试接口：
  - `POST /api/kbs/{kbId}/documents/{documentId}/retry`

### 8.4 验收标准

- 文档上传接口只保存文件、写记录、投递消息，不同步处理。
- 消费者能异步完成文档处理。
- 重复消费不会重复产生错误数据。
- 问答限流触发时返回 `40029`。
- 上传限流触发时返回 `40029`。
- 热点问题能命中缓存。
- AI 日志能异步写入。
- 用量统计能异步累计。
- 失败文档能通过接口或定时任务重新处理。

## 9. Phase 5：管理后台、测试与压测

### 9.1 目标

补齐管理后台基础能力、测试覆盖、压测脚本和最终验收。

### 9.2 开发任务

管理后台：

- 查询用户列表。
- 启用 / 禁用用户。
- 查询文档处理状态。
- 查询 AI 调用日志。
- 查询失败文档任务。
- 管理员手动重试失败文档。
- 记录管理员操作日志。

测试：

- 用户注册登录单元测试。
- 知识库权限隔离测试。
- 文档上传和类型校验测试。
- 文档处理状态流转测试。
- AI 问答 Mock 测试。
- 会话历史测试。
- MQ 消费幂等测试。
- ElasticJob 补偿测试。
- Redis 限流测试。

压测：

- 登录接口压测。
- 知识库列表接口压测。
- 文档上传接口压测。
- AI 问答接口压测。
- RocketMQ 消费积压测试。
- Redis 限流效果验证。

### 9.3 交付物

- 管理后台接口：
  - `GET /api/admin/users`
  - `PUT /api/admin/users/{userId}/status`
  - `GET /api/admin/documents`
  - `GET /api/admin/ai-logs`
  - `GET /api/admin/doc-tasks`
  - `POST /api/admin/documents/{documentId}/retry`
- 单元测试和集成测试。
- 压测脚本。
- README 启动文档。
- API 调试集合，可使用 Apifox / Postman。

### 9.4 验收标准

- 管理员可以查看用户、文档状态、AI 日志和失败任务。
- 管理员可以禁用用户。
- 管理员可以手动重试失败文档。
- 核心接口测试通过。
- 核心链路压测结果达到第一版目标。
- README 能指导新开发者本地启动项目。

## 10. 推荐开发顺序

实际编码时建议按以下顺序执行：

1. 工程脚手架。
2. 数据库初始化脚本。
3. 通用响应、异常、日志、参数校验。
4. Sa-Token 登录认证。
5. 用户注册登录。
6. 知识库 CRUD。
7. 文档上传和本地存储。
8. 文档解析和切片。
9. Elasticsearch 索引写入和检索。
10. AI Client Mock 实现。
11. AI 问答接口。
12. 会话历史。
13. Redis 限流和缓存。
14. RocketMQ 文档异步处理。
15. RocketMQ AI 日志和用量统计。
16. ElasticJob 补偿和清理任务。
17. 管理后台接口。
18. 测试、压测、文档补齐。

## 11. 关键技术风险与应对

### 11.1 PDF 解析质量不稳定

风险：

- 不同 PDF 格式差异较大，解析结果可能乱码或丢内容。

应对：

- 第一版接受基础解析能力。
- 解析失败进入 `FAILED`。
- 保留 `last_error`。
- 后续再引入更强解析库或 OCR。

### 11.2 大模型调用慢且不稳定

风险：

- AI 调用可能超时、限流或费用较高。

应对：

- 第一版先使用 Mock Provider 跑通流程。
- 真实 Provider 设置超时。
- Redis 做问答限流。
- 热点问答缓存减少重复调用。
- AI 调用失败返回友好提示。

### 11.3 向量检索效果不稳定

风险：

- 切片策略、Embedding 模型和 TopK 参数都会影响回答质量。

应对：

- 第一版使用固定切片策略。
- 默认 TopK 为 5。
- 保存引用来源，便于排查。
- 后续再做混合检索和重排序。

### 11.4 MQ 重复消费导致数据重复

风险：

- RocketMQ 至少一次投递，消费者可能重复执行。

应对：

- 使用 `eventId` 幂等。
- 使用 `lock:doc:{documentId}` 文档锁。
- 消费前检查文档状态。
- `task_doc_process_log` 记录消费结果。

### 11.5 本地文件存储后续迁移成本

风险：

- 本地文件存储不适合多实例部署。

应对：

- 第一版抽象 `FileStorageService`。
- 数据库只保存 `storage_key`。
- 后续替换 MinIO 不影响业务表结构。

## 12. 里程碑验收

### 12.1 MVP 验收

满足以下条件即可认为 MVP 闭环完成：

1. 用户可以注册登录。
2. 用户可以创建知识库。
3. 用户可以上传 TXT / Markdown / PDF。
4. 文档能进入后台处理并完成索引。
5. 用户可以对知识库提问。
6. AI 能基于文档片段回答。
7. 回答能展示引用来源。
8. 会话历史可以查询。

### 12.2 高并发基础能力验收

满足以下条件即可认为高并发基础能力完成：

1. 文档处理通过 RocketMQ 异步执行。
2. 问答接口和上传接口有 Redis 限流。
3. 热点问答可缓存。
4. 文档处理消费者具备幂等能力。
5. 失败文档可通过 ElasticJob 自动补偿。
6. AI 日志和用户用量统计异步写入。

### 12.3 v1.0 最终验收

满足以下条件即可发布 v1.0：

1. 所有 v1.0 必做接口完成。
2. 所有核心验收场景通过。
3. 核心测试通过。
4. 本地环境可一键启动依赖。
5. README、接口文档、数据库文档、MQ/Job 文档齐全。
6. 管理员可查看和处理失败任务。

## 13. 下一步文档建议

完成本开发计划后，建议继续补充：

- `project-scaffold-design-v1.md`：工程目录、包结构、依赖版本、配置文件规划。
- `deployment-local-v1.md`：Docker Compose 本地部署和启动说明。
- `test-plan-v1.md`：单元测试、集成测试、压测用例。

