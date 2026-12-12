package com.project.cyberassistant.document.loader;

import com.project.cyberassistant.document.entity.DocumentFormat;
import com.project.cyberassistant.document.entity.KnowledgeDocument;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Component
public class HtmlDocumentLoader implements DocumentLoader {

    @Override
    public boolean supports(DocumentFormat format) {
        return format == DocumentFormat.HTML;
    }

    @Override
    public List<ExtractedSegment> load(Path filePath, KnowledgeDocument document) throws IOException {
        Document jsoupDoc = Jsoup.parse(filePath.toFile(), StandardCharsets.UTF_8.name());

        // Strip non-content boilerplate elements
        jsoupDoc.select("script, style, noscript, nav, footer, header, aside, iframe, svg, form, .breadcrumb, .cookie, #cookie-banner").remove();

        Element root = jsoupDoc.selectFirst("main");
        if (root == null) {
            root = jsoupDoc.selectFirst("article");
        }
        if (root == null) {
            root = jsoupDoc.body();
        }
        if (root == null) {
            return List.of();
        }

        List<ExtractedSegment> segments = new ArrayList<>();
        String currentSection = jsoupDoc.title() != null && !jsoupDoc.title().isBlank()
                ? jsoupDoc.title().trim()
                : "Main Content";
        StringBuilder sectionBuffer = new StringBuilder();

        Elements blocks = root.select("h1, h2, h3, h4, p, li, pre, blockquote, dt, dd");
        if (blocks.isEmpty()) {
            String fallback = root.text();
            if (fallback != null && !fallback.isBlank()) {
                segments.add(new ExtractedSegment(fallback, currentSection));
            }
            return segments;
        }

        for (Element el : blocks) {
            String tag = el.tagName().toLowerCase();
            String text = el.text().trim();
            if (text.isEmpty()) {
                continue;
            }
            if (tag.equals("h1") || tag.equals("h2") || tag.equals("h3")) {
                if (sectionBuffer.length() > 80) {
                    segments.add(new ExtractedSegment(sectionBuffer.toString(), currentSection));
                    sectionBuffer.setLength(0);
                }
                currentSection = text.length() > 120 ? text.substring(0, 120) : text;
                sectionBuffer.append(text).append("\n");
            } else if (tag.equals("li")) {
                sectionBuffer.append("- ").append(text).append("\n");
            } else {
                sectionBuffer.append(text).append("\n\n");
            }
        }

        if (!sectionBuffer.isEmpty()) {
            segments.add(new ExtractedSegment(sectionBuffer.toString(), currentSection));
        }
        return segments;
    }
}
