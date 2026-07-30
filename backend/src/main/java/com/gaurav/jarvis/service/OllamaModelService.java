package com.gaurav.jarvis.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Asks Ollama directly which models are installed locally, instead of
 * hardcoding a list in the frontend or backend. Ollama exposes this at
 * GET {base-url}/api/tags.
 */
@Service
public class OllamaModelService {

    private final RestClient restClient;

    public OllamaModelService(@Value("${spring.ai.ollama.base-url}") String ollamaBaseUrl) {
        this.restClient = RestClient.create(ollamaBaseUrl);
    }

    /**
     * Returns the names of all locally installed Ollama models, e.g.
     * ["llama3.2", "qwen2.5"]. The ":latest" tag suffix is stripped for
     * readability since Ollama resolves a bare name to it automatically.
     */
    public List<String> listInstalledModels() {
        TagsResponse response = restClient.get()
                .uri("/api/tags")
                .retrieve()
                .body(TagsResponse.class);

        if (response == null || response.models() == null) {
            return List.of();
        }

        return response.models().stream()
                .map(ModelEntry::name)
                .filter(name -> name != null && !name.isBlank())
                .map(name -> name.endsWith(":latest") ? name.substring(0, name.length() - ":latest".length()) : name)
                .toList();
    }

    /**
     * Chat-capable text models only — excludes embedding and vision models.
     * Vision models belong on /api/vision; selecting them in Chat hangs Ollama and breaks streaming.
     */
    public List<String> listChatModels() {
        return listInstalledModels().stream()
                .filter(name -> !looksLikeEmbeddingModel(name))
                .filter(name -> !looksLikeVisionModel(name))
                .toList();
    }

    /** True if an installed model matches the requested name (with or without :tag). */
    public boolean isModelInstalled(String model) {
        if (model == null || model.isBlank()) {
            return false;
        }
        String want = stripLatest(model.trim().toLowerCase());
        return listInstalledModels().stream()
                .map(OllamaModelService::stripLatest)
                .map(String::toLowerCase)
                .anyMatch(name -> name.equals(want) || name.startsWith(want + ":") || want.startsWith(name + ":"));
    }

    private static String stripLatest(String name) {
        if (name == null) {
            return "";
        }
        return name.endsWith(":latest") ? name.substring(0, name.length() - ":latest".length()) : name;
    }

    /**
     * Returns installed models that look like embedding models (name heuristics).
     * Chat models like llama3.2 are excluded so the playground stays usable.
     */
    public List<String> listEmbeddingModels() {
        return listInstalledModels().stream()
                .filter(OllamaModelService::looksLikeEmbeddingModel)
                .toList();
    }

    static boolean looksLikeEmbeddingModel(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        String lower = name.toLowerCase();
        return lower.contains("embed")
                || lower.contains("nomic")
                || lower.contains("minilm")
                || lower.contains("bge")
                || lower.contains("e5")
                || lower.contains("mxbai");
    }

    static boolean looksLikeVisionModel(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        String lower = name.toLowerCase();
        return lower.contains("vl")
                || lower.contains("vision")
                || lower.contains("llava")
                || lower.contains("bakllava")
                || lower.contains("moondream")
                || lower.contains("minicpm-v");
    }

    /** Shape of Ollama's GET /api/tags response — an internal integration detail, not our own API contract. */
    private record TagsResponse(List<ModelEntry> models) {
    }

    private record ModelEntry(String name) {
    }
}
