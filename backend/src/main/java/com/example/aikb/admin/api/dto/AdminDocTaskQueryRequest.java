package com.example.aikb.admin.api.dto;

import com.example.aikb.common.api.PageRequest;
import jakarta.validation.constraints.Size;

public class AdminDocTaskQueryRequest extends PageRequest {

    private Long userId;
    private Long knowledgeBaseId;
    private Long documentId;

    @Size(max = 32)
    private String status;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getKnowledgeBaseId() { return knowledgeBaseId; }
    public void setKnowledgeBaseId(Long knowledgeBaseId) { this.knowledgeBaseId = knowledgeBaseId; }
    public Long getDocumentId() { return documentId; }
    public void setDocumentId(Long documentId) { this.documentId = documentId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
