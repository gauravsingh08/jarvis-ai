package com.gaurav.jarvis.service.voice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaurav.jarvis.config.VoiceProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class VoiceWorkerClient {

    private static final Logger log = LoggerFactory.getLogger(VoiceWorkerClient.class);

    private final VoiceProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public VoiceWorkerClient(VoiceProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        HttpClient jdk = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofSeconds(Math.max(30, properties.getWorker().getTimeoutSeconds())));
        this.restClient = RestClient.builder()
                .baseUrl(trimSlash(properties.getWorker().getBaseUrl()))
                .requestFactory(factory)
                .build();
    }

    public boolean isHealthy() {
        if (!properties.getWorker().isEnabled()) {
            return false;
        }
        try {
            String body = restClient.get().uri("/health").retrieve().body(String.class);
            return body != null && body.contains("\"ok\"");
        } catch (Exception ex) {
            log.debug("Voice worker health failed: {}", ex.getMessage());
            return false;
        }
    }

    public Map<String, Object> health() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("enabled", properties.getWorker().isEnabled());
        out.put("baseUrl", properties.getWorker().getBaseUrl());
        out.put("available", false);
        if (!properties.getWorker().isEnabled()) {
            return out;
        }
        try {
            String body = restClient.get().uri("/health").retrieve().body(String.class);
            JsonNode node = objectMapper.readTree(body);
            out.put("available", node.path("ok").asBoolean(false));
            out.put("version", node.path("version").asText(null));
            out.put("sttModel", node.path("sttModel").asText(null));
            out.put("ttsEngine", node.path("ttsEngine").asText(null));
            out.put("modes", node.path("modes"));
        } catch (Exception ex) {
            out.put("error", ex.getMessage());
        }
        return out;
    }

    public Map<String, Object> transcribe(byte[] audioBytes, String filename, String language) {
        ensureEnabled();
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("audio", new ByteArrayResource(audioBytes) {
            @Override
            public String getFilename() {
                return filename == null || filename.isBlank() ? "audio.webm" : filename;
            }
        }).contentType(MediaType.APPLICATION_OCTET_STREAM);
        if (language != null && !language.isBlank()) {
            builder.part("language", language);
        }
        String body = restClient.post()
                .uri("/v1/stt")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(builder.build())
                .retrieve()
                .body(String.class);
        try {
            return objectMapper.readValue(body, new com.fasterxml.jackson.core.type.TypeReference<>() {
            });
        } catch (Exception ex) {
            throw new IllegalStateException("Invalid STT response: " + ex.getMessage(), ex);
        }
    }

    public byte[] synthesize(String text, Integer rate, String voice) {
        ensureEnabled();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("text", text);
        if (rate != null) {
            payload.put("rate", rate);
        }
        if (voice != null && !voice.isBlank()) {
            payload.put("voice", voice);
        }
        return restClient.post()
                .uri("/v1/tts")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(byte[].class);
    }

    public List<Map<String, Object>> listVoices() {
        ensureEnabled();
        try {
            String body = restClient.get().uri("/v1/voices").retrieve().body(String.class);
            JsonNode node = objectMapper.readTree(body);
            List<Map<String, Object>> voices = new ArrayList<>();
            if (node.has("voices") && node.get("voices").isArray()) {
                for (JsonNode v : node.get("voices")) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", v.path("id").asText(""));
                    row.put("name", v.path("name").asText(""));
                    voices.add(row);
                }
            }
            return voices;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to list voices: " + ex.getMessage(), ex);
        }
    }

    private void ensureEnabled() {
        if (!properties.getWorker().isEnabled()) {
            throw new IllegalStateException("Voice worker is disabled");
        }
        if (!isHealthy()) {
            throw new IllegalStateException(
                    "Voice worker is not available at " + properties.getWorker().getBaseUrl()
                            + ". Start it with start-voice-worker.cmd");
        }
    }

    private static String trimSlash(String url) {
        if (url == null) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
