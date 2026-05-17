package com.example.aikb.admin.api.dto;

import com.example.aikb.common.api.PageRequest;

public class AdminAiLogQueryRequest extends PageRequest {

    private Long userId;
    private Long knowledgeBaseId;
    private Boolean success;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getKnowledgeBaseId() { return knowledgeBaseId; }
    public void setKnowledgeBaseId(Long knowledgeBaseId) { this.knowledgeBaseId = knowledgeBaseId; }
    public Boolean getSuccess() { return success; }
    public void setSuccess(Boolean success) { this.success = success; }
}
