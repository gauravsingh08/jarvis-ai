package com.gaurav.jarvis.service.image;

public record ImageModelRequest(
        String prompt,
        String negativePrompt,
        String model,
        int width,
        int height,
        int steps,
        double cfgScale,
        long seed
) {
}
