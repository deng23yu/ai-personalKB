package com.example.aikb.common.exception;

public enum ErrorCode {

    SUCCESS(0, "success"),
    BAD_REQUEST(40000, "Bad request"),
    UNAUTHORIZED(40001, "Unauthorized"),
    FORBIDDEN(40003, "Forbidden"),
    NOT_FOUND(40004, "Resource not found"),
    CONFLICT(40009, "Resource state conflict"),
    TOO_MANY_REQUESTS(40029, "Too many requests"),
    INTERNAL_ERROR(50000, "Internal server error"),
    AI_CALL_FAILED(50010, "AI service call failed"),
    DOCUMENT_PROCESS_FAILED(50020, "Document processing failed"),
    SEARCH_UNAVAILABLE(50030, "Search service unavailable");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
