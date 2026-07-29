package com.gaurav.jarvis.domain;

/**
 * Roles that participate in a conversation turn.
 * SYSTEM is reserved for future summarization / instructions.
 */
public enum MessageRole {
    SYSTEM,
    USER,
    ASSISTANT
}
