package com.gaurav.jarvis.controller;

import com.gaurav.jarvis.dto.StoreVectorRequest;
import com.gaurav.jarvis.dto.UpdateVectorRequest;
import com.gaurav.jarvis.dto.VectorRecordResponse;
import com.gaurav.jarvis.dto.VectorSearchRequest;
import com.gaurav.jarvis.dto.VectorSearchResponse;
import com.gaurav.jarvis.service.vector.VectorStoreService;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/vector")
@ConditionalOnProperty(prefix = "jarvis.vector", name = "enabled", havingValue = "true", matchIfMissing = true)
public class VectorController {

    private final VectorStoreService vectorStoreService;

    public VectorController(VectorStoreService vectorStoreService) {
        this.vectorStoreService = vectorStoreService;
    }

    @PostMapping("/search")
    public VectorSearchResponse search(@Valid @RequestBody VectorSearchRequest request) {
        return vectorStoreService.search(request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VectorRecordResponse store(@Valid @RequestBody StoreVectorRequest request) {
        return vectorStoreService.store(request);
    }

    @GetMapping("/{id}")
    public VectorRecordResponse get(@PathVariable UUID id) {
        return vectorStoreService.getById(id);
    }

    @PutMapping("/{id}")
    public VectorRecordResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateVectorRequest request) {
        return vectorStoreService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        vectorStoreService.delete(id);
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return Map.of("count", vectorStoreService.count());
    }
}
