package com.gaurav.jarvis.advancededitor.domain;

import java.util.Collections;
import java.util.Map;

public record StageDefinition(
        int index,
        StageKind kind,
        String label,
        String preferredModelId,
        Map<String, Object> params
) {
    public StageDefinition {
        params = params == null ? Map.of() : Collections.unmodifiableMap(params);
    }
}
