package com.gaurav.jarvis.advancededitor.engine;

import com.gaurav.jarvis.advancededitor.domain.StageDefinition;
import com.gaurav.jarvis.advancededitor.domain.StageKind;
import com.gaurav.jarvis.advancededitor.domain.StageResult;

public interface StageExecutor {

    boolean supports(StageKind kind);

    StageResult execute(StageContext context, StageDefinition definition);
}
