package com.gaurav.jarvis.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public class VectorRecordResponse {

    private UUID id;
    private String documentId;
    private String chunkId;
    private String content;
    private Map<String, Object> metadata;
    private String embeddingModel;
    private int embeddingDimensions;
    private String contentType;
    private Instant createdAt;
    private Instant updatedAt;

    public VectorRecordResponse(
            UUID id,
            String documentId,
            String chunkId,
            String content,
            Map<String, Object> metadata,
            String embeddingModel,
            int embeddingDimensions,
            String contentType,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.documentId = documentId;
        this.chunkId = chunkId;
        this.content = content;
        this.metadata = metadata;
        this.embeddingModel = embeddingModel;
        this.embeddingDimensions = embeddingDimensions;
        this.contentType = contentType;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getDocumentId() {
        return documentId;
    }

    public String getChunkId() {
        return chunkId;
    }

    public String getContent() {
        return content;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public int getEmbeddingDimensions() {
        return embeddingDimensions;
    }

    public String getContentType() {
        return contentType;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
