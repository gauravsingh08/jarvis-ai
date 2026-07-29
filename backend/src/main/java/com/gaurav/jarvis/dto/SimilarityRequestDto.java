package com.gaurav.jarvis.dto;

import jakarta.validation.constraints.NotBlank;

public record SimilarityRequestDto(
        @NotBlank(message = "textA must not be blank")
        String textA,
        @NotBlank(message = "textB must not be blank")
        String textB,
        String model
) {
}
