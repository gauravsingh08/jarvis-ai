package com.gaurav.jarvis.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request to embed a single piece of text.
 * model is optional — falls back to jarvis.embeddings.default-model.
 */
public record EmbeddingRequestDto(
        @NotBlank(message = "Text must not be blank")
        String text,
        String model
) {
}
