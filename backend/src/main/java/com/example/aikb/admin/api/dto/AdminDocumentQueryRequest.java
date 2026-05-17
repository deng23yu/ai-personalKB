package com.example.aikb.admin.api.dto;

import com.example.aikb.common.api.PageRequest;
import jakarta.validation.constraints.Size;

public class AdminDocumentQueryRequest extends PageRequest {

    private Long userId;
    private Long knowledgeBaseId;

    @Size(max = 32)
    private String status;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getKnowledgeBaseId() { return knowledgeBaseId; }
    public void setKnowledgeBaseId(Long knowledgeBaseId) { this.knowledgeBaseId = knowledgeBaseId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
