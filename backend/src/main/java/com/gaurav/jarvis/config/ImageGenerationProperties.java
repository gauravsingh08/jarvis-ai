package com.gaurav.jarvis.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jarvis.image")
public class ImageGenerationProperties {

    /**
     * Active provider: {@code comfyui} or {@code placeholder}.
     * ComfyUI fails over to placeholder when unreachable unless {@code requireProvider} is true.
     */
    private String provider = "comfyui";
    private boolean requireProvider = false;
    private String storagePath = "./data/images";
    private String defaultModel = "FLUX.1-schnell";
    private int defaultWidth = 1024;
    private int defaultHeight = 1024;
    private int defaultSteps = 4;
    private double defaultCfgScale = 1.0;
    private int maxHistory = 100;

    private final ComfyUi comfyui = new ComfyUi();

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public boolean isRequireProvider() {
        return requireProvider;
    }

    public void setRequireProvider(boolean requireProvider) {
        this.requireProvider = requireProvider;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public void setStoragePath(String storagePath) {
        this.storagePath = storagePath;
    }

    public String getDefaultModel() {
        return defaultModel;
    }

    public void setDefaultModel(String defaultModel) {
        this.defaultModel = defaultModel;
    }

    public int getDefaultWidth() {
        return defaultWidth;
    }

    public void setDefaultWidth(int defaultWidth) {
        this.defaultWidth = defaultWidth;
    }

    public int getDefaultHeight() {
        return defaultHeight;
    }

    public void setDefaultHeight(int defaultHeight) {
        this.defaultHeight = defaultHeight;
    }

    public int getDefaultSteps() {
        return defaultSteps;
    }

    public void setDefaultSteps(int defaultSteps) {
        this.defaultSteps = defaultSteps;
    }

    public double getDefaultCfgScale() {
        return defaultCfgScale;
    }

    public void setDefaultCfgScale(double defaultCfgScale) {
        this.defaultCfgScale = defaultCfgScale;
    }

    public int getMaxHistory() {
        return maxHistory;
    }

    public void setMaxHistory(int maxHistory) {
        this.maxHistory = maxHistory;
    }

    public ComfyUi getComfyui() {
        return comfyui;
    }

    public static class ComfyUi {
        private String baseUrl = "http://127.0.0.1:8188";
        /** Workflow preset: {@code checkpoint} (SDXL-style) or {@code flux-schnell}. */
        private String workflow = "checkpoint";
        private String checkpoint = "flux1-schnell-fp8.safetensors";
        /** Folder of LoRA weights (ComfyUI models/loras). */
        private String lorasPath = "D:/ProgramsOrToolsMemory/ComfyUI/models/loras";
        private int timeoutSeconds = 216000; // 60 hours
        private int pollIntervalMs = 750;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getWorkflow() {
            return workflow;
        }

        public void setWorkflow(String workflow) {
            this.workflow = workflow;
        }

        public String getCheckpoint() {
            return checkpoint;
        }

        public void setCheckpoint(String checkpoint) {
            this.checkpoint = checkpoint;
        }

        public String getLorasPath() {
            return lorasPath;
        }

        public void setLorasPath(String lorasPath) {
            this.lorasPath = lorasPath;
        }

        public int getTimeoutSeconds() {
            return timeoutSeconds;
        }

        public void setTimeoutSeconds(int timeoutSeconds) {
            this.timeoutSeconds = timeoutSeconds;
        }

        public int getPollIntervalMs() {
            return pollIntervalMs;
        }

        public void setPollIntervalMs(int pollIntervalMs) {
            this.pollIntervalMs = pollIntervalMs;
        }
    }
}
