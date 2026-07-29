package com.gaurav.jarvis.dto;

import jakarta.validation.constraints.NotBlank;

public class VectorSearchRequest {

    @NotBlank(message = "text is required")
    private String text;

    private Integer topK;
    private Double minSimilarity;
    private String embeddingModel;

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public Integer getTopK() {
        return topK;
    }

    public void setTopK(Integer topK) {
        this.topK = topK;
    }

    public Double getMinSimilarity() {
        return minSimilarity;
    }

    public void setMinSimilarity(Double minSimilarity) {
        this.minSimilarity = minSimilarity;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public void setEmbeddingModel(String embeddingModel) {
        this.embeddingModel = embeddingModel;
    }
}
