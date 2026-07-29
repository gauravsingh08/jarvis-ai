package com.gaurav.jarvis.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jarvis.embeddings")
public class EmbeddingProperties {

    /**
     * Default Ollama embedding model when the client omits "model".
     */
    private String defaultModel = "nomic-embed-text";

    public String getDefaultModel() {
        return defaultModel;
    }

    public void setDefaultModel(String defaultModel) {
        this.defaultModel = defaultModel;
    }
}
