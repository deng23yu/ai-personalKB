package com.example.aikb.admin.api.dto;

import com.example.aikb.job.domain.UserDailyUsage;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class AdminUsageResponse {

    private Long id;
    private Long userId;
    private LocalDate statDate;
    private Integer uploadCount;
    private Integer questionCount;
    private Long promptTokens;
    private Long completionTokens;
    private Long totalTokens;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static AdminUsageResponse from(UserDailyUsage usage) {
        AdminUsageResponse response = new AdminUsageResponse();
        response.setId(usage.getId());
        response.setUserId(usage.getUserId());
        response.setStatDate(usage.getStatDate());
        response.setUploadCount(usage.getUploadCount());
        response.setQuestionCount(usage.getQuestionCount());
        response.setPromptTokens(usage.getPromptTokens());
        response.setCompletionTokens(usage.getCompletionTokens());
        response.setTotalTokens(usage.getTotalTokens());
        response.setCreatedAt(usage.getCreatedAt());
        response.setUpdatedAt(usage.getUpdatedAt());
        return response;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public LocalDate getStatDate() { return statDate; }
    public void setStatDate(LocalDate statDate) { this.statDate = statDate; }
    public Integer getUploadCount() { return uploadCount; }
    public void setUploadCount(Integer uploadCount) { this.uploadCount = uploadCount; }
    public Integer getQuestionCount() { return questionCount; }
    public void setQuestionCount(Integer questionCount) { this.questionCount = questionCount; }
    public Long getPromptTokens() { return promptTokens; }
    public void setPromptTokens(Long promptTokens) { this.promptTokens = promptTokens; }
    public Long getCompletionTokens() { return completionTokens; }
    public void setCompletionTokens(Long completionTokens) { this.completionTokens = completionTokens; }
    public Long getTotalTokens() { return totalTokens; }
    public void setTotalTokens(Long totalTokens) { this.totalTokens = totalTokens; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
