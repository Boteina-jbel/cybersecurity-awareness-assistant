package com.project.cyberassistant.document.entity;

import java.util.Arrays;

public enum DocumentFormat {
    PDF,
    HTML,
    MARKDOWN,
    TXT,
    JSON,
    CSV;

    public static DocumentFormat fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Document format cannot be blank");
        }
        String normalized = value.trim().toUpperCase();
        if ("MD".equals(normalized)) {
            return MARKDOWN;
        }
        return Arrays.stream(values())
                .filter(f -> f.name().equals(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported document format: " + value));
    }
}
