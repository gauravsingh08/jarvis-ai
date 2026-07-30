package com.gaurav.jarvis.controller;

import com.gaurav.jarvis.dto.image.GeneratedImageDto;
import com.gaurav.jarvis.dto.image.ImageEditRequest;
import com.gaurav.jarvis.dto.image.ImageGenerateRequest;
import com.gaurav.jarvis.dto.image.PromptTemplateDto;
import com.gaurav.jarvis.service.image.ImageGenerationService;
import com.gaurav.jarvis.service.image.PromptTemplateService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/images")
public class ImageGenerationController {

    private final ImageGenerationService imageGenerationService;
    private final PromptTemplateService promptTemplateService;

    public ImageGenerationController(
            ImageGenerationService imageGenerationService,
            PromptTemplateService promptTemplateService
    ) {
        this.imageGenerationService = imageGenerationService;
        this.promptTemplateService = promptTemplateService;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return imageGenerationService.status();
    }

    @GetMapping("/templates")
    public List<PromptTemplateDto> templates() {
        return promptTemplateService.list();
    }

    @GetMapping("/loras")
    public List<String> loras() {
        return imageGenerationService.listLoras();
    }

    @PostMapping("/generate")
    public GeneratedImageDto generate(@RequestBody ImageGenerateRequest request) {
        return imageGenerationService.generate(request);
    }

    @PostMapping(value = "/edit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public GeneratedImageDto edit(
            @RequestPart("image") MultipartFile image,
            @RequestPart(value = "prompt", required = false) String prompt,
            @RequestPart(value = "negativePrompt", required = false) String negativePrompt,
            @RequestPart(value = "model", required = false) String model,
            @RequestPart(value = "steps", required = false) String steps,
            @RequestPart(value = "cfgScale", required = false) String cfgScale,
            @RequestPart(value = "seed", required = false) String seed,
            @RequestPart(value = "editPreset", required = false) String editPreset,
            @RequestPart(value = "denoise", required = false) String denoise
    ) {
        ImageEditRequest request = new ImageEditRequest();
        request.setPrompt(prompt);
        request.setNegativePrompt(negativePrompt);
        request.setModel(model);
        request.setEditPreset(editPreset);
        if (steps != null && !steps.isBlank()) {
            request.setSteps(Integer.parseInt(steps));
        }
        if (cfgScale != null && !cfgScale.isBlank()) {
            request.setCfgScale(Double.parseDouble(cfgScale));
        }
        if (seed != null && !seed.isBlank()) {
            request.setSeed(Long.parseLong(seed));
        }
        if (denoise != null && !denoise.isBlank()) {
            request.setDenoise(Double.parseDouble(denoise));
        }
        return imageGenerationService.edit(image, request);
    }

    @GetMapping("/history")
    public List<GeneratedImageDto> history() {
        return imageGenerationService.history();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Resource> file(@PathVariable String id) {
        Resource resource = imageGenerationService.loadImage(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .body(resource);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        imageGenerationService.delete(id);
    }
}
