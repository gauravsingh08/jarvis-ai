package com.gaurav.jarvis.persistence.vector;

import com.gaurav.jarvis.domain.EmbeddingContentType;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Domain entity for a stored embedding chunk in PostgreSQL + pgvector.
 *
 * Not mapped via JPA onto the MySQL EntityManager — dual-database isolation
 * keeps chat history (MySQL) and vectors (Postgres) independently scalable.
 * Persistence is handled by {@link DocumentEmbeddingRepository} via JDBC.
 *
 * Future modalities (PDF, IMAGE, AUDIO, VIDEO) reuse this shape via contentType + metadata.
 */
public class DocumentEmbedding {

    private UUID id;
    private String documentId;
    private String chunkId;
    private String content;
    private float[] embedding;
    private Map<String, Object> metadata;
    private Instant createdAt;
    private Instant updatedAt;
    private String embeddingModel;
    private int embeddingDimensions;
    private EmbeddingContentType contentType = EmbeddingContentType.TEXT;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public String getChunkId() {
        return chunkId;
    }

    public void setChunkId(String chunkId) {
        this.chunkId = chunkId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public float[] getEmbedding() {
        return embedding;
    }

    public void setEmbedding(float[] embedding) {
        this.embedding = embedding;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public void setEmbeddingModel(String embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public int getEmbeddingDimensions() {
        return embeddingDimensions;
    }

    public void setEmbeddingDimensions(int embeddingDimensions) {
        this.embeddingDimensions = embeddingDimensions;
    }

    public EmbeddingContentType getContentType() {
        return contentType;
    }

    public void setContentType(EmbeddingContentType contentType) {
        this.contentType = contentType;
    }
}
