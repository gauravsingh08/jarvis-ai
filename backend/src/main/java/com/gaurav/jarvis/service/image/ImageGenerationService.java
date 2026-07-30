package com.gaurav.jarvis.service.image;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaurav.jarvis.config.ImageGenerationProperties;
import com.gaurav.jarvis.dto.image.GeneratedImageDto;
import com.gaurav.jarvis.dto.image.ImageEditRequest;
import com.gaurav.jarvis.dto.image.ImageGenerateRequest;
import com.gaurav.jarvis.dto.image.PromptTemplateDto;
import com.gaurav.jarvis.exception.DocumentTooLargeException;
import com.gaurav.jarvis.exception.ImageGenerationException;
import com.gaurav.jarvis.exception.UnsupportedDocumentException;
import com.gaurav.jarvis.persistence.entity.GeneratedImageEntity;
import com.gaurav.jarvis.persistence.repository.GeneratedImageRepository;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ImageGenerationService {

    private final ImageGenerationProperties properties;
    private final ComfyUiImageModelClient comfyUiClient;
    private final PlaceholderImageModelClient placeholderClient;
    private final PromptTemplateService promptTemplateService;
    private final GeneratedImageRepository repository;
    private final ObjectMapper objectMapper;

    public ImageGenerationService(
            ImageGenerationProperties properties,
            ComfyUiImageModelClient comfyUiClient,
            PlaceholderImageModelClient placeholderClient,
            PromptTemplateService promptTemplateService,
            GeneratedImageRepository repository,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.comfyUiClient = comfyUiClient;
        this.placeholderClient = placeholderClient;
        this.promptTemplateService = promptTemplateService;
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> status() {
        boolean comfyUp = comfyUiClient.isAvailable();
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("configuredProvider", properties.getProvider());
        status.put("comfyuiAvailable", comfyUp);
        status.put("placeholderAvailable", true);
        status.put("requireProvider", properties.isRequireProvider());
        status.put("ready", comfyUp || (!properties.isRequireProvider() && "placeholder".equalsIgnoreCase(properties.getProvider())));
        status.put("activeProvider", resolveClientForStatus().providerId());
        status.put("defaultModel", properties.getDefaultModel());
        status.put("comfyuiBaseUrl", properties.getComfyui().getBaseUrl());
        status.put("checkpoint", properties.getComfyui().getCheckpoint());
        if (!comfyUp) {
            status.put("setupHint",
                    "ComfyUI is not reachable at " + properties.getComfyui().getBaseUrl()
                            + ". Start ComfyUI and place " + properties.getComfyui().getCheckpoint()
                            + " in models/checkpoints/. See docs/phase9-multimodal.md.");
        }
        return status;
    }

    private ImageModelClient resolveClientForStatus() {
        String configured = properties.getProvider() == null ? "comfyui" : properties.getProvider().toLowerCase(Locale.ROOT);
        if ("placeholder".equals(configured)) {
            return placeholderClient;
        }
        if (comfyUiClient.isAvailable()) {
            return comfyUiClient;
        }
        return properties.isRequireProvider() ? comfyUiClient : placeholderClient;
    }

    public GeneratedImageDto generate(ImageGenerateRequest request) {
        if (request.getPrompt() == null || request.getPrompt().isBlank()) {
            throw new ImageGenerationException("prompt must not be blank");
        }
        applyTemplate(request);
        ImageModelRequest modelRequest = toModelRequest(request, 1.0);
        long start = System.currentTimeMillis();
        ImageModelClient client = resolveClient();
        ImageModelResult result;
        try {
            result = client.generate(modelRequest);
        } catch (RuntimeException primaryError) {
            if (client.providerId().equals("placeholder") || properties.isRequireProvider()) {
                throw primaryError;
            }
            result = placeholderClient.generate(modelRequest);
            Map<String, Object> meta = new LinkedHashMap<>(result.meta());
            meta.put("fallbackFrom", client.providerId());
            meta.put("fallbackReason", primaryError.getMessage());
            result = new ImageModelResult(result.imageBytes(), result.contentType(), result.provider(), meta);
        }
        return persist("GENERATE", modelRequest, result, System.currentTimeMillis() - start);
    }

    public GeneratedImageDto edit(MultipartFile image, ImageEditRequest request) {
        if (image == null || image.isEmpty()) {
            throw new ImageGenerationException("image is required for editing");
        }
        validateImage(image);
        String prompt = resolveEditPrompt(request);
        if (prompt == null || prompt.isBlank()) {
            throw new ImageGenerationException("prompt or editPreset is required");
        }

        ImageGenerateRequest shell = new ImageGenerateRequest();
        shell.setPrompt(prompt);
        shell.setNegativePrompt(request.getNegativePrompt());
        shell.setModel(request.getModel());
        shell.setSteps(request.getSteps());
        shell.setCfgScale(request.getCfgScale());
        shell.setSeed(request.getSeed());
        shell.setWidth(properties.getDefaultWidth());
        shell.setHeight(properties.getDefaultHeight());

        double denoise = request.getDenoise() != null ? request.getDenoise() : 0.55;
        ImageModelRequest modelRequest = toModelRequest(shell, denoise);
        long start = System.currentTimeMillis();
        ImageModelClient client = resolveClient();
        try {
            byte[] bytes = image.getBytes();
            ImageModelResult result;
            try {
                result = client.edit(modelRequest, bytes, image.getContentType());
            } catch (RuntimeException primaryError) {
                if (client.providerId().equals("placeholder") || properties.isRequireProvider()) {
                    throw primaryError;
                }
                result = placeholderClient.edit(modelRequest, bytes, image.getContentType());
                Map<String, Object> meta = new LinkedHashMap<>(result.meta());
                meta.put("fallbackFrom", client.providerId());
                meta.put("fallbackReason", primaryError.getMessage());
                meta.put("editPreset", request.getEditPreset());
                result = new ImageModelResult(result.imageBytes(), result.contentType(), result.provider(), meta);
            }
            return persist("EDIT", modelRequest, result, System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new ImageGenerationException("Failed to read source image", e);
        }
    }

    public List<GeneratedImageDto> history() {
        return repository.findTop100ByOrderByCreatedAtDesc().stream().map(this::toDto).toList();
    }

    public Resource loadImage(String id) {
        GeneratedImageEntity entity = repository.findById(id)
                .orElseThrow(() -> new ImageGenerationException("Image not found: " + id));
        Path path = Path.of(entity.getFilePath());
        if (!Files.exists(path)) {
            throw new ImageGenerationException("Image file missing on disk: " + id);
        }
        return new FileSystemResource(path);
    }

    @Transactional
    public void delete(String id) {
        GeneratedImageEntity entity = repository.findById(id)
                .orElseThrow(() -> new ImageGenerationException("Image not found: " + id));
        try {
            Files.deleteIfExists(Path.of(entity.getFilePath()));
        } catch (IOException ignored) {
            // best-effort
        }
        repository.delete(entity);
    }

    private ImageModelClient resolveClient() {
        String configured = properties.getProvider() == null ? "comfyui" : properties.getProvider().toLowerCase(Locale.ROOT);
        if ("placeholder".equals(configured)) {
            return placeholderClient;
        }
        if (comfyUiClient.isAvailable()) {
            return comfyUiClient;
        }
        if (properties.isRequireProvider()) {
            throw new ImageGenerationException(
                    "ComfyUI is not reachable at " + properties.getComfyui().getBaseUrl()
                            + ". Start ComfyUI with checkpoint '"
                            + properties.getComfyui().getCheckpoint()
                            + "' (models/checkpoints/), then retry. See docs/phase9-multimodal.md");
        }
        return placeholderClient;
    }

    private void applyTemplate(ImageGenerateRequest request) {
        PromptTemplateDto template = promptTemplateService.find(request.getTemplateId());
        if (template == null) {
            return;
        }
        if (request.getPrompt() == null || request.getPrompt().isBlank()) {
            request.setPrompt(template.getPrompt());
        }
        if ((request.getNegativePrompt() == null || request.getNegativePrompt().isBlank())
                && template.getNegativePrompt() != null) {
            request.setNegativePrompt(template.getNegativePrompt());
        }
        if (request.getWidth() == null) {
            request.setWidth(template.getSuggestedWidth());
        }
        if (request.getHeight() == null) {
            request.setHeight(template.getSuggestedHeight());
        }
        if (request.getSteps() == null) {
            request.setSteps(template.getSuggestedSteps());
        }
        if (request.getCfgScale() == null) {
            request.setCfgScale(template.getSuggestedCfg());
        }
    }

    private ImageModelRequest toModelRequest(ImageGenerateRequest request, double denoise) {
        int width = request.getWidth() != null ? request.getWidth() : properties.getDefaultWidth();
        int height = request.getHeight() != null ? request.getHeight() : properties.getDefaultHeight();
        int steps = request.getSteps() != null ? request.getSteps() : properties.getDefaultSteps();
        double cfg = request.getCfgScale() != null ? request.getCfgScale() : properties.getDefaultCfgScale();
        long seed = request.getSeed() != null ? request.getSeed() : ThreadLocalRandom.current().nextLong(0, Long.MAX_VALUE);
        String model = request.getModel() != null && !request.getModel().isBlank()
                ? request.getModel()
                : properties.getDefaultModel();
        double d = Math.max(0.05, Math.min(1.0, denoise));
        return new ImageModelRequest(
                request.getPrompt().trim(),
                request.getNegativePrompt(),
                model,
                clamp(width, 256, 2048),
                clamp(height, 256, 2048),
                clamp(steps, 1, 100),
                cfg,
                seed,
                d
        );
    }

    private GeneratedImageDto persist(String mode, ImageModelRequest request, ImageModelResult result, long elapsedMs) {
        try {
            Path dir = Path.of(properties.getStoragePath());
            Files.createDirectories(dir);
            String id = UUID.randomUUID().toString();
            String ext = result.contentType() != null && result.contentType().contains("jpeg") ? "jpg" : "png";
            Path file = dir.resolve(id + "." + ext);
            Files.write(file, result.imageBytes());

            Map<String, Object> developer = new LinkedHashMap<>();
            developer.put("model", request.model());
            developer.put("prompt", request.prompt());
            developer.put("negativePrompt", request.negativePrompt());
            developer.put("generationTimeMs", elapsedMs);
            developer.put("width", request.width());
            developer.put("height", request.height());
            developer.put("seed", request.seed());
            developer.put("steps", request.steps());
            developer.put("cfgScale", request.cfgScale());
            developer.put("denoise", request.denoise());
            developer.put("provider", result.provider());
            developer.put("requestTimeMs", elapsedMs);
            developer.put("requestTimeSec", Math.round(elapsedMs / 10.0) / 100.0);
            developer.putAll(result.meta());
            putMemory(developer);

            GeneratedImageEntity entity = new GeneratedImageEntity();
            entity.setId(id);
            entity.setMode(mode);
            entity.setPrompt(request.prompt());
            entity.setNegativePrompt(request.negativePrompt());
            entity.setModel(request.model());
            entity.setWidth(request.width());
            entity.setHeight(request.height());
            entity.setSteps(request.steps());
            entity.setCfgScale(request.cfgScale());
            entity.setSeed(request.seed());
            entity.setProvider(result.provider());
            entity.setFilePath(file.toAbsolutePath().toString());
            entity.setGenerationTimeMs(elapsedMs);
            entity.setCreatedAt(Instant.now());
            entity.setDeveloperJson(objectMapper.writeValueAsString(developer));
            repository.save(entity);

            return toDto(entity);
        } catch (IOException e) {
            throw new ImageGenerationException("Failed to store generated image", e);
        }
    }

    private GeneratedImageDto toDto(GeneratedImageEntity entity) {
        GeneratedImageDto dto = new GeneratedImageDto();
        dto.setId(entity.getId());
        dto.setMode(entity.getMode());
        dto.setPrompt(entity.getPrompt());
        dto.setNegativePrompt(entity.getNegativePrompt());
        dto.setModel(entity.getModel());
        dto.setWidth(entity.getWidth());
        dto.setHeight(entity.getHeight());
        dto.setSteps(entity.getSteps());
        dto.setCfgScale(entity.getCfgScale());
        dto.setSeed(entity.getSeed());
        dto.setProvider(entity.getProvider());
        dto.setImageUrl("/api/images/" + entity.getId());
        dto.setGenerationTimeMs(entity.getGenerationTimeMs());
        dto.setCreatedAt(entity.getCreatedAt());
        try {
            if (entity.getDeveloperJson() != null) {
                @SuppressWarnings("unchecked")
                Map<String, Object> developer = objectMapper.readValue(entity.getDeveloperJson(), Map.class);
                dto.setDeveloper(developer);
            }
        } catch (Exception ignored) {
            dto.setDeveloper(Map.of());
        }
        return dto;
    }

    private static void putMemory(Map<String, Object> developer) {
        try {
            MemoryMXBean memory = ManagementFactory.getMemoryMXBean();
            long used = memory.getHeapMemoryUsage().getUsed();
            long max = memory.getHeapMemoryUsage().getMax();
            developer.put("heapUsedMb", used / (1024 * 1024));
            developer.put("heapMaxMb", max > 0 ? max / (1024 * 1024) : -1);
        } catch (Exception ignored) {
            // optional
        }
    }

    private String resolveEditPrompt(ImageEditRequest request) {
        String preset = request.getEditPreset() == null ? "" : request.getEditPreset().toLowerCase(Locale.ROOT);
        String base = switch (preset) {
            case "remove-background" -> "remove the background cleanly, keep the subject sharp, transparent or solid studio backdrop";
            case "cartoon" -> "convert to clean cartoon style illustration, bold outlines, flat shading";
            case "improve-quality" -> "enhance sharpness, lighting, and detail while preserving composition";
            case "replace-background" -> "replace the background with a clean professional environment matching the prompt";
            case "change-colors" -> "restyle color palette according to the prompt while preserving subject structure";
            default -> null;
        };
        String user = request.getPrompt();
        if (base == null) {
            return user;
        }
        if (user == null || user.isBlank()) {
            return base;
        }
        return base + ". " + user;
    }

    private void validateImage(MultipartFile file) {
        if (file.getSize() > 25L * 1024 * 1024) {
            throw new DocumentTooLargeException("Image exceeds 25MB");
        }
        String name = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase(Locale.ROOT) : "";
        if (!(name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".webp"))) {
            throw new UnsupportedDocumentException("Supported edit formats: png, jpg, jpeg, webp");
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
