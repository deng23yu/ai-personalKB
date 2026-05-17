package com.example.aikb.chat.api.dto;

import com.example.aikb.common.api.PageRequest;

public class ChatQueryRequest extends PageRequest {

    private Long knowledgeBaseId;

    public Long getKnowledgeBaseId() { return knowledgeBaseId; }
    public void setKnowledgeBaseId(Long knowledgeBaseId) { this.knowledgeBaseId = knowledgeBaseId; }
}
