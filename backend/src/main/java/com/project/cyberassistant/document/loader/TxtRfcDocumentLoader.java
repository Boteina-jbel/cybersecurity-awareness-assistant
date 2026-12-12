package com.project.cyberassistant.document.loader;

import com.project.cyberassistant.document.entity.DocumentFormat;
import com.project.cyberassistant.document.entity.KnowledgeDocument;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class TxtRfcDocumentLoader implements DocumentLoader {

    private static final Pattern RFC_PAGE_FOOTER = Pattern.compile("^.*\\[Page\\s+\\d+\\]\\s*$");
    private static final Pattern RFC_PAGE_HEADER = Pattern.compile("^RFC\\s+\\d+\\s+.*\\d{4}\\s*$");
    private static final Pattern NUMBERED_SECTION = Pattern.compile("^(\\d+(?:\\.\\d+)*)\\.?\\s+([A-Z].{2,100})$");

    @Override
    public boolean supports(DocumentFormat format) {
        return format == DocumentFormat.TXT;
    }

    @Override
    public List<ExtractedSegment> load(Path filePath, KnowledgeDocument document) throws IOException {
        List<String> lines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
        List<ExtractedSegment> segments = new ArrayList<>();

        String currentSection = "Introduction";
        StringBuilder buffer = new StringBuilder();

        for (String rawLine : lines) {
            String line = rawLine.replace("\f", "").trim();
            if (RFC_PAGE_FOOTER.matcher(line).matches() || RFC_PAGE_HEADER.matcher(line).matches()) {
                continue;
            }
            if (NUMBERED_SECTION.matcher(line).matches() && buffer.length() > 300) {
                segments.add(new ExtractedSegment(buffer.toString(), currentSection));
                buffer.setLength(0);
                currentSection = line.length() > 140 ? line.substring(0, 140) : line;
            }
            if (line.isEmpty()) {
                buffer.append("\n");
            } else {
                buffer.append(line).append("\n");
            }
        }

        if (!buffer.isEmpty()) {
            segments.add(new ExtractedSegment(buffer.toString(), currentSection));
        }
        return segments;
    }
}
