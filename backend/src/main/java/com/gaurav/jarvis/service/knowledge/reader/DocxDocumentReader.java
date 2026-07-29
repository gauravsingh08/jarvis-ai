package com.gaurav.jarvis.service.knowledge.reader;

import com.gaurav.jarvis.exception.CorruptDocumentException;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Component
public class DocxDocumentReader implements DocumentReader {

    @Override
    public boolean supports(String filename, String mimeType) {
        String lower = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        return lower.endsWith(".docx")
                || (mimeType != null && mimeType.contains("wordprocessingml"));
    }

    @Override
    public ExtractedDocument extract(Path path) throws Exception {
        try (InputStream in = Files.newInputStream(path); XWPFDocument doc = new XWPFDocument(in)) {
            String text = doc.getParagraphs().stream()
                    .map(XWPFParagraph::getText)
                    .filter(t -> t != null && !t.isBlank())
                    .collect(Collectors.joining("\n"));
            return new ExtractedDocument(text, 1, List.of(new ExtractedPage(1, text)));
        } catch (Exception ex) {
            throw new CorruptDocumentException("Could not read DOCX: " + ex.getMessage(), ex);
        }
    }
}
