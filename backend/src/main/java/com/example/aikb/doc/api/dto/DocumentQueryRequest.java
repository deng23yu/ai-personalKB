package com.example.aikb.doc.api.dto;

import com.example.aikb.common.api.PageRequest;
import jakarta.validation.constraints.Size;

public class DocumentQueryRequest extends PageRequest {

    @Size(max = 32)
    private String status;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
