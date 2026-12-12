package com.project.cyberassistant.document.loader;

import com.project.cyberassistant.document.entity.DocumentFormat;
import com.project.cyberassistant.document.entity.KnowledgeDocument;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Component
public class PdfDocumentLoader implements DocumentLoader {

    @Override
    public boolean supports(DocumentFormat format) {
        return format == DocumentFormat.PDF;
    }

    @Override
    public List<ExtractedSegment> load(Path filePath, KnowledgeDocument document) {
        PdfDocumentReaderConfig config = PdfDocumentReaderConfig.builder()
                .withPagesPerDocument(1)
                .build();
        PagePdfDocumentReader reader = new PagePdfDocumentReader(new FileSystemResource(filePath), config);
        List<Document> pages = reader.get();

        List<ExtractedSegment> segments = new ArrayList<>();
        int fallbackPage = 1;
        for (Document pageDoc : pages) {
            String text = pageDoc.getText();
            Object pageNumObj = pageDoc.getMetadata().get(PagePdfDocumentReader.METADATA_START_PAGE_NUMBER);
            String pageLabel = "Page " + (pageNumObj != null ? pageNumObj.toString() : String.valueOf(fallbackPage));
            fallbackPage++;
            if (text != null && !text.isBlank()) {
                segments.add(new ExtractedSegment(text, pageLabel));
            }
        }
        return segments;
    }
}
