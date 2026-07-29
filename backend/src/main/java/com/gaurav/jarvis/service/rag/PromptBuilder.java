package com.gaurav.jarvis.service.rag;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds grounded RAG prompts independently of ChatService so Agents / Vision / Voice
 * can reuse the same composition rules later.
 */
@Service
public class PromptBuilder {

    public static final String RAG_SYSTEM_PROMPT = """
            You are Jarvis, a local enterprise knowledge assistant.
            Answer ONLY using the supplied context from the knowledge base.
            If the answer is not present in the context, respond exactly:
            "I couldn't find that information in the uploaded knowledge base."
            Do not invent facts. Cite document names and page numbers when helpful.
            """.stripIndent().trim();

    public record BuiltPrompt(List<Message> messages, String debugPrompt, String contextBlock) {}

    public BuiltPrompt build(List<Message> memoryMessages, List<RetrievedChunk> chunks, String question) {
        StringBuilder context = new StringBuilder();
        if (chunks == null || chunks.isEmpty()) {
            context.append("(No relevant knowledge-base chunks were retrieved.)");
        } else {
            int i = 1;
            for (RetrievedChunk chunk : chunks) {
                context.append("[Chunk ").append(i++)
                        .append(" | ").append(chunk.documentName() != null ? chunk.documentName() : chunk.documentId())
                        .append(" | page ").append(chunk.pageNumber() != null ? chunk.pageNumber() : "?")
                        .append(" | similarity ").append(String.format("%.3f", chunk.similarity()))
                        .append("]\n")
                        .append(chunk.content())
                        .append("\n\n");
            }
        }

        String userPayload = """
                Knowledge base context:
                %s

                User question:
                %s
                """.formatted(context.toString().trim(), question);

        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(RAG_SYSTEM_PROMPT));
        if (memoryMessages != null) {
            for (Message m : memoryMessages) {
                // Avoid duplicating the latest raw user question — we re-state it with context.
                if (m instanceof UserMessage um && question.equals(um.getText())) {
                    continue;
                }
                messages.add(m);
            }
        }
        messages.add(new UserMessage(userPayload));

        StringBuilder debug = new StringBuilder();
        debug.append("SYSTEM:\n").append(RAG_SYSTEM_PROMPT).append("\n\n");
        for (Message m : messages) {
            if (m instanceof SystemMessage) {
                continue;
            }
            debug.append(m.getMessageType()).append(":\n").append(m.getText()).append("\n\n");
        }

        return new BuiltPrompt(messages, debug.toString().trim(), context.toString().trim());
    }
}
