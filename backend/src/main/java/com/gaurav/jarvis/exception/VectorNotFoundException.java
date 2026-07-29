package com.gaurav.jarvis.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class VectorNotFoundException extends RuntimeException {

    public VectorNotFoundException(String id) {
        super("Vector embedding not found: " + id);
    }
}
