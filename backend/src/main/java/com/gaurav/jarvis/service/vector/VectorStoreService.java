package com.gaurav.jarvis.service.vector;

import com.gaurav.jarvis.config.VectorProperties;
import com.gaurav.jarvis.domain.EmbeddingContentType;
import com.gaurav.jarvis.dto.StoreVectorRequest;
import com.gaurav.jarvis.dto.UpdateVectorRequest;
import com.gaurav.jarvis.dto.VectorRecordResponse;
import com.gaurav.jarvis.dto.VectorSearchRequest;
import com.gaurav.jarvis.dto.VectorSearchResponse;
import com.gaurav.jarvis.exception.VectorNotFoundException;
import com.gaurav.jarvis.exception.VectorStoreException;
import com.gaurav.jarvis.persistence.vector.DocumentEmbedding;
import com.gaurav.jarvis.persistence.vector.DocumentEmbeddingRepository;
import com.gaurav.jarvis.service.embedding.CosineSimilarity;
import com.gaurav.jarvis.service.embedding.EmbeddingService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Application service for vector CRUD + semantic similarity search.
 *
 * Flow: Controller → VectorStoreService → EmbeddingService → PostgreSQL/pgvector
 *
 * Modality-agnostic: PDF/Word/Image/Audio/Video readers (Phase 8+) should extract
 * text (or features) and call store/search APIs — this service does not change.
 */
@Service
@ConditionalOnProperty(prefix = "jarvis.vector", name = "enabled", havingValue = "true", matchIfMissing = true)
public class VectorStoreService {

    private final DocumentEmbeddingRepository repository;
    private final EmbeddingService embeddingService;
    private final VectorProperties properties;

    public VectorStoreService(
            DocumentEmbeddingRepository repository,
            EmbeddingService embeddingService,
            VectorProperties properties
    ) {
        this.repository = repository;
        this.embeddingService = embeddingService;
        this.properties = properties;
    }

    public VectorRecordResponse store(StoreVectorRequest request) {
        String model = embeddingService.resolveEmbeddingModel(request.getEmbeddingModel());
        float[] vector = embeddingService.embedToVector(request.getContent(), model);
        validateDimensions(vector);

        DocumentEmbedding entity = new DocumentEmbedding();
        entity.setDocumentId(blankToDefault(request.getDocumentId(), "doc-" + UUID.randomUUID()));
        entity.setChunkId(blankToDefault(request.getChunkId(), "chunk-0"));
        entity.setContent(request.getContent().trim());
        entity.setEmbedding(vector);
        entity.setMetadata(request.getMetadata() != null ? new HashMap<>(request.getMetadata()) : new HashMap<>());
        entity.setEmbeddingModel(model);
        entity.setEmbeddingDimensions(vector.length);
        entity.setContentType(parseContentType(request.getContentType()));

        return toResponse(repository.insert(entity));
    }

    public VectorRecordResponse getById(UUID id) {
        return repository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new VectorNotFoundException(String.valueOf(id)));
    }

    public VectorRecordResponse update(UUID id, UpdateVectorRequest request) {
        DocumentEmbedding existing = repository.findById(id)
                .orElseThrow(() -> new VectorNotFoundException(String.valueOf(id)));

        String model = embeddingService.resolveEmbeddingModel(
                request.getEmbeddingModel() != null ? request.getEmbeddingModel() : existing.getEmbeddingModel()
        );
        float[] vector = embeddingService.embedToVector(request.getContent(), model);
        validateDimensions(vector);

        existing.setContent(request.getContent().trim());
        existing.setEmbedding(vector);
        existing.setEmbeddingModel(model);
        existing.setEmbeddingDimensions(vector.length);
        if (request.getDocumentId() != null && !request.getDocumentId().isBlank()) {
            existing.setDocumentId(request.getDocumentId().trim());
        }
        if (request.getChunkId() != null && !request.getChunkId().isBlank()) {
            existing.setChunkId(request.getChunkId().trim());
        }
        if (request.getMetadata() != null) {
            existing.setMetadata(new HashMap<>(request.getMetadata()));
        }
        if (request.getContentType() != null && !request.getContentType().isBlank()) {
            existing.setContentType(parseContentType(request.getContentType()));
        }

        return toResponse(repository.update(existing));
    }

    public void delete(UUID id) {
        repository.deleteById(id);
    }

    public VectorSearchResponse search(VectorSearchRequest request) {
        long totalStart = System.nanoTime();

        int topK = request.getTopK() != null && request.getTopK() > 0
                ? request.getTopK()
                : properties.getDefaultTopK();
        double minSimilarity = request.getMinSimilarity() != null
                ? request.getMinSimilarity()
                : properties.getDefaultMinSimilarity();
        if (minSimilarity < 0 || minSimilarity > 1) {
            throw new VectorStoreException("minSimilarity must be between 0 and 1");
        }

        String model = embeddingService.resolveEmbeddingModel(request.getEmbeddingModel());

        long embedStart = System.nanoTime();
        float[] queryVector = embeddingService.embedToVector(request.getText(), model);
        long embeddingTimeMs = (System.nanoTime() - embedStart) / 1_000_000L;
        validateDimensions(queryVector);

        long searchStart = System.nanoTime();
        List<DocumentEmbeddingRepository.SimilarityHit> hits =
                repository.searchSimilar(queryVector, topK, minSimilarity, model);
        long databaseSearchTimeMs = (System.nanoTime() - searchStart) / 1_000_000L;
        long totalRequestTimeMs = (System.nanoTime() - totalStart) / 1_000_000L;

        List<VectorSearchResponse.Hit> results = hits.stream()
                .map(hit -> new VectorSearchResponse.Hit(
                        String.valueOf(hit.embedding().getId()),
                        hit.embedding().getDocumentId(),
                        hit.embedding().getChunkId(),
                        hit.embedding().getContent(),
                        hit.similarity(),
                        CosineSimilarity.toPercent(hit.similarity()),
                        hit.embedding().getMetadata() != null ? hit.embedding().getMetadata() : Map.of(),
                        hit.embedding().getEmbeddingModel()
                ))
                .toList();

        return new VectorSearchResponse(
                request.getText(),
                model,
                topK,
                minSimilarity,
                results.size(),
                embeddingTimeMs,
                databaseSearchTimeMs,
                totalRequestTimeMs,
                results
        );
    }

    public long count() {
        return repository.count();
    }

    public void deleteByDocumentId(String documentId) {
        repository.deleteByDocumentId(documentId);
    }

    public long countByDocumentId(String documentId) {
        return repository.countByDocumentId(documentId);
    }

    /**
     * Semantic search restricted to knowledge-base chunks (metadata has knowledgeDocumentId).
     */
    public VectorSearchResponse searchKnowledge(VectorSearchRequest request) {
        long totalStart = System.nanoTime();

        int topK = request.getTopK() != null && request.getTopK() > 0
                ? request.getTopK()
                : properties.getDefaultTopK();
        double minSimilarity = request.getMinSimilarity() != null
                ? request.getMinSimilarity()
                : properties.getDefaultMinSimilarity();
        if (minSimilarity < 0 || minSimilarity > 1) {
            throw new VectorStoreException("minSimilarity must be between 0 and 1");
        }

        String model = embeddingService.resolveEmbeddingModel(request.getEmbeddingModel());

        long embedStart = System.nanoTime();
        float[] queryVector = embeddingService.embedToVector(request.getText(), model);
        long embeddingTimeMs = (System.nanoTime() - embedStart) / 1_000_000L;
        validateDimensions(queryVector);

        long searchStart = System.nanoTime();
        List<DocumentEmbeddingRepository.SimilarityHit> hits =
                repository.searchSimilarKnowledge(queryVector, topK, minSimilarity, model);
        long databaseSearchTimeMs = (System.nanoTime() - searchStart) / 1_000_000L;
        long totalRequestTimeMs = (System.nanoTime() - totalStart) / 1_000_000L;

        List<VectorSearchResponse.Hit> results = hits.stream()
                .map(hit -> new VectorSearchResponse.Hit(
                        String.valueOf(hit.embedding().getId()),
                        hit.embedding().getDocumentId(),
                        hit.embedding().getChunkId(),
                        hit.embedding().getContent(),
                        hit.similarity(),
                        CosineSimilarity.toPercent(hit.similarity()),
                        hit.embedding().getMetadata() != null ? hit.embedding().getMetadata() : Map.of(),
                        hit.embedding().getEmbeddingModel()
                ))
                .toList();

        return new VectorSearchResponse(
                request.getText(),
                model,
                topK,
                minSimilarity,
                results.size(),
                embeddingTimeMs,
                databaseSearchTimeMs,
                totalRequestTimeMs,
                results
        );
    }

    private void validateDimensions(float[] vector) {
        if (vector.length != properties.getDimensions()) {
            throw new VectorStoreException(
                    "Embedding dimensions mismatch: expected " + properties.getDimensions()
                            + " but model returned " + vector.length
            );
        }
    }

    private EmbeddingContentType parseContentType(String raw) {
        if (raw == null || raw.isBlank()) {
            return EmbeddingContentType.TEXT;
        }
        try {
            return EmbeddingContentType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new VectorStoreException("Unsupported contentType: " + raw);
        }
    }

    private VectorRecordResponse toResponse(DocumentEmbedding entity) {
        return new VectorRecordResponse(
                entity.getId(),
                entity.getDocumentId(),
                entity.getChunkId(),
                entity.getContent(),
                entity.getMetadata(),
                entity.getEmbeddingModel(),
                entity.getEmbeddingDimensions(),
                entity.getContentType() != null ? entity.getContentType().name() : EmbeddingContentType.TEXT.name(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static String blankToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
