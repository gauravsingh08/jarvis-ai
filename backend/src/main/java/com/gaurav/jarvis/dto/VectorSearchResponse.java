package com.gaurav.jarvis.dto;

import java.util.List;
import java.util.Map;

public class VectorSearchResponse {

    private final String query;
    private final String embeddingModel;
    private final int topK;
    private final double minSimilarity;
    private final int returnedChunks;
    private final long embeddingTimeMs;
    private final long databaseSearchTimeMs;
    private final long totalRequestTimeMs;
    private final List<Hit> results;

    public VectorSearchResponse(
            String query,
            String embeddingModel,
            int topK,
            double minSimilarity,
            int returnedChunks,
            long embeddingTimeMs,
            long databaseSearchTimeMs,
            long totalRequestTimeMs,
            List<Hit> results
    ) {
        this.query = query;
        this.embeddingModel = embeddingModel;
        this.topK = topK;
        this.minSimilarity = minSimilarity;
        this.returnedChunks = returnedChunks;
        this.embeddingTimeMs = embeddingTimeMs;
        this.databaseSearchTimeMs = databaseSearchTimeMs;
        this.totalRequestTimeMs = totalRequestTimeMs;
        this.results = results;
    }

    public String getQuery() {
        return query;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public int getTopK() {
        return topK;
    }

    public double getMinSimilarity() {
        return minSimilarity;
    }

    public int getReturnedChunks() {
        return returnedChunks;
    }

    public long getEmbeddingTimeMs() {
        return embeddingTimeMs;
    }

    public long getDatabaseSearchTimeMs() {
        return databaseSearchTimeMs;
    }

    public long getTotalRequestTimeMs() {
        return totalRequestTimeMs;
    }

    /** Alias for UI / Feature 6 "Execution Time". */
    public long getExecutionTimeMs() {
        return totalRequestTimeMs;
    }

    public List<Hit> getResults() {
        return results;
    }

    public static class Hit {
        private final String id;
        private final String documentId;
        private final String chunkId;
        private final String content;
        private final double similarity;
        private final double similarityPercent;
        private final Map<String, Object> metadata;
        private final String embeddingModel;

        public Hit(
                String id,
                String documentId,
                String chunkId,
                String content,
                double similarity,
                double similarityPercent,
                Map<String, Object> metadata,
                String embeddingModel
        ) {
            this.id = id;
            this.documentId = documentId;
            this.chunkId = chunkId;
            this.content = content;
            this.similarity = similarity;
            this.similarityPercent = similarityPercent;
            this.metadata = metadata;
            this.embeddingModel = embeddingModel;
        }

        public String getId() {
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

        public double getSimilarity() {
            return similarity;
        }

        public double getSimilarityPercent() {
            return similarityPercent;
        }

        public Map<String, Object> getMetadata() {
            return metadata;
        }

        public String getEmbeddingModel() {
            return embeddingModel;
        }
    }
}
