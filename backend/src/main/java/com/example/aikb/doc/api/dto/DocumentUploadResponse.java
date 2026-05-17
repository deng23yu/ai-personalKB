package com.example.aikb.doc.api.dto;

public class DocumentUploadResponse {

    private Long documentId;
    private String filename;
    private String fileExt;
    private Long fileSize;
    private String status;
    private String message;

    public DocumentUploadResponse() {
    }

    public DocumentUploadResponse(Long documentId, String filename, String fileExt, Long fileSize,
            String status, String message) {
        this.documentId = documentId;
        this.filename = filename;
        this.fileExt = fileExt;
        this.fileSize = fileSize;
        this.status = status;
        this.message = message;
    }

    public Long getDocumentId() {
        return documentId;
    }

    public void setDocumentId(Long documentId) {
        this.documentId = documentId;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public String getFileExt() {
        return fileExt;
    }

    public void setFileExt(String fileExt) {
        this.fileExt = fileExt;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
