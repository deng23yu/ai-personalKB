# AI 个人知识库 SaaS 系统数据库设计文档 v1.0

## 1. 设计目标

本文档基于 `requirements-analysis-v1.md` 和 `system-architecture-v1.md`，定义 AI 个人知识库 SaaS 系统第一版的数据存储设计。

第一版采用：

- MySQL：存储强一致业务数据。
- Elasticsearch：存储文档切片内容、全文检索字段和向量字段。
- Redis：存储登录态、缓存、限流计数和分布式锁。

数据库设计目标：

- 支撑 MVP 主链路：用户注册登录、知识库管理、文档上传处理、AI 问答、会话历史。
- 保证多租户数据隔离：所有核心业务表保留 `user_id` 或可追溯到用户归属。
- 支撑高并发基础能力：异步任务、限流、缓存、任务幂等、失败补偿。
- 预留后续微服务拆分和公开分享、会员额度等能力。

## 2. 命名与通用规范

### 2.1 表命名

- 业务表统一使用 `kb_` 前缀。
- 用户与认证相关表使用 `sys_` 前缀。
- 日志和任务表使用 `log_` 或 `task_` 前缀。

### 2.2 通用字段

除特殊说明外，业务表建议包含：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `BIGINT` | 主键 ID，雪花 ID 或数据库自增 |
| `created_at` | `DATETIME` | 创建时间 |
| `updated_at` | `DATETIME` | 更新时间 |
| `deleted` | `TINYINT` | 逻辑删除标记，0 未删除，1 已删除 |

### 2.3 状态字段规范

- 状态类字段使用 `VARCHAR(32)`，便于阅读和扩展。
- 金额、次数、Token 数等统计字段使用整数类型。
- JSON 扩展信息使用 `JSON` 类型；如果数据库版本不支持，则使用 `TEXT` 保存 JSON 字符串。

### 2.4 索引设计原则

- 用户侧查询必须优先按 `user_id` 建索引。
- 高频列表查询按 `user_id + status + created_at` 或 `user_id + updated_at` 建组合索引。
- 管理后台查询按状态、创建时间建辅助索引。
- 大字段不参与索引。

## 3. MySQL 表设计

### 3.1 用户表：`sys_user`

存储注册用户和管理员基础信息。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 是 | 用户 ID |
| `username` | `VARCHAR(64)` | 是 | 用户名，唯一 |
| `email` | `VARCHAR(128)` | 否 | 邮箱，唯一，可为空 |
| `password_hash` | `VARCHAR(255)` | 是 | BCrypt 加密后的密码 |
| `nickname` | `VARCHAR(64)` | 否 | 昵称 |
| `avatar_url` | `VARCHAR(512)` | 否 | 头像地址 |
| `role` | `VARCHAR(32)` | 是 | `USER` / `ADMIN` |
| `status` | `VARCHAR(32)` | 是 | `NORMAL` / `DISABLED` |
| `last_login_at` | `DATETIME` | 否 | 最近登录时间 |
| `created_at` | `DATETIME` | 是 | 创建时间 |
| `updated_at` | `DATETIME` | 是 | 更新时间 |
| `deleted` | `TINYINT` | 是 | 逻辑删除 |

索引：

- 唯一索引：`uk_sys_user_username(username)`
- 唯一索引：`uk_sys_user_email(email)`
- 普通索引：`idx_sys_user_status(status)`

### 3.2 知识库表：`kb_knowledge_base`

存储用户创建的知识库。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 是 | 知识库 ID |
| `user_id` | `BIGINT` | 是 | 所属用户 ID |
| `name` | `VARCHAR(128)` | 是 | 知识库名称 |
| `description` | `VARCHAR(1024)` | 否 | 描述 |
| `visibility` | `VARCHAR(32)` | 是 | `PRIVATE` / `PUBLIC`，第一版默认 `PRIVATE` |
| `status` | `VARCHAR(32)` | 是 | `NORMAL` / `DISABLED` |
| `document_count` | `INT` | 是 | 文档数量冗余 |
| `question_count` | `BIGINT` | 是 | 问答次数冗余 |
| `created_at` | `DATETIME` | 是 | 创建时间 |
| `updated_at` | `DATETIME` | 是 | 更新时间 |
| `deleted` | `TINYINT` | 是 | 逻辑删除 |

索引：

- 普通索引：`idx_kb_user_status(user_id, status, deleted)`
- 普通索引：`idx_kb_user_updated(user_id, updated_at)`

设计说明：

- `visibility` 第一版只预留，默认不开放公开分享。
- `document_count` 和 `question_count` 用于列表快速展示，真实统计可由定时任务校准。

### 3.3 文档表：`kb_document`

存储上传文档的元数据和处理状态。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 是 | 文档 ID |
| `user_id` | `BIGINT` | 是 | 所属用户 ID |
| `knowledge_base_id` | `BIGINT` | 是 | 所属知识库 ID |
| `filename` | `VARCHAR(255)` | 是 | 原始文件名 |
| `file_ext` | `VARCHAR(16)` | 是 | 文件扩展名：`pdf` / `txt` / `md` |
| `mime_type` | `VARCHAR(128)` | 否 | MIME 类型 |
| `file_size` | `BIGINT` | 是 | 文件大小，单位字节 |
| `storage_key` | `VARCHAR(512)` | 是 | 文件存储 Key 或相对路径 |
| `content_hash` | `VARCHAR(128)` | 否 | 文件内容哈希，用于去重预留 |
| `status` | `VARCHAR(32)` | 是 | 文档处理状态 |
| `chunk_count` | `INT` | 是 | 切片数量 |
| `retry_count` | `INT` | 是 | 处理重试次数 |
| `last_error` | `TEXT` | 否 | 最近失败原因 |
| `indexed_at` | `DATETIME` | 否 | 索引完成时间 |
| `created_at` | `DATETIME` | 是 | 创建时间 |
| `updated_at` | `DATETIME` | 是 | 更新时间 |
| `deleted` | `TINYINT` | 是 | 逻辑删除 |

索引：

- 普通索引：`idx_doc_user_kb(user_id, knowledge_base_id, deleted)`
- 普通索引：`idx_doc_status(status, updated_at)`
- 普通索引：`idx_doc_kb_status(knowledge_base_id, status)`
- 普通索引：`idx_doc_hash(user_id, knowledge_base_id, content_hash)`

文档状态：

- `UPLOADED`
- `PARSING`
- `PARSED`
- `CHUNKING`
- `EMBEDDING`
- `INDEXED`
- `FAILED`

### 3.4 文档切片元数据表：`kb_document_chunk`

存储文档切片的元数据。切片正文和向量主要写入 Elasticsearch，MySQL 保留必要引用和可追溯信息。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 是 | 切片 ID |
| `user_id` | `BIGINT` | 是 | 所属用户 ID |
| `knowledge_base_id` | `BIGINT` | 是 | 所属知识库 ID |
| `document_id` | `BIGINT` | 是 | 所属文档 ID |
| `chunk_index` | `INT` | 是 | 文档内切片序号 |
| `content_preview` | `VARCHAR(512)` | 否 | 切片内容预览 |
| `content_hash` | `VARCHAR(128)` | 否 | 切片内容哈希 |
| `token_count` | `INT` | 否 | 估算 Token 数 |
| `es_doc_id` | `VARCHAR(128)` | 否 | Elasticsearch 文档 ID |
| `status` | `VARCHAR(32)` | 是 | `NORMAL` / `DELETED` |
| `created_at` | `DATETIME` | 是 | 创建时间 |
| `updated_at` | `DATETIME` | 是 | 更新时间 |
| `deleted` | `TINYINT` | 是 | 逻辑删除 |

索引：

- 唯一索引：`uk_chunk_doc_index(document_id, chunk_index)`
- 普通索引：`idx_chunk_user_kb(user_id, knowledge_base_id)`
- 普通索引：`idx_chunk_document(document_id)`

### 3.5 会话表：`kb_chat_session`

存储用户与知识库的问答会话。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 是 | 会话 ID |
| `user_id` | `BIGINT` | 是 | 所属用户 ID |
| `knowledge_base_id` | `BIGINT` | 是 | 所属知识库 ID |
| `title` | `VARCHAR(255)` | 是 | 会话标题 |
| `last_message` | `VARCHAR(512)` | 否 | 最近一条消息摘要 |
| `message_count` | `INT` | 是 | 消息数量 |
| `status` | `VARCHAR(32)` | 是 | `NORMAL` / `ARCHIVED` |
| `created_at` | `DATETIME` | 是 | 创建时间 |
| `updated_at` | `DATETIME` | 是 | 更新时间 |
| `deleted` | `TINYINT` | 是 | 逻辑删除 |

索引：

- 普通索引：`idx_session_user_kb(user_id, knowledge_base_id, deleted)`
- 普通索引：`idx_session_user_updated(user_id, updated_at)`

### 3.6 会话消息表：`kb_chat_message`

存储用户问题和 AI 回答。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 是 | 消息 ID |
| `user_id` | `BIGINT` | 是 | 所属用户 ID |
| `knowledge_base_id` | `BIGINT` | 是 | 知识库 ID |
| `session_id` | `BIGINT` | 是 | 会话 ID |
| `role` | `VARCHAR(32)` | 是 | `USER` / `ASSISTANT` / `SYSTEM` |
| `content` | `LONGTEXT` | 是 | 消息内容 |
| `references_json` | `JSON` | 否 | AI 回答引用来源 |
| `prompt_tokens` | `INT` | 否 | Prompt Token 数 |
| `completion_tokens` | `INT` | 否 | Completion Token 数 |
| `total_tokens` | `INT` | 否 | 总 Token 数 |
| `latency_ms` | `INT` | 否 | AI 回答耗时 |
| `created_at` | `DATETIME` | 是 | 创建时间 |
| `updated_at` | `DATETIME` | 是 | 更新时间 |
| `deleted` | `TINYINT` | 是 | 逻辑删除 |

索引：

- 普通索引：`idx_msg_session_created(session_id, created_at)`
- 普通索引：`idx_msg_user_kb(user_id, knowledge_base_id)`

引用来源 JSON 示例：

```json
[
  {
    "documentId": 200,
    "documentName": "springboot-notes.pdf",
    "chunkId": 3001,
    "chunkIndex": 5,
    "score": 0.87,
    "preview": "Spring Boot 自动配置的核心机制是..."
  }
]
```

### 3.7 AI 调用日志表：`log_ai_call`

记录大模型问答和 Embedding 调用日志。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 是 | 日志 ID |
| `user_id` | `BIGINT` | 否 | 用户 ID，系统任务可为空 |
| `knowledge_base_id` | `BIGINT` | 否 | 知识库 ID |
| `session_id` | `BIGINT` | 否 | 会话 ID |
| `message_id` | `BIGINT` | 否 | 关联消息 ID |
| `call_type` | `VARCHAR(32)` | 是 | `CHAT` / `EMBEDDING` |
| `provider` | `VARCHAR(64)` | 是 | 模型供应商 |
| `model_name` | `VARCHAR(128)` | 是 | 模型名称 |
| `prompt_tokens` | `INT` | 否 | Prompt Token 数 |
| `completion_tokens` | `INT` | 否 | Completion Token 数 |
| `total_tokens` | `INT` | 否 | 总 Token 数 |
| `latency_ms` | `INT` | 是 | 调用耗时 |
| `success` | `TINYINT` | 是 | 是否成功 |
| `error_code` | `VARCHAR(64)` | 否 | 错误码 |
| `error_message` | `TEXT` | 否 | 错误信息 |
| `created_at` | `DATETIME` | 是 | 创建时间 |

索引：

- 普通索引：`idx_ai_user_created(user_id, created_at)`
- 普通索引：`idx_ai_provider_model(provider, model_name)`
- 普通索引：`idx_ai_success_created(success, created_at)`

### 3.8 文档处理任务日志表：`task_doc_process_log`

记录文档异步处理任务，用于幂等、排查和失败补偿。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 是 | 任务日志 ID |
| `event_id` | `VARCHAR(128)` | 是 | MQ 事件 ID |
| `user_id` | `BIGINT` | 是 | 用户 ID |
| `knowledge_base_id` | `BIGINT` | 是 | 知识库 ID |
| `document_id` | `BIGINT` | 是 | 文档 ID |
| `task_type` | `VARCHAR(64)` | 是 | `doc.uploaded` / `doc.rebuild` |
| `status` | `VARCHAR(32)` | 是 | `PROCESSING` / `SUCCESS` / `FAILED` |
| `retry_count` | `INT` | 是 | 重试次数 |
| `error_message` | `TEXT` | 否 | 失败原因 |
| `started_at` | `DATETIME` | 否 | 开始时间 |
| `finished_at` | `DATETIME` | 否 | 完成时间 |
| `created_at` | `DATETIME` | 是 | 创建时间 |
| `updated_at` | `DATETIME` | 是 | 更新时间 |

索引：

- 唯一索引：`uk_task_event(event_id)`
- 普通索引：`idx_task_doc_type(document_id, task_type)`
- 普通索引：`idx_task_status_updated(status, updated_at)`

幂等规则：

- 同一个 `event_id` 只能成功写入一次。
- 消费前检查文档状态，如果文档已是 `INDEXED`，直接标记任务成功。

### 3.9 用户每日用量统计表：`kb_user_daily_usage`

记录用户每日上传、问答和 Token 使用量。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 是 | 统计 ID |
| `user_id` | `BIGINT` | 是 | 用户 ID |
| `stat_date` | `DATE` | 是 | 统计日期 |
| `upload_count` | `INT` | 是 | 上传文档数 |
| `question_count` | `INT` | 是 | 提问次数 |
| `prompt_tokens` | `BIGINT` | 是 | Prompt Token 总数 |
| `completion_tokens` | `BIGINT` | 是 | Completion Token 总数 |
| `total_tokens` | `BIGINT` | 是 | 总 Token 数 |
| `created_at` | `DATETIME` | 是 | 创建时间 |
| `updated_at` | `DATETIME` | 是 | 更新时间 |

索引：

- 唯一索引：`uk_usage_user_date(user_id, stat_date)`
- 普通索引：`idx_usage_date(stat_date)`

### 3.10 管理员操作日志表：`log_admin_operation`

记录管理员敏感操作。

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `id` | `BIGINT` | 是 | 日志 ID |
| `admin_user_id` | `BIGINT` | 是 | 管理员用户 ID |
| `operation_type` | `VARCHAR(64)` | 是 | 操作类型 |
| `target_type` | `VARCHAR(64)` | 否 | 操作对象类型 |
| `target_id` | `BIGINT` | 否 | 操作对象 ID |
| `request_ip` | `VARCHAR(64)` | 否 | 请求 IP |
| `detail_json` | `JSON` | 否 | 操作详情 |
| `created_at` | `DATETIME` | 是 | 创建时间 |

索引：

- 普通索引：`idx_admin_op_user_created(admin_user_id, created_at)`
- 普通索引：`idx_admin_op_target(target_type, target_id)`

## 4. Elasticsearch 索引设计

### 4.1 文档切片索引：`kb_document_chunk_v1`

Elasticsearch 负责全文检索和向量检索。MySQL 保存切片元数据，ES 保存可检索正文和向量。

字段设计：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `chunkId` | `keyword` | MySQL 切片 ID |
| `userId` | `keyword` | 用户 ID |
| `knowledgeBaseId` | `keyword` | 知识库 ID |
| `documentId` | `keyword` | 文档 ID |
| `documentName` | `text` | 文档名称 |
| `chunkIndex` | `integer` | 切片序号 |
| `content` | `text` | 切片正文 |
| `contentPreview` | `text` | 切片预览 |
| `contentHash` | `keyword` | 内容哈希 |
| `embedding` | `dense_vector` | 向量字段 |
| `tokenCount` | `integer` | Token 数 |
| `createdAt` | `date` | 创建时间 |
| `updatedAt` | `date` | 更新时间 |

检索过滤条件：

```text
userId = 当前登录用户 ID
knowledgeBaseId = 当前知识库 ID
```

检索策略：

- 第一版问答链路优先使用向量相似度检索 TopK。
- 后续可升级为全文检索 + 向量检索混合召回。
- 删除文档时需要同步删除该文档下全部 ES 切片。

## 5. Redis Key 设计

Redis 存储短生命周期、高频访问和并发控制数据。

| Key | 类型 | TTL | 说明 |
| --- | --- | --- | --- |
| `satoken:*` | String / Hash | 按登录配置 | Sa-Token 登录态 |
| `rate:question:{userId}:{yyyyMMddHHmm}` | String Counter | 2 分钟 | 用户分钟级提问限流 |
| `rate:question:day:{userId}:{yyyyMMdd}` | String Counter | 2 天 | 用户每日提问限流 |
| `rate:upload:day:{userId}:{yyyyMMdd}` | String Counter | 2 天 | 用户每日上传限流 |
| `cache:kb:{kbId}` | String JSON | 10 分钟 | 知识库基础信息缓存 |
| `cache:qa:{kbId}:{questionHash}` | String JSON | 30 分钟 | 热点问答缓存 |
| `lock:doc:{documentId}` | String | 10 分钟 | 文档处理分布式锁 |

Redis 设计要求：

- 热点问答缓存必须包含 `kbId`，避免跨知识库污染。
- 限流 Key 使用原子自增。
- 分布式锁必须设置过期时间。
- 删除知识库、删除文档时清理对应缓存。

## 6. 关键数据关系

核心关系：

```text
sys_user 1 -> N kb_knowledge_base
kb_knowledge_base 1 -> N kb_document
kb_document 1 -> N kb_document_chunk
kb_knowledge_base 1 -> N kb_chat_session
kb_chat_session 1 -> N kb_chat_message
kb_chat_message 1 -> N log_ai_call
kb_document 1 -> N task_doc_process_log
sys_user 1 -> N kb_user_daily_usage
```

多租户隔离规则：

- 用户 ID 从 Token 获取，不信任前端传入。
- 查询知识库、文档、会话、消息时必须带 `user_id` 条件。
- ES 检索必须带 `userId` 和 `knowledgeBaseId` 过滤。
- 管理后台可以跨用户查询，但必须校验管理员角色。

## 7. 数据状态与一致性

### 7.1 文档状态一致性

文档处理过程以 `kb_document.status` 为主状态：

```text
UPLOADED -> PARSING -> PARSED -> CHUNKING -> EMBEDDING -> INDEXED
                                            -> FAILED
```

一致性要求：

- 文档上传成功后必须先写 MySQL，再投递 MQ。
- 文档处理失败时必须写入 `last_error` 和任务日志。
- ES 索引写入成功后，才能将文档状态更新为 `INDEXED`。
- 重新处理文档时，需要清理旧切片或按版本覆盖。

### 7.2 问答数据一致性

问答链路数据写入规则：

- 用户问题先写入 `kb_chat_message`。
- AI 回答成功后写入助手消息。
- AI 日志可以通过 MQ 异步写入。
- 用户用量可以先 Redis 计数，再由 MQ 或 ElasticJob 汇总到 `kb_user_daily_usage`。

### 7.3 统计字段一致性

冗余统计字段包括：

- `kb_knowledge_base.document_count`
- `kb_knowledge_base.question_count`
- `kb_chat_session.message_count`

更新策略：

- 主链路中尽量同步递增。
- ElasticJob 每日或按需进行校准。
- 冗余字段只用于展示，不作为强一致判断依据。

## 8. 初始化数据

第一版建议初始化一个管理员账号：

| 字段 | 默认值 |
| --- | --- |
| `username` | `admin` |
| `role` | `ADMIN` |
| `status` | `NORMAL` |

管理员初始密码不应写死在 SQL 中。建议通过环境变量或首次启动初始化脚本设置。

## 9. 后续扩展预留

后续能力可在当前设计上扩展：

- 公开知识库分享：扩展 `kb_knowledge_base.visibility`、分享码、访问密码、访问统计。
- 会员额度：新增套餐表、订阅表、额度表。
- 团队协作：新增组织、成员、知识库权限表。
- 多模型配置：新增模型供应商配置表。
- 对象存储：用 MinIO 替换本地文件存储，复用 `storage_key`。
- 混合检索：ES 中增加关键词召回和重排序字段。

## 10. 验收标准

数据库设计满足以下条件视为通过：

1. 能支撑用户注册登录和管理员角色。
2. 能支撑用户创建、查询、删除自己的知识库。
3. 能支撑文档上传、状态流转、失败重试和任务补偿。
4. 能支撑文档切片元数据保存和 Elasticsearch 检索引用。
5. 能支撑知识库 AI 问答、引用来源和历史会话。
6. 能记录 AI 调用日志、Token 消耗和调用耗时。
7. 能支撑 Redis 限流、缓存和文档处理锁。
8. 能保证用户数据隔离，避免跨用户访问知识库数据。

