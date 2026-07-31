package com.gaurav.jarvis.advancededitor.models;

import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;

public record ModelRequest(
        Path image,
        Path maskOrNull,
        String prompt,
        Map<String, Object> params
) {
    public ModelRequest {
        params = params == null ? Map.of() : Collections.unmodifiableMap(params);
    }
}
