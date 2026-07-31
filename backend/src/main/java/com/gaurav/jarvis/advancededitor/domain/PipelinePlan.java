package com.gaurav.jarvis.advancededitor.domain;

import java.util.Collections;
import java.util.List;

public record PipelinePlan(
        EditIntent intent,
        String targetSlot,
        String description,
        List<StageDefinition> stages
) {
    public PipelinePlan {
        stages = stages == null ? List.of() : Collections.unmodifiableList(stages);
    }
}
