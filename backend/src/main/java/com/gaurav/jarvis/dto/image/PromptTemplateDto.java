package com.gaurav.jarvis.dto.image;

public class PromptTemplateDto {
    private String id;
    private String name;
    private String description;
    private String prompt;
    private String negativePrompt;
    private Integer suggestedWidth;
    private Integer suggestedHeight;
    private Integer suggestedSteps;
    private Double suggestedCfg;

    public PromptTemplateDto() {
    }

    public PromptTemplateDto(String id, String name, String description, String prompt, String negativePrompt,
                             Integer suggestedWidth, Integer suggestedHeight, Integer suggestedSteps, Double suggestedCfg) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.prompt = prompt;
        this.negativePrompt = negativePrompt;
        this.suggestedWidth = suggestedWidth;
        this.suggestedHeight = suggestedHeight;
        this.suggestedSteps = suggestedSteps;
        this.suggestedCfg = suggestedCfg;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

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

    public Integer getSuggestedWidth() {
        return suggestedWidth;
    }

    public void setSuggestedWidth(Integer suggestedWidth) {
        this.suggestedWidth = suggestedWidth;
    }

    public Integer getSuggestedHeight() {
        return suggestedHeight;
    }

    public void setSuggestedHeight(Integer suggestedHeight) {
        this.suggestedHeight = suggestedHeight;
    }

    public Integer getSuggestedSteps() {
        return suggestedSteps;
    }

    public void setSuggestedSteps(Integer suggestedSteps) {
        this.suggestedSteps = suggestedSteps;
    }

    public Double getSuggestedCfg() {
        return suggestedCfg;
    }

    public void setSuggestedCfg(Double suggestedCfg) {
        this.suggestedCfg = suggestedCfg;
    }
}
