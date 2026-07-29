package com.gaurav.jarvis.dto;

import java.time.Instant;

public record MessageDto(
        String id,
        String role,
        String content,
        Integer tokenCount,
        Instant createdAt,
        Integer messageOrder
) {
}
