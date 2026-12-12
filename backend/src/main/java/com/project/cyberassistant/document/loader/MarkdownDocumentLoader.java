package com.project.cyberassistant.document.loader;

import com.project.cyberassistant.document.entity.DocumentFormat;
import com.project.cyberassistant.document.entity.KnowledgeDocument;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Component
public class MarkdownDocumentLoader implements DocumentLoader {

    @Override
    public boolean supports(DocumentFormat format) {
        return format == DocumentFormat.MARKDOWN;
    }

    @Override
    public List<ExtractedSegment> load(Path filePath, KnowledgeDocument document) {
        MarkdownDocumentReaderConfig config = MarkdownDocumentReaderConfig.builder()
                .withHorizontalRuleCreateDocument(true)
                .withIncludeCodeBlock(true)
                .withIncludeBlockquote(true)
                .build();

        MarkdownDocumentReader reader = new MarkdownDocumentReader(new FileSystemResource(filePath), config);
        List<Document> docs = reader.get();

        List<ExtractedSegment> segments = new ArrayList<>();
        String currentSection = document.getTitle();
        StringBuilder grouped = new StringBuilder();

        for (Document mdDoc : docs) {
            String text = mdDoc.getText();
            if (text == null || text.isBlank()) {
                continue;
            }
            Object titleMeta = mdDoc.getMetadata().get("title");
            String section = (titleMeta != null && !titleMeta.toString().isBlank())
                    ? titleMeta.toString().trim()
                    : currentSection;

            if (!section.equals(currentSection) && grouped.length() > 0) {
                segments.add(new ExtractedSegment(grouped.toString(), truncate(currentSection, 140)));
                grouped.setLength(0);
            }
            currentSection = section;
            grouped.append(text.trim()).append("\n\n");
        }

        if (!grouped.isEmpty()) {
            segments.add(new ExtractedSegment(grouped.toString(), truncate(currentSection, 140)));
        }
        return segments;
    }

    private String truncate(String value, int maxLen) {
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }
}
