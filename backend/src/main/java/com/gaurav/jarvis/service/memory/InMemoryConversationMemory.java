package com.gaurav.jarvis.service.memory;

import com.gaurav.jarvis.domain.Conversation;
import com.gaurav.jarvis.domain.ConversationMessage;
import com.gaurav.jarvis.domain.MessageRole;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Phase 4 in-memory implementation — kept for reference / tests.
 * Not registered as a Spring bean; {@link JpaConversationMemory} is the production store.
 */
public class InMemoryConversationMemory implements ConversationMemory {

    private final ConcurrentHashMap<String, Conversation> store = new ConcurrentHashMap<>();

    @Override
    public Conversation create(String conversationId) {
        Conversation conversation = new Conversation(conversationId);
        Conversation existing = store.putIfAbsent(conversationId, conversation);
        return existing != null ? existing : conversation;
    }

    @Override
    public Optional<Conversation> findById(String conversationId) {
        return Optional.ofNullable(store.get(conversationId));
    }

    @Override
    public Conversation getOrCreate(String conversationId) {
        return store.computeIfAbsent(conversationId, Conversation::new);
    }

    @Override
    public void append(String conversationId, ConversationMessage message) {
        getOrCreate(conversationId).append(message);
    }

    @Override
    public List<ConversationMessage> getMessages(String conversationId) {
        return findById(conversationId)
                .map(Conversation::getMessages)
                .orElse(List.of());
    }

    @Override
    public boolean removeLastAssistant(String conversationId) {
        return findById(conversationId)
                .map(Conversation::removeLastAssistant)
                .orElse(false);
    }

    @Override
    public void updateSummary(String conversationId, String summary) {
        findById(conversationId).ifPresent(c -> c.setSummary(summary));
    }

    @Override
    public void updateSettings(String conversationId, String model, Double temperature) {
        // No-op for pure in-memory Phase 4 model.
    }

    @Override
    public boolean delete(String conversationId) {
        return store.remove(conversationId) != null;
    }

    @Override
    public void clear(String conversationId) {
        findById(conversationId).ifPresent(Conversation::clearMessages);
    }

    @Override
    public void clearAll() {
        store.clear();
    }
}
