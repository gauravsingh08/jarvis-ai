package com.gaurav.jarvis.advancededitor.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record EditJobDto(
        String id,
        String status,
        String prompt,
        String intent,
        String targetSlot,
        int progressPercent,
        int currentStageIndex,
        int totalStages,
        String currentStageKind,
        String errorMessage,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        String inputUrl,
        String outputUrl,
        List<StageLogDto> logs,
        Map<String, Object> sdxlOptions
) {
}
