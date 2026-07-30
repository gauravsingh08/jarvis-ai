package com.gaurav.jarvis.dto.image;

public class ImageEditRequest {
    private String prompt;
    private String negativePrompt;
    private String model;
    private Integer steps;
    private Double cfgScale;
    private Long seed;
    /** Optional preset: remove-background, cartoon, improve-quality, replace-background, change-colors */
    private String editPreset;
    /** Img2img strength 0.05-1.0 (higher = more change). Default applied in service when null. */
    private Double denoise;

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    public String getNegativePrompt() {
        return negativePrompt;
    }

    public void setNegativePrompt(String negativePrompt) {
        this.negativePrompt = negativePrompt;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Integer getSteps() {
        return steps;
    }

    public void setSteps(Integer steps) {
        this.steps = steps;
    }

    public Double getCfgScale() {
        return cfgScale;
    }

    public void setCfgScale(Double cfgScale) {
        this.cfgScale = cfgScale;
    }

    public Long getSeed() {
        return seed;
    }

    public void setSeed(Long seed) {
        this.seed = seed;
    }

    public String getEditPreset() {
        return editPreset;
    }

    public void setEditPreset(String editPreset) {
        this.editPreset = editPreset;
    }

    public Double getDenoise() {
        return denoise;
    }

    public void setDenoise(Double denoise) {
        this.denoise = denoise;
    }
}
