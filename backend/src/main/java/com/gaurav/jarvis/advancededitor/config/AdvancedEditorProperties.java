package com.gaurav.jarvis.advancededitor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jarvis.advanced-editor")
public class AdvancedEditorProperties {

    private String storagePath = "./data/advanced-editor";
    private boolean saveIntermediates = true;
    private int maxConcurrentJobs = 1;
    private int stubDelayMs = 400;
    private final Worker worker = new Worker();

    public String getStoragePath() {
        return storagePath;
    }

    public void setStoragePath(String storagePath) {
        this.storagePath = storagePath;
    }

    public boolean isSaveIntermediates() {
        return saveIntermediates;
    }

    public void setSaveIntermediates(boolean saveIntermediates) {
        this.saveIntermediates = saveIntermediates;
    }

    public int getMaxConcurrentJobs() {
        return maxConcurrentJobs;
    }

    public void setMaxConcurrentJobs(int maxConcurrentJobs) {
        this.maxConcurrentJobs = maxConcurrentJobs;
    }

    public int getStubDelayMs() {
        return stubDelayMs;
    }

    public void setStubDelayMs(int stubDelayMs) {
        this.stubDelayMs = stubDelayMs;
    }

    public Worker getWorker() {
        return worker;
    }

    public static class Worker {
        private boolean enabled = true;
        private String baseUrl = "http://127.0.0.1:8190";
        /** SDXL inpaint on CPU can take many hours; default allows up to 24h. */
        private int timeoutSeconds = 86400;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public int getTimeoutSeconds() {
            return timeoutSeconds;
        }

        public void setTimeoutSeconds(int timeoutSeconds) {
            this.timeoutSeconds = timeoutSeconds;
        }
    }
}
