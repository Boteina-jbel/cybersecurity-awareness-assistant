package com.project.cyberassistant.document.loader;

import com.project.cyberassistant.document.entity.DocumentFormat;
import com.project.cyberassistant.document.entity.KnowledgeDocument;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public interface DocumentLoader {

    boolean supports(DocumentFormat format);

    List<ExtractedSegment> load(Path filePath, KnowledgeDocument document) throws IOException;
}
