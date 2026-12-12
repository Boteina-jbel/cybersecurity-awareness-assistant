package com.project.cyberassistant.document.loader;

import java.util.Map;

public record ExtractedSegment(
        String text,
        String pageOrSection,
        Map<String, Object> extraMetadata
) {
    public ExtractedSegment(String text, String pageOrSection) {
        this(text, pageOrSection, Map.of());
    }
}
