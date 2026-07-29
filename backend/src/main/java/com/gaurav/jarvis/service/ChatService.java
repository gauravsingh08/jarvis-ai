package com.gaurav.jarvis.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * Handles all AI communication via Spring AI's ChatClient.
 * Spring AI auto-configures this client to talk to the local Ollama server.
 */
@Service
public class ChatService {

    private final ChatClient chatClient;

    public ChatService(ChatClient.Builder chatClientBuilder) {
        // ChatClient.Builder is provided by spring-ai-starter-model-ollama
        this.chatClient = chatClientBuilder.build();
    }

    /**
     * Sends a user message to the Ollama model and returns the full response.
     */
    public String chat(String message) {
        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }
}
