package com.example.aikb.admin.api.dto;

import com.example.aikb.admin.domain.AiCallLog;
import java.time.LocalDateTime;

public class AdminAiLogResponse {

    private Long id;
    private String eventId;
    private Long userId;
    private Long knowledgeBaseId;
    private Long sessionId;
    private Long messageId;
    private String callType;
    private String provider;
    private String modelName;
    private Integer promptTokens;
    private Integer completionTokens;
    private Integer totalTokens;
    private Integer latencyMs;
    private Boolean success;
    private String errorCode;
    private String errorMessage;
    private LocalDateTime createdAt;

    public static AdminAiLogResponse from(AiCallLog log) {
        AdminAiLogResponse response = new AdminAiLogResponse();
        response.setId(log.getId());
        response.setEventId(log.getEventId());
        response.setUserId(log.getUserId());
        response.setKnowledgeBaseId(log.getKnowledgeBaseId());
        response.setSessionId(log.getSessionId());
        response.setMessageId(log.getMessageId());
        response.setCallType(log.getCallType());
        response.setProvider(log.getProvider());
        response.setModelName(log.getModelName());
        response.setPromptTokens(log.getPromptTokens());
        response.setCompletionTokens(log.getCompletionTokens());
        response.setTotalTokens(log.getTotalTokens());
        response.setLatencyMs(log.getLatencyMs());
        response.setSuccess(log.getSuccess() != null && log.getSuccess() == 1);
        response.setErrorCode(log.getErrorCode());
        response.setErrorMessage(log.getErrorMessage());
        response.setCreatedAt(log.getCreatedAt());
        return response;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getKnowledgeBaseId() { return knowledgeBaseId; }
    public void setKnowledgeBaseId(Long knowledgeBaseId) { this.knowledgeBaseId = knowledgeBaseId; }
    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }
    public String getCallType() { return callType; }
    public void setCallType(String callType) { this.callType = callType; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public Integer getPromptTokens() { return promptTokens; }
    public void setPromptTokens(Integer promptTokens) { this.promptTokens = promptTokens; }
    public Integer getCompletionTokens() { return completionTokens; }
    public void setCompletionTokens(Integer completionTokens) { this.completionTokens = completionTokens; }
    public Integer getTotalTokens() { return totalTokens; }
    public void setTotalTokens(Integer totalTokens) { this.totalTokens = totalTokens; }
    public Integer getLatencyMs() { return latencyMs; }
    public void setLatencyMs(Integer latencyMs) { this.latencyMs = latencyMs; }
    public Boolean getSuccess() { return success; }
    public void setSuccess(Boolean success) { this.success = success; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
