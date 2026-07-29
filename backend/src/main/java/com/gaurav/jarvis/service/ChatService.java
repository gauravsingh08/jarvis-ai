package com.gaurav.jarvis.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.Duration;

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
     * Blocks until the model has generated the entire answer.
     */
    public String chat(String message, String model, Double temperature) {
        return chatClient.prompt()
                .options(buildOptions(model, temperature))
                .user(message)
                .call()
                .content();
    }

    /**
     * Streams the model's answer token-by-token as it is generated.
     * Spring AI's stream().content() returns a reactive Flux<String>; Ollama
     * pushes each generated token as soon as it is produced, instead of us
     * waiting for and polling a complete response.
     */
    public Flux<String> streamChat(String message, String model, Double temperature) {
        return chatClient.prompt()
                .options(buildOptions(model, temperature))
                .user(message)
                .stream()
                .content()
                // Cold model loads can take a while; fail with a friendly message
                // inside the stream itself rather than letting Spring's servlet-level
                // async timeout tear down the response before we can say anything.
                .timeout(Duration.ofMinutes(4))
                .onErrorResume(ex -> Flux.just(
                        "\n\n[Connection to the AI service was interrupted. Please try again.]"));
    }

    /**
     * Builds per-request options for model and temperature. Any field left
     * null here is not sent to Ollama, so Spring AI falls back to the
     * defaults configured under spring.ai.ollama.chat.options in
     * application.yml instead of overriding them.
     */
    private OllamaOptions buildOptions(String model, Double temperature) {
        OllamaOptions.Builder builder = OllamaOptions.builder();
        if (model != null && !model.isBlank()) {
            builder.model(model);
        }
        if (temperature != null) {
            builder.temperature(temperature);
        }
        return builder.build();
    }
}
