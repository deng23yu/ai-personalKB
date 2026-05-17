package com.example.aikb.chat.api.dto;

import com.example.aikb.chat.domain.ChatMessage;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

public class ChatMessageResponse {

    private Long id;
    private String role;
    private String content;
    private List<ReferenceResponse> references;
    private Integer totalTokens;
    private Integer latencyMs;
    private LocalDateTime createdAt;

    public static ChatMessageResponse from(ChatMessage message, ObjectMapper objectMapper) {
        ChatMessageResponse response = new ChatMessageResponse();
        response.setId(message.getId());
        response.setRole(message.getRole());
        response.setContent(message.getContent());
        response.setReferences(parseReferences(message.getReferencesJson(), objectMapper));
        response.setTotalTokens(message.getTotalTokens());
        response.setLatencyMs(message.getLatencyMs());
        response.setCreatedAt(message.getCreatedAt());
        return response;
    }

    private static List<ReferenceResponse> parseReferences(String referencesJson, ObjectMapper objectMapper) {
        if (referencesJson == null || referencesJson.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(referencesJson, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return Collections.emptyList();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public List<ReferenceResponse> getReferences() { return references; }
    public void setReferences(List<ReferenceResponse> references) { this.references = references; }
    public Integer getTotalTokens() { return totalTokens; }
    public void setTotalTokens(Integer totalTokens) { this.totalTokens = totalTokens; }
    public Integer getLatencyMs() { return latencyMs; }
    public void setLatencyMs(Integer latencyMs) { this.latencyMs = latencyMs; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
