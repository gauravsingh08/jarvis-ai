package com.gaurav.jarvis.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Runtime conversation aggregate used by ConversationService / Spring AI.
 * Persistence lives in JPA entities — this object is a working copy for a request.
 */
public class Conversation {

    private final String id;
    private final Instant createdAt;
    private final List<ConversationMessage> messages = new ArrayList<>();
    private String summary;

    public Conversation(String id) {
        this(id, Instant.now());
    }

    public Conversation(String id, Instant createdAt) {
        this.id = id;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public String getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public synchronized String getSummary() {
        return summary;
    }

    public synchronized void setSummary(String summary) {
        this.summary = summary;
    }

    public synchronized void append(ConversationMessage message) {
        messages.add(message);
    }

    public synchronized List<ConversationMessage> getMessages() {
        return Collections.unmodifiableList(new ArrayList<>(messages));
    }

    public synchronized boolean removeLastAssistant() {
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (messages.get(i).role() == MessageRole.ASSISTANT) {
                messages.remove(i);
                return true;
            }
        }
        return false;
    }

    public synchronized void clearMessages() {
        messages.clear();
        summary = null;
    }

    public synchronized int size() {
        return messages.size();
    }
}
