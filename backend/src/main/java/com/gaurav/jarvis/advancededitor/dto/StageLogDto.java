package com.gaurav.jarvis.advancededitor.dto;

import java.time.Instant;

public record StageLogDto(
        int stageIndex,
        String stageKind,
        String label,
        String status,
        String message,
        String artifactUrl,
        Instant createdAt
) {
}
