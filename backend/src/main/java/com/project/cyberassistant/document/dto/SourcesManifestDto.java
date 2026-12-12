package com.project.cyberassistant.document.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SourcesManifestDto(
        String manifestVersion,
        String retrievalDate,
        List<ManifestSourceItem> sources
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ManifestSourceItem(
            String documentId,
            String title,
            String organization,
            String category,
            String language,
            String format,
            String originalUrl,
            String localPath,
            String publicationDate,
            String license,
            String sha256,
            long fileSizeBytes
    ) {
    }
}
