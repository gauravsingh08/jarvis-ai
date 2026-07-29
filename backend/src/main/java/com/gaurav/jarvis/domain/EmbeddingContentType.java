package com.gaurav.jarvis.domain;

/**
 * Content modality for a stored embedding.
 * VectorStoreService stays modality-agnostic — Phase 8+ readers produce these values.
 */
public enum EmbeddingContentType {
    TEXT,
    PDF,
    WORD,
    IMAGE,
    AUDIO,
    VIDEO
}
