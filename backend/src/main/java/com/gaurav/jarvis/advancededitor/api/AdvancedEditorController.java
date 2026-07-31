package com.gaurav.jarvis.advancededitor.api;

import com.gaurav.jarvis.advancededitor.application.EditJobService;
import com.gaurav.jarvis.advancededitor.dto.EditJobDto;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/advanced-editor")
public class AdvancedEditorController {

    private final EditJobService editJobService;

    public AdvancedEditorController(EditJobService editJobService) {
        this.editJobService = editJobService;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return editJobService.status();
    }

    @PostMapping(value = "/jobs", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EditJobDto> createJob(
            @RequestParam("image") MultipartFile image,
            @RequestParam("prompt") String prompt,
            @RequestParam(value = "steps", required = false) Integer steps,
            @RequestParam(value = "guidance", required = false) Double guidance,
            @RequestParam(value = "maxEdge", required = false) Integer maxEdge,
            @RequestParam(value = "width", required = false) Integer width,
            @RequestParam(value = "height", required = false) Integer height,
            @RequestParam(value = "strength", required = false) Double strength
    ) {
        try {
            EditJobDto dto = editJobService.createJob(image, prompt, steps, guidance, maxEdge, width, height, strength);
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(dto);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), ex);
        }
    }

    @GetMapping("/jobs")
    public List<EditJobDto> listJobs() {
        return editJobService.listJobs();
    }

    @GetMapping("/jobs/{id}")
    public EditJobDto getJob(@PathVariable("id") String id) {
        try {
            return editJobService.getJob(id);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        }
    }

    @PostMapping("/jobs/{id}/cancel")
    public EditJobDto cancel(@PathVariable("id") String id) {
        try {
            return editJobService.cancel(id);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        }
    }

    @PostMapping("/jobs/{id}/retry")
    public EditJobDto retry(@PathVariable("id") String id) {
        try {
            return editJobService.retry(id);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }

    @GetMapping("/jobs/{id}/artifacts/{name}")
    public ResponseEntity<Resource> artifact(
            @PathVariable("id") String id,
            @PathVariable("name") String name
    ) {
        try {
            EditJobService.ResourceArtifact artifact = editJobService.resolveArtifact(id, name);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CACHE_CONTROL, "no-store")
                    .contentType(MediaType.parseMediaType(artifact.contentType()))
                    .body(artifact.resource());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), ex);
        }
    }
}
