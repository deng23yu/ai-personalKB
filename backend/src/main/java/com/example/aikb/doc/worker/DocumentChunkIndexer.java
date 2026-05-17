package com.example.aikb.doc.worker;

import com.example.aikb.doc.domain.DocumentChunk;
import com.example.aikb.doc.domain.KnowledgeDocument;
import java.io.IOException;
import java.util.List;

public interface DocumentChunkIndexer {

    void index(KnowledgeDocument document, DocumentChunk chunk, String content, List<Double> embedding)
            throws IOException;

    void deleteByDocumentId(Long documentId);
}
