package com.gaurav.jarvis.controller;

import com.gaurav.jarvis.service.OllamaModelService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST layer only — exposes which Ollama models are installed so the
 * frontend can populate its model dropdown without any hardcoded list.
 */
@RestController
@RequestMapping("/api")
public class ModelController {

    private final OllamaModelService ollamaModelService;

    public ModelController(OllamaModelService ollamaModelService) {
        this.ollamaModelService = ollamaModelService;
    }

    @GetMapping("/models")
    public List<String> listModels() {
        // Embedding-only models (e.g. nomic-embed-text) must not appear in the chat dropdown —
        // Ollama returns HTTP 400 if they are used with /api/chat.
        return ollamaModelService.listChatModels();
    }
}
