package com.gaurav.jarvis.service.rag;

import com.gaurav.jarvis.config.KnowledgeProperties;
import com.gaurav.jarvis.domain.KnowledgeMetadataKeys;
import com.gaurav.jarvis.dto.VectorSearchRequest;
import com.gaurav.jarvis.dto.VectorSearchResponse;
import com.gaurav.jarvis.service.vector.VectorStoreService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class RetrievalService {

    private final VectorStoreService vectorStoreService;
    private final KnowledgeProperties knowledgeProperties;

    public RetrievalService(VectorStoreService vectorStoreService, KnowledgeProperties knowledgeProperties) {
        this.vectorStoreService = vectorStoreService;
        this.knowledgeProperties = knowledgeProperties;
    }

    public RetrievalResult retrieve(String question) {
        VectorSearchRequest request = new VectorSearchRequest();
        request.setText(question);
        // Fetch a wider pool then keep knowledge-tagged hits (excludes Phase 7 sample seed).
        request.setTopK(Math.max(knowledgeProperties.getTopK() * 3, knowledgeProperties.getTopK()));
        request.setMinSimilarity(knowledgeProperties.getMinSimilarity());
        request.setEmbeddingModel(knowledgeProperties.getEmbeddingModel());

        VectorSearchResponse response = vectorStoreService.search(request);

        List<RetrievedChunk> selected = new ArrayList<>();
        int used = 0;
        int budget = knowledgeProperties.getMaxContextChars();
        int limit = knowledgeProperties.getTopK();

        for (VectorSearchResponse.Hit hit : response.getResults()) {
            Map<String, Object> meta = hit.getMetadata() != null ? hit.getMetadata() : Map.of();
            if (!meta.containsKey(KnowledgeMetadataKeys.KNOWLEDGE_DOCUMENT_ID)) {
                continue;
            }
            String content = hit.getContent() != null ? hit.getContent() : "";
            if (used > 0 && used + content.length() > budget) {
                break;
            }
            selected.add(new RetrievedChunk(
                    hit.getId(),
                    hit.getDocumentId(),
                    hit.getChunkId(),
                    content,
                    hit.getSimilarity(),
                    hit.getSimilarityPercent(),
                    meta,
                    hit.getEmbeddingModel(),
                    stringMeta(meta, KnowledgeMetadataKeys.KNOWLEDGE_DOCUMENT_ID),
                    stringMeta(meta, KnowledgeMetadataKeys.DOCUMENT_NAME),
                    intMeta(meta, KnowledgeMetadataKeys.PAGE_NUMBER),
                    intMeta(meta, KnowledgeMetadataKeys.CHUNK_NUMBER)
            ));
            used += content.length();
            if (selected.size() >= limit) {
                break;
            }
        }

        return new RetrievalResult(
                selected,
                response.getEmbeddingModel(),
                knowledgeProperties.getTopK(),
                knowledgeProperties.getMinSimilarity(),
                response.getEmbeddingTimeMs(),
                response.getDatabaseSearchTimeMs(),
                used
        );
    }

    private static String stringMeta(Map<String, Object> meta, String key) {
        Object v = meta.get(key);
        return v != null ? String.valueOf(v) : null;
    }

    private static Integer intMeta(Map<String, Object> meta, String key) {
        Object v = meta.get(key);
        if (v instanceof Number n) {
            return n.intValue();
        }
        if (v != null) {
            try {
                return Integer.parseInt(String.valueOf(v));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
