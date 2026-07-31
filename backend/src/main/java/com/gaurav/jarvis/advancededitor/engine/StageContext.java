package com.gaurav.jarvis.advancededitor.engine;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

public class StageContext {

    private final String jobId;
    private final String prompt;
    private final String targetSlot;
    private final Path jobDir;
    private final AtomicBoolean cancelRequested;
    private Path currentImage;
    private Path currentMask;
    private final Map<String, Object> metadata = new HashMap<>();

    public StageContext(
            String jobId,
            String prompt,
            String targetSlot,
            Path jobDir,
            Path currentImage,
            Path currentMask,
            AtomicBoolean cancelRequested
    ) {
        this.jobId = jobId;
        this.prompt = prompt;
        this.targetSlot = targetSlot;
        this.jobDir = jobDir;
        this.currentImage = currentImage;
        this.currentMask = currentMask;
        this.cancelRequested = cancelRequested;
    }

    public String getJobId() {
        return jobId;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getTargetSlot() {
        return targetSlot;
    }

    public Path getJobDir() {
        return jobDir;
    }

    public Path getCurrentImage() {
        return currentImage;
    }

    public void setCurrentImage(Path currentImage) {
        this.currentImage = currentImage;
    }

    public Path getCurrentMask() {
        return currentMask;
    }

    public void setCurrentMask(Path currentMask) {
        this.currentMask = currentMask;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public boolean isCancelRequested() {
        return cancelRequested.get();
    }
}
