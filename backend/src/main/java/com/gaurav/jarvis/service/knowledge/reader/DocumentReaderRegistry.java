package com.gaurav.jarvis.service.knowledge.reader;

import com.gaurav.jarvis.exception.UnsupportedDocumentException;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DocumentReaderRegistry {

    private final List<DocumentReader> readers;

    public DocumentReaderRegistry(List<DocumentReader> readers) {
        this.readers = readers;
    }

    public DocumentReader resolve(String filename, String mimeType) {
        return readers.stream()
                .filter(r -> r.supports(filename, mimeType))
                .findFirst()
                .orElseThrow(() -> new UnsupportedDocumentException(
                        "Unsupported file type for: " + filename
                                + ". Allowed: PDF, DOCX, TXT, Markdown, HTML."));
    }
}
