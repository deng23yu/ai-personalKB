package com.example.aikb.admin.api.dto;

import com.example.aikb.doc.domain.DocProcessTaskLog;
import java.time.LocalDateTime;

public class AdminDocTaskResponse {

    private Long id;
    private String eventId;
    private Long userId;
    private Long knowledgeBaseId;
    private Long documentId;
    private String taskType;
    private String status;
    private Integer retryCount;
    private String errorMessage;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static AdminDocTaskResponse from(DocProcessTaskLog taskLog) {
        AdminDocTaskResponse response = new AdminDocTaskResponse();
        response.setId(taskLog.getId());
        response.setEventId(taskLog.getEventId());
        response.setUserId(taskLog.getUserId());
        response.setKnowledgeBaseId(taskLog.getKnowledgeBaseId());
        response.setDocumentId(taskLog.getDocumentId());
        response.setTaskType(taskLog.getTaskType());
        response.setStatus(taskLog.getStatus());
        response.setRetryCount(taskLog.getRetryCount());
        response.setErrorMessage(taskLog.getErrorMessage());
        response.setStartedAt(taskLog.getStartedAt());
        response.setFinishedAt(taskLog.getFinishedAt());
        response.setCreatedAt(taskLog.getCreatedAt());
        response.setUpdatedAt(taskLog.getUpdatedAt());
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
    public Long getDocumentId() { return documentId; }
    public void setDocumentId(Long documentId) { this.documentId = documentId; }
    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getRetryCount() { return retryCount; }
    public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getFinishedAt() { return finishedAt; }
    public void setFinishedAt(LocalDateTime finishedAt) { this.finishedAt = finishedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
