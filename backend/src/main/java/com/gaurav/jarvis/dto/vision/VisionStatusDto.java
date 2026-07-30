package com.gaurav.jarvis.dto.vision;

import java.util.ArrayList;
import java.util.List;

public class VisionStatusDto {
    private List<String> models = new ArrayList<>();
    private String recommended;
    private boolean ready;
    private String setupHint;

    public List<String> getModels() {
        return models;
    }

    public void setModels(List<String> models) {
        this.models = models;
    }

    public String getRecommended() {
        return recommended;
    }

    public void setRecommended(String recommended) {
        this.recommended = recommended;
    }

    public boolean isReady() {
        return ready;
    }

    public void setReady(boolean ready) {
        this.ready = ready;
    }

    public String getSetupHint() {
        return setupHint;
    }

    public void setSetupHint(String setupHint) {
        this.setupHint = setupHint;
    }
}
