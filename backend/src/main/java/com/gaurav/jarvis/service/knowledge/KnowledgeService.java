package com.gaurav.jarvis.service.knowledge;

import com.gaurav.jarvis.config.KnowledgeProperties;
import com.gaurav.jarvis.domain.EmbeddingContentType;
import com.gaurav.jarvis.domain.KnowledgeDocumentStatus;
import com.gaurav.jarvis.domain.KnowledgeIndexStage;
import com.gaurav.jarvis.domain.KnowledgeMetadataKeys;
import com.gaurav.jarvis.dto.KnowledgeDocumentDto;
import com.gaurav.jarvis.dto.KnowledgeStatsDto;
import com.gaurav.jarvis.dto.KnowledgeUploadResponse;
import com.gaurav.jarvis.dto.StoreVectorRequest;
import com.gaurav.jarvis.exception.CorruptDocumentException;
import com.gaurav.jarvis.exception.DocumentTooLargeException;
import com.gaurav.jarvis.exception.KnowledgeDocumentNotFoundException;
import com.gaurav.jarvis.exception.KnowledgeException;
import com.gaurav.jarvis.exception.UnsupportedDocumentException;
import com.gaurav.jarvis.persistence.entity.KnowledgeDocumentEntity;
import com.gaurav.jarvis.persistence.repository.KnowledgeDocumentRepository;
import com.gaurav.jarvis.service.knowledge.reader.DocumentReader;
import com.gaurav.jarvis.service.knowledge.reader.DocumentReaderRegistry;
import com.gaurav.jarvis.service.knowledge.reader.ExtractedDocument;
import com.gaurav.jarvis.service.vector.VectorStoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class KnowledgeService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeService.class);

    private final KnowledgeDocumentRepository repository;
    private final KnowledgeProperties properties;
    private final DocumentReaderRegistry readerRegistry;
    private final ChunkingService chunkingService;
    private final VectorStoreService vectorStoreService;
    private final KnowledgeIndexingWorker indexingWorker;

    public KnowledgeService(
            KnowledgeDocumentRepository repository,
            KnowledgeProperties properties,
            DocumentReaderRegistry readerRegistry,
            ChunkingService chunkingService,
            VectorStoreService vectorStoreService,
            @Lazy KnowledgeIndexingWorker indexingWorker
    ) {
        this.repository = repository;
        this.properties = properties;
        this.readerRegistry = readerRegistry;
        this.chunkingService = chunkingService;
        this.vectorStoreService = vectorStoreService;
        this.indexingWorker = indexingWorker;
    }

    @Transactional
    public KnowledgeUploadResponse upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new KnowledgeException("File is required");
        }
        if (file.getSize() > properties.getMaxFileSizeBytes()) {
            throw new DocumentTooLargeException(
                    "File exceeds maximum size of " + properties.getMaxFileSizeMb() + " MB");
        }

        String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document";
        String extension = extensionOf(original);
        if (!isAllowed(extension)) {
            throw new UnsupportedDocumentException("Unsupported extension: ." + extension);
        }

        String id = UUID.randomUUID().toString();
        Path dir = Path.of(properties.getStoragePath(), id);
        try {
            Files.createDirectories(dir);
            Path stored = dir.resolve("original." + extension);
            Files.copy(file.getInputStream(), stored, StandardCopyOption.REPLACE_EXISTING);

            KnowledgeDocumentEntity entity = new KnowledgeDocumentEntity();
            entity.setId(id);
            entity.setOriginalFilename(original);
            entity.setContentType(file.getContentType());
            entity.setExtension(extension);
            entity.setSizeBytes(file.getSize());
            entity.setStoragePath(stored.toAbsolutePath().toString());
            entity.setStatus(KnowledgeDocumentStatus.UPLOADING);
            entity.setStage(KnowledgeIndexStage.UPLOADING);
            entity.setProgressPct(5);
            entity.setEmbeddingModel(properties.getEmbeddingModel());
            repository.save(entity);

            scheduleIndex(id);
            return KnowledgeUploadResponse.of(id, original,
                    KnowledgeDocumentStatus.UPLOADING.name(),
                    KnowledgeIndexStage.UPLOADING.name());
        } catch (IOException ex) {
            throw new KnowledgeException("Failed to store uploaded file", ex);
        }
    }

    @Transactional
    public KnowledgeDocumentDto reindex(String documentId) {
        KnowledgeDocumentEntity entity = require(documentId);
        vectorStoreService.deleteByDocumentId(documentId);
        entity.setChunkCount(0);
        entity.setEmbeddingCount(0);
        entity.setStatus(KnowledgeDocumentStatus.PROCESSING);
        entity.setStage(KnowledgeIndexStage.READING);
        entity.setProgressPct(5);
        entity.setErrorMessage(null);
        entity.setIndexedAt(null);
        repository.save(entity);
        scheduleIndex(documentId);
        return toDto(entity);
    }

    private void scheduleIndex(String documentId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    indexingWorker.indexAsync(documentId);
                }
            });
        } else {
            indexingWorker.indexAsync(documentId);
        }
    }

    public void markFailedPublic(String documentId, String message) {
        markFailed(documentId, message);
    }

    public void indexDocument(String documentId, boolean deleteExistingVectors) {
        KnowledgeDocumentEntity entity = require(documentId);
        if (deleteExistingVectors) {
            vectorStoreService.deleteByDocumentId(documentId);
        }

        updateProgress(entity, KnowledgeDocumentStatus.PROCESSING, KnowledgeIndexStage.READING, 10);
        Path path = Path.of(entity.getStoragePath());
        if (!Files.exists(path)) {
            throw new KnowledgeException("Stored file missing: " + entity.getStoragePath());
        }

        updateProgress(entity, KnowledgeDocumentStatus.PROCESSING, KnowledgeIndexStage.EXTRACTING, 25);
        DocumentReader reader = readerRegistry.resolve(entity.getOriginalFilename(), entity.getContentType());
        ExtractedDocument extracted;
        try {
            extracted = reader.extract(path);
        } catch (CorruptDocumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new CorruptDocumentException("Failed to extract text: " + ex.getMessage(), ex);
        }

        entity.setPageCount(extracted.pageCount());
        updateProgress(entity, KnowledgeDocumentStatus.PROCESSING, KnowledgeIndexStage.CHUNKING, 40);

        List<TextChunk> chunks = chunkingService.chunk(extracted);
        if (chunks.isEmpty()) {
            throw new KnowledgeException("No text content could be extracted from the document");
        }

        updateProgress(entity, KnowledgeDocumentStatus.PROCESSING, KnowledgeIndexStage.EMBEDDING, 55);
        String model = properties.getEmbeddingModel();
        String contentType = mapContentType(entity.getExtension()).name();
        int stored = 0;
        for (TextChunk chunk : chunks) {
            Map<String, Object> metadata = new HashMap<>();
            metadata.put(KnowledgeMetadataKeys.KNOWLEDGE_DOCUMENT_ID, documentId);
            metadata.put(KnowledgeMetadataKeys.DOCUMENT_NAME, entity.getOriginalFilename());
            metadata.put(KnowledgeMetadataKeys.PAGE_NUMBER, chunk.pageNumber());
            metadata.put(KnowledgeMetadataKeys.CHUNK_NUMBER, chunk.chunkNumber());
            metadata.put(KnowledgeMetadataKeys.CHAR_COUNT, chunk.charCount());
            metadata.put(KnowledgeMetadataKeys.SOURCE, KnowledgeMetadataKeys.SOURCE_VALUE);

            StoreVectorRequest request = new StoreVectorRequest();
            request.setDocumentId(documentId);
            request.setChunkId("chunk-" + chunk.chunkNumber());
            request.setContent(chunk.text());
            request.setEmbeddingModel(model);
            request.setMetadata(metadata);
            request.setContentType(contentType);
            vectorStoreService.store(request);
            stored++;

            int pct = 55 + (int) ((stored / (double) chunks.size()) * 35);
            entity.setProgressPct(Math.min(90, pct));
            entity.setChunkCount(stored);
            entity.setEmbeddingCount(stored);
            repository.save(entity);
        }

        updateProgress(entity, KnowledgeDocumentStatus.PROCESSING, KnowledgeIndexStage.SAVING, 95);
        entity.setStatus(KnowledgeDocumentStatus.INDEXED);
        entity.setStage(KnowledgeIndexStage.COMPLETED);
        entity.setProgressPct(100);
        entity.setChunkCount(stored);
        entity.setEmbeddingCount(stored);
        entity.setEmbeddingModel(model);
        entity.setIndexedAt(Instant.now());
        entity.setErrorMessage(null);
        repository.save(entity);
        log.info("Indexed knowledge document {} with {} chunks", documentId, stored);
    }

    @Transactional(readOnly = true)
    public List<KnowledgeDocumentDto> list(String q) {
        List<KnowledgeDocumentEntity> entities = (q == null || q.isBlank())
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findByOriginalFilenameContainingIgnoreCaseOrderByCreatedAtDesc(q.trim());
        return entities.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public KnowledgeDocumentDto get(String id) {
        return toDto(require(id));
    }

    @Transactional
    public void delete(String id) {
        KnowledgeDocumentEntity entity = require(id);
        vectorStoreService.deleteByDocumentId(id);
        try {
            Path path = Path.of(entity.getStoragePath());
            Files.deleteIfExists(path);
            Path parent = path.getParent();
            if (parent != null) {
                try (var stream = Files.list(parent)) {
                    if (stream.findAny().isEmpty()) {
                        Files.deleteIfExists(parent);
                    }
                }
            }
        } catch (IOException ex) {
            log.warn("Could not delete knowledge file for {}: {}", id, ex.getMessage());
        }
        repository.delete(entity);
    }

    @Transactional(readOnly = true)
    public Resource download(String id) {
        KnowledgeDocumentEntity entity = require(id);
        Path path = Path.of(entity.getStoragePath());
        if (!Files.exists(path)) {
            throw new KnowledgeException("Original file is missing on disk");
        }
        return new FileSystemResource(path);
    }

    @Transactional(readOnly = true)
    public String downloadFilename(String id) {
        return require(id).getOriginalFilename();
    }

    @Transactional(readOnly = true)
    public KnowledgeStatsDto stats() {
        KnowledgeStatsDto dto = new KnowledgeStatsDto();
        long totalDocs = repository.count();
        Long chunks = repository.sumChunkCountByStatus(KnowledgeDocumentStatus.INDEXED);
        long chunkTotal = chunks != null ? chunks : 0L;
        dto.setTotalDocuments(totalDocs);
        dto.setTotalChunks(chunkTotal);
        dto.setTotalEmbeddings(chunkTotal);
        dto.setEmbeddingModel(properties.getEmbeddingModel());
        dto.setLastIndexedAt(repository.findLatestIndexedAt(KnowledgeDocumentStatus.INDEXED));
        List<KnowledgeDocumentEntity> all = repository.findAllByOrderByCreatedAtDesc();
        if (!all.isEmpty()) {
            dto.setLastUploadAt(all.getFirst().getCreatedAt());
        }
        dto.setAverageChunkSize(chunkTotal > 0 ? (double) properties.getChunkSize() : 0.0);
        dto.setVectorDatabase("PostgreSQL + pgvector");
        return dto;
    }

    private void updateProgress(
            KnowledgeDocumentEntity entity,
            KnowledgeDocumentStatus status,
            KnowledgeIndexStage stage,
            int pct
    ) {
        entity.setStatus(status);
        entity.setStage(stage);
        entity.setProgressPct(pct);
        repository.save(entity);
    }

    private void markFailed(String documentId, String message) {
        repository.findById(documentId).ifPresent(entity -> {
            entity.setStatus(KnowledgeDocumentStatus.FAILED);
            entity.setStage(KnowledgeIndexStage.FAILED);
            entity.setErrorMessage(message);
            repository.save(entity);
        });
    }

    private KnowledgeDocumentEntity require(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new KnowledgeDocumentNotFoundException(id));
    }

    private boolean isAllowed(String extension) {
        return properties.getAllowedExtensions().stream()
                .anyMatch(ext -> ext.equalsIgnoreCase(extension));
    }

    private static String extensionOf(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    private static EmbeddingContentType mapContentType(String extension) {
        return switch (extension.toLowerCase(Locale.ROOT)) {
            case "pdf" -> EmbeddingContentType.PDF;
            case "docx" -> EmbeddingContentType.WORD;
            default -> EmbeddingContentType.TEXT;
        };
    }

    private KnowledgeDocumentDto toDto(KnowledgeDocumentEntity entity) {
        KnowledgeDocumentDto dto = new KnowledgeDocumentDto();
        dto.setId(entity.getId());
        dto.setOriginalFilename(entity.getOriginalFilename());
        dto.setContentType(entity.getContentType());
        dto.setExtension(entity.getExtension());
        dto.setSizeBytes(entity.getSizeBytes());
        dto.setStatus(entity.getStatus().name());
        dto.setStage(entity.getStage().name());
        dto.setProgressPct(entity.getProgressPct());
        dto.setPageCount(entity.getPageCount());
        dto.setChunkCount(entity.getChunkCount());
        dto.setEmbeddingCount(entity.getEmbeddingCount());
        dto.setEmbeddingModel(entity.getEmbeddingModel());
        dto.setErrorMessage(entity.getErrorMessage());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        dto.setIndexedAt(entity.getIndexedAt());
        return dto;
    }
}
