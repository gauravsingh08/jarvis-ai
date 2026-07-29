package com.gaurav.jarvis.controller;

import com.gaurav.jarvis.dto.EmbeddingRequestDto;
import com.gaurav.jarvis.dto.EmbeddingResponseDto;
import com.gaurav.jarvis.dto.SimilarityRequestDto;
import com.gaurav.jarvis.dto.SimilarityResponseDto;
import com.gaurav.jarvis.service.OllamaModelService;
import com.gaurav.jarvis.service.embedding.EmbeddingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST layer for embedding generation and semantic similarity demos.
 * No business logic — delegates to EmbeddingService / OllamaModelService.
 */
@RestController
@RequestMapping("/api/embeddings")
public class EmbeddingController {

    private final EmbeddingService embeddingService;
    private final OllamaModelService ollamaModelService;

    public EmbeddingController(EmbeddingService embeddingService, OllamaModelService ollamaModelService) {
        this.embeddingService = embeddingService;
        this.ollamaModelService = ollamaModelService;
    }

    @PostMapping
    public EmbeddingResponseDto embed(@Valid @RequestBody EmbeddingRequestDto request) {
        return embeddingService.embedText(request.text(), request.model());
    }

    @PostMapping("/similarity")
    public SimilarityResponseDto similarity(@Valid @RequestBody SimilarityRequestDto request) {
        return embeddingService.compare(request.textA(), request.textB(), request.model());
    }

    @GetMapping("/models")
    public List<String> listEmbeddingModels() {
        return ollamaModelService.listEmbeddingModels();
    }
}
