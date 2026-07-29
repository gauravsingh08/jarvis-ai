package com.gaurav.jarvis.service.rag;

import java.util.List;

public record RetrievalResult(
        List<RetrievedChunk> chunks,
        String embeddingModel,
        int topK,
        double minSimilarity,
        long embeddingTimeMs,
        long databaseSearchTimeMs,
        int contextCharsUsed
) {}
