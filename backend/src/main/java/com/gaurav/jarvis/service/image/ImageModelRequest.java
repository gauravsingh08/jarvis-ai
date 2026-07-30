package com.gaurav.jarvis.service.image;

import java.util.List;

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
        double denoise,
        /** Ordered LoRA stack (empty = base checkpoint only). */
        List<LoraRef> loras
) {
    public record LoraRef(String name, double strength) {
    }
}
