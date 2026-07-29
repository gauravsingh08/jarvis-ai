package com.gaurav.jarvis.service;

import com.gaurav.jarvis.config.MemoryProperties;
import com.gaurav.jarvis.domain.Conversation;
import com.gaurav.jarvis.domain.ConversationMessage;
import com.gaurav.jarvis.domain.ConversationStatus;
import com.gaurav.jarvis.domain.MessageRole;
import com.gaurav.jarvis.dto.ConversationDetailDto;
import com.gaurav.jarvis.dto.ConversationSummaryDto;
import com.gaurav.jarvis.dto.MessageDto;
import com.gaurav.jarvis.exception.ConversationNotFoundException;
import com.gaurav.jarvis.persistence.entity.ConversationEntity;
import com.gaurav.jarvis.persistence.entity.MessageEntity;
import com.gaurav.jarvis.persistence.repository.ConversationRepository;
import com.gaurav.jarvis.service.memory.ConversationSummarizer;
import com.gaurav.jarvis.service.title.ConversationTitleGenerator;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Conversation lifecycle + chat-context windowing.
 * Chat turns go through MemoryService; sidebar CRUD uses ConversationRepository.
 */
@Service
public class ConversationService {

    private final MemoryService memoryService;
    private final MemoryProperties memoryProperties;
    private final ConversationSummarizer conversationSummarizer;
    private final ConversationRepository conversationRepository;
    private final ConversationTitleGenerator titleGenerator;
    private final TransactionTemplate transactionTemplate;

    public ConversationService(
            MemoryService memoryService,
            MemoryProperties memoryProperties,
            ConversationSummarizer conversationSummarizer,
            ConversationRepository conversationRepository,
            ConversationTitleGenerator titleGenerator,
            TransactionTemplate transactionTemplate
    ) {
        this.memoryService = memoryService;
        this.memoryProperties = memoryProperties;
        this.conversationSummarizer = conversationSummarizer;
        this.conversationRepository = conversationRepository;
        this.titleGenerator = titleGenerator;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * Ensures conversation exists, handles regenerate, persists the user turn,
     * auto-titles on first message, and returns Spring AI prompt messages.
     */
    @Transactional
    public List<Message> preparePromptMessages(
            String conversationId,
            String userMessage,
            boolean regenerate,
            String model,
            Double temperature
    ) {
        Conversation conversation = recordUserTurn(conversationId, userMessage, regenerate, model, temperature);
        return toSpringMessages(buildContextWindow(conversation));
    }

    /**
     * Persists the user turn like {@link #preparePromptMessages} but returns only the
     * conversation memory window as Spring AI messages — no extra JARVIS system prompt.
     * RAG PromptBuilder composes the full message list.
     */
    @Transactional
    public RagMemoryContext prepareRagUserTurn(
            String conversationId,
            String userMessage,
            boolean regenerate,
            String model,
            Double temperature
    ) {
        Conversation conversation = recordUserTurn(conversationId, userMessage, regenerate, model, temperature);
        List<Message> memoryMessages = toSpringMessages(buildContextWindow(conversation));
        return new RagMemoryContext(memoryMessages);
    }

    /**
     * Additive for RAG: same as {@link #prepareRagUserTurn} but returns the message list directly.
     */
    @Transactional
    public List<Message> prepareRagMemoryMessages(
            String conversationId,
            String userMessage,
            boolean regenerate,
            String model,
            Double temperature
    ) {
        return prepareRagUserTurn(conversationId, userMessage, regenerate, model, temperature)
                .memoryMessages();
    }

    private Conversation recordUserTurn(
            String conversationId,
            String userMessage,
            boolean regenerate,
            String model,
            Double temperature
    ) {
        Conversation conversation = memoryService.getOrCreate(conversationId);
        memoryService.updateSettings(conversationId, model, temperature);

        if (regenerate) {
            memoryService.removeLastAssistant(conversationId);
            conversation = memoryService.getOrCreate(conversationId);
        } else {
            boolean firstUserMessage = conversation.getMessages().stream()
                    .noneMatch(m -> m.role() == MessageRole.USER);
            memoryService.appendMessage(conversationId, MessageRole.USER, userMessage);
            if (firstUserMessage) {
                autoTitleIfNeeded(conversationId, userMessage);
            }
            conversation = memoryService.getOrCreate(conversationId);
        }
        return conversation;
    }

    public void appendAssistantReply(String conversationId, String content) {
        if (content == null || content.isBlank()) {
            return;
        }
        // Flux callbacks run outside the MVC request thread — open a transaction explicitly.
        transactionTemplate.executeWithoutResult(status ->
                memoryService.appendMessage(conversationId, MessageRole.ASSISTANT, content));
    }

    @Transactional(readOnly = true)
    public List<ConversationSummaryDto> listConversations(String search) {
        List<ConversationEntity> entities;
        if (search == null || search.isBlank()) {
            entities = conversationRepository.findByStatusOrderByUpdatedAtDesc(ConversationStatus.ACTIVE);
        } else {
            entities = conversationRepository.searchActive(ConversationStatus.ACTIVE, search.trim());
        }
        return entities.stream().map(this::toSummaryDto).toList();
    }

    @Transactional(readOnly = true)
    public ConversationDetailDto getConversation(String conversationId) {
        ConversationEntity entity = conversationRepository
                .findByIdWithMessages(conversationId, ConversationStatus.DELETED)
                .orElseThrow(() -> new ConversationNotFoundException(conversationId));

        List<MessageDto> messages = entity.getMessages().stream()
                .sorted((a, b) -> Integer.compare(a.getMessageOrder(), b.getMessageOrder()))
                .map(this::toMessageDto)
                .toList();

        return new ConversationDetailDto(
                entity.getId(),
                entity.getTitle(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSelectedModel(),
                entity.getTemperature(),
                entity.getStatus().name(),
                messages
        );
    }

    @Transactional
    public ConversationSummaryDto renameConversation(String conversationId, String title) {
        ConversationEntity entity = conversationRepository.findById(conversationId)
                .filter(c -> c.getStatus() != ConversationStatus.DELETED)
                .orElseThrow(() -> new ConversationNotFoundException(conversationId));
        entity.setTitle(title.trim());
        conversationRepository.save(entity);
        return toSummaryDto(entity);
    }

    @Transactional
    public boolean deleteConversation(String conversationId) {
        return memoryService.deleteConversation(conversationId);
    }

    private void autoTitleIfNeeded(String conversationId, String userMessage) {
        conversationRepository.findById(conversationId).ifPresent(entity -> {
            if ("New Chat".equals(entity.getTitle()) || entity.getTitle() == null || entity.getTitle().isBlank()) {
                entity.setTitle(titleGenerator.generateFromFirstMessage(userMessage));
                conversationRepository.save(entity);
            }
        });
    }

    List<ConversationMessage> buildContextWindow(Conversation conversation) {
        List<ConversationMessage> all = conversation.getMessages();
        int maxMessages = Math.max(1, memoryProperties.getMaxMessages());

        List<ConversationMessage> recent = all.size() <= maxMessages
                ? new ArrayList<>(all)
                : new ArrayList<>(all.subList(all.size() - maxMessages, all.size()));

        List<ConversationMessage> dropped = all.size() <= maxMessages
                ? List.of()
                : all.subList(0, all.size() - maxMessages);

        conversationSummarizer.summarize(dropped).ifPresent(summary -> {
            conversation.setSummary(summary);
            memoryService.updateSummary(conversation.getId(), summary);
        });

        recent = trimToTokenBudget(recent);

        List<ConversationMessage> result = new ArrayList<>();
        String summary = conversation.getSummary();
        if (summary != null && !summary.isBlank()) {
            result.add(ConversationMessage.of(
                    MessageRole.SYSTEM,
                    "Previous conversation summary:\n" + summary
            ));
        }
        result.addAll(recent);
        return result;
    }

    private List<ConversationMessage> trimToTokenBudget(List<ConversationMessage> messages) {
        int maxTokens = Math.max(256, memoryProperties.getMaxEstimatedTokens());
        List<ConversationMessage> working = new ArrayList<>(messages);

        while (working.size() > 1 && estimateTokens(working) > maxTokens) {
            working.remove(0);
        }
        return working;
    }

    static int estimateTokens(List<ConversationMessage> messages) {
        int chars = 0;
        for (ConversationMessage message : messages) {
            if (message.content() != null) {
                chars += message.content().length();
            }
        }
        return (chars + 3) / 4;
    }

    private List<Message> toSpringMessages(List<ConversationMessage> messages) {
        List<Message> springMessages = new ArrayList<>(messages.size());
        for (ConversationMessage message : messages) {
            springMessages.add(switch (message.role()) {
                case SYSTEM -> new SystemMessage(message.content());
                case USER -> new UserMessage(message.content());
                case ASSISTANT -> new AssistantMessage(message.content());
            });
        }
        return springMessages;
    }

    private ConversationSummaryDto toSummaryDto(ConversationEntity entity) {
        return new ConversationSummaryDto(
                entity.getId(),
                entity.getTitle(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSelectedModel(),
                entity.getTemperature(),
                entity.getStatus().name()
        );
    }

    private MessageDto toMessageDto(MessageEntity entity) {
        return new MessageDto(
                entity.getId(),
                entity.getRole().name().toLowerCase(),
                entity.getContent(),
                entity.getTokenCount(),
                entity.getCreatedAt(),
                entity.getMessageOrder()
        );
    }

    /**
     * Conversation memory messages for RAG (history window after recording the user turn).
     */
    public record RagMemoryContext(List<Message> memoryMessages) {
    }
}
