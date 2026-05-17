# Phase 12 流式问答接口 SSE 与接口体验优化文档 v1.0

## 1. 目标

Phase 12 的目标是让 AI 问答具备更好的交互体验：

- 新增 SSE 流式问答接口。
- 保留原有阻塞式问答接口。
- Mock Provider 支持分片输出，方便本地无 API Key 验证。
- OpenAI-compatible Provider 支持真实 `stream=true` 增量输出。
- 提供 SSE smoke test 脚本，便于本地联调。

## 2. 新增接口

```http
POST /api/kbs/{kbId}/chat/ask/stream
Content-Type: application/json
Accept: text/event-stream
Authorization: {token}
```

请求体与普通问答一致：

```json
{
  "sessionId": 10001,
  "question": "请总结这个知识库的内容",
  "topK": 5
}
```

`sessionId` 可选，不传时自动创建新会话。

## 3. SSE 事件格式

| 事件 | 说明 |
| --- | --- |
| `metadata` | 会话 ID、用户消息 ID、缓存命中状态 |
| `references` | 引用来源列表 |
| `delta` | AI 回答增量片段，前端拼接 `content` |
| `done` | 完整问答结果，结构接近 `AskResponse` |
| `error` | 流式问答失败 |

示例：

```text
event: metadata
data: {"sessionId":10001,"userMessageId":20001,"cached":false}

event: references
data: []

event: delta
data: {"content":"这是一段增量内容"}

event: done
data: {"sessionId":10001,"answer":"完整回答","cached":false}
```

## 4. Provider 行为

默认 `app.ai.provider=mock` 时，流式接口会先生成 mock 完整回答，再按固定长度分片发送 `delta`，方便本地验证。

`app.ai.provider=openai-compatible` 时，系统会向 Provider 发送：

```json
{
  "stream": true,
  "stream_options": {
    "include_usage": true
  }
}
```

系统会解析 Provider 返回的 SSE：

- `choices[0].delta.content` 作为增量内容。
- `usage` 作为 token 用量，若 Provider 不返回 usage，则使用估算 token。
- `[DONE]` 表示流结束。

## 5. 后端处理流程

```text
SSE 问答请求
 -> 登录校验
 -> 知识库权限校验
 -> Redis 限流
 -> 热点问答缓存检查
 -> query embedding
 -> BM25/Vector 混合检索
 -> 发送 metadata / references
 -> 流式调用 AI Provider
 -> 持续发送 delta
 -> 保存用户消息和 AI 消息
 -> 异步发送 AI 调用日志
 -> 写入热点问答缓存
 -> 发送 done
```

缓存命中时仍会保存用户消息和 AI 消息，并把缓存答案分片发送。

## 6. 本地验证

```powershell
.\scripts\smoke-test.ps1 -BaseUrl http://127.0.0.1:18080/api
.\scripts\sse-smoke-test.ps1 -BaseUrl http://127.0.0.1:18080/api
```

SSE smoke 会自动注册、登录、创建知识库、调用流式问答接口，并验证收到 `delta` 和 `done`。

## 7. 前端接入建议

浏览器原生 `EventSource` 不支持 POST JSON Body，因此前端建议使用 `fetch` 读取 `ReadableStream`：

```js
const response = await fetch(`/api/kbs/${kbId}/chat/ask/stream`, {
  method: 'POST',
  headers: {
    'Content-Type': 'application/json',
    Authorization: token
  },
  body: JSON.stringify({ sessionId, question, topK: 5 })
});

const reader = response.body.getReader();
const decoder = new TextDecoder('utf-8');
let buffer = '';

while (true) {
  const { value, done } = await reader.read();
  if (done) break;
  buffer += decoder.decode(value, { stream: true });
  // 按 "\n\n" 拆分 SSE event block，再处理 event/data。
}
```

## 8. 后续优化

- 增加前端聊天页面。
- 增加停止生成接口。
- 增加客户端断开时取消 Provider 请求。
- 增加专用流式线程池。
- 增加 SSE 端到端集成测试。
