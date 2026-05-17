# AI 个人知识库 SaaS 系统接口设计文档 v1.0

## 1. 设计目标

本文档基于需求分析、系统架构和数据库设计，定义 AI 个人知识库 SaaS 系统第一版 REST API。

接口设计目标：

- 支撑 MVP 主链路：注册登录、知识库管理、文档上传、异步处理状态查询、AI 问答、会话历史、管理后台基础查询。
- 保证用户数据隔离：用户身份从 Token 获取，业务接口不信任前端传入 `userId`。
- 保持第一版实现简单：非流式 AI 回答、同步返回完整答案。
- 为后续微服务拆分保留清晰 API 边界。

## 2. 通用约定

### 2.1 基础路径

所有接口统一使用 `/api` 前缀。

| 分组 | 路径前缀 | 说明 |
| --- | --- | --- |
| 认证 | `/api/auth` | 注册、登录、退出 |
| 当前用户 | `/api/auth/me` | 当前登录用户 |
| 知识库 | `/api/kbs` | 知识库管理 |
| 文档 | `/api/kbs/{kbId}/documents` | 文档上传和管理 |
| AI 问答 | `/api/kbs/{kbId}/chat` | 基于知识库问答 |
| 会话 | `/api/chats` | 会话和消息 |
| 管理后台 | `/api/admin` | 管理员接口 |

### 2.2 认证方式

第一版使用 Sa-Token。

客户端请求私有接口时通过 Header 传递 Token：

```http
Authorization: Bearer {token}
```

认证规则：

- `/api/auth/register` 和 `/api/auth/login` 不需要登录。
- `/api/admin/**` 需要管理员角色。
- 其他业务接口默认需要登录。
- 后端从 Token 中获取当前用户 ID，不接收前端传入的 `userId` 作为权限依据。

### 2.3 通用响应结构

成功响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {}
}
```

失败响应：

```json
{
  "code": 40001,
  "message": "Unauthorized",
  "data": null
}
```

### 2.4 分页响应结构

分页请求参数统一使用：

| 参数 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `pageNo` | Integer | 1 | 页码，从 1 开始 |
| `pageSize` | Integer | 20 | 每页数量，最大 100 |

分页响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "pageNo": 1,
    "pageSize": 20,
    "total": 100,
    "items": []
  }
}
```

### 2.5 通用错误码

| 错误码 | 含义 |
| --- | --- |
| `0` | 成功 |
| `40000` | 请求参数错误 |
| `40001` | 未登录或 Token 无效 |
| `40003` | 无权限访问 |
| `40004` | 资源不存在 |
| `40009` | 资源状态冲突 |
| `40029` | 请求过于频繁 |
| `50000` | 系统内部错误 |
| `50010` | AI 服务调用失败 |
| `50020` | 文档处理失败 |
| `50030` | 检索服务不可用 |

## 3. 认证接口

### 3.1 用户注册

```http
POST /api/auth/register
```

请求体：

```json
{
  "username": "alice",
  "email": "alice@example.com",
  "password": "Password123",
  "nickname": "Alice"
}
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "userId": 10001,
    "username": "alice",
    "nickname": "Alice",
    "role": "USER",
    "status": "NORMAL"
  }
}
```

规则：

- `username` 必填且唯一。
- `email` 可选，填写时必须唯一。
- 密码后端使用 BCrypt 加密保存。
- 注册用户默认角色为 `USER`。

### 3.2 用户登录

```http
POST /api/auth/login
```

请求体：

```json
{
  "account": "alice",
  "password": "Password123"
}
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "token": "token-value",
    "tokenName": "Authorization",
    "expiresIn": 604800,
    "user": {
      "userId": 10001,
      "username": "alice",
      "nickname": "Alice",
      "role": "USER",
      "status": "NORMAL"
    }
  }
}
```

规则：

- `account` 支持用户名或邮箱。
- 禁用用户不可登录。
- 登录成功后更新最近登录时间。

### 3.3 退出登录

```http
POST /api/auth/logout
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": true
}
```

### 3.4 当前用户信息

```http
GET /api/auth/me
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "userId": 10001,
    "username": "alice",
    "email": "alice@example.com",
    "nickname": "Alice",
    "avatarUrl": null,
    "role": "USER",
    "status": "NORMAL"
  }
}
```

## 4. 知识库接口

### 4.1 创建知识库

```http
POST /api/kbs
```

请求体：

```json
{
  "name": "Java 学习资料",
  "description": "Spring Boot、Redis、MQ 相关笔记"
}
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "id": 20001,
    "name": "Java 学习资料",
    "description": "Spring Boot、Redis、MQ 相关笔记",
    "visibility": "PRIVATE",
    "status": "NORMAL",
    "documentCount": 0,
    "questionCount": 0,
    "createdAt": "2026-05-13T10:00:00",
    "updatedAt": "2026-05-13T10:00:00"
  }
}
```

### 4.2 查询我的知识库列表

```http
GET /api/kbs?pageNo=1&pageSize=20&keyword=Java
```

查询参数：

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `pageNo` | Integer | 否 | 页码 |
| `pageSize` | Integer | 否 | 每页数量 |
| `keyword` | String | 否 | 名称关键字 |

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "pageNo": 1,
    "pageSize": 20,
    "total": 1,
    "items": [
      {
        "id": 20001,
        "name": "Java 学习资料",
        "description": "Spring Boot、Redis、MQ 相关笔记",
        "visibility": "PRIVATE",
        "status": "NORMAL",
        "documentCount": 3,
        "questionCount": 12,
        "updatedAt": "2026-05-13T10:30:00"
      }
    ]
  }
}
```

### 4.3 查询知识库详情

```http
GET /api/kbs/{kbId}
```

响应字段同创建知识库响应。

规则：

- 只能查询自己的知识库。
- 不存在或无权限统一返回 `40004`。

### 4.4 修改知识库

```http
PUT /api/kbs/{kbId}
```

请求体：

```json
{
  "name": "Java 后端知识库",
  "description": "Java 后端学习资料"
}
```

响应字段同知识库详情。

### 4.5 删除知识库

```http
DELETE /api/kbs/{kbId}
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": true
}
```

规则：

- 第一版采用逻辑删除。
- 删除后的文档和 ES 索引清理可异步执行。

## 5. 文档接口

### 5.1 上传文档

```http
POST /api/kbs/{kbId}/documents
Content-Type: multipart/form-data
```

表单参数：

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `file` | File | 是 | 支持 PDF、TXT、Markdown |

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "documentId": 30001,
    "filename": "springboot-notes.pdf",
    "fileExt": "pdf",
    "fileSize": 1024000,
    "status": "UPLOADED",
    "message": "文档已上传，正在后台处理"
  }
}
```

规则：

- 上传前校验知识库归属。
- 校验文件扩展名、MIME 类型和大小。
- 上传成功后写入文档记录并投递 `doc.uploaded` 消息。
- 上传接口不等待解析、切片、向量化完成。

### 5.2 查询文档列表

```http
GET /api/kbs/{kbId}/documents?pageNo=1&pageSize=20&status=INDEXED
```

查询参数：

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `pageNo` | Integer | 否 | 页码 |
| `pageSize` | Integer | 否 | 每页数量 |
| `status` | String | 否 | 文档状态 |

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "pageNo": 1,
    "pageSize": 20,
    "total": 1,
    "items": [
      {
        "id": 30001,
        "filename": "springboot-notes.pdf",
        "fileExt": "pdf",
        "fileSize": 1024000,
        "status": "INDEXED",
        "chunkCount": 28,
        "retryCount": 0,
        "lastError": null,
        "indexedAt": "2026-05-13T10:05:00",
        "createdAt": "2026-05-13T10:01:00"
      }
    ]
  }
}
```

### 5.3 查询文档详情

```http
GET /api/kbs/{kbId}/documents/{documentId}
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "id": 30001,
    "knowledgeBaseId": 20001,
    "filename": "springboot-notes.pdf",
    "fileExt": "pdf",
    "mimeType": "application/pdf",
    "fileSize": 1024000,
    "status": "INDEXED",
    "chunkCount": 28,
    "retryCount": 0,
    "lastError": null,
    "indexedAt": "2026-05-13T10:05:00",
    "createdAt": "2026-05-13T10:01:00",
    "updatedAt": "2026-05-13T10:05:00"
  }
}
```

### 5.4 删除文档

```http
DELETE /api/kbs/{kbId}/documents/{documentId}
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": true
}
```

规则：

- 逻辑删除文档。
- 删除文档切片元数据。
- 删除 ES 中对应文档切片。
- 清理知识库缓存。

### 5.5 重新处理失败文档

```http
POST /api/kbs/{kbId}/documents/{documentId}/retry
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "documentId": 30001,
    "status": "UPLOADED",
    "message": "已提交重新处理任务"
  }
}
```

规则：

- 仅 `FAILED` 状态文档允许手动重试。
- 重试时投递 `doc.rebuild` 消息。

## 6. AI 问答接口

### 6.1 发起知识库问答

```http
POST /api/kbs/{kbId}/chat/ask
```

请求体：

```json
{
  "sessionId": 40001,
  "question": "Spring Boot 自动配置的原理是什么？",
  "topK": 5
}
```

参数说明：

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `sessionId` | Long | 否 | 不传则自动创建新会话 |
| `question` | String | 是 | 用户问题 |
| `topK` | Integer | 否 | 检索切片数量，默认 5，最大 10 |

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "sessionId": 40001,
    "userMessageId": 50001,
    "assistantMessageId": 50002,
    "answer": "Spring Boot 自动配置主要依赖条件注解、自动配置类和配置元数据...",
    "references": [
      {
        "documentId": 30001,
        "documentName": "springboot-notes.pdf",
        "chunkId": 60001,
        "chunkIndex": 5,
        "score": 0.87,
        "preview": "Spring Boot 自动配置的核心机制是..."
      }
    ],
    "usage": {
      "promptTokens": 1200,
      "completionTokens": 300,
      "totalTokens": 1500
    },
    "latencyMs": 3200,
    "cached": false
  }
}
```

规则：

- 必须校验知识库归属。
- 必须进行 Redis 限流。
- 如果命中热点问答缓存，可直接返回缓存答案。
- 未命中缓存时执行 Embedding、ES 检索和大模型问答。
- 问答成功后保存用户消息、AI 消息和引用来源。
- AI 日志和用户用量统计通过 MQ 异步记录。

异常处理：

- 知识库不存在或无权限：`40004`。
- 问题为空或过长：`40000`。
- 触发限流：`40029`。
- AI 调用失败：`50010`。
- ES 检索不可用：`50030`。

### 6.2 流式发起知识库问答

```http
POST /api/kbs/{kbId}/chat/ask/stream
Accept: text/event-stream
```

请求体：

```json
{
  "sessionId": 40001,
  "question": "请总结这份文档",
  "topK": 5
}
```

SSE 事件：

| 事件 | 说明 |
| --- | --- |
| `metadata` | 会话 ID、用户消息 ID、缓存命中状态 |
| `references` | 引用来源列表 |
| `delta` | AI 回答增量片段 |
| `done` | 完整问答结果，结构接近 `AskResponse` |
| `error` | 流式问答失败 |

示例：

```text
event: metadata
data: {"sessionId":40001,"userMessageId":50001,"cached":false}

event: references
data: []

event: delta
data: {"content":"这是一段回答"}

event: done
data: {"sessionId":40001,"answer":"这是一段回答","cached":false}
```

## 7. 会话接口

### 7.1 查询会话列表

```http
GET /api/chats?knowledgeBaseId=20001&pageNo=1&pageSize=20
```

查询参数：

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `knowledgeBaseId` | Long | 否 | 按知识库筛选 |
| `pageNo` | Integer | 否 | 页码 |
| `pageSize` | Integer | 否 | 每页数量 |

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "pageNo": 1,
    "pageSize": 20,
    "total": 1,
    "items": [
      {
        "id": 40001,
        "knowledgeBaseId": 20001,
        "title": "Spring Boot 自动配置",
        "lastMessage": "Spring Boot 自动配置主要依赖...",
        "messageCount": 2,
        "updatedAt": "2026-05-13T10:30:00"
      }
    ]
  }
}
```

### 7.2 查询会话消息

```http
GET /api/chats/{sessionId}/messages?pageNo=1&pageSize=50
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "pageNo": 1,
    "pageSize": 50,
    "total": 2,
    "items": [
      {
        "id": 50001,
        "role": "USER",
        "content": "Spring Boot 自动配置的原理是什么？",
        "references": null,
        "createdAt": "2026-05-13T10:30:00"
      },
      {
        "id": 50002,
        "role": "ASSISTANT",
        "content": "Spring Boot 自动配置主要依赖条件注解...",
        "references": [
          {
            "documentId": 30001,
            "documentName": "springboot-notes.pdf",
            "chunkId": 60001,
            "chunkIndex": 5,
            "score": 0.87,
            "preview": "Spring Boot 自动配置的核心机制是..."
          }
        ],
        "totalTokens": 1500,
        "latencyMs": 3200,
        "createdAt": "2026-05-13T10:30:03"
      }
    ]
  }
}
```

规则：

- 只能查询自己的会话。
- 消息按创建时间升序返回。

### 7.3 删除会话

```http
DELETE /api/chats/{sessionId}
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": true
}
```

## 8. 管理后台接口

所有管理后台接口必须校验管理员角色。当前实现使用 `Sa-Token` 的 `ADMIN` 角色校验，普通用户访问会返回无权限错误。

### 8.1 查询用户列表

```http
GET /api/admin/users?pageNo=1&pageSize=20&keyword=alice&status=NORMAL
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "pageNo": 1,
    "pageSize": 20,
    "total": 1,
    "items": [
      {
        "id": 10001,
        "username": "alice",
        "email": "alice@example.com",
        "nickname": "Alice",
        "role": "USER",
        "status": "NORMAL",
        "lastLoginAt": "2026-05-13T10:00:00",
        "createdAt": "2026-05-13T09:00:00"
      }
    ]
  }
}
```

### 8.2 启用 / 禁用用户

```http
PUT /api/admin/users/{userId}/status
```

请求体：

```json
{
  "status": "DISABLED"
}
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": true
}
```

### 8.3 查询文档处理状态

```http
GET /api/admin/documents?pageNo=1&pageSize=20&userId=10001&knowledgeBaseId=20001&status=FAILED
```

响应字段：

- 文档 ID
- 用户 ID
- 知识库 ID
- 文件名
- 状态
- 重试次数
- 最近失败原因
- 创建时间
- 更新时间

### 8.4 查询 AI 调用日志

```http
GET /api/admin/ai-logs?pageNo=1&pageSize=20&userId=10001&knowledgeBaseId=20001&success=false
```

响应字段：

- 日志 ID
- 用户 ID
- 知识库 ID
- 调用类型
- Provider
- 模型名称
- Token 消耗
- 调用耗时
- 是否成功
- 错误信息
- 创建时间

### 8.5 查询失败文档任务

```http
GET /api/admin/doc-tasks?pageNo=1&pageSize=20&userId=10001&knowledgeBaseId=20001&documentId=30001&status=FAILED
```

响应字段：

- 任务 ID
- 事件 ID
- 文档 ID
- 任务类型
- 状态
- 重试次数
- 失败原因
- 开始时间
- 完成时间

### 8.6 查询用户每日用量

```http
GET /api/admin/usages?pageNo=1&pageSize=20&userId=10001&statDate=2026-05-15
GET /api/admin/usages?pageNo=1&pageSize=20&startDate=2026-05-01&endDate=2026-05-15
```

响应字段：

- 统计 ID
- 用户 ID
- 统计日期
- 上传次数
- 提问次数
- Prompt Token
- Completion Token
- Total Token
- 创建时间
- 更新时间

### 8.7 管理员手动重试文档任务

```http
POST /api/admin/documents/{documentId}/retry
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": true
}
```

规则：

- 只有 `FAILED` 状态文档允许重试。
- 操作需要写入管理员操作日志。

### 8.8 查询搜索索引状态

```http
GET /api/admin/search-index
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "indexName": "kb_document_chunk_v1",
    "exists": true,
    "currentVectorDimensions": 16,
    "configuredVectorDimensions": 16,
    "dimensionMatched": true,
    "hybridSearchEnabled": true
  }
}
```

### 8.9 重建搜索索引

```http
POST /api/admin/search-index/rebuild
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "indexName": "kb_document_chunk_v1",
    "vectorDimensions": 16,
    "submittedDocuments": 12
  }
}
```

规则：

- 删除并按当前配置重建 Elasticsearch chunk 索引。
- 将已索引文档重置为 `UPLOADED`。
- 投递 `doc_process:rebuild` 消息，由 Worker 异步重建切片和向量索引。
- 操作需要写入管理员操作日志。

## 9. 状态枚举

### 9.1 用户角色

| 值 | 说明 |
| --- | --- |
| `USER` | 注册用户 |
| `ADMIN` | 管理员 |

### 9.2 用户状态

| 值 | 说明 |
| --- | --- |
| `NORMAL` | 正常 |
| `DISABLED` | 禁用 |

### 9.3 知识库可见性

| 值 | 说明 |
| --- | --- |
| `PRIVATE` | 私有 |
| `PUBLIC` | 公开，第一版预留 |

### 9.4 文档状态

| 值 | 说明 |
| --- | --- |
| `UPLOADED` | 已上传 |
| `PARSING` | 解析中 |
| `PARSED` | 解析完成 |
| `CHUNKING` | 切片中 |
| `EMBEDDING` | 向量化中 |
| `INDEXED` | 索引完成 |
| `FAILED` | 处理失败 |

### 9.5 消息角色

| 值 | 说明 |
| --- | --- |
| `USER` | 用户消息 |
| `ASSISTANT` | AI 回答 |
| `SYSTEM` | 系统消息，第一版预留 |

## 10. 接口验收标准

接口设计满足以下条件视为通过：

1. 未登录用户只能访问注册和登录接口。
2. 登录用户可以完成知识库创建、文档上传、状态查询和 AI 问答。
3. 上传文档接口能快速返回，不等待后台处理完成。
4. 文档处理状态可以通过文档详情或列表查询。
5. AI 问答返回答案、引用来源、Token 用量和耗时。
6. 会话列表和消息列表只能查询当前用户自己的数据。
7. 管理员可以查询用户、文档、AI 日志、失败任务，并手动重试失败文档。
8. 所有跨用户访问都被拒绝或按资源不存在处理。
9. 限流触发时返回 `40029`。
10. AI 或检索异常时返回可理解的错误码和错误信息。
