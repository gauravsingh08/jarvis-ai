package com.gaurav.jarvis.service.rag;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaurav.jarvis.dto.ChatRequest;
import com.gaurav.jarvis.service.ChatService;
import com.gaurav.jarvis.service.ConversationService;
import org.springframework.ai.chat.messages.Message;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class RagChatService {

    private final ConversationService conversationService;
    private final RetrievalService retrievalService;
    private final PromptBuilder promptBuilder;
    private final ChatService chatService;
    private final ObjectMapper objectMapper;

    public RagChatService(
            ConversationService conversationService,
            RetrievalService retrievalService,
            PromptBuilder promptBuilder,
            ChatService chatService,
            ObjectMapper objectMapper
    ) {
        this.conversationService = conversationService;
        this.retrievalService = retrievalService;
        this.promptBuilder = promptBuilder;
        this.chatService = chatService;
        this.objectMapper = objectMapper;
    }

    public Flux<ServerSentEvent<String>> stream(ChatRequest request) {
        long totalStart = System.nanoTime();

        List<Message> memory = conversationService.prepareRagUserTurn(
                request.conversationId(),
                request.message(),
                request.isRegenerate(),
                request.model(),
                request.temperature()
        ).memoryMessages();

        long retrieveStart = System.nanoTime();
        RetrievalResult retrieval = retrievalService.retrieve(request.message());
        long retrievalWallMs = (System.nanoTime() - retrieveStart) / 1_000_000L;

        PromptBuilder.BuiltPrompt built = promptBuilder.build(memory, retrieval.chunks(), request.message());

        AtomicReference<StringBuilder> answer = new AtomicReference<>(new StringBuilder());
        AtomicLong llmStart = new AtomicLong(System.nanoTime());

        Flux<ServerSentEvent<String>> tokens = chatService
                .streamPreparedMessages(
                        built.messages(),
                        request.conversationId(),
                        request.model(),
                        request.temperature()
                )
                .doOnSubscribe(s -> llmStart.set(System.nanoTime()))
                .map(chunk -> {
                    if (chunk != null) {
                        answer.get().append(chunk);
                    }
                    return ServerSentEvent.<String>builder()
                            .event("token")
                            .data(chunk != null ? chunk : "")
                            .build();
                });

        Mono<ServerSentEvent<String>> initialMeta = Mono.fromCallable(() ->
                buildMetaEvent(
                        retrieval,
                        memory,
                        built,
                        retrievalWallMs,
                        null,
                        null,
                        (System.nanoTime() - totalStart) / 1_000_000L
                ));

        Mono<ServerSentEvent<String>> finalMeta = Mono.fromCallable(() -> {
            long llmMs = (System.nanoTime() - llmStart.get()) / 1_000_000L;
            long totalMs = (System.nanoTime() - totalStart) / 1_000_000L;
            return buildMetaEvent(
                    retrieval,
                    memory,
                    built,
                    retrievalWallMs,
                    llmMs,
                    answer.get().toString(),
                    totalMs
            );
        });

        return Flux.concat(initialMeta.flux(), tokens, finalMeta.flux());
    }

    private ServerSentEvent<String> buildMetaEvent(
            RetrievalResult retrieval,
            List<Message> memory,
            PromptBuilder.BuiltPrompt built,
            long retrievalWallMs,
            Long llmMs,
            String answerText,
            long totalMs
    ) throws Exception {
        List<Map<String, Object>> sources = new ArrayList<>();
        List<Map<String, Object>> chunkDebug = new ArrayList<>();
        for (RetrievedChunk chunk : retrieval.chunks()) {
            Map<String, Object> source = new LinkedHashMap<>();
            source.put("id", chunk.id());
            source.put("documentId", chunk.documentId());
            source.put("knowledgeDocumentId", chunk.knowledgeDocumentId());
            source.put("documentName", chunk.documentName());
            source.put("chunkId", chunk.chunkId());
            source.put("chunkNumber", chunk.chunkNumber());
            source.put("pageNumber", chunk.pageNumber());
            source.put("similarity", chunk.similarity());
            source.put("similarityPercent", chunk.similarityPercent());
            source.put("content", chunk.content());
            source.put("embeddingModel", chunk.embeddingModel());
            sources.add(source);
            chunkDebug.add(new LinkedHashMap<>(source));
        }

        Map<String, Object> debug = new LinkedHashMap<>();
        debug.put("generatedPrompt", built.debugPrompt());
        debug.put("conversationMemory", summarizeMemory(memory));
        debug.put("retrievedChunks", chunkDebug);
        debug.put("embeddingModel", retrieval.embeddingModel());
        debug.put("topK", retrieval.topK());
        debug.put("minSimilarity", retrieval.minSimilarity());
        debug.put("embeddingTimeMs", retrieval.embeddingTimeMs());
        debug.put("retrievalTimeMs", retrieval.databaseSearchTimeMs());
        debug.put("retrievalWallMs", retrievalWallMs);
        debug.put("llmTimeMs", llmMs);
        debug.put("totalTimeMs", totalMs);
        debug.put("promptTokensEstimate", estimateTokens(built.debugPrompt()));
        debug.put("llmTokensEstimate", answerText != null ? estimateTokens(answerText) : null);
        debug.put("contextCharsUsed", retrieval.contextCharsUsed());
        debug.put("timeline", List.of(
                Map.of("step", "embed_query", "ms", retrieval.embeddingTimeMs()),
                Map.of("step", "vector_search", "ms", retrieval.databaseSearchTimeMs()),
                Map.of("step", "llm_stream", "ms", llmMs != null ? llmMs : 0),
                Map.of("step", "total", "ms", totalMs)
        ));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sources", sources);
        payload.put("debug", debug);

        return ServerSentEvent.<String>builder()
                .event("meta")
                .data(objectMapper.writeValueAsString(payload))
                .build();
    }

    private static String summarizeMemory(List<Message> memory) {
        StringBuilder sb = new StringBuilder();
        for (Message m : memory) {
            sb.append(m.getMessageType()).append(": ")
                    .append(m.getText() != null ? m.getText() : "")
                    .append("\n---\n");
        }
        return sb.toString().trim();
    }

    private static int estimateTokens(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return (text.length() + 3) / 4;
    }
}
