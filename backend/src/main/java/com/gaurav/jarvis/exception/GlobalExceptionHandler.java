package com.gaurav.jarvis.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Converts validation and AI errors into clean responses for the frontend.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String AI_UNAVAILABLE_MESSAGE = "AI service unavailable. Is Ollama running?";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("Invalid request");
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGeneral(Exception ex, HttpServletRequest request) {
        // Covers Ollama being down, model missing, network errors, async timeouts, etc.
        // The streaming endpoint already negotiated a text/plain response before this
        // handler runs; returning a JSON Map here has no compatible converter and
        // silently crashes, leaving the frontend stuck on "Thinking..." forever.
        if (request.getRequestURI().endsWith("/stream")) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .contentType(MediaType.TEXT_PLAIN)
                    .body("\n\n[" + AI_UNAVAILABLE_MESSAGE + "]");
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", AI_UNAVAILABLE_MESSAGE));
    }
}
