# AI 个人知识库 SaaS 系统实现状态文档 v1.0

## 1. 当前进度总览

当前项目已经完成从工程脚手架到 RAG 问答闭环、管理后台基础查询、ElasticJob 定时补偿、高并发基础能力增强、自动化测试、轻量压测脚本、真实大模型 Provider 接入、BM25/Vector 混合检索、SSE 流式问答、前端聊天工作台、Vue 3 前端工程升级和前端功能补齐的核心 MVP。

已完成阶段：

| 阶段 | 名称 | 状态 | 说明 |
| --- | --- | --- | --- |
| Phase 0 | 工程脚手架与基础设施 | 已完成 | Spring Boot 工程、Docker Compose、MySQL、Redis、RocketMQ、Elasticsearch、ZooKeeper、ElasticJob 基础接入 |
| Phase 1 | 用户认证模块 | 已完成 | 注册、登录、退出、当前用户、Sa-Token、Redis 登录态、角色读取 |
| Phase 2 | 知识库管理模块 | 已完成 | 知识库创建、列表、详情、修改、删除、用户数据隔离 |
| Phase 3 | 文档上传与文档管理模块 | 已完成 | 文档上传、列表、详情、删除、失败重试入口、RocketMQ 投递 |
| Phase 4 | 文档异步处理 Worker | 已完成 | RocketMQ 消费、解析、清洗、切片、mock embedding、ES 索引、状态流转、任务日志 |
| Phase 5 | AI 问答 / RAG 检索模块 | 已完成 | 基于知识库提问、ES 检索、mock AI、引用来源、会话和消息历史 |
| Phase 6 | 管理后台基础接口 | 已完成 | 用户管理、文档状态、文档处理任务日志、AI 调用日志查询、失败文档管理端重试 |
| Phase 7 | ElasticJob 补偿任务 | 已完成 | 失败文档补偿、停滞文档补偿、临时文件清理、每日用量统计 |
| Phase 8 | 完善高并发能力 | 已完成 | 上传限流、热点问答缓存、AI 日志异步化、用量统计后台查询 |
| Phase 9 | 测试与压测 | 已完成 | 自动化测试、Smoke Test、轻量压测脚本、稳定性验证清单 |
| Phase 10 | 真实大模型 Provider | 已完成 | OpenAI-compatible Chat / Embedding Provider，文档真实向量化接入 |
| Phase 11 | 混合检索与索引重建 | 已完成 | 向量维度配置、索引状态查询、索引重建、BM25/Vector 混合检索 |
| Phase 12 | 流式问答接口 | 已完成 | SSE 流式问答、OpenAI-compatible streaming、SSE smoke 脚本 |
| Phase 13 | 前端聊天页面 | 已完成 | 登录、知识库、SSE 流式渲染、引用来源展示 |
| Phase 14 | Vue 3 前端工程升级 | 已完成 | Vite、TypeScript、Pinia、Vue Router、三栏高级工作台、后端 API 代理与构建托管 |
| Phase 15 | 前端功能补齐 | 已完成 | 文档上传/状态、历史会话恢复、管理后台查询、用量统计、索引状态与重建 |

## 2. 已完成模块说明

### 2.1 工程脚手架与基础设施

已完成内容：

- Spring Boot 3.2.5 后端工程。
- Java 17 本地开发环境脚本。
- Maven 3.9.9 本地开发环境脚本。
- Docker Compose 基础设施：
  - MySQL 8
  - Redis 7.2.5
  - RocketMQ NameServer / Broker
  - Elasticsearch 8.13.4
  - Kibana
  - ZooKeeper
- `/api/health` 健康检查。
- 统一响应结构 `ApiResponse`。
- 分页结构 `PageRequest` / `PageResponse`。
- 全局异常处理。
- MyBatis Plus 分页插件。
- Sa-Token 拦截器。

核心文件：

- `backend/pom.xml`
- `deploy/docker-compose.yml`
- `backend/src/main/resources/application.yml`
- `backend/src/main/resources/application-dev.yml`
- `backend/src/main/resources/db/schema.sql`

### 2.2 用户认证模块

已完成接口：

- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/auth/me`

已完成能力：

- 用户注册。
- 用户名 / 邮箱登录。
- BCrypt 密码加密。
- Sa-Token 登录态。
- Redis Token 存储。
- 当前用户查询。
- 用户状态校验。
- 管理员 / 普通用户角色读取。
- `/api/**` 默认登录拦截，放行健康检查、注册、登录。

核心文件：

- `user/api/AuthController.java`
- `user/service/impl/AuthServiceImpl.java`
- `user/domain/SysUser.java`
- `infrastructure/config/SaTokenConfig.java`
- `infrastructure/config/SaTokenRoleProvider.java`

### 2.3 知识库管理模块

已完成接口：

- `POST /api/kbs`
- `GET /api/kbs`
- `GET /api/kbs/{kbId}`
- `PUT /api/kbs/{kbId}`
- `DELETE /api/kbs/{kbId}`

已完成能力：

- 创建知识库。
- 查询我的知识库列表。
- 查询知识库详情。
- 修改知识库。
- 逻辑删除知识库。
- 基于当前登录用户做数据隔离。
- 非本人知识库统一返回资源不存在。

核心文件：

- `kb/api/KnowledgeBaseController.java`
- `kb/service/impl/KnowledgeBaseServiceImpl.java`
- `kb/domain/KnowledgeBase.java`

### 2.4 文档上传与管理模块

已完成接口：

- `POST /api/kbs/{kbId}/documents`
- `GET /api/kbs/{kbId}/documents`
- `GET /api/kbs/{kbId}/documents/{documentId}`
- `DELETE /api/kbs/{kbId}/documents/{documentId}`
- `POST /api/kbs/{kbId}/documents/{documentId}/retry`

已完成能力：

- 上传 PDF / TXT / Markdown。
- 单文件大小限制 20MB。
- 文件扩展名校验。
- 本地文件存储。
- 创建 `kb_document` 记录。
- 更新知识库 `document_count`。
- 上传成功后投递 RocketMQ 消息。
- 删除文档时逻辑删除记录并清理本地文件。
- 失败文档手动重试入口。

当前 RocketMQ 实际使用：

- Topic：`doc_process`
- Tag：`uploaded`
- Tag：`rebuild`
- 发送 destination：`doc_process:uploaded` / `doc_process:rebuild`

核心文件：

- `doc/api/DocumentController.java`
- `doc/service/impl/DocumentServiceImpl.java`
- `doc/domain/KnowledgeDocument.java`
- `doc/mq/DocumentProcessProducer.java`

### 2.5 文档异步处理 Worker

已完成能力：

- RocketMQ Consumer 消费 `doc_process`。
- 支持 `uploaded` / `rebuild` 标签。
- 写入 `task_doc_process_log`。
- 使用 Redis 文档锁 `lock:doc:{documentId}`。
- 文档状态流转：

```text
UPLOADED -> PARSING -> PARSED -> CHUNKING -> EMBEDDING -> INDEXED
```

- 支持 TXT 解析。
- 支持 Markdown 解析。
- 支持 PDF 解析。
- 文本清洗。
- 固定长度切片。
- 写入 `kb_document_chunk`。
- mock embedding 生成 16 维向量。
- 写入 Elasticsearch `kb_document_chunk_v1`。
- 失败时更新文档状态为 `FAILED`，记录 `last_error`。
- 重复 `eventId` 幂等跳过。

核心文件：

- `doc/mq/DocumentProcessConsumer.java`
- `doc/worker/DocProcessServiceImpl.java`
- `doc/worker/SimpleDocumentParser.java`
- `doc/worker/TextChunker.java`
- `doc/worker/MockEmbeddingService.java`
- `doc/worker/ElasticsearchDocumentChunkIndexer.java`
- `doc/domain/DocumentChunk.java`
- `doc/domain/DocProcessTaskLog.java`

### 2.6 AI 问答 / RAG 检索模块

已完成接口：

- `POST /api/kbs/{kbId}/chat/ask`
- `GET /api/chats`
- `GET /api/chats/{sessionId}/messages`
- `DELETE /api/chats/{sessionId}`

已完成能力：

- 基于当前知识库提问。
- 校验知识库归属。
- Redis 用户提问限流：
  - 分钟级限制。
  - 日级限制。
- Elasticsearch 检索当前用户、当前知识库下的 chunk。
- mock AI 回答。
- 返回引用来源。
- 返回 Token 用量和耗时。
- 自动创建会话。
- 保存用户消息。
- 保存 AI 消息。
- 查询会话列表。
- 查询会话消息。
- 删除会话。
- 更新知识库 `question_count`。

核心文件：

- `chat/api/RagChatController.java`
- `chat/api/ChatHistoryController.java`
- `chat/service/impl/RagChatServiceImpl.java`
- `chat/service/impl/ChatHistoryServiceImpl.java`
- `chat/domain/ChatSession.java`
- `chat/domain/ChatMessage.java`
- `infrastructure/search/ElasticsearchChunkSearchService.java`
- `infrastructure/ai/MockAiClient.java`

### 2.7 管理后台基础接口 + 任务日志查询

已完成接口：

- `GET /api/admin/users`
- `PUT /api/admin/users/{userId}/status`
- `GET /api/admin/documents`
- `GET /api/admin/doc-tasks`
- `GET /api/admin/ai-logs`
- `POST /api/admin/documents/{documentId}/retry`

已完成能力：

- 所有管理后台接口校验 `ADMIN` 角色。
- 用户列表分页查询，支持关键字和状态过滤。
- 管理员启用 / 禁用用户。
- 文档列表分页查询，支持用户、知识库、状态过滤。
- 文档处理任务日志分页查询，支持用户、知识库、文档、状态过滤。
- AI 调用日志分页查询，支持用户、知识库、成功状态过滤。
- RAG 问答成功后写入 `log_ai_call`，记录 provider、model、token、耗时、会话和消息 ID。
- 管理端重试失败文档，并重新投递 RocketMQ `doc_process:rebuild` 消息。
- 管理员关键操作写入 `log_admin_operation`。

核心文件：

- `admin/api/AdminController.java`
- `admin/service/impl/AdminServiceImpl.java`
- `admin/domain/AiCallLog.java`
- `admin/domain/AdminOperationLog.java`
- `admin/mapper/AiCallLogMapper.java`
- `admin/mapper/AdminOperationLogMapper.java`
- `chat/service/impl/RagChatServiceImpl.java`

### 2.8 ElasticJob 补偿任务与每日用量统计

已完成任务：

- `failedDocRetryJob`
- `staleDocCompensateJob`
- `tempFileCleanJob`
- `dailyUsageStatJob`

已完成能力：

- 通过 `elasticjob.jobs` 配置式注册任务到 ZooKeeper。
- `failedDocRetryJob` 每 5 分钟扫描 `FAILED` 文档，自动重投 `doc_process:rebuild`。
- `staleDocCompensateJob` 每 5 分钟错峰扫描长时间停留在 `UPLOADED / PARSING / PARSED / CHUNKING / EMBEDDING` 的文档，并在无文档锁时重投 `doc_process:rebuild`。
- 自动补偿遵守最大重试次数，默认 `retry_count < 3`。
- `tempFileCleanJob` 每小时清理 `app.storage.temp-path` 下超过 24 小时的临时文件。
- `dailyUsageStatJob` 每天 00:10 汇总前一天用户上传数、问答数、Prompt Token、Completion Token、Total Token。
- 统计结果 upsert 到 `kb_user_daily_usage`。

核心文件：

- `job/FailedDocRetryJob.java`
- `job/StaleDocCompensateJob.java`
- `job/TempFileCleanJob.java`
- `job/DailyUsageStatJob.java`
- `job/service/impl/JobMaintenanceServiceImpl.java`
- `job/domain/UserDailyUsage.java`
- `job/mapper/UserDailyUsageMapper.java`
- `backend/src/main/resources/application-dev.yml`

### 2.9 高并发基础能力增强

已完成能力：

- 文档上传 Redis 日级限流，默认单用户每天 20 次。
- 热点问答缓存，缓存 Key 为 `cache:qa:{kbId}:{questionHash}`，默认 TTL 30 分钟。
- 缓存命中后仍保存用户消息和 AI 消息，并更新知识库提问次数。
- AI 调用日志从问答主链路同步写库改为 RocketMQ 异步写入。
- 新增 `ai_log` Topic，Tag 为 `chat_completed`。
- AI 日志消费者按 `eventId` 幂等写入 `log_ai_call`。
- 用户每日用量后台分页查询，支持用户、单日和日期范围过滤。
- 每日用量统计中，提问次数按 `kb_chat_message` 的用户消息统计，缓存命中也会计入。

新增接口：

- `GET /api/admin/usages`

核心文件：

- `doc/service/impl/DocumentServiceImpl.java`
- `chat/service/impl/RagChatServiceImpl.java`
- `ai/mq/AiCallLogProducer.java`
- `ai/mq/AiCallLogConsumer.java`
- `ai/mq/AiCallLogEvent.java`
- `admin/api/dto/AdminUsageQueryRequest.java`
- `admin/api/dto/AdminUsageResponse.java`
- `admin/service/impl/AdminServiceImpl.java`

### 2.10 自动化测试、压测脚本与稳定性验证

已完成能力：

- 增加不依赖 Docker 的后端单元测试。
- 覆盖文本清洗、文本切片、Mock AI、Redis Key、AI 日志异步消费幂等。
- 新增 `run-backend-tests.ps1`，一键使用本地 Java 17 / Maven 运行 `mvn test`。
- 新增 `smoke-test.ps1`，自动验证健康检查、注册、登录、创建知识库、问答、热点缓存和会话查询。
- 新增 `load-test.ps1`，支持配置并发数和请求总数，输出成功数、失败数、缓存命中数、平均耗时和 P95。
- 新增 Phase 9 稳定性验证文档。

核心文件：

- `backend/src/test/java/com/example/aikb/doc/worker/DocumentTextCleanerTest.java`
- `backend/src/test/java/com/example/aikb/doc/worker/TextChunkerTest.java`
- `backend/src/test/java/com/example/aikb/infrastructure/ai/MockAiClientTest.java`
- `backend/src/test/java/com/example/aikb/infrastructure/redis/RedisKeyTest.java`
- `backend/src/test/java/com/example/aikb/ai/mq/AiCallLogConsumerTest.java`
- `scripts/run-backend-tests.ps1`
- `scripts/smoke-test.ps1`
- `scripts/load-test.ps1`
- `docs/phase9-test-stability-v1.md`

### 2.11 真实 Embedding / Chat 大模型 Provider

已完成能力：

- 新增 OpenAI-compatible Provider。
- Chat 调用支持 `/chat/completions`。
- Embedding 调用支持 `/embeddings`。
- 支持通过 `AI_BASE_URL`、`AI_API_KEY`、`AI_CHAT_MODEL`、`AI_EMBEDDING_MODEL` 环境变量配置。
- 支持无 API Key 的本地 OpenAI-compatible 服务。
- 文档 Worker 在 `app.ai.provider=openai-compatible` 时使用真实 embedding。
- 默认仍使用 mock provider，保证本地开发无需 API Key。
- 新增 OpenAI-compatible Provider 单元测试。

核心文件：

- `infrastructure/ai/AiProviderProperties.java`
- `infrastructure/ai/OpenAiCompatibleAiClient.java`
- `infrastructure/ai/AiProviderException.java`
- `doc/worker/OpenAiCompatibleEmbeddingService.java`
- `doc/worker/MockEmbeddingService.java`
- `backend/src/test/java/com/example/aikb/infrastructure/ai/OpenAiCompatibleAiClientTest.java`
- `docs/phase10-ai-provider-v1.md`

### 2.12 向量维度配置、索引重建与混合检索

已完成能力：

- Elasticsearch chunk 索引名可配置。
- dense vector 维度可配置。
- 启动时自动检查并创建索引。
- 索引存在但维度与配置不一致时打印告警。
- 可选启用启动时维度不一致自动重建，默认关闭。
- 管理后台查询索引状态。
- 管理后台重建索引，并重投已索引文档。
- 文档写入 ES 前校验 embedding 维度。
- RAG 查询阶段生成 query embedding。
- Elasticsearch `script_score` 实现 BM25 + Vector 混合检索。
- 混合检索异常时自动回退 BM25 文本检索。

新增接口：

- `GET /api/admin/search-index`
- `POST /api/admin/search-index/rebuild`

核心文件：

- `infrastructure/search/AppElasticsearchProperties.java`
- `infrastructure/search/ElasticsearchIndexManager.java`
- `infrastructure/search/ElasticsearchChunkSearchService.java`
- `doc/worker/ElasticsearchDocumentChunkIndexer.java`
- `chat/service/impl/RagChatServiceImpl.java`
- `admin/api/dto/AdminSearchIndexResponse.java`
- `admin/api/dto/AdminSearchIndexRebuildResponse.java`
- `docs/phase11-hybrid-search-v1.md`

### 2.13 SSE 流式问答与接口体验优化

已完成能力：

- 新增 SSE 流式问答接口。
- 保留原有阻塞式问答接口。
- SSE 事件包括 `metadata`、`references`、`delta`、`done`、`error`。
- Mock Provider 支持按文本分片输出，便于本地无 API Key 验证。
- OpenAI-compatible Provider 支持 `stream=true`，解析 Provider SSE 增量。
- 流式问答完成后保存用户消息和 AI 消息。
- 流式问答完成后异步记录 AI 调用日志。
- 流式问答完成后写入热点问答缓存。
- 缓存命中时同样以 SSE 分片返回。
- 新增 SSE smoke test 脚本。

新增接口：

- `POST /api/kbs/{kbId}/chat/ask/stream`

核心文件：

- `chat/api/RagChatController.java`
- `chat/service/RagChatService.java`
- `chat/service/impl/RagChatServiceImpl.java`
- `infrastructure/ai/AiClient.java`
- `infrastructure/ai/OpenAiCompatibleAiClient.java`
- `scripts/sse-smoke-test.ps1`
- `docs/phase12-sse-streaming-v1.md`

### 2.14 前端聊天工作台

已完成能力：

- 新增 Spring Boot 托管的静态前端页面。
- 支持注册、登录、退出。
- 支持知识库列表查询和创建。
- 支持选择知识库后发起 SSE 流式问答。
- 支持实时拼接 `delta` 内容。
- 支持展示引用来源。
- 支持展示事件数、延迟、缓存命中和 Token 用量。
- 支持新会话和清屏。
- 默认同源调用 `/api`，避免本地 CORS 配置。

访问地址：

- `http://127.0.0.1:18080/app/index.html`

核心文件：

- `backend/src/main/resources/static/app/index.html`
- `backend/src/main/resources/static/app/styles.css`
- `backend/src/main/resources/static/app/app.js`
- `docs/phase13-frontend-chat-v1.md`

## 3. 已完成联调结果

已完成本地端到端验证：

1. Docker Compose 启动成功。
2. 后端启动成功。
3. `/api/health` 返回成功。
4. 用户注册登录成功。
5. 创建知识库成功。
6. 上传 TXT 文档成功。
7. 文档处理 Worker 自动消费 MQ。
8. 文档状态变为 `INDEXED`。
9. `chunkCount` 正常生成。
10. RAG 问答接口返回答案。
11. 问答返回引用来源。
12. 会话列表和消息列表可查询。
13. 知识库 `question_count` 正常递增。
14. 管理员可以查询用户、文档、文档处理任务日志。
15. RAG 问答后可以在管理后台查询到 AI 调用日志。
16. 普通用户访问 `/api/admin/**` 被角色权限拒绝。
17. ElasticJob 4 个任务成功注册到 ZooKeeper。
18. `failedDocRetryJob` 和 `staleDocCompensateJob` 已按 cron 自动执行，当前无待补偿任务时提交数为 0。
19. 同一知识库同一问题第二次提问命中热点问答缓存。
20. AI 调用日志通过 `ai_log:chat_completed` 异步写入并可在后台查询。
21. 管理后台可查询用户每日用量。
22. 上传接口 Redis 日级限流生效，超过阈值返回 `40029`。
23. 后端自动化测试通过。
24. Smoke Test 通过，第二次相同问题命中热点问答缓存。
25. 轻量压测脚本可完成并发问答验证并输出耗时统计。
26. OpenAI-compatible Provider 单元测试通过。
27. Elasticsearch 索引启动自动检查和创建。
28. RAG 问答支持 BM25 + Vector 混合检索，并在异常时回退 BM25。
29. SSE 流式问答接口通过本地 smoke 验证。
30. 前端聊天页面可通过 Spring Boot 静态资源访问。

最近一次联调结果摘要：

```json
{
  "documentStatus": "INDEXED",
  "chunkCount": 1,
  "askCode": 0,
  "referenceCount": 1,
  "messagesTotal": 2,
  "kbQuestionCount": 1,
  "adminListUsersCode": 0,
  "docTasksCode": 0,
  "aiLogTotal": 1,
  "nonAdminCode": 40003,
  "elasticJobNodes": [
    "dailyUsageStatJob",
    "failedDocRetryJob",
    "staleDocCompensateJob",
    "tempFileCleanJob"
  ],
  "firstCached": false,
  "secondCached": true,
  "usageTotal": 1,
  "uploadLimitCode": 40029,
  "mavenTest": "PASS",
  "smokeTest": "PASS",
  "loadTest": "PASS",
  "openAiCompatibleProviderTest": "PASS",
  "hybridSearch": "PASS",
  "sseSmokeTest": "PASS",
  "frontendStaticPage": "PASS"
}
```

## 4. 当前技术实现与设计差异

### 4.1 RocketMQ Topic / Tag 命名

原设计中使用类似 `doc.uploaded` 的事件名。

实际实现中，RocketMQ Topic 不允许点号，因此采用：

| 业务事件 | 实际 Topic | 实际 Tag | 发送 destination |
| --- | --- | --- | --- |
| 文档上传 | `doc_process` | `uploaded` | `doc_process:uploaded` |
| 文档重试 | `doc_process` | `rebuild` | `doc_process:rebuild` |

业务语义仍然对应 `doc.uploaded` / `doc.rebuild`。

### 4.2 AI Provider

当前默认使用 mock AI Provider，并已支持通过配置切换 OpenAI-compatible Provider：

- `MockAiClient.chat`
- `MockAiClient.embedding`
- `MockEmbeddingService`
- `OpenAiCompatibleAiClient.chat`
- `OpenAiCompatibleAiClient.embedding`
- `OpenAiCompatibleEmbeddingService`

### 4.3 检索方式

当前 RAG 检索使用 Elasticsearch BM25 + Vector 混合检索，并按 `userId`、`knowledgeBaseId` 过滤。

后续可升级为：

- Elasticsearch kNN / retriever。
- RRF 融合检索。
- 重排序模型。

### 4.4 ElasticJob

当前已完成 ElasticJob 基础依赖、ZooKeeper 注册中心配置和 4 个具体任务。

当前实际任务：

| Job | Cron | 说明 |
| --- | --- | --- |
| `failedDocRetryJob` | `0 0/5 * * * ?` | 每 5 分钟补偿失败文档 |
| `staleDocCompensateJob` | `30 0/5 * * * ?` | 每 5 分钟错峰补偿停滞文档 |
| `tempFileCleanJob` | `0 0 * * * ?` | 每小时清理过期临时文件 |
| `dailyUsageStatJob` | `0 10 0 * * ?` | 每天 00:10 统计前一天用户用量 |

当前采用 `application-dev.yml` 的 `elasticjob.jobs` 配置式注册，已验证 ZooKeeper `/ai-kb-dev` 下存在 4 个任务节点。

### 4.5 AI 调用日志

当前 AI 调用日志已改为异步写入：

- 问答主链路投递 `ai_log:chat_completed`。
- RocketMQ 消费者异步写入 `log_ai_call`。
- 消费端通过 `eventId` 唯一键幂等。

### 4.6 真实 Embedding 维度

当前 ES 索引的 `embedding` 维度由 `app.elasticsearch.vector-dimensions` 控制，默认 16 维，适配 mock embedding。

真实 embedding 模型通常返回更高维度向量，切换真实 embedding 前需要：

1. 确认模型输出维度。
2. 设置 `app.elasticsearch.vector-dimensions`。
3. 调用 `GET /api/admin/search-index` 检查维度。
4. 调用 `POST /api/admin/search-index/rebuild` 重建索引。
5. 等待文档 Worker 重新处理文档。

当前混合检索使用 `script_score`，适合 MVP 和学习验证。大规模数据下建议升级为 kNN / RRF / alias 零停机重建。

## 5. 待完成清单

下一阶段建议优先做：

1. 文档上传前端页面。
2. 会话历史前端页面。
3. 停止生成接口。
4. 索引别名零停机重建。
5. 使用 Testcontainers 补齐真实依赖集成测试。
6. 使用 k6 / JMeter 补齐更专业的混合场景压测。
7. Prometheus / Grafana / OpenTelemetry 可观测性接入。

## 6. 当前启动状态

最近一次本地运行状态：

- 后端地址：`http://127.0.0.1:18080`
- 健康检查：`/api/health`
- MySQL：`UP`
- Redis：`UP`
- Elasticsearch：`UP`
- RocketMQ：`CONFIGURED`

如果后端已停止，可按 README 重新启动。
