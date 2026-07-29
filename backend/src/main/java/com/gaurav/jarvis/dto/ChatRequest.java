package com.gaurav.jarvis.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Incoming chat message from the React frontend.
 */
public record ChatRequest(
        @NotBlank(message = "Message must not be blank")
        String message
) {
}
