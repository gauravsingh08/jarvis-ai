package com.gaurav.jarvis.service.knowledge.reader;

import com.gaurav.jarvis.exception.CorruptDocumentException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class PdfDocumentReader implements DocumentReader {

    @Override
    public boolean supports(String filename, String mimeType) {
        String lower = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        return lower.endsWith(".pdf")
                || (mimeType != null && mimeType.toLowerCase(Locale.ROOT).contains("pdf"));
    }

    @Override
    public ExtractedDocument extract(Path path) throws Exception {
        try (PDDocument document = Loader.loadPDF(path.toFile())) {
            int pages = document.getNumberOfPages();
            PDFTextStripper stripper = new PDFTextStripper();
            List<ExtractedPage> extractedPages = new ArrayList<>();
            StringBuilder full = new StringBuilder();
            for (int i = 1; i <= pages; i++) {
                stripper.setStartPage(i);
                stripper.setEndPage(i);
                String text = stripper.getText(document);
                if (text == null) text = "";
                extractedPages.add(new ExtractedPage(i, text.trim()));
                if (!full.isEmpty()) full.append("\n\n");
                full.append(text.trim());
            }
            return new ExtractedDocument(full.toString(), pages, extractedPages);
        } catch (Exception ex) {
            throw new CorruptDocumentException("Could not read PDF (corrupt or encrypted): " + ex.getMessage(), ex);
        }
    }
}
