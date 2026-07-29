package com.gaurav.jarvis.dto;

import java.time.Instant;

public record ConversationSummaryDto(
        String id,
        String title,
        Instant createdAt,
        Instant updatedAt,
        String selectedModel,
        Double temperature,
        String status
) {
}
