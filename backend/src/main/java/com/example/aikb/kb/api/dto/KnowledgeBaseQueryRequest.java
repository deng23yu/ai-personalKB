package com.example.aikb.kb.api.dto;

import com.example.aikb.common.api.PageRequest;
import jakarta.validation.constraints.Size;

public class KnowledgeBaseQueryRequest extends PageRequest {

    @Size(max = 128)
    private String keyword;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }
}
