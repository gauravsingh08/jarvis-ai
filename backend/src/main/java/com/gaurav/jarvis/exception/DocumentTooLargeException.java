package com.gaurav.jarvis.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
public class DocumentTooLargeException extends KnowledgeException {
    public DocumentTooLargeException(String message) {
        super(message);
    }
}
