package com.gaurav.jarvis.dto;

import java.time.Instant;

public class KnowledgeStatsDto {
    private long totalDocuments;
    private long totalChunks;
    private long totalEmbeddings;
    private Double averageChunkSize;
    private String embeddingModel;
    private String vectorDatabase = "PostgreSQL + pgvector";
    private Instant lastIndexedAt;
    private Instant lastUploadAt;

    public long getTotalDocuments() { return totalDocuments; }
    public void setTotalDocuments(long totalDocuments) { this.totalDocuments = totalDocuments; }
    public long getTotalChunks() { return totalChunks; }
    public void setTotalChunks(long totalChunks) { this.totalChunks = totalChunks; }
    public long getTotalEmbeddings() { return totalEmbeddings; }
    public void setTotalEmbeddings(long totalEmbeddings) { this.totalEmbeddings = totalEmbeddings; }
    public Double getAverageChunkSize() { return averageChunkSize; }
    public void setAverageChunkSize(Double averageChunkSize) { this.averageChunkSize = averageChunkSize; }
    public String getEmbeddingModel() { return embeddingModel; }
    public void setEmbeddingModel(String embeddingModel) { this.embeddingModel = embeddingModel; }
    public String getVectorDatabase() { return vectorDatabase; }
    public void setVectorDatabase(String vectorDatabase) { this.vectorDatabase = vectorDatabase; }
    public Instant getLastIndexedAt() { return lastIndexedAt; }
    public void setLastIndexedAt(Instant lastIndexedAt) { this.lastIndexedAt = lastIndexedAt; }
    public Instant getLastUploadAt() { return lastUploadAt; }
    public void setLastUploadAt(Instant lastUploadAt) { this.lastUploadAt = lastUploadAt; }
}
