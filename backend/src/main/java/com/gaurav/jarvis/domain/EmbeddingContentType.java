package com.gaurav.jarvis.domain;

/**
 * Content modalities that can be turned into embeddings.
 * Phase 6 implements TEXT only — other types are extension points for later phases
 * (PDF extraction, image/vision embeddings, audio transcription, etc.) without
 * changing EmbeddingService's public API shape.
 */
public enum EmbeddingContentType {
    TEXT,
    PDF,
    IMAGE,
    AUDIO,
    VIDEO
}
