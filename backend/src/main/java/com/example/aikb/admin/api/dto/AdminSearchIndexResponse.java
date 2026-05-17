package com.example.aikb.admin.api.dto;

import com.example.aikb.infrastructure.search.ElasticsearchIndexManager;

public class AdminSearchIndexResponse {

    private String indexName;
    private Boolean exists;
    private Integer currentVectorDimensions;
    private Integer configuredVectorDimensions;
    private Boolean dimensionMatched;
    private Boolean hybridSearchEnabled;

    public static AdminSearchIndexResponse from(ElasticsearchIndexManager.IndexStatus status) {
        AdminSearchIndexResponse response = new AdminSearchIndexResponse();
        response.setIndexName(status.getIndexName());
        response.setExists(status.isExists());
        response.setCurrentVectorDimensions(status.getCurrentVectorDimensions());
        response.setConfiguredVectorDimensions(status.getConfiguredVectorDimensions());
        response.setDimensionMatched(status.isDimensionMatched());
        response.setHybridSearchEnabled(status.isHybridSearchEnabled());
        return response;
    }

    public String getIndexName() { return indexName; }
    public void setIndexName(String indexName) { this.indexName = indexName; }
    public Boolean getExists() { return exists; }
    public void setExists(Boolean exists) { this.exists = exists; }
    public Integer getCurrentVectorDimensions() { return currentVectorDimensions; }
    public void setCurrentVectorDimensions(Integer currentVectorDimensions) {
        this.currentVectorDimensions = currentVectorDimensions;
    }
    public Integer getConfiguredVectorDimensions() { return configuredVectorDimensions; }
    public void setConfiguredVectorDimensions(Integer configuredVectorDimensions) {
        this.configuredVectorDimensions = configuredVectorDimensions;
    }
    public Boolean getDimensionMatched() { return dimensionMatched; }
    public void setDimensionMatched(Boolean dimensionMatched) { this.dimensionMatched = dimensionMatched; }
    public Boolean getHybridSearchEnabled() { return hybridSearchEnabled; }
    public void setHybridSearchEnabled(Boolean hybridSearchEnabled) { this.hybridSearchEnabled = hybridSearchEnabled; }
}
