package com.example.aikb.infrastructure.search;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.util.EntityUtils;
import org.elasticsearch.client.Request;
import org.elasticsearch.client.Response;
import org.elasticsearch.client.ResponseException;
import org.elasticsearch.client.RestClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ElasticsearchIndexManager {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchIndexManager.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final AppElasticsearchProperties properties;

    public ElasticsearchIndexManager(RestClient restClient,
            ObjectMapper objectMapper,
            AppElasticsearchProperties properties) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @PostConstruct
    public void ensureIndexOnStartup() {
        if (!properties.isAutoCreateIndex()) {
            return;
        }
        try {
            ensureIndex();
        } catch (Exception ex) {
            log.warn("Ensure Elasticsearch index failed, index={}", properties.getChunkIndexName(), ex);
        }
    }

    public IndexStatus ensureIndex() throws IOException {
        IndexStatus status = status();
        if (!status.isExists()) {
            createIndex();
            return status();
        }
        if (!status.isDimensionMatched()) {
            if (properties.isRecreateIndexOnDimensionMismatch()) {
                recreateIndex();
                return status();
            }
            log.warn("Elasticsearch index vector dimension mismatch, index={}, current={}, configured={}",
                    properties.getChunkIndexName(),
                    status.getCurrentVectorDimensions(),
                    properties.getVectorDimensions());
        }
        return status;
    }

    public IndexStatus recreateIndex() throws IOException {
        if (exists()) {
            request("DELETE", "/" + properties.getChunkIndexName(), null);
        }
        createIndex();
        return status();
    }

    public IndexStatus status() throws IOException {
        boolean exists = exists();
        Integer currentDimensions = exists ? currentVectorDimensions() : null;
        return new IndexStatus(
                properties.getChunkIndexName(),
                exists,
                currentDimensions,
                properties.getVectorDimensions(),
                properties.isHybridSearchEnabled()
        );
    }

    public String indexName() {
        return properties.getChunkIndexName();
    }

    private boolean exists() throws IOException {
        try {
            request("HEAD", "/" + properties.getChunkIndexName(), null);
            return true;
        } catch (ResponseException ex) {
            if (ex.getResponse().getStatusLine().getStatusCode() == 404) {
                return false;
            }
            throw ex;
        }
    }

    private Integer currentVectorDimensions() throws IOException {
        Response response = request("GET", "/" + properties.getChunkIndexName() + "/_mapping", null);
        JsonNode root = objectMapper.readTree(EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8));
        JsonNode dims = root.path(properties.getChunkIndexName())
                .path("mappings")
                .path("properties")
                .path("embedding")
                .path("dims");
        return dims.isInt() ? dims.asInt() : null;
    }

    private void createIndex() throws IOException {
        request("PUT", "/" + properties.getChunkIndexName(), indexMappingJson());
    }

    private String indexMappingJson() throws IOException {
        Map<String, Object> root = new LinkedHashMap<>();
        Map<String, Object> mappings = new LinkedHashMap<>();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("chunkId", Map.of("type", "keyword"));
        fields.put("userId", Map.of("type", "keyword"));
        fields.put("knowledgeBaseId", Map.of("type", "keyword"));
        fields.put("documentId", Map.of("type", "keyword"));
        fields.put("documentName", Map.of("type", "text", "analyzer", "standard"));
        fields.put("chunkIndex", Map.of("type", "integer"));
        fields.put("content", Map.of("type", "text", "analyzer", "standard"));
        fields.put("contentPreview", Map.of("type", "text", "analyzer", "standard"));
        fields.put("contentHash", Map.of("type", "keyword"));
        fields.put("embedding", Map.of(
                "type", "dense_vector",
                "dims", properties.getVectorDimensions(),
                "index", true,
                "similarity", "cosine"));
        fields.put("tokenCount", Map.of("type", "integer"));
        fields.put("createdAt", Map.of("type", "date"));
        fields.put("updatedAt", Map.of("type", "date"));
        mappings.put("properties", fields);
        root.put("mappings", mappings);
        return objectMapper.writeValueAsString(root);
    }

    private Response request(String method, String endpoint, String body) throws IOException {
        Request request = new Request(method, endpoint);
        if (body != null) {
            request.setEntity(new StringEntity(body, ContentType.APPLICATION_JSON));
        }
        return restClient.performRequest(request);
    }

    public static class IndexStatus {

        private final String indexName;
        private final boolean exists;
        private final Integer currentVectorDimensions;
        private final Integer configuredVectorDimensions;
        private final boolean hybridSearchEnabled;

        public IndexStatus(String indexName,
                boolean exists,
                Integer currentVectorDimensions,
                Integer configuredVectorDimensions,
                boolean hybridSearchEnabled) {
            this.indexName = indexName;
            this.exists = exists;
            this.currentVectorDimensions = currentVectorDimensions;
            this.configuredVectorDimensions = configuredVectorDimensions;
            this.hybridSearchEnabled = hybridSearchEnabled;
        }

        public String getIndexName() { return indexName; }
        public boolean isExists() { return exists; }
        public Integer getCurrentVectorDimensions() { return currentVectorDimensions; }
        public Integer getConfiguredVectorDimensions() { return configuredVectorDimensions; }
        public boolean isHybridSearchEnabled() { return hybridSearchEnabled; }
        public boolean isDimensionMatched() {
            return currentVectorDimensions != null && currentVectorDimensions.equals(configuredVectorDimensions);
        }
    }
}
