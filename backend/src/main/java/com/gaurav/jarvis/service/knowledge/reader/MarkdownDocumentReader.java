package com.gaurav.jarvis.service.knowledge.reader;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

@Component
public class MarkdownDocumentReader implements DocumentReader {

    @Override
    public boolean supports(String filename, String mimeType) {
        String lower = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        return lower.endsWith(".md") || lower.endsWith(".markdown");
    }

    @Override
    public ExtractedDocument extract(Path path) throws Exception {
        String text = Files.readString(path, StandardCharsets.UTF_8);
        return new ExtractedDocument(text, 1, List.of(new ExtractedPage(1, text)));
    }
}
