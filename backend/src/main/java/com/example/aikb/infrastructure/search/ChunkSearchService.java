package com.example.aikb.infrastructure.search;

import java.util.List;

public interface ChunkSearchService {

    List<ChunkSearchResult> search(long userId, long knowledgeBaseId, List<Double> queryVector, int topK);

    List<ChunkSearchResult> searchText(long userId, long knowledgeBaseId, String queryText, int topK);

    List<ChunkSearchResult> searchHybrid(long userId, long knowledgeBaseId, String queryText,
            List<Double> queryVector, int topK);
}
