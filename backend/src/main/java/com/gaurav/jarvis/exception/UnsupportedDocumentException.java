package com.gaurav.jarvis.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
public class UnsupportedDocumentException extends KnowledgeException {
    public UnsupportedDocumentException(String message) {
        super(message);
    }
}
