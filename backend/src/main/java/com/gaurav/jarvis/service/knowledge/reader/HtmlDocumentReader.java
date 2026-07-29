package com.gaurav.jarvis.service.knowledge.reader;

import com.gaurav.jarvis.exception.CorruptDocumentException;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

@Component
public class HtmlDocumentReader implements DocumentReader {

    @Override
    public boolean supports(String filename, String mimeType) {
        String lower = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        return lower.endsWith(".html") || lower.endsWith(".htm")
                || (mimeType != null && mimeType.toLowerCase(Locale.ROOT).contains("html"));
    }

    @Override
    public ExtractedDocument extract(Path path) throws Exception {
        try {
            String html = Files.readString(path, StandardCharsets.UTF_8);
            String text = Jsoup.parse(html).text();
            return new ExtractedDocument(text, 1, List.of(new ExtractedPage(1, text)));
        } catch (Exception ex) {
            throw new CorruptDocumentException("Could not read HTML: " + ex.getMessage(), ex);
        }
    }
}
