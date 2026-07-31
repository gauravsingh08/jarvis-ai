package com.gaurav.jarvis.advancededitor.engine.executors;

import com.gaurav.jarvis.advancededitor.domain.StageDefinition;
import com.gaurav.jarvis.advancededitor.domain.StageKind;
import com.gaurav.jarvis.advancededitor.domain.StageResult;
import com.gaurav.jarvis.advancededitor.engine.StageContext;
import com.gaurav.jarvis.advancededitor.engine.StageExecutor;
import com.gaurav.jarvis.advancededitor.models.ModelAdapter;
import com.gaurav.jarvis.advancededitor.models.ModelAdapterRegistry;
import com.gaurav.jarvis.advancededitor.models.ModelCapability;
import com.gaurav.jarvis.advancededitor.models.ModelRequest;
import com.gaurav.jarvis.advancededitor.models.ModelResponse;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Generic stage executor that maps {@link StageKind} → {@link ModelCapability} and runs the resolved adapter.
 */
public class CapabilityStageExecutor implements StageExecutor {

    private static final Map<StageKind, ModelCapability> KIND_TO_CAPABILITY = new EnumMap<>(StageKind.class);

    static {
        KIND_TO_CAPABILITY.put(StageKind.ANALYZE, ModelCapability.ANALYZE);
        KIND_TO_CAPABILITY.put(StageKind.DETECT, ModelCapability.DETECTION);
        KIND_TO_CAPABILITY.put(StageKind.SEGMENT, ModelCapability.SEGMENTATION);
        KIND_TO_CAPABILITY.put(StageKind.MASK_REFINE, ModelCapability.MASK_REFINE);
        KIND_TO_CAPABILITY.put(StageKind.INPAINT, ModelCapability.INPAINT);
        KIND_TO_CAPABILITY.put(StageKind.COMPOSE_BACKGROUND, ModelCapability.BACKGROUND_COMPOSE);
        KIND_TO_CAPABILITY.put(StageKind.LIGHTING_MATCH, ModelCapability.LIGHTING_MATCH);
        KIND_TO_CAPABILITY.put(StageKind.COLOR_MATCH, ModelCapability.COLOR_MATCH);
        KIND_TO_CAPABILITY.put(StageKind.FACE_RESTORE, ModelCapability.FACE_RESTORE);
        KIND_TO_CAPABILITY.put(StageKind.UPSCALE, ModelCapability.UPSCALE);
        KIND_TO_CAPABILITY.put(StageKind.IDENTITY_CHECK, ModelCapability.IDENTITY_CHECK);
    }

    private final StageKind kind;
    private final ModelAdapterRegistry registry;

    public CapabilityStageExecutor(StageKind kind, ModelAdapterRegistry registry) {
        this.kind = kind;
        this.registry = registry;
    }

    @Override
    public boolean supports(StageKind stageKind) {
        return this.kind == stageKind;
    }

    @Override
    public StageResult execute(StageContext context, StageDefinition definition) {
        ModelCapability capability = KIND_TO_CAPABILITY.get(kind);
        if (capability == null) {
            throw new IllegalStateException("No capability mapping for " + kind);
        }
        ModelAdapter adapter = registry.resolve(capability, definition.preferredModelId());
        Map<String, Object> params = new HashMap<>(definition.params());
        params.put("targetSlot", context.getTargetSlot());
        params.put("jobId", context.getJobId());
        ModelResponse response = adapter.run(new ModelRequest(
                context.getCurrentImage(),
                context.getCurrentMask(),
                context.getPrompt(),
                params
        ));
        if (response.outputImage() != null) {
            context.setCurrentImage(response.outputImage());
        }
        if (response.outputMaskOrNull() != null) {
            context.setCurrentMask(response.outputMaskOrNull());
        }
        context.getMetadata().putAll(response.meta());
        String message = adapter.modelId() + " -> " + capability.name();
        return new StageResult(context.getCurrentImage(), context.getCurrentMask(), response.meta(), message);
    }
}
