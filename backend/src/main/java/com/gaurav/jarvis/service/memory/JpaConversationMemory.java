package com.gaurav.jarvis.service.memory;

import com.gaurav.jarvis.domain.Conversation;
import com.gaurav.jarvis.domain.ConversationMessage;
import com.gaurav.jarvis.domain.ConversationStatus;
import com.gaurav.jarvis.domain.MessageRole;
import com.gaurav.jarvis.domain.MessageType;
import com.gaurav.jarvis.persistence.entity.ConversationEntity;
import com.gaurav.jarvis.persistence.entity.MessageEntity;
import com.gaurav.jarvis.persistence.repository.ConversationRepository;
import com.gaurav.jarvis.persistence.repository.MessageRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * MySQL-backed ConversationMemory — drop-in replacement for the Phase 4 in-memory store.
 */
@Component
public class JpaConversationMemory implements ConversationMemory {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;

    public JpaConversationMemory(
            ConversationRepository conversationRepository,
            MessageRepository messageRepository
    ) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
    }

    @Override
    @Transactional
    public Conversation create(String conversationId) {
        return toDomain(getOrCreateEntity(conversationId));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Conversation> findById(String conversationId) {
        return conversationRepository.findById(conversationId)
                .filter(c -> c.getStatus() != ConversationStatus.DELETED)
                .map(this::toDomainWithMessages);
    }

    @Override
    @Transactional
    public Conversation getOrCreate(String conversationId) {
        return toDomainWithMessages(getOrCreateEntity(conversationId));
    }

    @Override
    @Transactional
    public void append(String conversationId, ConversationMessage message) {
        ConversationEntity conversation = getOrCreateEntity(conversationId);

        MessageEntity entity = new MessageEntity();
        entity.setId(UUID.randomUUID().toString());
        entity.setConversation(conversation);
        entity.setRole(message.role());
        entity.setContent(message.content());
        entity.setTokenCount(estimateTokens(message.content()));
        entity.setMessageOrder(messageRepository.findMaxOrder(conversationId) + 1);
        entity.setMessageType(MessageType.TEXT);
        entity.setPinned(false);

        messageRepository.save(entity);
        conversation.setUpdatedAt(Instant.now());
        conversationRepository.save(conversation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversationMessage> getMessages(String conversationId) {
        return messageRepository.findByConversation_IdOrderByMessageOrderAsc(conversationId).stream()
                .map(this::toDomainMessage)
                .toList();
    }

    @Override
    @Transactional
    public boolean removeLastAssistant(String conversationId) {
        Optional<MessageEntity> last = messageRepository
                .findFirstByConversation_IdAndRoleOrderByMessageOrderDesc(conversationId, MessageRole.ASSISTANT);
        if (last.isEmpty()) {
            return false;
        }
        messageRepository.delete(last.get());
        conversationRepository.findById(conversationId).ifPresent(c -> {
            c.setUpdatedAt(Instant.now());
            conversationRepository.save(c);
        });
        return true;
    }

    @Override
    @Transactional
    public void updateSummary(String conversationId, String summary) {
        conversationRepository.findById(conversationId).ifPresent(c -> {
            c.setSummary(summary);
            conversationRepository.save(c);
        });
    }

    @Override
    @Transactional
    public void updateSettings(String conversationId, String model, Double temperature) {
        ConversationEntity conversation = getOrCreateEntity(conversationId);
        if (model != null && !model.isBlank()) {
            conversation.setSelectedModel(model);
        }
        if (temperature != null) {
            conversation.setTemperature(temperature);
        }
        conversationRepository.save(conversation);
    }

    @Override
    @Transactional
    public boolean delete(String conversationId) {
        return conversationRepository.findById(conversationId).map(c -> {
            c.setStatus(ConversationStatus.DELETED);
            conversationRepository.save(c);
            return true;
        }).orElse(false);
    }

    @Override
    @Transactional
    public void clear(String conversationId) {
        messageRepository.deleteByConversation_Id(conversationId);
        conversationRepository.findById(conversationId).ifPresent(c -> {
            c.setSummary(null);
            c.setTitle("New Chat");
            conversationRepository.save(c);
        });
    }

    @Override
    @Transactional
    public void clearAll() {
        messageRepository.deleteAll();
        conversationRepository.deleteAll();
    }

    private ConversationEntity getOrCreateEntity(String conversationId) {
        String id = (conversationId == null || conversationId.isBlank())
                ? UUID.randomUUID().toString()
                : conversationId.trim();
        return conversationRepository.findById(id).orElseGet(() -> {
            ConversationEntity entity = new ConversationEntity();
            entity.setId(id);
            entity.setTitle("New Chat");
            entity.setStatus(ConversationStatus.ACTIVE);
            return conversationRepository.save(entity);
        });
    }

    private Conversation toDomain(ConversationEntity entity) {
        Conversation conversation = new Conversation(entity.getId(), entity.getCreatedAt());
        conversation.setSummary(entity.getSummary());
        return conversation;
    }

    private Conversation toDomainWithMessages(ConversationEntity entity) {
        Conversation conversation = toDomain(entity);
        messageRepository.findByConversation_IdOrderByMessageOrderAsc(entity.getId())
                .forEach(m -> conversation.append(toDomainMessage(m)));
        return conversation;
    }

    private ConversationMessage toDomainMessage(MessageEntity entity) {
        return new ConversationMessage(entity.getRole(), entity.getContent(), entity.getCreatedAt());
    }

    private static int estimateTokens(String content) {
        if (content == null || content.isEmpty()) {
            return 0;
        }
        return (content.length() + 3) / 4;
    }
}
