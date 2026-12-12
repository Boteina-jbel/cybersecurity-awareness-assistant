package com.project.cyberassistant.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.ingestion")
public record IngestionProperties(
        @NotBlank String corpusDirectory,
        @NotBlank String manifestFilename,
        @NotBlank String uploadsDirectory,
        @Positive long maxUploadSizeBytes
) {
}
