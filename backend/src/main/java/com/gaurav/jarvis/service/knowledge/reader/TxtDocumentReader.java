package com.gaurav.jarvis.service.knowledge.reader;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

@Component
public class TxtDocumentReader implements DocumentReader {

    @Override
    public boolean supports(String filename, String mimeType) {
        String lower = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        return lower.endsWith(".txt")
                || (mimeType != null && mimeType.toLowerCase(Locale.ROOT).startsWith("text/plain"));
    }

    @Override
    public ExtractedDocument extract(Path path) throws Exception {
        String text = Files.readString(path, StandardCharsets.UTF_8);
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        return new ExtractedDocument(text, 1, List.of(new ExtractedPage(1, text)));
    }
}
