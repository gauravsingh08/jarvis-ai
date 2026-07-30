package com.gaurav.jarvis.service.image;

/**
 * Pluggable local image model client (ComfyUI, Automatic1111, future backends).
 */
public interface ImageModelClient {

    String providerId();

    boolean isAvailable();

    ImageModelResult generate(ImageModelRequest request);

    ImageModelResult edit(ImageModelRequest request, byte[] sourceImageBytes, String sourceContentType);
}
