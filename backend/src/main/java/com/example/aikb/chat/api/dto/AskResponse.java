package com.example.aikb.chat.api.dto;

import java.util.List;

public class AskResponse {

    private Long sessionId;
    private Long userMessageId;
    private Long assistantMessageId;
    private String answer;
    private List<ReferenceResponse> references;
    private TokenUsageResponse usage;
    private Integer latencyMs;
    private Boolean cached;

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public Long getUserMessageId() { return userMessageId; }
    public void setUserMessageId(Long userMessageId) { this.userMessageId = userMessageId; }
    public Long getAssistantMessageId() { return assistantMessageId; }
    public void setAssistantMessageId(Long assistantMessageId) { this.assistantMessageId = assistantMessageId; }
    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
    public List<ReferenceResponse> getReferences() { return references; }
    public void setReferences(List<ReferenceResponse> references) { this.references = references; }
    public TokenUsageResponse getUsage() { return usage; }
    public void setUsage(TokenUsageResponse usage) { this.usage = usage; }
    public Integer getLatencyMs() { return latencyMs; }
    public void setLatencyMs(Integer latencyMs) { this.latencyMs = latencyMs; }
    public Boolean getCached() { return cached; }
    public void setCached(Boolean cached) { this.cached = cached; }
}
