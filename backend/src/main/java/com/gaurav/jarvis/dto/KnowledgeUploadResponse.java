package com.gaurav.jarvis.dto;

public record KnowledgeUploadResponse(
        String id,
        String documentId,
        String originalFilename,
        String status,
        String stage,
        String message
) {
    public static KnowledgeUploadResponse of(String id, String filename, String status, String stage) {
        return new KnowledgeUploadResponse(
                id,
                id,
                filename,
                status,
                stage,
                "Upload accepted; indexing scheduled"
        );
    }
}
