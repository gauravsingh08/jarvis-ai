package com.gaurav.jarvis.advancededitor.application;

import com.gaurav.jarvis.advancededitor.engine.PipelineEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class EditJobWorker {

    private static final Logger log = LoggerFactory.getLogger(EditJobWorker.class);

    private final PipelineEngine pipelineEngine;

    public EditJobWorker(PipelineEngine pipelineEngine) {
        this.pipelineEngine = pipelineEngine;
    }

    @Async("advancedEditorExecutor")
    public void runAsync(String jobId, int startStageIndex) {
        try {
            pipelineEngine.run(jobId, startStageIndex);
        } catch (Exception ex) {
            log.error("Advanced editor async run failed for {}", jobId, ex);
        }
    }
}
