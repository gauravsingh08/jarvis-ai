package com.gaurav.jarvis.advancededitor.worker;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaurav.jarvis.advancededitor.config.AdvancedEditorProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class AdvancedEditorWorkerClient {

    private static final Logger log = LoggerFactory.getLogger(AdvancedEditorWorkerClient.class);

    private final AdvancedEditorProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public AdvancedEditorWorkerClient(AdvancedEditorProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        HttpClient jdkClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(jdkClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(Math.max(30, properties.getWorker().getTimeoutSeconds())));
        this.restClient = RestClient.builder()
                .baseUrl(trimSlash(properties.getWorker().getBaseUrl()))
                .requestFactory(requestFactory)
                .build();
    }

    public boolean isHealthy() {
        if (!properties.getWorker().isEnabled()) {
            return false;
        }
        try {
            String body = restClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(String.class);
            return body != null && body.contains("\"ok\"");
        } catch (Exception ex) {
            log.debug("Advanced editor worker health check failed: {}", ex.getMessage());
            return false;
        }
    }

    public WorkerRunResult run(String capability, String modelId, Path image, Path maskOrNull, String prompt, Map<String, Object> params) {
        if (!properties.getWorker().isEnabled()) {
            throw new IllegalStateException("Advanced editor worker is disabled");
        }
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("capability", capability);
            body.put("modelId", modelId);
            body.put("imagePath", image.toAbsolutePath().toString());
            if (maskOrNull != null) {
                body.put("maskPath", maskOrNull.toAbsolutePath().toString());
            }
            body.put("prompt", prompt == null ? "" : prompt);
            body.put("params", params == null ? Map.of() : params);

            String response = restClient.post()
                    .uri("/v1/run")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(response == null ? "{}" : response);
            String outImage = textOrNull(root, "outputImage");
            String outMask = textOrNull(root, "outputMask");
            if (outImage == null || outImage.isBlank()) {
                throw new IllegalStateException("Worker response missing outputImage");
            }
            Map<String, Object> meta = objectMapper.convertValue(
                    root.path("meta").isMissingNode() ? objectMapper.createObjectNode() : root.get("meta"),
                    objectMapper.getTypeFactory().constructMapType(Map.class, String.class, Object.class)
            );
            return new WorkerRunResult(Path.of(outImage), outMask == null || outMask.isBlank() ? null : Path.of(outMask), meta);
        } catch (RestClientResponseException e) {
            throw new IllegalStateException("Worker HTTP " + e.getStatusCode().value() + ": " + e.getResponseBodyAsString(), e);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Worker run failed: " + e.getMessage(), e);
        }
    }

    private static String textOrNull(JsonNode root, String field) {
        JsonNode n = root.get(field);
        return n == null || n.isNull() ? null : n.asText();
    }

    private static String trimSlash(String url) {
        if (url == null) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public record WorkerRunResult(Path outputImage, Path outputMaskOrNull, Map<String, Object> meta) {
    }
}
