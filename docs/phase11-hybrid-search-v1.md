# Phase 11 向量维度配置、索引重建与 BM25/Vector 混合检索文档 v1.0

## 1. 目标

Phase 11 的目标是把检索层从“固定 16 维 mock 索引 + 文本检索”升级为可配置、可重建、可混合检索的形态：

- Elasticsearch chunk 索引名可配置。
- dense vector 维度可配置。
- 应用启动时可自动创建索引。
- 管理后台可查看索引状态。
- 管理后台可重建索引并重投已索引文档。
- RAG 查询链路支持 BM25 + Vector 混合检索。

## 2. 配置项

配置位置：`backend/src/main/resources/application.yml`

```yaml
app:
  elasticsearch:
    host: http://localhost:9200
    chunk-index-name: kb_document_chunk_v1
    vector-dimensions: 16
    auto-create-index: true
    recreate-index-on-dimension-mismatch: false
    hybrid-search-enabled: true
    bm25-weight: 1.0
    vector-weight: 1.0
```

说明：

| 配置项 | 说明 |
| --- | --- |
| `chunk-index-name` | 文档切片 ES 索引名 |
| `vector-dimensions` | embedding 向量维度 |
| `auto-create-index` | 启动时索引不存在则自动创建 |
| `recreate-index-on-dimension-mismatch` | 启动时发现维度不一致是否自动重建，默认关闭，避免误删索引 |
| `hybrid-search-enabled` | 是否启用 BM25 + Vector 混合检索 |
| `bm25-weight` | 文本相关性权重 |
| `vector-weight` | 向量相关性权重 |

真实 embedding 模型接入时，必须把 `vector-dimensions` 改成真实模型输出维度。

## 3. 索引管理

新增索引管理组件：

- `AppElasticsearchProperties`
- `ElasticsearchIndexManager`

启动行为：

1. 如果 `auto-create-index=true`，应用启动时检查索引是否存在。
2. 索引不存在时，按当前 `vector-dimensions` 创建索引。
3. 索引存在但维度不一致时，默认只打印告警。
4. 如果 `recreate-index-on-dimension-mismatch=true`，启动时会删除旧索引并重建。

生产建议保持：

```yaml
recreate-index-on-dimension-mismatch: false
```

索引重建应通过管理后台接口显式触发。

## 4. 管理后台接口

### 4.1 查询索引状态

```http
GET /api/admin/search-index
```

响应示例：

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

### 4.2 重建索引

```http
POST /api/admin/search-index/rebuild
```

执行逻辑：

1. 删除当前 `chunk-index-name` 索引。
2. 使用当前配置重新创建索引。
3. 查询所有 `INDEXED` 状态文档。
4. 将这些文档状态重置为 `UPLOADED`。
5. 投递 `doc_process:rebuild` 消息。
6. 文档 Worker 异步重新解析、切片、向量化并写入新索引。

响应示例：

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

## 5. 混合检索逻辑

当前 RAG 查询流程：

```text
用户问题
 -> 生成 query embedding
 -> Elasticsearch BM25 + Vector script_score 检索
 -> 如果向量不可用或检索异常，则回退 BM25 文本检索
 -> 构造 Prompt
 -> 调用 Chat Provider
```

混合得分：

```text
score = bm25_score * bm25_weight
      + (cosine_similarity(query_vector, embedding) + 1.0) * vector_weight
```

回退策略：

- `hybrid-search-enabled=false`：直接 BM25。
- query embedding 生成失败：回退 BM25。
- query embedding 维度与配置不一致：回退 BM25。
- ES script_score 查询异常：回退 BM25。

这样可以保证真实 Provider 或 ES 向量配置还没完全稳定时，问答链路仍可用。

## 6. 真实 Embedding 切换建议

以真实 embedding 模型为例：

```powershell
$env:AI_API_KEY="你的 API Key"
$env:AI_BASE_URL="https://api.openai.com/v1"
$env:AI_CHAT_MODEL="你的 Chat 模型"
$env:AI_EMBEDDING_MODEL="你的 Embedding 模型"
```

然后按真实向量维度启动：

```powershell
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=18080 --app.ai.provider=openai-compatible --app.elasticsearch.vector-dimensions=1536"
```

首次切换维度后：

1. 管理员调用 `GET /api/admin/search-index` 确认维度不一致。
2. 管理员调用 `POST /api/admin/search-index/rebuild` 重建索引。
3. 等待文档 Worker 完成重建。
4. 再进行 RAG 问答验证。

## 7. 当前限制

- 当前混合检索使用 Elasticsearch `script_score`，适合 MVP 和学习验证。
- 大规模数据下建议升级为 Elasticsearch kNN / retriever / RRF 方案。
- 索引重建当前按已索引文档全量重投，后续可增加按用户、知识库、文档范围重建。
- 重建索引会导致短时间内检索结果为空，生产应使用别名切换方式做零停机重建。
