package com.example.aikb.admin.api.dto;

public class AdminSearchIndexRebuildResponse {

    private String indexName;
    private Integer vectorDimensions;
    private Integer submittedDocuments;

    public AdminSearchIndexRebuildResponse() {
    }

    public AdminSearchIndexRebuildResponse(String indexName, Integer vectorDimensions, Integer submittedDocuments) {
        this.indexName = indexName;
        this.vectorDimensions = vectorDimensions;
        this.submittedDocuments = submittedDocuments;
    }

    public String getIndexName() { return indexName; }
    public void setIndexName(String indexName) { this.indexName = indexName; }
    public Integer getVectorDimensions() { return vectorDimensions; }
    public void setVectorDimensions(Integer vectorDimensions) { this.vectorDimensions = vectorDimensions; }
    public Integer getSubmittedDocuments() { return submittedDocuments; }
    public void setSubmittedDocuments(Integer submittedDocuments) { this.submittedDocuments = submittedDocuments; }
}
