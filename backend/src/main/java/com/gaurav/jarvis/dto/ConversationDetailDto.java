package com.gaurav.jarvis.dto;

import java.time.Instant;
import java.util.List;

public record ConversationDetailDto(
        String id,
        String title,
        Instant createdAt,
        Instant updatedAt,
        String selectedModel,
        Double temperature,
        String status,
        List<MessageDto> messages
) {
}
