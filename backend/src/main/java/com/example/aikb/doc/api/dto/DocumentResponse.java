package com.example.aikb.doc.api.dto;

import com.example.aikb.doc.domain.KnowledgeDocument;
import java.time.LocalDateTime;

public class DocumentResponse {

    private Long id;
    private Long knowledgeBaseId;
    private String filename;
    private String fileExt;
    private String mimeType;
    private Long fileSize;
    private String status;
    private Integer chunkCount;
    private Integer retryCount;
    private String lastError;
    private LocalDateTime indexedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static DocumentResponse from(KnowledgeDocument document) {
        DocumentResponse response = new DocumentResponse();
        response.setId(document.getId());
        response.setKnowledgeBaseId(document.getKnowledgeBaseId());
        response.setFilename(document.getFilename());
        response.setFileExt(document.getFileExt());
        response.setMimeType(document.getMimeType());
        response.setFileSize(document.getFileSize());
        response.setStatus(document.getStatus());
        response.setChunkCount(document.getChunkCount());
        response.setRetryCount(document.getRetryCount());
        response.setLastError(document.getLastError());
        response.setIndexedAt(document.getIndexedAt());
        response.setCreatedAt(document.getCreatedAt());
        response.setUpdatedAt(document.getUpdatedAt());
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getKnowledgeBaseId() {
        return knowledgeBaseId;
    }

    public void setKnowledgeBaseId(Long knowledgeBaseId) {
        this.knowledgeBaseId = knowledgeBaseId;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public String getFileExt() {
        return fileExt;
    }

    public void setFileExt(String fileExt) {
        this.fileExt = fileExt;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getChunkCount() {
        return chunkCount;
    }

    public void setChunkCount(Integer chunkCount) {
        this.chunkCount = chunkCount;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }

    public LocalDateTime getIndexedAt() {
        return indexedAt;
    }

    public void setIndexedAt(LocalDateTime indexedAt) {
        this.indexedAt = indexedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
