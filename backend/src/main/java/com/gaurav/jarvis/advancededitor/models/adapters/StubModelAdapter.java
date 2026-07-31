package com.gaurav.jarvis.advancededitor.models.adapters;

import com.gaurav.jarvis.advancededitor.config.AdvancedEditorProperties;
import com.gaurav.jarvis.advancededitor.models.ModelAdapter;
import com.gaurav.jarvis.advancededitor.models.ModelCapability;
import com.gaurav.jarvis.advancededitor.models.ModelRequest;
import com.gaurav.jarvis.advancededitor.models.ModelResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;

/**
 * Phase-1 fallback: copies the input image forward so pipelines can be exercised without weights.
 */
public class StubModelAdapter implements ModelAdapter {

    private final AdvancedEditorProperties properties;
    private final ModelCapability capability;

    public StubModelAdapter(AdvancedEditorProperties properties, ModelCapability capability) {
        this.properties = properties;
        this.capability = capability;
    }

    @Override
    public ModelCapability capability() {
        return capability;
    }

    @Override
    public String modelId() {
        return "stub";
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public ModelResponse run(ModelRequest request) {
        try {
            Thread.sleep(Math.max(0, properties.getStubDelayMs()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Stub adapter interrupted", e);
        }
        Path image = request.image();
        if (image == null || !Files.isRegularFile(image)) {
            throw new IllegalArgumentException("Stub adapter requires an input image");
        }
        String name = image.getFileName().toString();
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : ".png";
        String tag = capability.name().toLowerCase(Locale.ROOT);
        Path out = image.getParent().resolve(base + "_stub_" + tag + ext);
        try {
            Files.copy(image, out, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Stub copy failed: " + e.getMessage(), e);
        }
        Path mask = null;
        if (capability == ModelCapability.DETECTION
                || capability == ModelCapability.SEGMENTATION
                || capability == ModelCapability.MASK_REFINE) {
            mask = image.getParent().resolve(base + "_stub_mask_" + tag + ".png");
            try {
                Files.copy(image, mask, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                throw new IllegalStateException("Stub mask copy failed: " + e.getMessage(), e);
            }
        }
        return new ModelResponse(out, mask, Map.of("adapter", "stub", "capability", capability.name()));
    }
}
