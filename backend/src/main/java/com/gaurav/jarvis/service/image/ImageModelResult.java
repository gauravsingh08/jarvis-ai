package com.gaurav.jarvis.service.image;

import java.util.Map;

public record ImageModelResult(
        byte[] imageBytes,
        String contentType,
        String provider,
        Map<String, Object> meta
) {
}
