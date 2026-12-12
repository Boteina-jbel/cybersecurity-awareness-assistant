package com.project.cyberassistant.document.entity;

import java.util.Arrays;

public enum DocumentCategory {
    PHISHING_SOCIAL_ENGINEERING("phishing-social-engineering"),
    PASSWORDS_AUTHENTICATION("passwords-authentication"),
    MALWARE_RANSOMWARE("malware-ransomware"),
    WEB_APPLICATION_SECURITY("web-application-security"),
    NETWORK_DATA_SECURITY("network-data-security"),
    CYBERSECURITY_AWARENESS_BEST_PRACTICES("cybersecurity-awareness-best-practices");

    private final String slug;

    DocumentCategory(String slug) {
        this.slug = slug;
    }

    public String getSlug() {
        return slug;
    }

    public static DocumentCategory fromSlugOrName(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Document category cannot be blank");
        }
        String normalized = value.trim();
        return Arrays.stream(values())
                .filter(c -> c.name().equalsIgnoreCase(normalized) || c.slug.equalsIgnoreCase(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown document category: " + value));
    }
}
