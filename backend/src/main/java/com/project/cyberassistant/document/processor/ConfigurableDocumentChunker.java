package com.project.cyberassistant.document.processor;

import com.project.cyberassistant.config.RagProperties;
import com.project.cyberassistant.document.entity.KnowledgeDocument;
import com.project.cyberassistant.document.loader.ExtractedSegment;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Splits normalized document segments into configurable overlapping chunks
 * while preserving deterministic IDs and complete ChromaDB source metadata.
 */
@Component
public class ConfigurableDocumentChunker {

    private static final double WORDS_PER_TOKEN_RATIO = 0.75;

    private final RagProperties ragProperties;
    private final TextNormalizer textNormalizer;

    public ConfigurableDocumentChunker(RagProperties ragProperties, TextNormalizer textNormalizer) {
        this.ragProperties = ragProperties;
        this.textNormalizer = textNormalizer;
    }

    public List<Document> chunk(List<ExtractedSegment> segments, KnowledgeDocument docMeta) {
        int maxWords = Math.max(80, (int) Math.round(ragProperties.chunkSizeTokens() * WORDS_PER_TOKEN_RATIO));
        int overlapWords = Math.min(maxWords / 2, (int) Math.round(ragProperties.chunkOverlapTokens() * WORDS_PER_TOKEN_RATIO));
        int stepWords = Math.max(1, maxWords - overlapWords);

        List<Document> result = new ArrayList<>();
        int chunkIndex = 0;

        for (ExtractedSegment segment : segments) {
            String clean = textNormalizer.normalize(segment.text());
            if (!textNormalizer.isSubstantive(clean)) {
                continue;
            }

            String[] words = clean.split("\\s+");
            if (words.length <= maxWords) {
                result.add(buildSpringAiDocument(docMeta, segment, clean, chunkIndex++));
            } else {
                for (int start = 0; start < words.length; start += stepWords) {
                    int end = Math.min(words.length, start + maxWords);
                    String slice = String.join(" ", java.util.Arrays.copyOfRange(words, start, end));
                    if (textNormalizer.isSubstantive(slice)) {
                        result.add(buildSpringAiDocument(docMeta, segment, slice, chunkIndex++));
                    }
                    if (end == words.length) {
                        break;
                    }
                }
            }
        }
        return result;
    }

    private Document buildSpringAiDocument(
            KnowledgeDocument docMeta,
            ExtractedSegment segment,
            String chunkText,
            int chunkIndex
    ) {
        String chunkId = String.format("%s_%04d", docMeta.getDocumentCode(), chunkIndex);
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("documentCode", docMeta.getDocumentCode());
        metadata.put("title", docMeta.getTitle());
        metadata.put("organization", docMeta.getOrganization());
        metadata.put("originalUrl", docMeta.getOriginalUrl());
        metadata.put("category", docMeta.getCategory().name());
        metadata.put("language", docMeta.getLanguage());
        metadata.put("format", docMeta.getFormat().name());
        metadata.put("publicationDate", docMeta.getPublicationDate() != null ? docMeta.getPublicationDate() : "");
        metadata.put("pageOrSection", segment.pageOrSection() != null ? segment.pageOrSection() : "");
        metadata.put("chunkIndex", chunkIndex);
        metadata.put("sha256", docMeta.getSha256Hash());
        if (segment.extraMetadata() != null) {
            segment.extraMetadata().forEach((k, v) -> {
                if (v != null) {
                    metadata.putIfAbsent(k, v.toString());
                }
            });
        }
        return new Document(chunkId, chunkText, metadata);
    }
}
