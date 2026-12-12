package com.project.cyberassistant.document.loader;

import com.project.cyberassistant.document.entity.DocumentFormat;
import com.project.cyberassistant.document.entity.KnowledgeDocument;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class CsvAsvsDocumentLoader implements DocumentLoader {

    @Override
    public boolean supports(DocumentFormat format) {
        return format == DocumentFormat.CSV;
    }

    @Override
    public List<ExtractedSegment> load(Path filePath, KnowledgeDocument document) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .setTrim(true)
                .build();

        List<ExtractedSegment> segments = new ArrayList<>();
        try (Reader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8);
             CSVParser parser = new CSVParser(reader, format)) {

            Map<String, Integer> headers = parser.getHeaderMap();
            boolean isAsvs = headers.containsKey("chapter_name") && headers.containsKey("req_description");

            if (isAsvs) {
                Map<String, StringBuilder> groupedBySection = new LinkedHashMap<>();
                for (CSVRecord record : parser) {
                    String chapterId = record.get("chapter_id");
                    String chapterName = record.get("chapter_name");
                    String sectionId = record.get("section_id");
                    String sectionName = record.get("section_name");
                    String reqId = record.get("req_id");
                    String description = record.get("req_description");
                    String cwe = record.isMapped("cwe") ? record.get("cwe") : "";

                    String sectionKey = chapterId + " " + chapterName + " - " + sectionId + " " + sectionName;
                    StringBuilder sb = groupedBySection.computeIfAbsent(sectionKey, k -> {
                        StringBuilder b = new StringBuilder();
                        b.append("OWASP ASVS ").append(k).append(":\n");
                        return b;
                    });
                    sb.append("- [").append(reqId).append("] ").append(description);
                    if (cwe != null && !cwe.isBlank()) {
                        sb.append(" (CWE-").append(cwe).append(")");
                    }
                    sb.append("\n");
                }
                for (Map.Entry<String, StringBuilder> entry : groupedBySection.entrySet()) {
                    String label = entry.getKey().length() > 140 ? entry.getKey().substring(0, 140) : entry.getKey();
                    segments.add(new ExtractedSegment(entry.getValue().toString(), label));
                }
            } else {
                StringBuilder batch = new StringBuilder();
                int rowNum = 0;
                for (CSVRecord record : parser) {
                    rowNum++;
                    batch.append("Row ").append(rowNum).append(": ");
                    for (String col : headers.keySet()) {
                        batch.append(col).append("=").append(record.get(col)).append("; ");
                    }
                    batch.append("\n");
                    if (rowNum % 15 == 0) {
                        segments.add(new ExtractedSegment(batch.toString(), "Rows " + (rowNum - 14) + "-" + rowNum));
                        batch.setLength(0);
                    }
                }
                if (!batch.isEmpty()) {
                    segments.add(new ExtractedSegment(batch.toString(), "CSV Trailing Rows"));
                }
            }
        }
        return segments;
    }
}
