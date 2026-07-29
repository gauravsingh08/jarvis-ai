package com.gaurav.jarvis.service.knowledge;

import com.gaurav.jarvis.config.KnowledgeProperties;
import com.gaurav.jarvis.service.knowledge.reader.ExtractedDocument;
import com.gaurav.jarvis.service.knowledge.reader.ExtractedPage;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits extracted document text into overlapping chunks for embedding.
 *
 * Why overlap: natural-language questions often refer to ideas that sit on the
 * boundary between two consecutive chunks. Without overlap, half of that idea
 * is missing from every retrieved window and recall drops. Overlap duplicates a
 * small trailing/leading span so boundary concepts remain intact in at least one chunk.
 */
@Service
public class ChunkingService {

    private final KnowledgeProperties properties;

    public ChunkingService(KnowledgeProperties properties) {
        this.properties = properties;
    }

    public List<TextChunk> chunk(ExtractedDocument document) {
        int size = Math.max(100, properties.getChunkSize());
        int overlap = Math.max(0, Math.min(properties.getChunkOverlap(), size - 1));

        List<TextChunk> chunks = new ArrayList<>();
        int chunkNumber = 1;

        if (document.pages() != null && !document.pages().isEmpty()) {
            for (ExtractedPage page : document.pages()) {
                chunkNumber = appendWindowed(chunks, page.text(), page.pageNumber(), chunkNumber, size, overlap);
            }
        } else {
            chunkNumber = appendWindowed(chunks, document.fullText(), 1, chunkNumber, size, overlap);
        }
        return chunks;
    }

    private int appendWindowed(
            List<TextChunk> out,
            String text,
            int pageNumber,
            int startChunkNumber,
            int size,
            int overlap
    ) {
        if (text == null || text.isBlank()) {
            return startChunkNumber;
        }
        String normalized = text.trim().replaceAll("\\s+", " ");
        int chunkNumber = startChunkNumber;
        int start = 0;
        while (start < normalized.length()) {
            int end = Math.min(normalized.length(), start + size);
            if (end < normalized.length()) {
                int breakAt = findBreak(normalized, start, end);
                if (breakAt > start + size / 3) {
                    end = breakAt;
                }
            }
            String piece = normalized.substring(start, end).trim();
            if (!piece.isEmpty()) {
                out.add(new TextChunk(chunkNumber++, pageNumber, piece, piece.length()));
            }
            if (end >= normalized.length()) {
                break;
            }
            start = Math.max(start + 1, end - overlap);
        }
        return chunkNumber;
    }

    private int findBreak(String text, int start, int end) {
        for (int i = end; i > start; i--) {
            char c = text.charAt(i - 1);
            if (c == '.' || c == '!' || c == '?' || c == '\n') {
                return i;
            }
        }
        for (int i = end; i > start; i--) {
            if (Character.isWhitespace(text.charAt(i - 1))) {
                return i;
            }
        }
        return end;
    }
}
