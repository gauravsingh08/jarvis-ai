package com.gaurav.jarvis.service;

import com.gaurav.jarvis.domain.Conversation;
import com.gaurav.jarvis.domain.ConversationMessage;
import com.gaurav.jarvis.domain.MessageRole;
import com.gaurav.jarvis.service.memory.ConversationMemory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Facade over the ConversationMemory port.
 */
@Service
public class MemoryService {

    private final ConversationMemory conversationMemory;

    public MemoryService(ConversationMemory conversationMemory) {
        this.conversationMemory = conversationMemory;
    }

    @Transactional
    public Conversation createConversation(String conversationId) {
        return conversationMemory.create(conversationId);
    }

    @Transactional
    public Conversation getOrCreate(String conversationId) {
        return conversationMemory.getOrCreate(conversationId);
    }

    @Transactional(readOnly = true)
    public Optional<Conversation> findById(String conversationId) {
        return conversationMemory.findById(conversationId);
    }

    @Transactional
    public void appendMessage(String conversationId, MessageRole role, String content) {
        conversationMemory.append(conversationId, ConversationMessage.of(role, content));
    }

    @Transactional(readOnly = true)
    public List<ConversationMessage> getMessages(String conversationId) {
        return conversationMemory.getMessages(conversationId);
    }

    @Transactional
    public boolean removeLastAssistant(String conversationId) {
        return conversationMemory.removeLastAssistant(conversationId);
    }

    @Transactional
    public void updateSummary(String conversationId, String summary) {
        conversationMemory.updateSummary(conversationId, summary);
    }

    @Transactional
    public void updateSettings(String conversationId, String model, Double temperature) {
        conversationMemory.updateSettings(conversationId, model, temperature);
    }

    @Transactional
    public boolean deleteConversation(String conversationId) {
        return conversationMemory.delete(conversationId);
    }

    @Transactional
    public void clearConversation(String conversationId) {
        conversationMemory.clear(conversationId);
    }

    @Transactional
    public void clearAll() {
        conversationMemory.clearAll();
    }
}
