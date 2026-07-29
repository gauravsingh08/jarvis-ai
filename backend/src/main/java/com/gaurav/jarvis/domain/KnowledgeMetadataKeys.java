package com.gaurav.jarvis.domain;

/**
 * Canonical metadata keys stored on knowledge-base vector chunks.
 */
public final class KnowledgeMetadataKeys {

    public static final String KNOWLEDGE_DOCUMENT_ID = "knowledgeDocumentId";
    public static final String DOCUMENT_NAME = "documentName";
    public static final String PAGE_NUMBER = "pageNumber";
    public static final String CHUNK_NUMBER = "chunkNumber";
    public static final String CHAR_COUNT = "charCount";
    public static final String SOURCE = "source";
    public static final String SOURCE_VALUE = "knowledge";

    private KnowledgeMetadataKeys() {
    }
}
