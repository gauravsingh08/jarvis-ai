package com.gaurav.jarvis.advancededitor.models.adapters;

import com.gaurav.jarvis.advancededitor.models.ModelAdapter;
import com.gaurav.jarvis.advancededitor.models.ModelCapability;
import com.gaurav.jarvis.advancededitor.models.ModelRequest;
import com.gaurav.jarvis.advancededitor.models.ModelResponse;
import com.gaurav.jarvis.advancededitor.worker.AdvancedEditorWorkerClient;

/**
 * Delegates inference to the local Python advanced-editor worker.
 */
public class WorkerModelAdapter implements ModelAdapter {

    private final ModelCapability capability;
    private final String modelId;
    private final AdvancedEditorWorkerClient workerClient;

    public WorkerModelAdapter(ModelCapability capability, String modelId, AdvancedEditorWorkerClient workerClient) {
        this.capability = capability;
        this.modelId = modelId;
        this.workerClient = workerClient;
    }

    @Override
    public ModelCapability capability() {
        return capability;
    }

    @Override
    public String modelId() {
        return modelId;
    }

    @Override
    public boolean isAvailable() {
        return workerClient.isHealthy();
    }

    @Override
    public ModelResponse run(ModelRequest request) {
        AdvancedEditorWorkerClient.WorkerRunResult result = workerClient.run(
                capability.name(),
                modelId,
                request.image(),
                request.maskOrNull(),
                request.prompt(),
                request.params()
        );
        return new ModelResponse(result.outputImage(), result.outputMaskOrNull(), result.meta());
    }
}
