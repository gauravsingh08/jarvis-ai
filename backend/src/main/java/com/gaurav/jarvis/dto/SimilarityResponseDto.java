package com.gaurav.jarvis.dto;

public record SimilarityResponseDto(
        String model,
        int dimensions,
        double cosineSimilarity,
        double similarityPercent,
        long executionTimeMs
) {
}
