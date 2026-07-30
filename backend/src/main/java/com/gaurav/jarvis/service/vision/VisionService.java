package com.gaurav.jarvis.service.vision;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaurav.jarvis.config.VisionProperties;
import com.gaurav.jarvis.dto.vision.OcrResultDto;
import com.gaurav.jarvis.dto.vision.VisionImageDto;
import com.gaurav.jarvis.dto.vision.VisionStatusDto;
import com.gaurav.jarvis.exception.VisionException;
import com.gaurav.jarvis.service.OllamaModelService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class VisionService {

    private final VisionProperties properties;
    private final VisionImageStore imageStore;
    private final OcrService ocrService;
    private final OllamaModelService ollamaModelService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String ollamaBaseUrl;

    public VisionService(
            VisionProperties properties,
            VisionImageStore imageStore,
            OcrService ocrService,
            OllamaModelService ollamaModelService,
            @Value("${spring.ai.ollama.base-url}") String ollamaBaseUrl,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.imageStore = imageStore;
        this.ocrService = ocrService;
        this.ollamaModelService = ollamaModelService;
        this.objectMapper = objectMapper;
        this.ollamaBaseUrl = ollamaBaseUrl.endsWith("/")
                ? ollamaBaseUrl.substring(0, ollamaBaseUrl.length() - 1)
                : ollamaBaseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public VisionStatusDto status() {
        List<String> models = suggestedModels(ollamaModelService.listInstalledModels());
        VisionStatusDto status = new VisionStatusDto();
        status.setModels(models);
        status.setReady(!models.isEmpty());
        status.setRecommended(models.isEmpty() ? properties.getDefaultModel() : models.getFirst());
        if (models.isEmpty()) {
            status.setSetupHint(
                    "No vision model installed. Run: ollama pull qwen2.5vl   (or: ollama pull llava)   then refresh.");
        } else {
            status.setSetupHint(null);
        }
        return status;
    }

    public void ensureVisionModelInstalled(String model) {
        List<String> installedVision = suggestedModels(ollamaModelService.listInstalledModels());
        if (installedVision.isEmpty()) {
            throw new VisionException(
                    "No vision model installed. Run: ollama pull qwen2.5vl   (or: ollama pull llava)");
        }
        String resolved = (model == null || model.isBlank()) ? installedVision.getFirst() : model.trim();
        if (!ollamaModelService.isModelInstalled(resolved)) {
            throw new VisionException(
                    "Vision model '" + resolved + "' is not installed. Installed: "
                            + String.join(", ", installedVision)
                            + ". Run: ollama pull " + resolved);
        }
    }

    public List<VisionImageDto> upload(List<MultipartFile> files) {
        return imageStore.store(files).stream().map(imageStore::toDto).toList();
    }

    public Resource loadImage(String id) {
        Path path = imageStore.resolvePath(id);
        return new FileSystemResource(path);
    }

    public OcrResultDto ocr(List<MultipartFile> files, String model) {
        ensureVisionModelInstalled(model);
        String resolvedModel = resolveModel(model);
        List<VisionImageStore.StoredVisionImage> stored = imageStore.store(files);
        List<String> images = ocrService.toBase64List(stored, imageStore);
        return ocrService.extractText(images, resolvedModel);
    }

    public Flux<ServerSentEvent<String>> streamVisionChat(
            String message,
            String model,
            Double temperature,
            boolean runOcr,
            List<MultipartFile> files
    ) {
        if (message == null || message.isBlank()) {
            return Flux.error(new VisionException("message must not be blank"));
        }
        ensureVisionModelInstalled(model);
        String resolvedModel = resolveModel(model);

        List<VisionImageStore.StoredVisionImage> stored = imageStore.store(files);
        List<String> base64Images = ocrService.toBase64List(stored, imageStore);

        return Flux.<ServerSentEvent<String>>create(sink -> {
            try {
                OcrResultDto ocr = null;
                long ocrMs = 0;
                String effectiveMessage = message.trim();
                if (runOcr) {
                    ocr = ocrService.extractText(base64Images, resolvedModel);
                    ocrMs = ocr.getDurationMs();
                    if (ocr.getText() != null && !ocr.getText().isBlank()) {
                        effectiveMessage = message.trim()
                                + "\n\n--- OCR extracted text ---\n"
                                + ocr.getText()
                                + "\n--- end OCR ---";
                    }
                }

                Map<String, Object> userMessage = new LinkedHashMap<>();
                userMessage.put("role", "user");
                userMessage.put("content", effectiveMessage);
                userMessage.put("images", base64Images);

                Map<String, Object> body = new LinkedHashMap<>();
                body.put("model", resolvedModel);
                body.put("stream", true);
                body.put("messages", List.of(userMessage));
                Map<String, Object> options = new LinkedHashMap<>();
                // Cap context — vision models otherwise allocate huge KV caches on small PCs
                options.put("num_ctx", 4096);
                if (temperature != null) {
                    options.put("temperature", temperature);
                }
                body.put("options", options);

                byte[] payload = objectMapper.writeValueAsBytes(body);
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(ollamaBaseUrl + "/api/chat"))
                        .timeout(Duration.ofMinutes(4))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofByteArray(payload))
                        .build();

                long llmStart = System.currentTimeMillis();
                StringBuilder answer = new StringBuilder();
                HttpResponse<InputStream> response = httpClient.send(
                        request, HttpResponse.BodyHandlers.ofInputStream());

                if (response.statusCode() >= 400) {
                    String err = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                    String hint = "";
                    if (err.toLowerCase().contains("failed to load image")
                            || err.toLowerCase().contains("invalid_request_error")) {
                        hint = " Tip: image may be unsupported — JARVIS re-encodes WebP to PNG; try PNG/JPEG if this persists.";
                    }
                    sink.next(ServerSentEvent.<String>builder()
                            .event("token")
                            .data("\n\n[Vision model error HTTP " + response.statusCode() + ": " + err + "]" + hint)
                            .build());
                } else {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            if (sink.isCancelled()) {
                                break;
                            }
                            String token = parseToken(line, answer);
                            if (token != null && !token.isEmpty()) {
                                sink.next(ServerSentEvent.<String>builder()
                                        .event("token")
                                        .data(token)
                                        .build());
                            }
                        }
                    }
                }

                long llmMs = System.currentTimeMillis() - llmStart;
                Map<String, Object> debug = new LinkedHashMap<>();
                debug.put("model", resolvedModel);
                debug.put("prompt", effectiveMessage);
                debug.put("imageCount", stored.size());
                debug.put("images", stored.stream().map(imageStore::toDto).toList());
                debug.put("ocrEnabled", runOcr);
                if (ocr != null) {
                    debug.put("ocr", ocr);
                    debug.put("ocrTimeMs", ocrMs);
                }
                debug.put("llmTimeMs", llmMs);
                debug.put("totalTimeMs", ocrMs + llmMs);
                debug.put("answerLength", answer.length());
                sink.next(ServerSentEvent.<String>builder()
                        .event("meta")
                        .data(objectMapper.writeValueAsString(Map.of("debug", debug)))
                        .build());
                sink.complete();
            } catch (Exception e) {
                if (!sink.isCancelled()) {
                    sink.next(ServerSentEvent.<String>builder()
                            .event("token")
                            .data("\n\n[Vision model error: " + e.getMessage() + "]")
                            .build());
                    sink.complete();
                }
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    private String resolveModel(String model) {
        List<String> installed = suggestedModels(ollamaModelService.listInstalledModels());
        if (model != null && !model.isBlank()) {
            return model.trim();
        }
        if (!installed.isEmpty()) {
            return installed.getFirst();
        }
        return properties.getDefaultModel();
    }

    private String parseToken(String line, StringBuilder answer) {
        if (line == null || line.isBlank()) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(line);
            String content = root.path("message").path("content").asText(null);
            if (content != null && !content.isEmpty()) {
                answer.append(content);
                return content;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public List<String> suggestedModels(List<String> installed) {
        List<String> preferred = new ArrayList<>();
        List<String> others = new ArrayList<>();
        for (String name : installed) {
            String lower = name.toLowerCase();
            boolean vision = lower.contains("vl")
                    || lower.contains("vision")
                    || lower.contains("llava")
                    || lower.contains("bakllava")
                    || lower.contains("moondream")
                    || lower.contains("minicpm-v");
            if (!vision) {
                continue;
            }
            if (lower.contains("qwen2.5vl") || lower.contains("qwen2-vl") || lower.contains("qwen2.5-vl")) {
                preferred.add(0, name);
            } else if (lower.contains("llava")) {
                preferred.add(name);
            } else {
                others.add(name);
            }
        }
        preferred.addAll(others);
        return preferred;
    }
}
