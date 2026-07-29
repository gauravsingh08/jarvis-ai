package com.gaurav.jarvis.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class KnowledgeDocumentNotFoundException extends KnowledgeException {
    public KnowledgeDocumentNotFoundException(String id) {
        super("Knowledge document not found: " + id);
    }
}
