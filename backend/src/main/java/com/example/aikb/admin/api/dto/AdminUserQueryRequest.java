package com.example.aikb.admin.api.dto;

import com.example.aikb.common.api.PageRequest;
import jakarta.validation.constraints.Size;

public class AdminUserQueryRequest extends PageRequest {

    @Size(max = 128)
    private String keyword;

    @Size(max = 32)
    private String status;

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
