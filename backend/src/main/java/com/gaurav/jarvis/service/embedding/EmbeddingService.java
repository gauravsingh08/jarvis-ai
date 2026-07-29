package com.gaurav.jarvis.service.embedding;

import com.gaurav.jarvis.config.EmbeddingProperties;
import com.gaurav.jarvis.domain.EmbeddingContentType;
import com.gaurav.jarvis.dto.EmbeddingResponseDto;
import com.gaurav.jarvis.dto.SimilarityResponseDto;
import com.gaurav.jarvis.exception.EmbeddingException;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates dense vector embeddings via Spring AI's EmbeddingModel (Ollama).
 *
 * Phase 6: TEXT only.
 * Later phases can call {@link #embed(EmbeddingContentType, String, String)} after
 * extracting text (or multimodal features) from PDF / IMAGE / AUDIO / VIDEO.
 */
@Service
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingProperties embeddingProperties;

    public EmbeddingService(EmbeddingModel embeddingModel, EmbeddingProperties embeddingProperties) {
        this.embeddingModel = embeddingModel;
        this.embeddingProperties = embeddingProperties;
    }

    public EmbeddingResponseDto embedText(String text, String modelOverride) {
        return embed(EmbeddingContentType.TEXT, text, modelOverride);
    }

    public EmbeddingResponseDto embed(EmbeddingContentType contentType, String content, String modelOverride) {
        if (contentType == null) {
            contentType = EmbeddingContentType.TEXT;
        }
        if (contentType != EmbeddingContentType.TEXT) {
            throw new EmbeddingException(
                    "Embedding content type " + contentType + " is not supported yet. Phase 6 supports TEXT only.");
        }
        if (content == null || content.isBlank()) {
            throw new EmbeddingException("Text must not be blank");
        }

        String model = resolveModel(modelOverride);
        long started = System.nanoTime();

        try {
            float[] vector = callEmbeddingModel(content.trim(), model);
            long elapsedMs = (System.nanoTime() - started) / 1_000_000L;
            List<Double> values = toDoubleList(vector);
            long responseSizeBytes = estimateResponseBytes(model, values);

            return new EmbeddingResponseDto(
                    model,
                    values.size(),
                    values,
                    elapsedMs,
                    responseSizeBytes
            );
        } catch (EmbeddingException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new EmbeddingException(
                    "Embedding model unavailable or invalid. Is Ollama running and is '"
                            + model + "' installed? Try: ollama pull " + model,
                    ex
            );
        }
    }

    public SimilarityResponseDto compare(String textA, String textB, String modelOverride) {
        if (textA == null || textA.isBlank() || textB == null || textB.isBlank()) {
            throw new EmbeddingException("Both textA and textB must not be blank");
        }

        String model = resolveModel(modelOverride);
        long started = System.nanoTime();

        try {
            float[] vectorA = callEmbeddingModel(textA.trim(), model);
            float[] vectorB = callEmbeddingModel(textB.trim(), model);
            double cosine = CosineSimilarity.compute(vectorA, vectorB);
            long elapsedMs = (System.nanoTime() - started) / 1_000_000L;

            return new SimilarityResponseDto(
                    model,
                    vectorA.length,
                    cosine,
                    CosineSimilarity.toPercent(cosine),
                    elapsedMs
            );
        } catch (EmbeddingException ex) {
            throw ex;
        } catch (IllegalArgumentException ex) {
            throw new EmbeddingException(ex.getMessage(), ex);
        } catch (Exception ex) {
            throw new EmbeddingException(
                    "Embedding model unavailable or invalid. Is Ollama running and is '"
                            + model + "' installed?",
                    ex
            );
        }
    }

    /**
     * Returns the raw float vector for storage / ANN search.
     * Preferred by VectorStoreService (avoids Double boxing round-trip).
     */
    public float[] embedToVector(String text, String modelOverride) {
        if (text == null || text.isBlank()) {
            throw new EmbeddingException("Text must not be blank");
        }
        String model = resolveModel(modelOverride);
        try {
            return callEmbeddingModel(text.trim(), model);
        } catch (EmbeddingException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new EmbeddingException(
                    "Embedding model unavailable or invalid. Is Ollama running and is '"
                            + model + "' installed?",
                    ex
            );
        }
    }

    public String resolveEmbeddingModel(String modelOverride) {
        return resolveModel(modelOverride);
    }

    private float[] callEmbeddingModel(String text, String model) {
        OllamaOptions options = OllamaOptions.builder().model(model).build();
        EmbeddingRequest request = new EmbeddingRequest(List.of(text), options);
        EmbeddingResponse response = embeddingModel.call(request);

        if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
            throw new EmbeddingException("Embedding model returned an empty result");
        }

        float[] output = response.getResult().getOutput();
        if (output.length == 0) {
            throw new EmbeddingException("Embedding model returned an empty vector");
        }
        return output;
    }

    private String resolveModel(String modelOverride) {
        if (modelOverride != null && !modelOverride.isBlank()) {
            return modelOverride.trim();
        }
        String configured = embeddingProperties.getDefaultModel();
        if (configured == null || configured.isBlank()) {
            throw new EmbeddingException("No embedding model configured");
        }
        return configured.trim();
    }

    private static List<Double> toDoubleList(float[] vector) {
        List<Double> values = new ArrayList<>(vector.length);
        for (float v : vector) {
            values.add((double) v);
        }
        return values;
    }

    private static long estimateResponseBytes(String model, List<Double> values) {
        long bytes = model.getBytes(StandardCharsets.UTF_8).length;
        for (Double v : values) {
            bytes += String.valueOf(v).length() + 1;
        }
        bytes += 64;
        return bytes;
    }
}
