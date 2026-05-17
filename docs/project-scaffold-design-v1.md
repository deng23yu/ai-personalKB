# AI 个人知识库 SaaS 系统工程脚手架设计文档 v1.0

## 1. 设计目标

本文档定义 AI 个人知识库 SaaS 系统第一版工程脚手架，包括项目结构、包结构、依赖版本、配置文件、Docker Compose、本地启动顺序和初始化资源规划。

脚手架目标：

- 支撑模块化单体架构，后续可平滑拆分微服务。
- 第一版后端使用 Spring Boot 单应用承载所有业务模块。
- 本地通过 Docker Compose 启动 MySQL、Redis、RocketMQ、Elasticsearch 等依赖。
- 代码结构与需求、架构、数据库、接口、MQ/Job 文档保持一致。
- 为后续进入 Phase 0 实现提供明确工程蓝图。

## 2. 技术栈与版本建议

| 类型 | 技术 | 建议版本 | 说明 |
| --- | --- | --- | --- |
| JDK | Java | 17 | Spring Boot 3 推荐基线 |
| 构建工具 | Maven | 3.9+ | 第一版使用 Maven，学习资料更多 |
| 后端框架 | Spring Boot | 3.2.x 或 3.3.x | 稳定版本即可 |
| ORM | MyBatis Plus | 3.5.x | CRUD 开发效率高 |
| 认证 | Sa-Token | 1.38+ | 登录、Token、角色权限 |
| 数据库 | MySQL | 8.0 | 主业务数据 |
| 缓存 | Redis | 7.x | 登录态、限流、缓存、锁 |
| 消息队列 | RocketMQ | 5.x | 异步任务与削峰 |
| 搜索 | Elasticsearch | 8.x | 全文检索和向量检索 |
| 定时任务 | ElasticJob | 3.x | 失败补偿、清理、统计 |
| 文档解析 | Apache PDFBox | 2.x 或 3.x | PDF 文本解析 |
| 文档解析 | CommonMark | 0.21+ | Markdown 解析，可选 |
| 工具库 | Hutool | 5.8.x | 常用工具 |
| API 文档 | Springdoc OpenAPI | 2.x | Swagger UI |
| 测试 | JUnit 5 | Spring Boot 内置 | 单元和集成测试 |
| 容器编排 | Docker Compose | 2.x | 本地依赖环境 |

版本原则：

- 第一版优先稳定和易学习，不追最新小版本。
- Spring Boot、MyBatis Plus、Sa-Token、RocketMQ Starter 版本需要实际创建项目时做兼容性校验。
- Elasticsearch Java Client 版本应与 ES 服务端主版本保持一致。

## 3. 项目根目录规划

建议项目名称：

```text
ai-knowledge-base
```

根目录结构：

```text
ai-knowledge-base/
├── docs/                         项目设计文档
├── backend/                      Spring Boot 后端应用
├── deploy/                       本地部署和环境脚本
├── scripts/                      辅助脚本
├── storage/                      本地文件存储目录，开发环境使用
├── README.md                     项目说明
└── .gitignore
```

当前已有 `docs/`，后续实现时在工作区根目录继续创建 `backend/`、`deploy/`、`scripts/`、`storage/`。

## 4. 后端工程结构

### 4.1 backend 目录

```text
backend/
├── pom.xml
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/example/aikb/
│   │   │       ├── AiKnowledgeBaseApplication.java
│   │   │       ├── common/
│   │   │       ├── gateway/
│   │   │       ├── infrastructure/
│   │   │       ├── user/
│   │   │       ├── kb/
│   │   │       ├── doc/
│   │   │       ├── ai/
│   │   │       ├── chat/
│   │   │       ├── mq/
│   │   │       ├── job/
│   │   │       └── admin/
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-dev.yml
│   │       ├── application-test.yml
│   │       ├── mapper/
│   │       └── db/
│   │           ├── schema.sql
│   │           └── data.sql
│   └── test/
│       └── java/
│           └── com/example/aikb/
└── logs/
```

### 4.2 包职责

| 包 | 职责 |
| --- | --- |
| `common` | 通用响应、异常、枚举、工具、分页、校验 |
| `gateway` | Web 拦截器、认证拦截、限流入口、TraceId |
| `infrastructure` | MySQL、Redis、ES、文件存储、AI Provider 等外部适配 |
| `user` | 用户、登录、角色、权限 |
| `kb` | 知识库管理、知识库缓存 |
| `doc` | 文档上传、解析、切片、状态流转 |
| `ai` | RAG 编排、AI Client、Embedding、Prompt |
| `chat` | 会话、消息、历史记录 |
| `mq` | RocketMQ 生产者、消费者、消息模型 |
| `job` | ElasticJob 定时任务 |
| `admin` | 管理后台接口 |

## 5. 单模块内部结构规范

每个业务模块建议使用相同结构，降低认知成本。

示例：`kb` 模块

```text
kb/
├── controller/
├── service/
│   └── impl/
├── mapper/
├── entity/
├── dto/
│   ├── request/
│   └── response/
├── enums/
└── converter/
```

目录说明：

| 目录 | 说明 |
| --- | --- |
| `controller` | REST API |
| `service` | 业务接口 |
| `service/impl` | 业务实现 |
| `mapper` | MyBatis Plus Mapper |
| `entity` | 数据库实体 |
| `dto/request` | 请求 DTO |
| `dto/response` | 响应 DTO |
| `enums` | 模块内枚举 |
| `converter` | Entity 与 DTO 转换 |

实现约定：

- Controller 不直接操作 Mapper。
- Service 负责权限校验、业务规则和事务。
- Mapper 只负责数据访问。
- DTO 不复用 Entity。
- 用户归属从登录上下文获取，不从请求体获取。

## 6. common 包设计

建议结构：

```text
common/
├── api/
│   ├── ApiResponse.java
│   ├── PageRequest.java
│   └── PageResponse.java
├── exception/
│   ├── BusinessException.java
│   ├── ErrorCode.java
│   └── GlobalExceptionHandler.java
├── enums/
├── util/
├── constant/
└── validation/
```

核心类：

| 类 | 职责 |
| --- | --- |
| `ApiResponse<T>` | 通用响应结构 |
| `PageRequest` | 通用分页请求 |
| `PageResponse<T>` | 通用分页响应 |
| `ErrorCode` | 通用错误码 |
| `BusinessException` | 业务异常 |
| `GlobalExceptionHandler` | 全局异常处理 |

错误码需要与 `api-design-v1.md` 保持一致。

## 7. infrastructure 包设计

建议结构：

```text
infrastructure/
├── config/
│   ├── MybatisPlusConfig.java
│   ├── RedisConfig.java
│   ├── RocketMqConfig.java
│   ├── ElasticsearchConfig.java
│   ├── SaTokenConfig.java
│   └── ElasticJobConfig.java
├── redis/
│   ├── RedisKey.java
│   ├── RateLimitService.java
│   └── RedisLockService.java
├── storage/
│   ├── FileStorageService.java
│   └── LocalFileStorageService.java
├── search/
│   ├── ChunkSearchService.java
│   └── ElasticsearchChunkSearchService.java
└── ai/
    ├── AiClient.java
    ├── MockAiClient.java
    └── OpenAiCompatibleClient.java
```

设计要求：

- 业务模块只依赖接口，不直接依赖第三方客户端。
- 本地文件存储通过 `FileStorageService` 抽象，后续可替换 MinIO。
- AI 模型通过 `AiClient` 抽象，后续可替换 DeepSeek、通义千问、OpenAI Compatible Provider。
- Redis Key 统一在 `RedisKey` 中生成，避免散落硬编码。

## 8. 配置文件规划

### 8.1 application.yml

存放通用配置：

```yaml
spring:
  application:
    name: ai-knowledge-base
  profiles:
    active: dev

server:
  port: 8080

app:
  storage:
    base-path: ../storage
  ai:
    provider: mock
```

### 8.2 application-dev.yml

存放本地开发环境配置：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/ai_kb?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: root
    password: root
  data:
    redis:
      host: localhost
      port: 6379

rocketmq:
  name-server: localhost:9876
  producer:
    group: ai-kb-producer

elasticsearch:
  uris: http://localhost:9200
```

### 8.3 配置原则

- 密码、API Key 不提交真实值。
- 大模型 API Key 通过环境变量注入。
- 本地默认使用 Mock AI Provider。
- 测试环境使用 `application-test.yml`，避免误连本地开发数据。

## 9. Maven 依赖规划

`backend/pom.xml` 需要包含：

```text
spring-boot-starter-web
spring-boot-starter-validation
spring-boot-starter-aop
spring-boot-starter-test
mybatis-plus-spring-boot3-starter
mysql-connector-j
sa-token-spring-boot3-starter
sa-token-redis-jackson
spring-boot-starter-data-redis
rocketmq-spring-boot-starter
elasticsearch-java
elasticjob-lite-spring-boot-starter
pdfbox
commonmark
hutool-all
springdoc-openapi-starter-webmvc-ui
lombok
```

依赖使用原则：

- Lombok 仅用于减少样板代码，核心逻辑保持清晰。
- 不在第一版引入过多中间件封装框架。
- Elasticsearch 客户端版本和服务端主版本保持一致。

## 10. 数据库初始化目录

建议目录：

```text
backend/src/main/resources/db/
├── schema.sql
├── data.sql
└── README.md
```

`schema.sql` 包含：

- `sys_user`
- `kb_knowledge_base`
- `kb_document`
- `kb_document_chunk`
- `kb_chat_session`
- `kb_chat_message`
- `log_ai_call`
- `task_doc_process_log`
- `kb_user_daily_usage`
- `log_admin_operation`

`data.sql` 包含：

- 管理员账号初始化。
- 必要枚举或配置数据，第一版尽量少放。

管理员初始化规则：

- 不在 SQL 中写死明文密码。
- 开发环境可使用已加密的 BCrypt 密码。
- 生产环境通过启动脚本或环境变量初始化。

## 11. Elasticsearch 初始化规划

建议目录：

```text
deploy/elasticsearch/
└── kb_document_chunk_v1.json
```

索引：

- `kb_document_chunk_v1`

初始化内容：

- `userId`
- `knowledgeBaseId`
- `documentId`
- `chunkId`
- `content`
- `embedding`
- `createdAt`

第一版实现方式：

- 应用启动时检查索引是否存在，不存在则创建。
- 或通过脚本手动执行索引初始化。

## 12. Docker Compose 规划

建议目录：

```text
deploy/docker-compose.yml
deploy/mysql/init/
deploy/rocketmq/
deploy/elasticsearch/
```

Compose 服务：

| 服务 | 端口 | 说明 |
| --- | --- | --- |
| `mysql` | `3306` | 业务数据库 |
| `redis` | `6379` | 缓存、限流、锁 |
| `rocketmq-namesrv` | `9876` | RocketMQ NameServer |
| `rocketmq-broker` | `10911` | RocketMQ Broker |
| `elasticsearch` | `9200` | 搜索和向量检索 |
| `kibana` | `5601` | ES 可视化，可选 |

本地开发默认：

- MySQL 用户名：`root`
- MySQL 密码：`root`
- 数据库名：`ai_kb`
- Redis 无密码或使用本地弱密码。
- Elasticsearch 单节点运行。

安全提醒：

- 本地 Compose 配置不作为生产配置。
- 生产环境密码和密钥必须通过环境变量或密钥系统管理。

## 13. storage 目录规划

第一版使用本地文件存储。

目录结构：

```text
storage/
├── original/
│   └── {userId}/{documentId}/原始文件
├── parsed/
│   └── {userId}/{documentId}/解析文本
└── temp/
```

规则：

- 数据库只保存 `storage_key`，不保存机器绝对路径。
- `tempFileCleanJob` 只允许清理 `storage/temp`。
- 上传文件名需要保留原始名称，但实际存储路径应包含文档 ID，避免冲突。
- 后续替换 MinIO 时，`storage_key` 可直接映射为对象 Key。

## 14. 测试目录规划

测试包结构与主代码保持一致：

```text
src/test/java/com/example/aikb/
├── user/
├── kb/
├── doc/
├── ai/
├── chat/
├── mq/
├── job/
└── admin/
```

测试分层：

| 测试类型 | 说明 |
| --- | --- |
| 单元测试 | Service、工具类、切片逻辑、Prompt 组装 |
| Web 测试 | Controller 参数校验和响应结构 |
| 集成测试 | MySQL、Redis、ES、MQ 组件联调 |
| 任务测试 | MQ 消费幂等、ElasticJob 补偿逻辑 |

第一版建议：

- 先以 Mock AI Provider 保证测试稳定。
- 外部组件集成测试后续可引入 Testcontainers。
- Phase 0 至 Phase 3 先保证主链路测试。

## 15. 日志与可观测性规划

日志目录：

```text
backend/logs/
├── app.log
├── error.log
└── mq.log
```

日志要求：

- 每个请求生成 TraceId。
- 全局异常日志记录 TraceId。
- MQ 生产和消费记录 eventId、Topic、Tag、业务 ID。
- 文档处理记录 documentId、状态、耗时、失败原因。
- AI 调用记录 provider、model、latencyMs、success。

第一版先使用应用日志，后续再接入 ELK、Prometheus、Grafana。

## 16. 本地启动顺序

推荐启动顺序：

1. 启动 Docker Desktop。
2. 执行 `docker compose up -d` 启动 MySQL、Redis、RocketMQ、Elasticsearch。
3. 初始化 MySQL 数据库和表。
4. 初始化 Elasticsearch 索引。
5. 启动 Spring Boot 应用。
6. 访问 `/api/health` 验证应用状态。
7. 访问 Swagger UI 验证接口文档。

预期健康检查：

```http
GET /api/health
```

响应：

```json
{
  "code": 0,
  "message": "success",
  "data": {
    "status": "UP",
    "mysql": "UP",
    "redis": "UP",
    "rocketmq": "UP",
    "elasticsearch": "UP"
  }
}
```

## 17. .gitignore 规划

建议忽略：

```text
target/
.idea/
.vscode/
*.iml
logs/
storage/
*.log
.env
```

规则：

- 不提交本地上传文件。
- 不提交日志。
- 不提交真实密钥。
- 可以提交 `.env.example` 作为配置示例。

## 18. Phase 0 验收标准

工程脚手架满足以下条件视为通过：

1. `backend/` Spring Boot 工程可编译、可启动。
2. 包结构与本文档一致。
3. `/api/health` 可访问。
4. Docker Compose 能启动 MySQL、Redis、RocketMQ、Elasticsearch。
5. 应用能连接 MySQL。
6. 应用能连接 Redis。
7. 应用能发送或至少初始化 RocketMQ Producer。
8. 应用能访问 Elasticsearch。
9. 全局响应结构、异常处理和错误码完成。
10. README 包含本地启动步骤。

## 19. 后续实现顺序

完成脚手架设计后，建议按以下顺序进入编码：

1. 创建 `backend/` Spring Boot 工程。
2. 创建 `deploy/docker-compose.yml`。
3. 创建数据库 `schema.sql`。
4. 实现通用响应和异常处理。
5. 实现 `/api/health`。
6. 接入 Sa-Token。
7. 进入 Phase 1：用户与知识库基础闭环。

