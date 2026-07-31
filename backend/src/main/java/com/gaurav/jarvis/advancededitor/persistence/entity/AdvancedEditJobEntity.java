package com.gaurav.jarvis.advancededitor.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "advanced_edit_jobs")
public class AdvancedEditJobEntity {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 24)
    private String status;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String prompt;

    @Column(nullable = false, length = 40)
    private String intent;

    @Column(length = 120)
    private String targetSlot;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String planJson;

    /** JSON of SDXL knobs (steps, guidance, maxEdge, width, height, strength). */
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String optionsJson;

    @Column(nullable = false, length = 512)
    private String inputPath;

    @Column(length = 512)
    private String outputPath;

    @Column(length = 512)
    private String currentImagePath;

    @Column(length = 512)
    private String currentMaskPath;

    private int currentStageIndex;
    private int totalStages;
    private int progressPercent;

    @Column(length = 80)
    private String currentStageKind;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String errorMessage;

    private boolean cancelRequested;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant startedAt;
    private Instant finishedAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    public String getIntent() {
        return intent;
    }

    public void setIntent(String intent) {
        this.intent = intent;
    }

    public String getTargetSlot() {
        return targetSlot;
    }

    public void setTargetSlot(String targetSlot) {
        this.targetSlot = targetSlot;
    }

    public String getPlanJson() {
        return planJson;
    }

    public void setPlanJson(String planJson) {
        this.planJson = planJson;
    }

    public String getOptionsJson() {
        return optionsJson;
    }

    public void setOptionsJson(String optionsJson) {
        this.optionsJson = optionsJson;
    }

    public String getInputPath() {
        return inputPath;
    }

    public void setInputPath(String inputPath) {
        this.inputPath = inputPath;
    }

    public String getOutputPath() {
        return outputPath;
    }

    public void setOutputPath(String outputPath) {
        this.outputPath = outputPath;
    }

    public String getCurrentImagePath() {
        return currentImagePath;
    }

    public void setCurrentImagePath(String currentImagePath) {
        this.currentImagePath = currentImagePath;
    }

    public String getCurrentMaskPath() {
        return currentMaskPath;
    }

    public void setCurrentMaskPath(String currentMaskPath) {
        this.currentMaskPath = currentMaskPath;
    }

    public int getCurrentStageIndex() {
        return currentStageIndex;
    }

    public void setCurrentStageIndex(int currentStageIndex) {
        this.currentStageIndex = currentStageIndex;
    }

    public int getTotalStages() {
        return totalStages;
    }

    public void setTotalStages(int totalStages) {
        this.totalStages = totalStages;
    }

    public int getProgressPercent() {
        return progressPercent;
    }

    public void setProgressPercent(int progressPercent) {
        this.progressPercent = progressPercent;
    }

    public String getCurrentStageKind() {
        return currentStageKind;
    }

    public void setCurrentStageKind(String currentStageKind) {
        this.currentStageKind = currentStageKind;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public boolean isCancelRequested() {
        return cancelRequested;
    }

    public void setCancelRequested(boolean cancelRequested) {
        this.cancelRequested = cancelRequested;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(Instant finishedAt) {
        this.finishedAt = finishedAt;
    }
}
