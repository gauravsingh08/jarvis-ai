package com.gaurav.jarvis.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Incoming chat message from the React frontend.
 * model and temperature are optional per-request overrides — when omitted,
 * the defaults configured in application.yml are used instead.
 */
public record ChatRequest(
        @NotBlank(message = "Message must not be blank")
        String message,
        String model,
        Double temperature
) {
}
