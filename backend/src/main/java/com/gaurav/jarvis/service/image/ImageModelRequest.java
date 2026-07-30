package com.gaurav.jarvis.service.image;

public record ImageModelRequest(
        String prompt,
        String negativePrompt,
        String model,
        int width,
        int height,
        int steps,
        double cfgScale,
        long seed,
        /** 1.0 = text-to-image; ~0.4-0.75 typical for image-to-image. */
        double denoise
) {
}
