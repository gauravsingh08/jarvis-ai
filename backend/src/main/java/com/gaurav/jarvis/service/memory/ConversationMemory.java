package com.gaurav.jarvis.service.memory;

import com.gaurav.jarvis.domain.Conversation;
import com.gaurav.jarvis.domain.ConversationMessage;

import java.util.List;
import java.util.Optional;

/**
 * Persistence port for conversation memory.
 * Phase 5: {@link JpaConversationMemory} (MySQL).
 */
public interface ConversationMemory {

    Conversation create(String conversationId);

    Optional<Conversation> findById(String conversationId);

    Conversation getOrCreate(String conversationId);

    void append(String conversationId, ConversationMessage message);

    List<ConversationMessage> getMessages(String conversationId);

    boolean removeLastAssistant(String conversationId);

    void updateSummary(String conversationId, String summary);

    void updateSettings(String conversationId, String model, Double temperature);

    boolean delete(String conversationId);

    void clear(String conversationId);

    void clearAll();
}
