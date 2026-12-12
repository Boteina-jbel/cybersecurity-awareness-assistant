package com.project.cyberassistant.config;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.rag")
public record RagProperties(
        @Positive int topK,
        @DecimalMin("0.0") @DecimalMax("1.0") double similarityThreshold,
        @Positive int maxHistoryMessages,
        @Positive int chunkSizeTokens,
        @PositiveOrZero int chunkOverlapTokens,
        @NotBlank String chatModelName,
        @NotBlank String embeddingModelName,
        @Positive int embeddingDimensions
) {
}
