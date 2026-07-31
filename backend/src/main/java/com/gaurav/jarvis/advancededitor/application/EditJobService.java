package com.gaurav.jarvis.advancededitor.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaurav.jarvis.advancededitor.config.AdvancedEditorProperties;
import com.gaurav.jarvis.advancededitor.domain.EditJobStatus;
import com.gaurav.jarvis.advancededitor.domain.PipelinePlan;
import com.gaurav.jarvis.advancededitor.dto.EditJobDto;
import com.gaurav.jarvis.advancededitor.dto.StageLogDto;
import com.gaurav.jarvis.advancededitor.models.ModelAdapterRegistry;
import com.gaurav.jarvis.advancededitor.persistence.entity.AdvancedEditJobEntity;
import com.gaurav.jarvis.advancededitor.persistence.entity.AdvancedEditStageLogEntity;
import com.gaurav.jarvis.advancededitor.persistence.repository.AdvancedEditJobRepository;
import com.gaurav.jarvis.advancededitor.persistence.repository.AdvancedEditStageLogRepository;
import com.gaurav.jarvis.advancededitor.worker.AdvancedEditorWorkerClient;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class EditJobService {

    private final AdvancedEditJobRepository jobRepository;
    private final AdvancedEditStageLogRepository stageLogRepository;
    private final IntentClassifier intentClassifier;
    private final PipelinePlanner pipelinePlanner;
    private final EditJobWorker editJobWorker;
    private final AdvancedEditorProperties properties;
    private final ObjectMapper objectMapper;
    private final ModelAdapterRegistry modelAdapterRegistry;
    private final AdvancedEditorWorkerClient workerClient;

    public EditJobService(
            AdvancedEditJobRepository jobRepository,
            AdvancedEditStageLogRepository stageLogRepository,
            IntentClassifier intentClassifier,
            PipelinePlanner pipelinePlanner,
            EditJobWorker editJobWorker,
            AdvancedEditorProperties properties,
            ObjectMapper objectMapper,
            ModelAdapterRegistry modelAdapterRegistry,
            AdvancedEditorWorkerClient workerClient
    ) {
        this.jobRepository = jobRepository;
        this.stageLogRepository = stageLogRepository;
        this.intentClassifier = intentClassifier;
        this.pipelinePlanner = pipelinePlanner;
        this.editJobWorker = editJobWorker;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.modelAdapterRegistry = modelAdapterRegistry;
        this.workerClient = workerClient;
    }

    @Transactional
    public EditJobDto createJob(
            MultipartFile image,
            String prompt,
            Integer steps,
            Double guidance,
            Integer maxEdge,
            Integer width,
            Integer height,
            Double strength
    ) throws IOException {
        if (image == null || image.isEmpty()) {
            throw new IllegalArgumentException("Image is required");
        }
        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException("Prompt is required");
        }
        long running = jobRepository.countByStatusIn(List.of(EditJobStatus.QUEUED.name(), EditJobStatus.RUNNING.name()));
        if (running >= Math.max(1, properties.getMaxConcurrentJobs())) {
            throw new IllegalStateException("Another advanced edit job is already running. Wait or cancel it first.");
        }

        Map<String, Object> sdxlOptions = SdxlJobOptions.normalize(steps, guidance, maxEdge, width, height, strength);
        IntentClassifier.Classification classification = intentClassifier.classify(prompt);
        PipelinePlan plan = pipelinePlanner.plan(
                classification.intent(),
                classification.targetSlot(),
                prompt.trim(),
                sdxlOptions
        );

        String jobId = UUID.randomUUID().toString();
        Path jobDir = Path.of(properties.getStoragePath(), "jobs", jobId);
        Files.createDirectories(jobDir.resolve("stages"));

        String original = image.getOriginalFilename() == null ? "input.png" : image.getOriginalFilename();
        String ext = extensionOf(original);
        Path inputPath = jobDir.resolve("input" + ext);
        image.transferTo(inputPath);

        AdvancedEditJobEntity entity = new AdvancedEditJobEntity();
        entity.setId(jobId);
        entity.setStatus(EditJobStatus.QUEUED.name());
        entity.setPrompt(prompt.trim());
        entity.setIntent(plan.intent().name());
        entity.setTargetSlot(plan.targetSlot());
        entity.setPlanJson(objectMapper.writeValueAsString(plan));
        entity.setOptionsJson(objectMapper.writeValueAsString(sdxlOptions));
        entity.setInputPath(inputPath.toAbsolutePath().toString());
        entity.setCurrentImagePath(inputPath.toAbsolutePath().toString());
        entity.setCurrentStageIndex(0);
        entity.setTotalStages(plan.stages().size());
        entity.setProgressPercent(0);
        entity.setCancelRequested(false);
        entity.setCreatedAt(Instant.now());
        jobRepository.saveAndFlush(entity);

        // Async must start AFTER commit — otherwise PipelineEngine cannot see the new row.
        enqueueAfterCommit(jobId, 0);
        return toDto(entity, List.of());
    }

    @Transactional(readOnly = true)
    public EditJobDto getJob(String jobId) {
        AdvancedEditJobEntity entity = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown job: " + jobId));
        List<AdvancedEditStageLogEntity> logs = stageLogRepository.findByJobIdOrderByCreatedAtAscIdAsc(jobId);
        return toDto(entity, logs);
    }

    @Transactional(readOnly = true)
    public List<EditJobDto> listJobs() {
        return jobRepository.findTop50ByOrderByCreatedAtDesc().stream()
                .map(e -> toDto(e, List.of()))
                .toList();
    }

    @Transactional
    public EditJobDto cancel(String jobId) {
        AdvancedEditJobEntity entity = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown job: " + jobId));
        if (EditJobStatus.SUCCEEDED.name().equals(entity.getStatus())
                || EditJobStatus.FAILED.name().equals(entity.getStatus())
                || EditJobStatus.CANCELLED.name().equals(entity.getStatus())) {
            return toDto(entity, stageLogRepository.findByJobIdOrderByCreatedAtAscIdAsc(jobId));
        }
        entity.setCancelRequested(true);
        jobRepository.save(entity);
        return toDto(entity, stageLogRepository.findByJobIdOrderByCreatedAtAscIdAsc(jobId));
    }

    @Transactional
    public EditJobDto retry(String jobId) {
        AdvancedEditJobEntity entity = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown job: " + jobId));
        String status = entity.getStatus();
        boolean redispatchQueued = EditJobStatus.QUEUED.name().equals(status);
        boolean retryFailed = EditJobStatus.FAILED.name().equals(status);
        if (!redispatchQueued && !retryFailed) {
            throw new IllegalStateException("Only failed or stuck queued jobs can be retried");
        }
        // Same job already counts as active when QUEUED — allow re-dispatch of that one job.
        if (retryFailed) {
            long running = jobRepository.countByStatusIn(List.of(EditJobStatus.QUEUED.name(), EditJobStatus.RUNNING.name()));
            if (running >= Math.max(1, properties.getMaxConcurrentJobs())) {
                throw new IllegalStateException("Another advanced edit job is already running");
            }
        }
        int start = redispatchQueued ? 0 : Math.max(0, entity.getCurrentStageIndex());
        entity.setStatus(EditJobStatus.QUEUED.name());
        entity.setCancelRequested(false);
        entity.setErrorMessage(null);
        entity.setFinishedAt(null);
        jobRepository.saveAndFlush(entity);
        enqueueAfterCommit(jobId, start);
        return toDto(entity, stageLogRepository.findByJobIdOrderByCreatedAtAscIdAsc(jobId));
    }

    private void enqueueAfterCommit(String jobId, int startStageIndex) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    editJobWorker.runAsync(jobId, startStageIndex);
                }
            });
        } else {
            editJobWorker.runAsync(jobId, startStageIndex);
        }
    }

    public Map<String, Object> status() {
        Map<String, Object> map = new HashMap<>();
        map.put("workerEnabled", properties.getWorker().isEnabled());
        map.put("workerAvailable", workerClient.isHealthy());
        map.put("workerBaseUrl", properties.getWorker().getBaseUrl());
        map.put("saveIntermediates", properties.isSaveIntermediates());
        map.put("maxConcurrentJobs", properties.getMaxConcurrentJobs());
        map.put("adapters", modelAdapterRegistry.listAdapters());
        map.put("activeJobs", jobRepository.countByStatusIn(List.of(EditJobStatus.QUEUED.name(), EditJobStatus.RUNNING.name())));
        return map;
    }

    public ResourceArtifact resolveArtifact(String jobId, String name) throws IOException {
        AdvancedEditJobEntity entity = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown job: " + jobId));
        Path jobDir = Path.of(properties.getStoragePath(), "jobs", jobId).toAbsolutePath().normalize();
        Path target;
        if ("input".equalsIgnoreCase(name)) {
            target = Path.of(entity.getInputPath()).toAbsolutePath().normalize();
        } else if ("output".equalsIgnoreCase(name)) {
            if (entity.getOutputPath() == null) {
                throw new IllegalArgumentException("Output not ready");
            }
            target = Path.of(entity.getOutputPath()).toAbsolutePath().normalize();
        } else if (name.startsWith("stage:")) {
            target = jobDir.resolve("stages").resolve(name.substring("stage:".length())).normalize();
        } else {
            target = jobDir.resolve(name).normalize();
        }
        if (!target.startsWith(jobDir)) {
            throw new IllegalArgumentException("Invalid artifact path");
        }
        if (!Files.isRegularFile(target)) {
            throw new IllegalArgumentException("Artifact not found: " + name);
        }
        String contentType = Files.probeContentType(target);
        if (contentType == null) {
            contentType = MediaType.IMAGE_PNG_VALUE;
        }
        return new ResourceArtifact(new FileSystemResource(target), contentType);
    }

    private EditJobDto toDto(AdvancedEditJobEntity entity, List<AdvancedEditStageLogEntity> logs) {
        List<StageLogDto> logDtos = logs.stream()
                .map(l -> new StageLogDto(
                        l.getStageIndex(),
                        l.getStageKind(),
                        l.getLabel(),
                        l.getStatus(),
                        l.getMessage(),
                        l.getArtifactPath() == null ? null : "/api/advanced-editor/jobs/" + entity.getId()
                                + "/artifacts/stage:" + Path.of(l.getArtifactPath()).getFileName(),
                        l.getCreatedAt()
                ))
                .toList();
        Map<String, Object> options = Map.of();
        if (entity.getOptionsJson() != null && !entity.getOptionsJson().isBlank()) {
            try {
                options = objectMapper.readValue(entity.getOptionsJson(), new com.fasterxml.jackson.core.type.TypeReference<>() {
                });
            } catch (Exception ignored) {
                options = Map.of();
            }
        }
        return new EditJobDto(
                entity.getId(),
                entity.getStatus(),
                entity.getPrompt(),
                entity.getIntent(),
                entity.getTargetSlot(),
                entity.getProgressPercent(),
                entity.getCurrentStageIndex(),
                entity.getTotalStages(),
                entity.getCurrentStageKind(),
                entity.getErrorMessage(),
                entity.getCreatedAt(),
                entity.getStartedAt(),
                entity.getFinishedAt(),
                "/api/advanced-editor/jobs/" + entity.getId() + "/artifacts/input",
                entity.getOutputPath() == null ? null : "/api/advanced-editor/jobs/" + entity.getId() + "/artifacts/output",
                logDtos,
                options
        );
    }

    private static String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0) {
            return ".png";
        }
        String ext = filename.substring(dot).toLowerCase(Locale.ROOT);
        if (ext.length() > 8) {
            return ".png";
        }
        return ext;
    }

    public record ResourceArtifact(Resource resource, String contentType) {
    }
}
