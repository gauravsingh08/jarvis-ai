package com.gaurav.jarvis.dto;

import java.util.List;

public record EmbeddingResponseDto(
        String model,
        int dimensions,
        List<Double> vector,
        long executionTimeMs,
        long responseSizeBytes
) {
}
