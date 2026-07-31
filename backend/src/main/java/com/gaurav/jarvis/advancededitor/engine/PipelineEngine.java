package com.gaurav.jarvis.advancededitor.engine;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaurav.jarvis.advancededitor.config.AdvancedEditorProperties;
import com.gaurav.jarvis.advancededitor.domain.EditJobStatus;
import com.gaurav.jarvis.advancededitor.domain.PipelinePlan;
import com.gaurav.jarvis.advancededitor.domain.StageDefinition;
import com.gaurav.jarvis.advancededitor.domain.StageKind;
import com.gaurav.jarvis.advancededitor.domain.StageLogStatus;
import com.gaurav.jarvis.advancededitor.domain.StageResult;
import com.gaurav.jarvis.advancededitor.engine.executors.CapabilityStageExecutor;
import com.gaurav.jarvis.advancededitor.models.ModelAdapterRegistry;
import com.gaurav.jarvis.advancededitor.persistence.entity.AdvancedEditJobEntity;
import com.gaurav.jarvis.advancededitor.persistence.entity.AdvancedEditStageLogEntity;
import com.gaurav.jarvis.advancededitor.persistence.repository.AdvancedEditJobRepository;
import com.gaurav.jarvis.advancededitor.persistence.repository.AdvancedEditStageLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class PipelineEngine {

    private static final Logger log = LoggerFactory.getLogger(PipelineEngine.class);

    private final AdvancedEditJobRepository jobRepository;
    private final AdvancedEditStageLogRepository stageLogRepository;
    private final AdvancedEditorProperties properties;
    private final ObjectMapper objectMapper;
    private final Map<StageKind, StageExecutor> executors = new EnumMap<>(StageKind.class);

    public PipelineEngine(
            AdvancedEditJobRepository jobRepository,
            AdvancedEditStageLogRepository stageLogRepository,
            AdvancedEditorProperties properties,
            ObjectMapper objectMapper,
            ModelAdapterRegistry registry
    ) {
        this.jobRepository = jobRepository;
        this.stageLogRepository = stageLogRepository;
        this.properties = properties;
        this.objectMapper = objectMapper;
        for (StageKind kind : StageKind.values()) {
            executors.put(kind, new CapabilityStageExecutor(kind, registry));
        }
    }

    @Transactional
    public void run(String jobId, int startStageIndex) {
        AdvancedEditJobEntity job = findJobWithRetry(jobId);
        AtomicBoolean cancelFlag = new AtomicBoolean(job.isCancelRequested());
        try {
            PipelinePlan plan = objectMapper.readValue(job.getPlanJson(), new TypeReference<>() {
            });
            Path jobDir = Path.of(properties.getStoragePath(), "jobs", jobId);
            Path stagesDir = jobDir.resolve("stages");
            Files.createDirectories(stagesDir);

            job.setStatus(EditJobStatus.RUNNING.name());
            if (job.getStartedAt() == null) {
                job.setStartedAt(Instant.now());
            }
            job.setErrorMessage(null);
            jobRepository.save(job);

            StageContext context = new StageContext(
                    jobId,
                    job.getPrompt(),
                    job.getTargetSlot(),
                    jobDir,
                    Path.of(job.getCurrentImagePath() != null ? job.getCurrentImagePath() : job.getInputPath()),
                    job.getCurrentMaskPath() != null ? Path.of(job.getCurrentMaskPath()) : null,
                    cancelFlag
            );

            List<StageDefinition> stages = plan.stages();
            for (int i = startStageIndex; i < stages.size(); i++) {
                job = jobRepository.findById(jobId).orElseThrow();
                if (job.isCancelRequested()) {
                    cancelFlag.set(true);
                    markCancelled(job);
                    return;
                }

                StageDefinition stage = stages.get(i);
                job.setCurrentStageIndex(i);
                job.setCurrentStageKind(stage.kind().name());
                job.setProgressPercent(Math.min(99, (i * 100) / Math.max(1, stages.size())));
                jobRepository.save(job);

                appendLog(jobId, stage, StageLogStatus.STARTED, "Starting " + stage.label(), null);

                StageExecutor executor = executors.get(stage.kind());
                if (executor == null) {
                    throw new IllegalStateException("No executor for " + stage.kind());
                }

                try {
                    StageResult result = executor.execute(context, stage);
                    Path artifact = null;
                    if (properties.isSaveIntermediates() && result.outputImage() != null) {
                        artifact = stagesDir.resolve(String.format("%02d_%s.png", stage.index(), stage.kind().name().toLowerCase()));
                        Files.copy(result.outputImage(), artifact, StandardCopyOption.REPLACE_EXISTING);
                        context.setCurrentImage(artifact);
                    }
                    job.setCurrentImagePath(context.getCurrentImage().toString());
                    if (context.getCurrentMask() != null) {
                        job.setCurrentMaskPath(context.getCurrentMask().toString());
                    }
                    jobRepository.save(job);
                    appendLog(jobId, stage, StageLogStatus.SUCCEEDED, result.message(), artifact != null ? artifact.toString() : null);
                } catch (Exception stageEx) {
                    String msg = stageEx.getMessage() == null ? stageEx.getClass().getSimpleName() : stageEx.getMessage();
                    appendLog(jobId, stage, StageLogStatus.FAILED, msg, null);
                    job.setStatus(EditJobStatus.FAILED.name());
                    job.setErrorMessage("Stage " + stage.kind() + " failed: " + msg);
                    job.setFinishedAt(Instant.now());
                    jobRepository.save(job);
                    log.warn("Advanced edit job {} failed at stage {}: {}", jobId, stage.kind(), msg);
                    return;
                }
            }

            Path output = jobDir.resolve("output.png");
            Files.copy(context.getCurrentImage(), output, StandardCopyOption.REPLACE_EXISTING);
            job.setOutputPath(output.toString());
            job.setCurrentImagePath(output.toString());
            job.setStatus(EditJobStatus.SUCCEEDED.name());
            job.setProgressPercent(100);
            job.setCurrentStageKind(null);
            job.setFinishedAt(Instant.now());
            jobRepository.save(job);
            log.info("Advanced edit job {} succeeded", jobId);
        } catch (Exception ex) {
            log.error("Advanced edit job {} crashed", jobId, ex);
            job.setStatus(EditJobStatus.FAILED.name());
            job.setErrorMessage(ex.getMessage());
            job.setFinishedAt(Instant.now());
            jobRepository.save(job);
        }
    }

    private AdvancedEditJobEntity findJobWithRetry(String jobId) {
        for (int attempt = 1; attempt <= 8; attempt++) {
            var found = jobRepository.findById(jobId);
            if (found.isPresent()) {
                return found.get();
            }
            try {
                Thread.sleep(100L * attempt);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new IllegalArgumentException("Unknown job: " + jobId);
    }

    private void markCancelled(AdvancedEditJobEntity job) {
        job.setStatus(EditJobStatus.CANCELLED.name());
        job.setFinishedAt(Instant.now());
        jobRepository.save(job);
        AdvancedEditStageLogEntity logEntity = new AdvancedEditStageLogEntity();
        logEntity.setJobId(job.getId());
        logEntity.setStageIndex(job.getCurrentStageIndex());
        logEntity.setStageKind(job.getCurrentStageKind() == null ? "CANCEL" : job.getCurrentStageKind());
        logEntity.setLabel("Cancelled");
        logEntity.setStatus(StageLogStatus.SKIPPED.name());
        logEntity.setMessage("Cancelled by user");
        logEntity.setCreatedAt(Instant.now());
        stageLogRepository.save(logEntity);
    }

    private void appendLog(String jobId, StageDefinition stage, StageLogStatus status, String message, String artifactPath) {
        AdvancedEditStageLogEntity logEntity = new AdvancedEditStageLogEntity();
        logEntity.setJobId(jobId);
        logEntity.setStageIndex(stage.index());
        logEntity.setStageKind(stage.kind().name());
        logEntity.setLabel(stage.label());
        logEntity.setStatus(status.name());
        logEntity.setMessage(message);
        logEntity.setArtifactPath(artifactPath);
        logEntity.setCreatedAt(Instant.now());
        stageLogRepository.save(logEntity);
    }
}
