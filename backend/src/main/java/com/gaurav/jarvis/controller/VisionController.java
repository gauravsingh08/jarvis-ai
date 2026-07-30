package com.gaurav.jarvis.controller;

import com.gaurav.jarvis.dto.vision.OcrResultDto;
import com.gaurav.jarvis.dto.vision.VisionImageDto;
import com.gaurav.jarvis.dto.vision.VisionStatusDto;
import com.gaurav.jarvis.service.OllamaModelService;
import com.gaurav.jarvis.service.vision.VisionService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.util.List;

@RestController
@RequestMapping("/api/vision")
public class VisionController {

    private final VisionService visionService;
    private final OllamaModelService ollamaModelService;

    public VisionController(VisionService visionService, OllamaModelService ollamaModelService) {
        this.visionService = visionService;
        this.ollamaModelService = ollamaModelService;
    }

    @GetMapping("/models")
    public List<String> models() {
        return visionService.suggestedModels(ollamaModelService.listInstalledModels());
    }

    @GetMapping("/status")
    public VisionStatusDto status() {
        return visionService.status();
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<VisionImageDto> upload(@RequestParam("images") List<MultipartFile> images) {
        return visionService.upload(images);
    }

    @GetMapping("/images/{id}")
    public ResponseEntity<Resource> image(@PathVariable String id) {
        Resource resource = visionService.loadImage(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .body(resource);
    }

    @PostMapping(value = "/ocr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OcrResultDto ocr(
            @RequestParam("images") List<MultipartFile> images,
            @RequestParam(value = "model", required = false) String model
    ) {
        return visionService.ocr(images, model);
    }

    @PostMapping(value = "/chat/stream", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> stream(
            @RequestParam("message") String message,
            @RequestParam(value = "model", required = false) String model,
            @RequestParam(value = "temperature", required = false) Double temperature,
            @RequestParam(value = "runOcr", defaultValue = "false") boolean runOcr,
            @RequestParam("images") List<MultipartFile> images
    ) {
        visionService.ensureVisionModelInstalled(model);
        return visionService.streamVisionChat(message, model, temperature, runOcr, images);
    }
}
