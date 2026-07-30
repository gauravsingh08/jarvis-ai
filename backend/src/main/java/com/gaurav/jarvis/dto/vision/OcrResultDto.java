package com.gaurav.jarvis.dto.vision;

public class OcrResultDto {
    private String text;
    private long durationMs;
    private String engine;

    public OcrResultDto() {
    }

    public OcrResultDto(String text, long durationMs, String engine) {
        this.text = text;
        this.durationMs = durationMs;
        this.engine = engine;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    public String getEngine() {
        return engine;
    }

    public void setEngine(String engine) {
        this.engine = engine;
    }
}
