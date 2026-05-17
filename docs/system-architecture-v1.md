# AI 个人知识库 SaaS 系统架构设计文档 v1.0

## 1. 架构目标

本文档基于 `requirements-analysis-v1.md`，用于定义 AI 个人知识库 SaaS 系统第一版的整体架构、模块边界、核心链路和技术组件协作方式。

第一版采用 **模块化单体优先** 的架构策略：

- 先用一个 Spring Boot 应用跑通 MVP 闭环。
- 代码包结构按未来微服务边界组织。
- Redis、RocketMQ、ElasticJob、MySQL、Elasticsearch 从第一版开始接入。
- 后续可按模块边界平滑拆分为微服务。

第一版核心架构目标：

- 跑通注册登录、知识库、文档上传、异步处理、AI 问答、会话历史完整链路。
- 使用 Redis 承担缓存、限流、登录态和分布式锁。
- 使用 RocketMQ 承担文档处理削峰、异步日志和用量统计。
- 使用 ElasticJob 承担失败任务补偿、临时文件清理和每日统计。
- 使用 Elasticsearch 同时承载全文检索和向量检索能力。
- 使用统一 AI Client 抽象适配大模型供应商。

## 2. 总体架构

### 2.1 架构形态

第一版采用模块化单体：

```text
ai-knowledge-base-app
├── gateway        统一入口、认证拦截、限流适配
├── user           用户、角色、登录、Token
├── kb             知识库、文档元数据
├── doc            文档上传、解析、切片、索引
├── ai             RAG 编排、大模型调用、Embedding
├── chat           会话、消息、问答历史
├── admin          管理后台接口
├── job            ElasticJob 定时任务
├── mq             RocketMQ 生产者、消费者
├── common         通用响应、异常、工具、枚举
└── infrastructure 外部组件适配：Redis、MySQL、ES、对象存储、AI Provider
```

该结构在部署上是一个应用，在代码组织上保持清晰边界。后续拆微服务时，可按 `user`、`kb`、`doc`、`ai`、`chat`、`admin`、`job` 模块拆出独立服务。

### 2.2 架构图

```mermaid
flowchart LR
    User["用户 / 管理员"] --> Web["前端 Web"]
    Web --> App["Spring Boot 模块化单体"]

    App --> Auth["Sa-Token 鉴权"]
    App --> Redis["Redis<br/>登录态 / 缓存 / 限流 / 锁"]
    App --> MySQL["MySQL<br/>业务数据"]
    App --> ES["Elasticsearch<br/>全文检索 / 向量检索"]
    App --> MQ["RocketMQ<br/>异步任务 / 削峰"]
    App --> Job["ElasticJob<br/>定时补偿 / 清理 / 统计"]
    App --> AI["AI Provider<br/>LLM / Embedding"]
    App --> Storage["文件存储<br/>本地文件 / MinIO 预留"]

    MQ --> App
    Job --> App
```

### 2.3 核心技术选型

| 技术 | 第一版职责 |
| --- | --- |
| Spring Boot | 主应用开发框架 |
| Sa-Token | 登录认证、角色权限、Token 鉴权 |
| MySQL | 用户、知识库、文档、会话、日志等核心数据 |
| Redis | 登录态、缓存、限流、分布式锁、热点问题缓存 |
| RocketMQ | 文档异步处理、AI 日志、用户用量统计、失败重试 |
| ElasticJob | 临时文件清理、失败任务补偿、每日用量统计 |
| Elasticsearch | 文档全文检索、向量检索、文档切片索引 |
| AI Client | 统一封装大模型问答和 Embedding 调用 |
| Docker Compose | 本地开发环境编排 |

## 3. 模块设计

### 3.1 gateway 模块

职责：

- 统一 API 前缀和请求入口。
- 对需要登录的接口进行 Token 校验。
- 对管理员接口进行角色校验。
- 对高频接口接入 Redis 限流。
- 统一处理请求日志、TraceId 和异常响应。

第一版虽然不是独立网关服务，但需要保留网关层概念，便于后续迁移到 Spring Cloud Gateway。

### 3.2 user 模块

职责：

- 用户注册、登录、退出。
- 当前用户信息查询。
- 管理员登录。
- 用户状态管理：正常、禁用。
- 用户角色管理：注册用户、管理员。

认证策略：

- 使用 Sa-Token 生成和校验 Token。
- Redis 存储登录态。
- 密码使用 BCrypt 加密。
- 禁用用户不得登录，已登录用户被禁用后应在下一次请求被拦截。

### 3.3 kb 模块

职责：

- 知识库创建、修改、删除、查询。
- 文档元数据管理。
- 知识库与用户的数据隔离。
- 知识库统计：文档数量、问答次数。

边界要求：

- 用户只能访问自己的知识库。
- 删除知识库采用逻辑删除。
- 删除知识库时，文档、切片、索引清理可异步执行。

### 3.4 doc 模块

职责：

- 文档上传。
- 文件类型和大小校验。
- 文档记录创建。
- 文档状态流转。
- 文档解析、清洗、切片。
- 文档切片索引写入 Elasticsearch。
- 失败文档重新处理。

文档状态流转：

```text
UPLOADED -> PARSING -> PARSED -> CHUNKING -> EMBEDDING -> INDEXED
                                            -> FAILED
```

第一版支持：

- PDF
- TXT
- Markdown

文件存储策略：

- 第一版默认使用本地文件存储。
- 文件路径只保存相对路径或存储 Key。
- 后续可替换为 MinIO 或云对象存储。

### 3.5 ai 模块

职责：

- RAG 问答编排。
- 用户问题向量化。
- 从 Elasticsearch 检索相关文档切片。
- 组装 Prompt。
- 调用大模型生成回答。
- 调用 Embedding 模型生成向量。
- 记录 AI 调用耗时、Token 消耗和失败原因。

第一版使用统一 AI Client 抽象：

```text
AiClient
├── chat(prompt, context) -> AiAnswer
└── embedding(text) -> Vector
```

Provider 实现通过配置切换：

- DeepSeek Provider，预留
- 通义千问 Provider，预留
- OpenAI Compatible Provider，预留
- Mock Provider，本地开发和测试使用

### 3.6 chat 模块

职责：

- 创建会话。
- 查询会话列表。
- 查询会话消息。
- 保存用户问题。
- 保存 AI 回答。
- 保存引用来源。
- 更新会话最近消息和更新时间。

设计要求：

- 问答必须归属于一个会话。
- 如果用户未传会话 ID，系统自动创建新会话。
- 会话和消息必须按用户 ID 做权限隔离。

### 3.7 mq 模块

职责：

- 封装 RocketMQ 消息发送。
- 定义消息 Topic、Tag 和消息体。
- 实现文档处理消费者。
- 实现 AI 调用日志消费者。
- 实现用户用量统计消费者。
- 统一处理消费幂等和失败重试。

第一版核心 Topic：

| Topic | Tag | 用途 |
| --- | --- | --- |
| `kb_doc_task` | `doc.uploaded` | 文档上传后触发处理 |
| `kb_doc_task` | `doc.rebuild` | 失败文档重新处理 |
| `kb_ai_log` | `ai.chat.completed` | 异步记录 AI 调用日志 |
| `kb_usage` | `usage.question` | 异步统计用户问答用量 |

幂等策略：

- 文档处理以 `documentId + taskType` 作为幂等键。
- 消费前检查当前文档状态，避免重复处理已完成文档。
- 关键消费记录写入任务日志表。

### 3.8 job 模块

职责：

- ElasticJob 定时任务配置。
- 清理过期临时文件。
- 扫描失败文档任务并补偿。
- 统计用户每日用量。
- 清理过期日志，可配置。

第一版任务：

| 任务 | 默认频率 | 说明 |
| --- | --- | --- |
| `failedDocRetryJob` | 每 10 分钟 | 扫描可重试失败文档，重新投递 MQ |
| `tempFileCleanJob` | 每天凌晨 | 清理过期临时文件 |
| `dailyUsageStatJob` | 每天凌晨 | 汇总用户每日上传、问答、Token 用量 |

### 3.9 admin 模块

职责：

- 用户列表和详情。
- 用户禁用 / 启用。
- 知识库列表查询。
- 文档列表和状态查询。
- AI 调用日志查询。
- 失败任务查询。
- 手动重试失败文档。

权限要求：

- 所有 admin 接口必须校验管理员角色。
- 管理员操作需要记录操作日志。

## 4. 核心业务链路

### 4.1 注册登录链路

```mermaid
sequenceDiagram
    participant U as 用户
    participant API as 应用接口
    participant User as user 模块
    participant DB as MySQL
    participant R as Redis

    U->>API: 注册 / 登录
    API->>User: 校验参数
    User->>DB: 查询或创建用户
    User->>R: 写入登录态
    User-->>API: 返回 Token
    API-->>U: 登录成功
```

关键规则：

- 注册时用户名 / 邮箱不可重复。
- 登录时校验用户状态。
- Token 由 Sa-Token 管理。

### 4.2 文档上传与异步处理链路

```mermaid
sequenceDiagram
    participant U as 用户
    participant API as 应用接口
    participant Doc as doc 模块
    participant DB as MySQL
    participant MQ as RocketMQ
    participant ES as Elasticsearch
    participant AI as AI Client

    U->>API: 上传文档
    API->>Doc: 校验权限、类型、大小
    Doc->>DB: 创建文档记录，状态 UPLOADED
    Doc->>MQ: 发送 doc.uploaded
    API-->>U: 上传成功，后台处理中

    MQ->>Doc: 消费 doc.uploaded
    Doc->>DB: 更新 PARSING
    Doc->>Doc: 解析、清洗、切片
    Doc->>DB: 保存切片元数据
    Doc->>DB: 更新 EMBEDDING
    Doc->>AI: 批量生成 Embedding
    Doc->>ES: 写入切片向量索引
    Doc->>DB: 更新 INDEXED
```

失败处理：

- 任一阶段失败，文档状态更新为 `FAILED`。
- 记录失败原因和重试次数。
- RocketMQ 负责消费重试。
- ElasticJob 定时扫描可重试失败任务并重新投递。

### 4.3 AI 问答链路

```mermaid
sequenceDiagram
    participant U as 用户
    participant API as 应用接口
    participant R as Redis
    participant Chat as chat 模块
    participant AI as ai 模块
    participant ES as Elasticsearch
    participant LLM as 大模型
    participant DB as MySQL
    participant MQ as RocketMQ

    U->>API: 提问
    API->>R: 用户限流校验
    API->>Chat: 创建或获取会话
    Chat->>DB: 保存用户问题
    API->>R: 查询相似问题缓存
    API->>AI: 发起 RAG 问答
    AI->>LLM: 生成问题向量
    AI->>ES: 检索 TopK 文档切片
    AI->>LLM: 构造 Prompt 并生成答案
    Chat->>DB: 保存 AI 回答和引用来源
    API->>R: 写入热点问答缓存
    API->>MQ: 发送 AI 日志和用量统计消息
    API-->>U: 返回答案和引用来源
```

关键规则：

- 提问前必须校验知识库归属。
- 检索范围必须限制在当前用户和当前知识库。
- AI 超时或失败时返回友好提示。
- 第一版返回完整答案，暂不做流式输出。

### 4.4 管理后台链路

管理员通过后台接口查询系统状态：

- 用户状态来自 MySQL。
- 文档处理状态来自文档表和任务日志表。
- AI 调用日志来自 AI 日志表。
- 失败任务来自文档状态和任务日志表。
- 手动重试通过投递 `doc.rebuild` 消息触发。

## 5. 高并发与稳定性设计

### 5.1 Redis 设计

Redis 主要 Key 规划：

| Key | 用途 | 示例 |
| --- | --- | --- |
| `login:token:{token}` | 登录态 | Sa-Token 内部使用 |
| `rate:question:{userId}:{minute}` | 用户分钟级提问限流 | 每分钟提问次数 |
| `rate:upload:{userId}:{day}` | 用户每日上传限流 | 每日上传数量 |
| `cache:kb:{kbId}` | 知识库信息缓存 | 减少数据库查询 |
| `cache:qa:{kbId}:{questionHash}` | 热点问答缓存 | 相似问题快速返回 |
| `lock:doc:{documentId}` | 文档处理锁 | 防止重复处理 |

限流策略：

- 用户提问接口按分钟和天双维度限流。
- 文档上传接口按天限流。
- 管理后台接口只做基础访问频率保护。

缓存策略：

- 知识库基础信息短 TTL 缓存。
- 热点问答缓存需要带知识库 ID，避免跨知识库污染。
- 删除或更新知识库、文档时清理相关缓存。

### 5.2 RocketMQ 设计

设计原则：

- 上传接口不直接解析文档，只投递消息。
- 文档处理消费者可横向扩容。
- 消息消费必须幂等。
- 失败任务必须有可观测记录。

消息体基础字段：

```json
{
  "eventId": "唯一事件 ID",
  "userId": 1,
  "knowledgeBaseId": 100,
  "documentId": 200,
  "eventType": "doc.uploaded",
  "retryCount": 0,
  "occurredAt": "2026-05-13T00:00:00"
}
```

### 5.3 ElasticJob 设计

ElasticJob 用于兜底补偿，不替代 RocketMQ 的实时处理。

任务设计：

- `failedDocRetryJob`：只处理未超过最大重试次数的失败文档。
- `tempFileCleanJob`：只清理已完成或已失败且超过保留期的临时文件。
- `dailyUsageStatJob`：按天汇总用户提问次数、上传次数、Token 消耗。

### 5.4 AI 调用稳定性

大模型调用要求：

- 设置连接超时和读取超时。
- 设置最大上下文长度。
- 控制 TopK 文档片段数量。
- 失败时返回降级提示。
- 记录 Provider、模型名、Token 消耗、耗时和错误原因。

降级策略：

- Embedding 失败：文档进入 `FAILED`，等待重试。
- 问答模型失败：保存用户问题，AI 回答保存失败提示或不保存 AI 消息。
- Elasticsearch 检索失败：返回“知识库检索暂不可用”的提示。

## 6. 数据与存储架构

### 6.1 MySQL 数据范围

MySQL 存储强一致业务数据：

- 用户
- 角色
- 知识库
- 文档
- 文档切片元数据
- 会话
- 消息
- AI 调用日志
- 文档处理任务日志
- 用户每日用量统计
- 管理员操作日志

详细表结构在数据库设计文档中定义。

### 6.2 Elasticsearch 索引范围

Elasticsearch 存储可检索数据：

- 文档切片内容
- 文档标题
- 知识库 ID
- 用户 ID
- 文档 ID
- chunk ID
- 向量字段
- 创建时间

检索时必须带过滤条件：

```text
userId = 当前用户
knowledgeBaseId = 当前知识库
```

### 6.3 文件存储范围

第一版使用本地文件存储：

```text
storage/
├── original/   原始上传文件
├── parsed/     解析后的文本，可选
└── temp/       临时文件
```

后续可替换为 MinIO，业务层只依赖 `FileStorageService` 接口。

## 7. 部署架构

### 7.1 本地开发环境

第一版推荐使用 Docker Compose 启动依赖：

- MySQL
- Redis
- RocketMQ NameServer
- RocketMQ Broker
- Elasticsearch
- Kibana，可选
- Nacos，预留微服务阶段使用

Spring Boot 应用本地直接启动。

### 7.2 第一版部署形态

```text
Nginx / 前端
   |
Spring Boot App
   |
   |-- MySQL
   |-- Redis
   |-- RocketMQ
   |-- Elasticsearch
   |-- AI Provider
```

### 7.3 后续微服务演进

当模块化单体 MVP 稳定后，可按以下顺序拆分：

1. 拆出 `doc-worker-service`，独立处理文档解析和向量化。
2. 拆出 `ai-service`，统一封装模型调用和 RAG。
3. 拆出 `user-service`，承担认证和用户权限。
4. 拆出 `kb-service` 和 `chat-service`。
5. 引入 Spring Cloud Gateway、Nacos、OpenFeign、Sentinel。

拆分原则：

- 先拆计算重、耗时长、可异步扩容的模块。
- 后拆强一致 CRUD 模块。
- 服务间接口必须先在模块化单体内稳定。

## 8. 接口分组

第一版接口按业务域分组：

| 分组 | 路径前缀 | 说明 |
| --- | --- | --- |
| 用户认证 | `/api/auth` | 注册、登录、退出 |
| 当前用户 | `/api/users/me` | 当前用户信息 |
| 知识库 | `/api/kbs` | 知识库 CRUD |
| 文档 | `/api/kbs/{kbId}/documents` | 上传、查询、删除、重试 |
| AI 问答 | `/api/kbs/{kbId}/chat` | 提问、返回答案和引用 |
| 会话 | `/api/chats` | 会话列表、消息列表 |
| 管理后台 | `/api/admin` | 用户、文档、日志、失败任务 |

详细请求参数、响应结构和错误码在接口设计文档中定义。

## 9. 安全边界

安全要求：

- 所有私有接口默认需要登录。
- 管理后台接口需要管理员角色。
- 用户 ID 不信任前端传参，必须从 Token 中获取。
- 所有知识库、文档、会话、消息查询都必须校验归属。
- 文件上传校验扩展名、MIME 类型和大小。
- Prompt 上下文只能来自当前用户当前知识库。
- 敏感操作写入管理员操作日志。

## 10. 架构验收标准

架构设计满足以下条件视为通过：

1. MVP 主链路可以在模块化单体内完整跑通。
2. 文档上传接口不阻塞文档解析和向量化。
3. RocketMQ 消费者可以重复消费但不重复产生错误结果。
4. ElasticJob 能补偿失败文档任务。
5. AI 问答检索只访问当前用户当前知识库的数据。
6. Redis 限流能保护 AI 问答和文档上传接口。
7. 管理员能查看用户、文档状态、AI 日志和失败任务。
8. 后续拆微服务时，模块边界不需要大规模重构。

## 11. 默认决策

- 第一版采用模块化单体，不直接拆微服务。
- 认证授权采用 Sa-Token。
- 大模型接入采用 AI Client 抽象适配器。
- 第一版默认使用本地文件存储，预留 MinIO 替换。
- 第一版使用 Elasticsearch Vector 做向量检索。
- 第一版 AI 回答使用阻塞式完整返回，不做流式输出。
- 第一版不做公开知识库分享、支付会员、团队协作。

