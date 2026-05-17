package com.example.aikb.doc.worker;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.transport.endpoints.BooleanResponse;
import com.example.aikb.doc.domain.DocumentChunk;
import com.example.aikb.doc.domain.KnowledgeDocument;
import com.example.aikb.infrastructure.search.AppElasticsearchProperties;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ElasticsearchDocumentChunkIndexer implements DocumentChunkIndexer {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchDocumentChunkIndexer.class);

    private final ElasticsearchClient elasticsearchClient;
    private final AppElasticsearchProperties properties;

    public ElasticsearchDocumentChunkIndexer(ElasticsearchClient elasticsearchClient,
            AppElasticsearchProperties properties) {
        this.elasticsearchClient = elasticsearchClient;
        this.properties = properties;
    }

    @Override
    public void index(KnowledgeDocument document, DocumentChunk chunk, String content, List<Double> embedding)
            throws IOException {
        validateEmbedding(embedding);
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("chunkId", String.valueOf(chunk.getId()));
        source.put("userId", String.valueOf(chunk.getUserId()));
        source.put("knowledgeBaseId", String.valueOf(chunk.getKnowledgeBaseId()));
        source.put("documentId", String.valueOf(chunk.getDocumentId()));
        source.put("documentName", document.getFilename());
        source.put("chunkIndex", chunk.getChunkIndex());
        source.put("content", content);
        source.put("contentPreview", chunk.getContentPreview());
        source.put("contentHash", chunk.getContentHash());
        source.put("embedding", embedding);
        source.put("tokenCount", chunk.getTokenCount());
        source.put("createdAt", LocalDateTime.now().toString());
        source.put("updatedAt", LocalDateTime.now().toString());

        elasticsearchClient.index(request -> request
                .index(properties.getChunkIndexName())
                .id(chunk.getEsDocId())
                .document(source));
    }

    @Override
    public void deleteByDocumentId(Long documentId) {
        try {
            BooleanResponse exists = elasticsearchClient.indices()
                    .exists(request -> request.index(properties.getChunkIndexName()));
            if (!exists.value()) {
                return;
            }
            elasticsearchClient.deleteByQuery(request -> request
                    .index(properties.getChunkIndexName())
                    .query(query -> query.term(term -> term
                            .field("documentId")
                            .value(String.valueOf(documentId)))));
        } catch (Exception ex) {
            log.warn("Delete document chunks from Elasticsearch failed, documentId={}", documentId, ex);
        }
    }

    private void validateEmbedding(List<Double> embedding) {
        if (embedding == null || embedding.size() != properties.getVectorDimensions()) {
            int actual = embedding == null ? 0 : embedding.size();
            throw new IllegalArgumentException("Embedding dimension mismatch, expected="
                    + properties.getVectorDimensions() + ", actual=" + actual);
        }
    }
}
