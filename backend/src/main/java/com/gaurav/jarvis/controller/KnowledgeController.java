package com.gaurav.jarvis.controller;

import com.gaurav.jarvis.dto.KnowledgeDocumentDto;
import com.gaurav.jarvis.dto.KnowledgeStatsDto;
import com.gaurav.jarvis.dto.KnowledgeUploadResponse;
import com.gaurav.jarvis.service.knowledge.KnowledgeService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    public KnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @PostMapping("/documents")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public KnowledgeUploadResponse upload(@RequestParam("file") MultipartFile file) {
        return knowledgeService.upload(file);
    }

    @GetMapping("/documents")
    public List<KnowledgeDocumentDto> list(@RequestParam(value = "q", required = false) String q) {
        return knowledgeService.list(q);
    }

    @GetMapping("/documents/{id}")
    public KnowledgeDocumentDto get(@PathVariable String id) {
        return knowledgeService.get(id);
    }

    @DeleteMapping("/documents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        knowledgeService.delete(id);
    }

    @PostMapping("/documents/{id}/reindex")
    public KnowledgeDocumentDto reindex(@PathVariable String id) {
        return knowledgeService.reindex(id);
    }

    @GetMapping("/documents/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable String id) {
        Resource resource = knowledgeService.download(id);
        String filename = knowledgeService.downloadFilename(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    @GetMapping("/stats")
    public KnowledgeStatsDto stats() {
        return knowledgeService.stats();
    }
}
