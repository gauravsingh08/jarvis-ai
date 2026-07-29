package com.gaurav.jarvis.controller;

import com.gaurav.jarvis.dto.ChatRequest;
import com.gaurav.jarvis.dto.ChatResponse;
import com.gaurav.jarvis.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * REST layer only — validates input and delegates to ChatService.
 * No AI or business logic belongs here.
 */
@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        String answer = chatService.chat(request.message(), request.model(), request.temperature());
        return new ChatResponse(answer);
    }

    /**
     * Streams the answer as plain text chunks as soon as Ollama generates them.
     * Spring MVC can return a Flux<String> directly (no WebFlux app needed) and
     * writes each emitted chunk to the response as it arrives.
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> streamChat(@Valid @RequestBody ChatRequest request) {
        return chatService.streamChat(request.message(), request.model(), request.temperature());
    }
}
