# AI 个人知识库 SaaS 系统

这是一个面向个人用户的 AI 知识库 SaaS 系统。当前采用 Spring Boot 模块化单体实现，代码结构按未来微服务边界拆分，目标是完成：

```text
注册登录 -> 创建知识库 -> 上传文档 -> RocketMQ 异步处理 -> 文档解析切片 -> Elasticsearch 索引
-> RAG 问答 -> 保存会话历史 -> Redis 限流/锁 -> 后续 ElasticJob 补偿
```

## 当前完成状态

当前后端 MVP 能力已完成。此前生成过多版前端页面，但当前前端源码和静态产物已按需删除，仓库当前仅保留后端、部署脚本、测试脚本和设计文档。

已完成模块：

- Phase 0：工程脚手架与基础设施
- Phase 1：用户认证模块
- Phase 2：知识库管理模块
- Phase 3：文档上传与文档管理模块
- Phase 4：文档异步处理 Worker
- Phase 5：AI 问答 / RAG 检索模块
- Phase 6：管理后台基础接口 + 任务日志查询
- Phase 7：ElasticJob 补偿任务与每日用量统计
- Phase 8：上传限流、热点问答缓存、AI 日志异步化、用量统计后台查询
- Phase 9：自动化测试、Smoke Test、轻量压测脚本、稳定性验证清单
- Phase 10：OpenAI-compatible Chat / Embedding Provider
- Phase 11：向量维度配置、索引状态查询、索引重建、BM25/Vector 混合检索
- Phase 12：SSE 流式问答、OpenAI-compatible streaming、SSE smoke 脚本
- Phase 13 - Phase 17：前端页面曾完成多版设计与实现，当前已删除前端源码和静态产物，后续可重新设计前端。

详细实现状态见：

- `docs/implementation-status-v1.md`
- `docs/phase9-test-stability-v1.md`
- `docs/phase10-ai-provider-v1.md`
- `docs/phase11-hybrid-search-v1.md`
- `docs/phase12-sse-streaming-v1.md`
- `docs/phase13-frontend-chat-v1.md`
- `docs/phase14-vue-frontend-v1.md`
- `docs/phase15-frontend-completion-v1.md`
- `docs/phase16-command-deck-frontend-v1.md`
- `docs/phase17-scholar-desk-frontend-v1.md`

## 本地环境要求

- JDK 17
- Maven 3.9+
- Docker Desktop

本仓库已经提供本地 JDK 17 / Maven 辅助脚本：

```powershell
. .\scripts\use-dev-env.ps1
```

## 启动依赖

```powershell
cd D:\codex\ai-exercise\deploy
docker compose up -d
```

依赖服务：

- MySQL: `localhost:3306`
- Redis: `localhost:6379`
- ZooKeeper: `localhost:2181`
- RocketMQ NameServer: `localhost:9876`
- Elasticsearch: `http://localhost:9200`
- Kibana: `http://localhost:5601`

## 启动后端

如果 `8080` 未被占用：

```powershell
cd D:\codex\ai-exercise\backend
. ..\scripts\use-dev-env.ps1
mvn spring-boot:run
```

如果 `8080` 被占用，可以使用 `18080`：

```powershell
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=18080
```

健康检查：

```http
GET http://127.0.0.1:18080/api/health
```

Swagger UI：

```http
http://127.0.0.1:18080/swagger-ui.html
```

## 已验证主链路

已完成本地端到端联调：

1. 用户注册登录。
2. 创建知识库。
3. 上传 TXT 文档。
4. RocketMQ 消费文档处理消息。
5. 文档状态从 `UPLOADED` 流转到 `INDEXED`。
6. 写入文档 chunk 和 Elasticsearch 索引。
7. 对知识库提问。
8. 返回 mock AI 答案和引用来源。
9. 保存会话和消息历史。
10. 管理员查询用户、文档、文档处理任务日志和 AI 调用日志。
11. 普通用户访问管理后台会被角色权限拒绝。
12. ElasticJob 注册失败文档补偿、停滞文档补偿、临时文件清理和每日用量统计任务。
13. 高频重复提问命中 Redis 热点问答缓存。
14. AI 调用日志通过 RocketMQ 异步写入。
15. 管理员查询用户每日用量统计。
16. 上传接口触发 Redis 日级限流。
17. 自动化测试通过。
18. Smoke Test 验证注册、登录、知识库创建、问答缓存和会话查询。
19. 轻量压测脚本可验证并发问答和缓存命中效果。
20. OpenAI-compatible Provider 已接入，可通过配置切换真实 Chat / Embedding。
21. Elasticsearch 索引维度、索引名、混合检索权重支持配置。
22. 管理后台支持查看索引状态和重建索引。
23. RAG 检索支持 BM25 + Vector 混合检索，并支持异常回退 BM25。
24. SSE 流式问答接口可用，支持 `metadata`、`references`、`delta`、`done`、`error` 事件。
25. SSE 流式问答接口可用，支持 `metadata`、`references`、`delta`、`done`、`error` 事件。
26. 当前前端代码已删除，仓库保留后端接口能力和前端设计过程文档。

## 前端状态

当前前端源码和 Spring Boot 静态页面已删除。后续如果继续开发前端，建议重新创建独立 `frontend/` 工程，并通过 `/api` 访问当前后端接口。

## 测试与压测

运行后端自动化测试：

```powershell
.\scripts\run-backend-tests.ps1
```

运行 Smoke Test：

```powershell
.\scripts\smoke-test.ps1 -BaseUrl http://127.0.0.1:18080/api
```

运行轻量压测：

```powershell
.\scripts\load-test.ps1 -BaseUrl http://127.0.0.1:18080/api -Concurrency 10 -Requests 20
```

运行 SSE Smoke Test：

```powershell
.\scripts\sse-smoke-test.ps1 -BaseUrl http://127.0.0.1:18080/api
```

## 真实大模型 Provider

默认仍使用 Mock：

```yaml
app.ai.provider: mock
```

切换 OpenAI-compatible Provider：

```powershell
$env:AI_API_KEY="你的 API Key"
$env:AI_BASE_URL="https://api.openai.com/v1"
$env:AI_CHAT_MODEL="你的 Chat 模型"
$env:AI_EMBEDDING_MODEL="你的 Embedding 模型"

cd D:\codex\ai-exercise\backend
. ..\scripts\use-dev-env.ps1
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=18080 --app.ai.provider=openai-compatible"
```

详细说明见 `docs/phase10-ai-provider-v1.md`。

## 常用接口

认证：

- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/auth/me`

知识库：

- `POST /api/kbs`
- `GET /api/kbs`
- `GET /api/kbs/{kbId}`
- `PUT /api/kbs/{kbId}`
- `DELETE /api/kbs/{kbId}`

文档：

- `POST /api/kbs/{kbId}/documents`
- `GET /api/kbs/{kbId}/documents`
- `GET /api/kbs/{kbId}/documents/{documentId}`
- `DELETE /api/kbs/{kbId}/documents/{documentId}`
- `POST /api/kbs/{kbId}/documents/{documentId}/retry`

AI 问答与会话：

- `POST /api/kbs/{kbId}/chat/ask`
- `POST /api/kbs/{kbId}/chat/ask/stream`
- `GET /api/chats`
- `GET /api/chats/{sessionId}/messages`
- `DELETE /api/chats/{sessionId}`

管理后台：

- `GET /api/admin/users`
- `PUT /api/admin/users/{userId}/status`
- `GET /api/admin/documents`
- `GET /api/admin/doc-tasks`
- `GET /api/admin/ai-logs`
- `GET /api/admin/usages`
- `GET /api/admin/search-index`
- `POST /api/admin/search-index/rebuild`
- `POST /api/admin/documents/{documentId}/retry`

## 下一步

建议继续做：

- 停止生成接口
- 索引别名零停机重建
- Testcontainers / k6 等更完整测试体系
