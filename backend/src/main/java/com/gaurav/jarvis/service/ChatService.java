package com.gaurav.jarvis.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Handles AI communication via Spring AI's ChatClient.
 * Persistence / history is entirely owned by ConversationService.
 */
@Service
public class ChatService {

    private final ChatClient chatClient;
    private final ConversationService conversationService;

    public ChatService(ChatClient.Builder chatClientBuilder, ConversationService conversationService) {
        this.chatClient = chatClientBuilder.build();
        this.conversationService = conversationService;
    }

    public String chat(String conversationId, String message, String model, Double temperature, boolean regenerate) {
        String chatModel = resolveChatModel(model);
        List<Message> promptMessages = conversationService.preparePromptMessages(
                conversationId, message, regenerate, chatModel, temperature);

        String answer = chatClient.prompt()
                .messages(promptMessages)
                .options(buildOptions(chatModel, temperature))
                .call()
                .content();

        conversationService.appendAssistantReply(conversationId, answer);
        return answer;
    }

    public Flux<String> streamChat(
            String conversationId,
            String message,
            String model,
            Double temperature,
            boolean regenerate
    ) {
        String chatModel = resolveChatModel(model);
        List<Message> promptMessages = conversationService.preparePromptMessages(
                conversationId, message, regenerate, chatModel, temperature);

        return streamPreparedMessages(promptMessages, conversationId, chatModel, temperature);
    }

    /**
     * Additive: stream a fully prepared prompt (used by RAG).
     * Does not call preparePromptMessages — caller owns retrieval + PromptBuilder.
     */
    public Flux<String> streamPreparedMessages(
            List<Message> messages,
            String conversationId,
            String model,
            Double temperature
    ) {
        String chatModel = resolveChatModel(model);
        AtomicReference<StringBuilder> buffer = new AtomicReference<>(new StringBuilder());

        return chatClient.prompt()
                .messages(messages)
                .options(buildOptions(chatModel, temperature))
                .stream()
                .content()
                .timeout(Duration.ofMinutes(4))
                .doOnNext(chunk -> {
                    if (chunk != null) {
                        buffer.get().append(chunk);
                    }
                })
                .doOnComplete(() -> conversationService.appendAssistantReply(
                        conversationId, buffer.get().toString()))
                .doOnCancel(() -> conversationService.appendAssistantReply(
                        conversationId, buffer.get().toString()))
                .onErrorResume(ex -> {
                    conversationService.appendAssistantReply(conversationId, buffer.get().toString());
                    return Flux.just(
                            "\n\n[Connection to the AI service was interrupted. Please try again.]");
                });
    }

    private String resolveChatModel(String model) {
        if (model == null || model.isBlank()) {
            return model;
        }
        // Embedding / vision models must not be used on the text chat path —
        // null lets Spring AI fall back to spring.ai.ollama.chat.options.model (llama3.2).
        if (OllamaModelService.looksLikeEmbeddingModel(model)
                || OllamaModelService.looksLikeVisionModel(model)) {
            return null;
        }
        return model;
    }

    private OllamaOptions buildOptions(String model, Double temperature) {
        OllamaOptions.Builder builder = OllamaOptions.builder();
        if (model != null && !model.isBlank()) {
            builder.model(model);
        }
        if (temperature != null) {
            builder.temperature(temperature);
        }
        // Keep requests within RAM on typical local machines (override huge model defaults).
        builder.numCtx(4096);
        return builder.build();
    }
}
