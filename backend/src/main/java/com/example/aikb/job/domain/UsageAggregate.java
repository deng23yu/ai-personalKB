package com.example.aikb.job.domain;

public class UsageAggregate {

    private Long userId;
    private Long uploadCount;
    private Long questionCount;
    private Long promptTokens;
    private Long completionTokens;
    private Long totalTokens;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getUploadCount() { return uploadCount; }
    public void setUploadCount(Long uploadCount) { this.uploadCount = uploadCount; }
    public Long getQuestionCount() { return questionCount; }
    public void setQuestionCount(Long questionCount) { this.questionCount = questionCount; }
    public Long getPromptTokens() { return promptTokens; }
    public void setPromptTokens(Long promptTokens) { this.promptTokens = promptTokens; }
    public Long getCompletionTokens() { return completionTokens; }
    public void setCompletionTokens(Long completionTokens) { this.completionTokens = completionTokens; }
    public Long getTotalTokens() { return totalTokens; }
    public void setTotalTokens(Long totalTokens) { this.totalTokens = totalTokens; }
}
