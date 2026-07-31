package com.gaurav.jarvis.advancededitor.models.adapters;

import com.gaurav.jarvis.advancededitor.models.ModelAdapter;
import com.gaurav.jarvis.advancededitor.models.ModelCapability;
import com.gaurav.jarvis.advancededitor.worker.AdvancedEditorWorkerClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WorkerModelAdapterConfig {

    @Bean
    ModelAdapter workerBirefnetSegmentationAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.SEGMENTATION, "birefnet-segment", client);
    }

    @Bean
    ModelAdapter workerRemBgSegmentationAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.SEGMENTATION, "rembg", client);
    }

    @Bean
    ModelAdapter workerRemBgBackgroundComposeAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.BACKGROUND_COMPOSE, "rembg-compose", client);
    }

    @Bean
    ModelAdapter workerLamaInpaintAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.INPAINT, "lama-inpaint", client);
    }

    @Bean
    ModelAdapter workerSdxlInpaintAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.INPAINT, "sdxl-inpaint", client);
    }

    @Bean
    ModelAdapter workerSimpleInpaintAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.INPAINT, "simple-inpaint", client);
    }

    @Bean
    ModelAdapter workerSkyInpaintAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.INPAINT, "sky-inpaint", client);
    }

    @Bean
    ModelAdapter workerDetectionAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.DETECTION, "prompt-detect", client);
    }

    @Bean
    ModelAdapter workerMaskRefineAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.MASK_REFINE, "mask-refine", client);
    }

    @Bean
    ModelAdapter workerCodeformerAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.FACE_RESTORE, "codeformer", client);
    }

    @Bean
    ModelAdapter workerFaceRestoreAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.FACE_RESTORE, "face-enhance", client);
    }

    @Bean
    ModelAdapter workerRealesrganAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.UPSCALE, "realesrgan-x2", client);
    }

    @Bean
    ModelAdapter workerUpscaleAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.UPSCALE, "lanczos-upscale", client);
    }

    @Bean
    ModelAdapter workerColorMatchAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.COLOR_MATCH, "color-grade", client);
    }

    @Bean
    ModelAdapter workerLightingMatchAdapter(AdvancedEditorWorkerClient client) {
        return new WorkerModelAdapter(ModelCapability.LIGHTING_MATCH, "lighting-match", client);
    }
}
