package com.gaurav.jarvis.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "jarvis.vision")
public class VisionProperties {

    private String defaultModel = "qwen2.5vl";
    private String storagePath = "./data/vision";
    private int maxImages = 4;
    private int maxFileSizeMb = 15;
    private List<String> allowedExtensions = new ArrayList<>(List.of("png", "jpg", "jpeg", "webp"));
    private String ocrPrompt = """
            Extract all readable text from the image(s). Preserve line breaks where helpful.
            Return only the extracted text. If there is no text, reply with exactly: (no text found)
            """.stripIndent().trim();

    public String getDefaultModel() {
        return defaultModel;
    }

    public void setDefaultModel(String defaultModel) {
        this.defaultModel = defaultModel;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public void setStoragePath(String storagePath) {
        this.storagePath = storagePath;
    }

    public int getMaxImages() {
        return maxImages;
    }

    public void setMaxImages(int maxImages) {
        this.maxImages = maxImages;
    }

    public int getMaxFileSizeMb() {
        return maxFileSizeMb;
    }

    public void setMaxFileSizeMb(int maxFileSizeMb) {
        this.maxFileSizeMb = maxFileSizeMb;
    }

    public long getMaxFileSizeBytes() {
        return maxFileSizeMb * 1024L * 1024L;
    }

    public List<String> getAllowedExtensions() {
        return allowedExtensions;
    }

    public void setAllowedExtensions(List<String> allowedExtensions) {
        this.allowedExtensions = allowedExtensions;
    }

    public String getOcrPrompt() {
        return ocrPrompt;
    }

    public void setOcrPrompt(String ocrPrompt) {
        this.ocrPrompt = ocrPrompt;
    }
}
