package com.example.aikb.infrastructure.search;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.elasticsearch")
public class AppElasticsearchProperties {

    private String host = "http://localhost:9200";
    private String chunkIndexName = "kb_document_chunk_v1";
    private int vectorDimensions = 16;
    private boolean autoCreateIndex = true;
    private boolean recreateIndexOnDimensionMismatch = false;
    private boolean hybridSearchEnabled = true;
    private double bm25Weight = 1.0d;
    private double vectorWeight = 1.0d;

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public String getChunkIndexName() {
        return chunkIndexName;
    }

    public void setChunkIndexName(String chunkIndexName) {
        this.chunkIndexName = chunkIndexName;
    }

    public int getVectorDimensions() {
        return vectorDimensions;
    }

    public void setVectorDimensions(int vectorDimensions) {
        this.vectorDimensions = vectorDimensions;
    }

    public boolean isAutoCreateIndex() {
        return autoCreateIndex;
    }

    public void setAutoCreateIndex(boolean autoCreateIndex) {
        this.autoCreateIndex = autoCreateIndex;
    }

    public boolean isRecreateIndexOnDimensionMismatch() {
        return recreateIndexOnDimensionMismatch;
    }

    public void setRecreateIndexOnDimensionMismatch(boolean recreateIndexOnDimensionMismatch) {
        this.recreateIndexOnDimensionMismatch = recreateIndexOnDimensionMismatch;
    }

    public boolean isHybridSearchEnabled() {
        return hybridSearchEnabled;
    }

    public void setHybridSearchEnabled(boolean hybridSearchEnabled) {
        this.hybridSearchEnabled = hybridSearchEnabled;
    }

    public double getBm25Weight() {
        return bm25Weight;
    }

    public void setBm25Weight(double bm25Weight) {
        this.bm25Weight = bm25Weight;
    }

    public double getVectorWeight() {
        return vectorWeight;
    }

    public void setVectorWeight(double vectorWeight) {
        this.vectorWeight = vectorWeight;
    }
}
