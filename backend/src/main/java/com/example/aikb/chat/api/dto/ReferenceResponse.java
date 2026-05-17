package com.example.aikb.chat.api.dto;

import com.example.aikb.infrastructure.search.ChunkSearchResult;

public class ReferenceResponse {

    private Long documentId;
    private String documentName;
    private Long chunkId;
    private Integer chunkIndex;
    private Double score;
    private String preview;

    public static ReferenceResponse from(ChunkSearchResult result) {
        ReferenceResponse response = new ReferenceResponse();
        response.setDocumentId(result.getDocumentId());
        response.setDocumentName(result.getDocumentName());
        response.setChunkId(result.getChunkId());
        response.setChunkIndex(result.getChunkIndex());
        response.setScore(result.getScore());
        response.setPreview(preview(result.getContent()));
        return response;
    }

    private static String preview(String content) {
        if (content == null) {
            return null;
        }
        String normalized = content.replaceAll("\\s+", " ").trim();
        return normalized.length() <= 240 ? normalized : normalized.substring(0, 240);
    }

    public Long getDocumentId() { return documentId; }
    public void setDocumentId(Long documentId) { this.documentId = documentId; }
    public String getDocumentName() { return documentName; }
    public void setDocumentName(String documentName) { this.documentName = documentName; }
    public Long getChunkId() { return chunkId; }
    public void setChunkId(Long chunkId) { this.chunkId = chunkId; }
    public Integer getChunkIndex() { return chunkIndex; }
    public void setChunkIndex(Integer chunkIndex) { this.chunkIndex = chunkIndex; }
    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }
    public String getPreview() { return preview; }
    public void setPreview(String preview) { this.preview = preview; }
}
