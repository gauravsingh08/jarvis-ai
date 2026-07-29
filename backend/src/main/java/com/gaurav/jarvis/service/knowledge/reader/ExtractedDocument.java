package com.gaurav.jarvis.service.knowledge.reader;

import java.util.List;

public record ExtractedDocument(String fullText, int pageCount, List<ExtractedPage> pages) {}
