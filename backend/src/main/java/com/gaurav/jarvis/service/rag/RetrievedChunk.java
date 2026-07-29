package com.gaurav.jarvis.service.rag;

import java.util.Map;

public record RetrievedChunk(
        String id,
        String documentId,
        String chunkId,
        String content,
        double similarity,
        double similarityPercent,
        Map<String, Object> metadata,
        String embeddingModel,
        String knowledgeDocumentId,
        String documentName,
        Integer pageNumber,
        Integer chunkNumber
) {}
