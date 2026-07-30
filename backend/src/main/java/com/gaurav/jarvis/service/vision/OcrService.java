package com.gaurav.jarvis.service.vision;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaurav.jarvis.config.VisionProperties;
import com.gaurav.jarvis.dto.vision.OcrResultDto;
import com.gaurav.jarvis.exception.VisionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OCR via the local vision model (qwen2.5vl / llava).
 * Keeps the stack fully local without requiring a native Tesseract install.
 */
@Service
public class OcrService {

    private final RestClient ollama;
    private final VisionProperties properties;
    private final ObjectMapper objectMapper;

    public OcrService(
            @Value("${spring.ai.ollama.base-url}") String ollamaBaseUrl,
            VisionProperties properties,
            ObjectMapper objectMapper
    ) {
        this.ollama = RestClient.create(ollamaBaseUrl);
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public OcrResultDto extractText(List<String> base64Images, String model) {
        if (base64Images == null || base64Images.isEmpty()) {
            return new OcrResultDto("", 0, "none");
        }
        long start = System.currentTimeMillis();
        String resolvedModel = (model == null || model.isBlank()) ? properties.getDefaultModel() : model;

        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", "user");
        message.put("content", properties.getOcrPrompt());
        message.put("images", base64Images);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", resolvedModel);
        body.put("stream", false);
        body.put("messages", List.of(message));
        body.put("options", Map.of("num_ctx", 4096));

        try {
            String raw = ollama.post()
                    .uri("/api/chat")
                    .body(body)
                    .retrieve()
                    .body(String.class);
            JsonNode root = objectMapper.readTree(raw);
            String text = root.path("message").path("content").asText("");
            return new OcrResultDto(text.trim(), System.currentTimeMillis() - start, "ollama-vision:" + resolvedModel);
        } catch (Exception e) {
            throw new VisionException("OCR failed via vision model '" + resolvedModel
                    + "'. Is Ollama running and was the model pulled? " + e.getMessage(), e);
        }
    }

    public List<String> toBase64List(List<VisionImageStore.StoredVisionImage> images, VisionImageStore store) {
        List<String> out = new ArrayList<>(images.size());
        for (VisionImageStore.StoredVisionImage image : images) {
            out.add(store.toBase64(image.path()));
        }
        return out;
    }
}
