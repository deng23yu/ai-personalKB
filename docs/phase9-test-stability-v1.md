# Phase 9 自动化测试、压测脚本与稳定性验证文档 v1.0

## 1. 目标

Phase 9 的目标是让当前 MVP 不只“能跑”，还要具备可重复验证能力：

- 自动化测试覆盖关键纯逻辑与幂等消费逻辑。
- Smoke Test 覆盖注册登录、创建知识库、AI 问答、热点缓存、会话查询主链路。
- 轻量压测脚本覆盖并发问答和缓存命中效果。
- 明确核心链路稳定性检查项，方便后续接入真实大模型、真实向量模型前回归。

## 2. 自动化测试范围

当前测试优先选择不依赖 Docker 的快速测试，适合每次提交前执行。

已覆盖：

| 测试类 | 覆盖点 |
| --- | --- |
| `DocumentTextCleanerTest` | 文本清洗、控制字符和空白字符归一化 |
| `TextChunkerTest` | 空文本处理、长文本切片、重叠窗口 |
| `MockAiClientTest` | Mock AI 回答、Token 用量、Embedding 稳定性 |
| `RedisKeyTest` | 限流、缓存、文档锁 Redis Key 格式 |
| `AiCallLogConsumerTest` | AI 日志消息消费、无效事件跳过、重复事件幂等 |

运行命令：

```powershell
.\scripts\run-backend-tests.ps1
```

等价命令：

```powershell
cd D:\codex\ai-exercise\backend
. ..\scripts\use-dev-env.ps1
mvn test
```

## 3. Smoke Test

Smoke Test 用于验证一个运行中的后端服务是否具备最小可用闭环。

脚本：

```powershell
.\scripts\smoke-test.ps1 -BaseUrl http://127.0.0.1:18080/api
```

覆盖链路：

1. `/api/health`
2. 用户注册。
3. 用户登录。
4. 创建知识库。
5. 第一次 AI 问答。
6. 第二次相同问题 AI 问答。
7. 验证第二次问答命中热点问答缓存。
8. 查询会话列表。
9. 查询会话消息。

通过标准：

- 所有接口响应 `code = 0`。
- 第二次相同问题返回 `cached = true`。
- 会话和消息可以查询到。

## 4. 轻量压测脚本

当前提供 PowerShell 轻量压测脚本，适合本地学习和功能级压力验证，不替代 JMeter、k6、Gatling 等专业压测工具。

脚本：

```powershell
.\scripts\load-test.ps1 -BaseUrl http://127.0.0.1:18080/api -Concurrency 10 -Requests 20
```

参数说明：

| 参数 | 默认值 | 说明 |
| --- | --- | --- |
| `BaseUrl` | `http://127.0.0.1:18080/api` | 后端 API 地址 |
| `Concurrency` | `10` | 并发 Job 数 |
| `Requests` | `20` | 总问答请求数 |
| `Question` | 固定英文问题 | 压测问题，相同问题用于验证热点缓存 |
| `Password` | `Password123` | 临时测试用户密码 |

脚本会自动：

- 注册测试用户。
- 登录并获取 Token。
- 创建测试知识库。
- 并发请求 `POST /api/kbs/{kbId}/chat/ask`。
- 输出成功数、失败数、缓存命中数、平均耗时、P95 耗时和部分样本。

建议本地验证顺序：

```powershell
.\scripts\smoke-test.ps1 -BaseUrl http://127.0.0.1:18080/api
.\scripts\load-test.ps1 -BaseUrl http://127.0.0.1:18080/api -Concurrency 5 -Requests 10
.\scripts\load-test.ps1 -BaseUrl http://127.0.0.1:18080/api -Concurrency 10 -Requests 20
```

注意：当前问答接口存在分钟级限流，压测请求数超过单用户分钟限制时，失败数可能体现为限流生效。

## 5. 核心链路稳定性验证清单

每次进行较大改动后，建议按以下顺序验证：

| 检查项 | 验证方式 | 通过标准 |
| --- | --- | --- |
| 后端启动 | `mvn spring-boot:run` | 无启动异常 |
| 依赖连通 | `/api/health` | MySQL、Redis、Elasticsearch、RocketMQ 配置正常 |
| 单元测试 | `mvn test` | 全部通过 |
| Smoke | `smoke-test.ps1` | 主链路通过且缓存命中 |
| 问答并发 | `load-test.ps1` | 无非预期 5xx，限流行为符合配置 |
| AI 日志异步消费 | 管理后台 `/api/admin/ai-logs` | 问答后可延迟查询到日志 |
| 文档处理 | 上传 TXT / MD / PDF | 文档最终进入 `INDEXED` 或失败可重试 |
| ElasticJob | 查看启动日志 / ZooKeeper 节点 | 4 个任务注册并定时执行 |

## 6. 后续增强建议

后续可以继续补齐：

- 使用 Testcontainers 做 MySQL、Redis、RocketMQ、Elasticsearch 集成测试。
- 使用 k6 编写更真实的登录、上传、问答混合压测场景。
- 增加文档上传 multipart 自动化测试。
- 增加权限隔离集成测试。
- 增加 ElasticJob 补偿任务集成测试。
- 接入 Prometheus / Grafana 后补充压测期间系统指标看板。
