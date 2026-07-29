package com.gaurav.jarvis.service.knowledge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Separate bean so {@code @Async} actually proxies — self-invocation on KnowledgeService would run sync.
 */
@Component
public class KnowledgeIndexingWorker {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeIndexingWorker.class);

    private final KnowledgeService knowledgeService;

    public KnowledgeIndexingWorker(@Lazy KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @Async("knowledgeExecutor")
    public void indexAsync(String documentId) {
        try {
            knowledgeService.indexDocument(documentId, false);
        } catch (Exception ex) {
            log.error("Knowledge indexing failed for {}", documentId, ex);
            knowledgeService.markFailedPublic(documentId, ex.getMessage());
        }
    }
}
