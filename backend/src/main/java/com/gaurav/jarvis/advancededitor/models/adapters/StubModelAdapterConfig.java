package com.gaurav.jarvis.advancededitor.models.adapters;

import com.gaurav.jarvis.advancededitor.config.AdvancedEditorProperties;
import com.gaurav.jarvis.advancededitor.models.ModelAdapter;
import com.gaurav.jarvis.advancededitor.models.ModelCapability;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StubModelAdapterConfig {

    @Bean
    ModelAdapter stubAnalyzeAdapter(AdvancedEditorProperties properties) {
        return new StubModelAdapter(properties, ModelCapability.ANALYZE);
    }

    @Bean
    ModelAdapter stubDetectionAdapter(AdvancedEditorProperties properties) {
        return new StubModelAdapter(properties, ModelCapability.DETECTION);
    }

    @Bean
    ModelAdapter stubSegmentationAdapter(AdvancedEditorProperties properties) {
        return new StubModelAdapter(properties, ModelCapability.SEGMENTATION);
    }

    @Bean
    ModelAdapter stubMaskRefineAdapter(AdvancedEditorProperties properties) {
        return new StubModelAdapter(properties, ModelCapability.MASK_REFINE);
    }

    @Bean
    ModelAdapter stubInpaintAdapter(AdvancedEditorProperties properties) {
        return new StubModelAdapter(properties, ModelCapability.INPAINT);
    }

    @Bean
    ModelAdapter stubBackgroundComposeAdapter(AdvancedEditorProperties properties) {
        return new StubModelAdapter(properties, ModelCapability.BACKGROUND_COMPOSE);
    }

    @Bean
    ModelAdapter stubLightingMatchAdapter(AdvancedEditorProperties properties) {
        return new StubModelAdapter(properties, ModelCapability.LIGHTING_MATCH);
    }

    @Bean
    ModelAdapter stubColorMatchAdapter(AdvancedEditorProperties properties) {
        return new StubModelAdapter(properties, ModelCapability.COLOR_MATCH);
    }

    @Bean
    ModelAdapter stubFaceRestoreAdapter(AdvancedEditorProperties properties) {
        return new StubModelAdapter(properties, ModelCapability.FACE_RESTORE);
    }

    @Bean
    ModelAdapter stubUpscaleAdapter(AdvancedEditorProperties properties) {
        return new StubModelAdapter(properties, ModelCapability.UPSCALE);
    }

    @Bean
    ModelAdapter stubIdentityCheckAdapter(AdvancedEditorProperties properties) {
        return new StubModelAdapter(properties, ModelCapability.IDENTITY_CHECK);
    }
}
