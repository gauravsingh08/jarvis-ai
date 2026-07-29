package com.gaurav.jarvis.service.memory;

import com.gaurav.jarvis.domain.ConversationMessage;

import java.util.List;
import java.util.Optional;

/**
 * Extension point for future long-conversation summarization.
 * Phase 4 ships a no-op; a later phase can call an LLM to compress older
 * turns into one SYSTEM / summary message before the recent window.
 */
public interface ConversationSummarizer {

    /**
     * @param olderMessages messages that fell outside the active window
     * @return optional summary text to inject as conversation context
     */
    Optional<String> summarize(List<ConversationMessage> olderMessages);
}
