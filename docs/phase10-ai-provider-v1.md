# Phase 10 真实 Embedding / Chat 大模型 Provider 接入文档 v1.0

## 1. 目标

Phase 10 的目标是在保留本地 Mock Provider 的基础上，新增真实大模型 Provider 接入能力：

- Chat 调用支持 OpenAI-compatible `/chat/completions` 接口。
- Embedding 调用支持 OpenAI-compatible `/embeddings` 接口。
- 文档 Worker 在切换真实 Provider 后使用真实 embedding 向量。
- 本地默认仍使用 mock，避免开发环境必须配置 API Key。
- 真实 Provider 通过环境变量或配置文件切换。

## 2. 当前实现

新增能力：

| 能力 | 说明 |
| --- | --- |
| OpenAI-compatible Chat | `OpenAiCompatibleAiClient.chat` 调用 `/chat/completions` |
| OpenAI-compatible Embedding | `OpenAiCompatibleAiClient.embedding` 调用 `/embeddings` |
| 文档真实向量化 | `OpenAiCompatibleEmbeddingService` 复用 `AiClient.embedding` |
| Provider 配置 | `AiProviderProperties` 统一管理 Provider、Base URL、Key、模型、超时 |
| 默认 Mock | `app.ai.provider=mock` 时仍使用 `MockAiClient` 和 `MockEmbeddingService` |
| 单元测试 | 本地 HTTP Server 模拟兼容接口，验证请求和响应解析 |

核心文件：

- `backend/src/main/java/com/example/aikb/infrastructure/ai/AiProviderProperties.java`
- `backend/src/main/java/com/example/aikb/infrastructure/ai/OpenAiCompatibleAiClient.java`
- `backend/src/main/java/com/example/aikb/infrastructure/ai/AiProviderException.java`
- `backend/src/main/java/com/example/aikb/doc/worker/OpenAiCompatibleEmbeddingService.java`
- `backend/src/main/java/com/example/aikb/doc/worker/MockEmbeddingService.java`
- `backend/src/test/java/com/example/aikb/infrastructure/ai/OpenAiCompatibleAiClientTest.java`

## 3. 配置方式

默认配置在 `application.yml`：

```yaml
app:
  ai:
    provider: mock
    base-url: ${AI_BASE_URL:https://api.openai.com/v1}
    api-key: ${AI_API_KEY:}
    model: ${AI_CHAT_MODEL:mock-chat}
    embedding-model: ${AI_EMBEDDING_MODEL:mock-embedding}
    temperature: 0.2
    timeout-seconds: 30
    max-context-chars: 8000
```

本地 Mock 模式无需任何额外配置。

切换真实 Provider 示例：

```powershell
$env:AI_API_KEY="你的 API Key"
$env:AI_BASE_URL="https://api.openai.com/v1"
$env:AI_CHAT_MODEL="你的 Chat 模型"
$env:AI_EMBEDDING_MODEL="你的 Embedding 模型"

cd D:\codex\ai-exercise\backend
. ..\scripts\use-dev-env.ps1
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=18080 --app.ai.provider=openai-compatible"
```

如果接入的是本地或第三方 OpenAI-compatible 服务，只需要替换 `AI_BASE_URL`、`AI_CHAT_MODEL`、`AI_EMBEDDING_MODEL`。

## 4. 请求格式

Chat 请求：

```http
POST {base-url}/chat/completions
Authorization: Bearer {api-key}
Content-Type: application/json
```

请求体包含：

- `model`
- `temperature`
- `messages`
  - `system`
  - `user`

Embedding 请求：

```http
POST {base-url}/embeddings
Authorization: Bearer {api-key}
Content-Type: application/json
```

请求体包含：

- `model`
- `input`

如果 `api-key` 为空，系统不会发送 `Authorization` 请求头，便于兼容本地模型服务。

## 5. 当前注意事项

当前 Elasticsearch 索引模板中 `embedding` 字段仍是 16 维 mock 向量：

```json
{
  "type": "dense_vector",
  "dims": 16
}
```

真实 embedding 模型通常会返回更高维度向量，因此切换真实 embedding 前，需要同步调整 ES 索引模板并重建索引。

建议步骤：

1. 确认真实 embedding 模型输出维度。
2. 修改 `deploy/elasticsearch/kb_document_chunk_v1.json` 中的 `dims`。
3. 删除旧的 `kb_document_chunk_v1` 索引。
4. 使用新 mapping 重建索引。
5. 重新处理文档，生成真实 embedding。

当前 RAG 检索仍默认使用 Elasticsearch 文本检索，真实 embedding 已先接入文档向量化链路。后续可在 Phase 11 增加 BM25 + Vector 混合检索。

## 6. 验证方式

运行自动化测试：

```powershell
.\scripts\run-backend-tests.ps1
```

当前测试覆盖：

- Mock AI Provider。
- OpenAI-compatible Chat 请求。
- OpenAI-compatible Embedding 请求。
- Token 用量解析。
- Authorization Header。
- 模型参数传递。

运行 Mock 主链路 Smoke Test：

```powershell
.\scripts\smoke-test.ps1 -BaseUrl http://127.0.0.1:18080/api
```

真实 Provider 联调建议先只上传小文档并进行少量问答，确认：

- 文档能完成 `INDEXED`。
- 问答能返回真实模型答案。
- `log_ai_call` 中 provider 为 `openai-compatible`。
- token 用量正常记录。

## 7. 后续增强建议

- 新增向量维度配置和索引自动初始化脚本。
- 增加 query embedding 检索。
- 增加 BM25 + Vector 混合检索。
- 增加 Provider 级限流、重试和熔断。
- 支持多 Provider 路由，例如 OpenAI、DashScope、DeepSeek、Ollama OpenAI-compatible。
- 增加流式 Chat 接口。
