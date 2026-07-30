package com.gaurav.jarvis.dto.image;

import java.util.ArrayList;
import java.util.List;

public class ImageGenerateRequest {
    private String prompt;
    private String negativePrompt;
    private String model;
    private Integer width;
    private Integer height;
    private Integer steps;
    private Double cfgScale;
    private Long seed;
    private String templateId;
    /** Preferred: ordered LoRA stack. */
    private List<LoraSelectionDto> loras = new ArrayList<>();
    /** Legacy single-LoRA fields (still accepted if {@code loras} is empty). */
    private String loraName;
    private Double loraStrength;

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

    public Integer getWidth() {
        return width;
    }

    public void setWidth(Integer width) {
        this.width = width;
    }

    public Integer getHeight() {
        return height;
    }

    public void setHeight(Integer height) {
        this.height = height;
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

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public List<LoraSelectionDto> getLoras() {
        return loras;
    }

    public void setLoras(List<LoraSelectionDto> loras) {
        this.loras = loras != null ? loras : new ArrayList<>();
    }

    public String getLoraName() {
        return loraName;
    }

    public void setLoraName(String loraName) {
        this.loraName = loraName;
    }

    public Double getLoraStrength() {
        return loraStrength;
    }

    public void setLoraStrength(Double loraStrength) {
        this.loraStrength = loraStrength;
    }
}
