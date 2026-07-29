package com.gaurav.jarvis.service.memory;

import com.gaurav.jarvis.domain.ConversationMessage;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Phase 4 placeholder — never summarizes.
 * Swap this bean for an LLM-backed implementation when we add Phase 5+ memory.
 */
@Component
public class NoOpConversationSummarizer implements ConversationSummarizer {

    @Override
    public Optional<String> summarize(List<ConversationMessage> olderMessages) {
        return Optional.empty();
    }
}
