package com.example.aikb.infrastructure.search;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.util.EntityUtils;
import org.elasticsearch.client.Request;
import org.elasticsearch.client.Response;
import org.elasticsearch.client.RestClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ElasticsearchChunkSearchService implements ChunkSearchService {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchChunkSearchService.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final ElasticsearchIndexManager indexManager;
    private final AppElasticsearchProperties properties;

    public ElasticsearchChunkSearchService(RestClient restClient,
            ObjectMapper objectMapper,
            ElasticsearchIndexManager indexManager,
            AppElasticsearchProperties properties) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.indexManager = indexManager;
        this.properties = properties;
    }

    @Override
    public List<ChunkSearchResult> search(long userId, long knowledgeBaseId, List<Double> queryVector, int topK) {
        return searchHybrid(userId, knowledgeBaseId, "", queryVector, topK);
    }

    @Override
    public List<ChunkSearchResult> searchText(long userId, long knowledgeBaseId, String queryText, int topK) {
        return doSearch(textSearchBody(userId, knowledgeBaseId, queryText, topK));
    }

    @Override
    public List<ChunkSearchResult> searchHybrid(long userId, long knowledgeBaseId, String queryText,
            List<Double> queryVector, int topK) {
        if (!canSearchVector(queryVector)) {
            return searchText(userId, knowledgeBaseId, queryText, topK);
        }
        List<ChunkSearchResult> results = doSearch(hybridSearchBody(userId, knowledgeBaseId, queryText, queryVector,
                topK));
        if (results.isEmpty()) {
            return searchText(userId, knowledgeBaseId, queryText, topK);
        }
        return results;
    }

    private List<ChunkSearchResult> doSearch(Map<String, Object> body) {
        try {
            if (!indexManager.status().isExists()) {
                return Collections.emptyList();
            }
            Request request = new Request("POST", "/" + indexManager.indexName() + "/_search");
            request.setEntity(new StringEntity(objectMapper.writeValueAsString(body), ContentType.APPLICATION_JSON));
            Response response = restClient.performRequest(request);
            JsonNode root = objectMapper.readTree(EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8));
            List<ChunkSearchResult> results = new ArrayList<>();
            for (JsonNode hit : root.path("hits").path("hits")) {
                results.add(toResult(hit));
            }
            return results;
        } catch (Exception ex) {
            log.warn("Search Elasticsearch chunks failed, index={}", indexManager.indexName(), ex);
            return Collections.emptyList();
        }
    }

    private Map<String, Object> textSearchBody(long userId, long knowledgeBaseId, String queryText, int topK) {
        Map<String, Object> body = baseBody(topK);
        body.put("query", boolQuery(userId, knowledgeBaseId, queryText));
        return body;
    }

    private Map<String, Object> hybridSearchBody(long userId, long knowledgeBaseId, String queryText,
            List<Double> queryVector, int topK) {
        Map<String, Object> body = baseBody(topK);
        body.put("query", Map.of("script_score", Map.of(
                "query", boolQuery(userId, knowledgeBaseId, queryText),
                "script", Map.of(
                        "source", "_score * params.bm25Weight + "
                                + "(cosineSimilarity(params.queryVector, 'embedding') + 1.0) * params.vectorWeight",
                        "params", Map.of(
                                "queryVector", queryVector,
                                "bm25Weight", properties.getBm25Weight(),
                                "vectorWeight", properties.getVectorWeight())))));
        return body;
    }

    private Map<String, Object> baseBody(int topK) {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("excludes", List.of("embedding"));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("size", Math.max(1, topK));
        body.put("_source", source);
        return body;
    }

    private Map<String, Object> boolQuery(long userId, long knowledgeBaseId, String queryText) {
        Map<String, Object> query = new LinkedHashMap<>();
        Map<String, Object> bool = new LinkedHashMap<>();
        bool.put("filter", List.of(
                Map.of("term", Map.of("userId", String.valueOf(userId))),
                Map.of("term", Map.of("knowledgeBaseId", String.valueOf(knowledgeBaseId)))));
        if (StringUtils.hasText(queryText)) {
            bool.put("must", Map.of("multi_match", Map.of(
                    "query", queryText,
                    "fields", List.of("content^3", "contentPreview^2", "documentName"))));
        } else {
            bool.put("must", Map.of("match_all", Map.of()));
        }
        query.put("bool", bool);
        return query;
    }

    private boolean canSearchVector(List<Double> queryVector) {
        if (!properties.isHybridSearchEnabled()
                || queryVector == null
                || queryVector.size() != properties.getVectorDimensions()) {
            return false;
        }
        try {
            return indexManager.status().isDimensionMatched();
        } catch (Exception ex) {
            return false;
        }
    }

    private ChunkSearchResult toResult(JsonNode hit) {
        JsonNode source = hit.path("_source");
        ChunkSearchResult result = new ChunkSearchResult();
        if (source.isMissingNode() || source.isNull()) {
            result.setScore(hit.path("_score").asDouble());
            return result;
        }
        result.setChunkId(parseLong(source.path("chunkId")));
        result.setDocumentId(parseLong(source.path("documentId")));
        result.setDocumentName(asString(source.path("documentName")));
        result.setChunkIndex(parseInteger(source.path("chunkIndex")));
        result.setContent(asString(source.path("content")));
        result.setScore(hit.path("_score").asDouble());
        return result;
    }

    private Long parseLong(JsonNode value) {
        return value == null || value.isMissingNode() || value.isNull() ? null : Long.valueOf(value.asText());
    }

    private Integer parseInteger(JsonNode value) {
        return value == null || value.isMissingNode() || value.isNull() ? null : value.asInt();
    }

    private String asString(JsonNode value) {
        return value == null || value.isMissingNode() || value.isNull() ? null : value.asText();
    }
}
