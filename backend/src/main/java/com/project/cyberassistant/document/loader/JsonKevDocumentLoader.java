package com.project.cyberassistant.document.loader;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.cyberassistant.document.entity.DocumentFormat;
import com.project.cyberassistant.document.entity.KnowledgeDocument;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class JsonKevDocumentLoader implements DocumentLoader {

    private final ObjectMapper objectMapper;

    public JsonKevDocumentLoader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(DocumentFormat format) {
        return format == DocumentFormat.JSON;
    }

    @Override
    public List<ExtractedSegment> load(Path filePath, KnowledgeDocument document) throws IOException {
        JsonNode root = objectMapper.readTree(filePath.toFile());
        List<ExtractedSegment> segments = new ArrayList<>();

        // Specialized semantic formatting for CISA KEV Catalog JSON
        if (root.has("vulnerabilities") && root.get("vulnerabilities").isArray()) {
            String catalogVersion = root.path("catalogVersion").asText("unknown");
            JsonNode vulnerabilities = root.get("vulnerabilities");

            // Group up to 5 vulnerabilities per segment for balanced semantic density
            StringBuilder batch = new StringBuilder();
            List<String> batchCves = new ArrayList<>();
            int countInBatch = 0;

            for (JsonNode vuln : vulnerabilities) {
                String cve = vuln.path("cveID").asText("");
                String vendor = vuln.path("vendorProject").asText("");
                String product = vuln.path("product").asText("");
                String name = vuln.path("vulnerabilityName").asText("");
                String desc = vuln.path("shortDescription").asText("");
                String action = vuln.path("requiredAction").asText("");
                String ransomware = vuln.path("knownRansomwareCampaignUse").asText("Unknown");
                String dateAdded = vuln.path("dateAdded").asText("");

                batch.append("Vulnerability ").append(cve)
                        .append(" (").append(vendor).append(" ").append(product).append("): ")
                        .append(name).append(". ")
                        .append(desc).append(" ")
                        .append("Required mitigation: ").append(action).append(" ")
                        .append("Known ransomware campaign use: ").append(ransomware)
                        .append(". Added to CISA KEV (v").append(catalogVersion).append(") on ")
                        .append(dateAdded).append(".\n\n");
                batchCves.add(cve);
                countInBatch++;

                if (countInBatch >= 5) {
                    String label = "KEV " + batchCves.getFirst() + " - " + batchCves.getLast();
                    segments.add(new ExtractedSegment(batch.toString(), label, Map.of("catalogVersion", catalogVersion)));
                    batch.setLength(0);
                    batchCves.clear();
                    countInBatch = 0;
                }
            }

            if (!batch.isEmpty()) {
                String label = "KEV " + batchCves.getFirst() + " - " + batchCves.getLast();
                segments.add(new ExtractedSegment(batch.toString(), label, Map.of("catalogVersion", catalogVersion)));
            }
            return segments;
        }

        // Generic JSON fallback for admin-uploaded JSON documents
        if (root.isArray()) {
            int idx = 1;
            for (JsonNode item : root) {
                segments.add(new ExtractedSegment(item.toPrettyString(), "Record " + idx++));
            }
        } else {
            segments.add(new ExtractedSegment(root.toPrettyString(), "JSON Document"));
        }
        return segments;
    }
}
