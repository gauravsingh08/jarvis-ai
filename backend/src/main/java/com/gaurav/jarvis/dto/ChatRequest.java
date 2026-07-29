package com.gaurav.jarvis.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Incoming chat message from the React frontend.
 * conversationId ties the turn to in-memory conversation history.
 * model / temperature remain optional per-request overrides.
 * regenerate=true reuses the last user turn (drops the previous assistant reply).
 */
public record ChatRequest(
        @NotBlank(message = "Message must not be blank")
        String message,
        @NotBlank(message = "conversationId must not be blank")
        String conversationId,
        String model,
        Double temperature,
        Boolean regenerate
) {
    public boolean isRegenerate() {
        return Boolean.TRUE.equals(regenerate);
    }
}
