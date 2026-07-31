package com.gaurav.jarvis.advancededitor.domain;

import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;

public record StageResult(
        Path outputImage,
        Path outputMaskOrNull,
        Map<String, Object> meta,
        String message
) {
    public StageResult {
        meta = meta == null ? Map.of() : Collections.unmodifiableMap(meta);
    }

    public static StageResult of(Path outputImage, String message) {
        return new StageResult(outputImage, null, Map.of(), message);
    }
}
