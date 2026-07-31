package com.gaurav.jarvis.advancededitor.models;

/**
 * Port for a swappable local AI model implementation.
 */
public interface ModelAdapter {

    ModelCapability capability();

    String modelId();

    boolean isAvailable();

    ModelResponse run(ModelRequest request);
}
