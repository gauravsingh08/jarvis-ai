package com.gaurav.jarvis.service.title;

import org.springframework.stereotype.Component;

/**
 * Fast, offline title from the first user message.
 * Example: "How does Spring Boot work?" → "How does Spring Boot work?"
 */
@Component
public class HeuristicConversationTitleGenerator implements ConversationTitleGenerator {

    private static final int MAX_LENGTH = 60;

    @Override
    public String generateFromFirstMessage(String userMessage) {
        if (userMessage == null || userMessage.isBlank()) {
            return "New Chat";
        }

        String cleaned = userMessage
                .replaceAll("\\s+", " ")
                .trim();

        if (cleaned.length() <= MAX_LENGTH) {
            return cleaned;
        }

        String truncated = cleaned.substring(0, MAX_LENGTH).trim();
        int lastSpace = truncated.lastIndexOf(' ');
        if (lastSpace > 20) {
            truncated = truncated.substring(0, lastSpace);
        }
        return truncated + "…";
    }
}
