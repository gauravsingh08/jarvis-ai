package com.gaurav.jarvis.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Tunable conversation-memory limits.
 * Context windows are finite — these caps keep prompts inside the model's budget.
 */
@ConfigurationProperties(prefix = "jarvis.memory")
public class MemoryProperties {

    /**
     * Hard cap on how many recent messages are sent to the model.
     */
    private int maxMessages = 20;

    /**
     * Soft cap using a char/4 token estimate (common heuristic without a tokenizer).
     * When exceeded, older messages are dropped first (after maxMessages trim).
     */
    private int maxEstimatedTokens = 8000;

    public int getMaxMessages() {
        return maxMessages;
    }

    public void setMaxMessages(int maxMessages) {
        this.maxMessages = maxMessages;
    }

    public int getMaxEstimatedTokens() {
        return maxEstimatedTokens;
    }

    public void setMaxEstimatedTokens(int maxEstimatedTokens) {
        this.maxEstimatedTokens = maxEstimatedTokens;
    }
}
