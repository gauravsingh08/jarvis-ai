package com.gaurav.jarvis.service.knowledge.reader;

import java.nio.file.Path;

public interface DocumentReader {
    boolean supports(String filename, String mimeType);

    ExtractedDocument extract(Path path) throws Exception;
}
