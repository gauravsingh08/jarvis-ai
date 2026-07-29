package com.gaurav.jarvis.domain;

import java.time.Instant;

/**
 * One immutable turn in a conversation.
 * Immutable so concurrent readers never see a half-written message.
 */
public record ConversationMessage(
        MessageRole role,
        String content,
        Instant createdAt
) {
    public static ConversationMessage of(MessageRole role, String content) {
        return new ConversationMessage(role, content, Instant.now());
    }
}
