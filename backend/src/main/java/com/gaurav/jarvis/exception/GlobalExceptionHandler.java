package com.gaurav.jarvis.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String AI_UNAVAILABLE_MESSAGE = "AI service unavailable. Is Ollama running?";
    private static final String DB_UNAVAILABLE_MESSAGE = "Database unavailable. Is MySQL running?";
    private static final String VECTOR_DB_UNAVAILABLE_MESSAGE =
            "Vector database unavailable. Is PostgreSQL running with pgvector?";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("Invalid request");
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    @ExceptionHandler({ConversationNotFoundException.class, VectorNotFoundException.class,
            KnowledgeDocumentNotFoundException.class})
    public ResponseEntity<Map<String, String>> handleNotFound(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler({
            UnsupportedDocumentException.class,
            DocumentTooLargeException.class,
            CorruptDocumentException.class,
            KnowledgeException.class,
            VisionException.class,
            ImageGenerationException.class
    })
    public ResponseEntity<Map<String, String>> handleKnowledge(RuntimeException ex) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        if (ex instanceof UnsupportedDocumentException) {
            status = HttpStatus.UNSUPPORTED_MEDIA_TYPE;
        } else if (ex instanceof DocumentTooLargeException) {
            status = HttpStatus.PAYLOAD_TOO_LARGE;
        } else if (ex instanceof KnowledgeException) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        } else if (ex instanceof VisionException || ex instanceof ImageGenerationException) {
            status = HttpStatus.BAD_REQUEST;
            if (ex.getMessage() != null && ex.getMessage().toLowerCase().contains("not found")) {
                status = HttpStatus.NOT_FOUND;
            }
        }
        return ResponseEntity.status(status).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(EmbeddingException.class)
    public ResponseEntity<Map<String, String>> handleEmbedding(EmbeddingException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(VectorStoreException.class)
    public ResponseEntity<?> handleVectorStore(VectorStoreException ex, HttpServletRequest request) {
        return streamAwareError(request, ex.getMessage(), VECTOR_DB_UNAVAILABLE_MESSAGE);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<?> handleDatabase(DataAccessException ex, HttpServletRequest request) {
        String uri = request.getRequestURI();
        String message = uri != null && (uri.startsWith("/api/vector") || uri.startsWith("/api/rag") || uri.startsWith("/api/knowledge"))
                ? VECTOR_DB_UNAVAILABLE_MESSAGE
                : DB_UNAVAILABLE_MESSAGE;
        return streamAwareError(request, message, message);
    }

    /**
     * Controllers (e.g. Voice) throw {@link ResponseStatusException} with a real reason.
     * Do not rewrite those into the generic Ollama hint.
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleResponseStatus(ResponseStatusException ex) {
        String message = ex.getReason() != null ? ex.getReason() : ex.getStatusCode().toString();
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("error", message));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGeneral(Exception ex, HttpServletRequest request) {
        String detail = ex.getMessage() != null ? ex.getMessage() : AI_UNAVAILABLE_MESSAGE;
        return streamAwareError(request, detail, AI_UNAVAILABLE_MESSAGE);
    }

    private ResponseEntity<?> streamAwareError(HttpServletRequest request, String detail, String fallbackJson) {
        String uri = request.getRequestURI() != null ? request.getRequestURI() : "";
        boolean stream = uri.endsWith("/stream") || uri.contains("/rag/") || uri.contains("/vision/");
        if (stream) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .contentType(MediaType.TEXT_PLAIN)
                    .body("\n\n[" + detail + "]");
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", fallbackJson != null ? fallbackJson : detail));
    }
}
