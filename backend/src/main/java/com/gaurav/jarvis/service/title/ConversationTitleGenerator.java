package com.gaurav.jarvis.service.title;

/**
 * Extension point for conversation titles.
 * Phase 5: heuristic from first user message.
 * Later: swap in an LLM-backed implementation without changing callers.
 */
public interface ConversationTitleGenerator {

    String generateFromFirstMessage(String userMessage);
}
