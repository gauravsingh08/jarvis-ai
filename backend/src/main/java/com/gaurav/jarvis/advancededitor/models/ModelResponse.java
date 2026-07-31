package com.gaurav.jarvis.advancededitor.models;

import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;

public record ModelResponse(
        Path outputImage,
        Path outputMaskOrNull,
        Map<String, Object> meta
) {
    public ModelResponse {
        meta = meta == null ? Map.of() : Collections.unmodifiableMap(meta);
    }

    public static ModelResponse imageOnly(Path outputImage) {
        return new ModelResponse(outputImage, null, Map.of());
    }
}
