package com.project.cyberassistant.document;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.cyberassistant.common.exception.InvalidFileUploadException;
import com.project.cyberassistant.config.IngestionProperties;
import com.project.cyberassistant.config.RagProperties;
import com.project.cyberassistant.document.entity.DocumentCategory;
import com.project.cyberassistant.document.entity.DocumentFormat;
import com.project.cyberassistant.document.entity.KnowledgeDocument;
import com.project.cyberassistant.document.loader.CsvAsvsDocumentLoader;
import com.project.cyberassistant.document.loader.DocumentLoaderRegistry;
import com.project.cyberassistant.document.loader.ExtractedSegment;
import com.project.cyberassistant.document.loader.HtmlDocumentLoader;
import com.project.cyberassistant.document.loader.JsonKevDocumentLoader;
import com.project.cyberassistant.document.loader.MarkdownDocumentLoader;
import com.project.cyberassistant.document.loader.PdfDocumentLoader;
import com.project.cyberassistant.document.loader.TxtRfcDocumentLoader;
import com.project.cyberassistant.document.processor.ConfigurableDocumentChunker;
import com.project.cyberassistant.document.processor.FileUploadValidator;
import com.project.cyberassistant.document.processor.TextNormalizer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentLoadersAndChunkerTest {

    private static final Path CORPUS_ROOT = Path.of("..", "cybersecurity-knowledge-base").toAbsolutePath().normalize();

    private DocumentLoaderRegistry registry;
    private ConfigurableDocumentChunker chunker;
    private FileUploadValidator uploadValidator;

    @BeforeEach
    void setUp() {
        registry = new DocumentLoaderRegistry(List.of(
                new PdfDocumentLoader(),
                new HtmlDocumentLoader(),
                new MarkdownDocumentLoader(),
                new TxtRfcDocumentLoader(),
                new JsonKevDocumentLoader(new ObjectMapper()),
                new CsvAsvsDocumentLoader()
        ));
        RagProperties ragProps = new RagProperties(5, 0.55, 6, 400, 80, "gemini-2.5-flash", "gemini-embedding-001", 768);
        chunker = new ConfigurableDocumentChunker(ragProps, new TextNormalizer());
        uploadValidator = new FileUploadValidator(new IngestionProperties("../cybersecurity-knowledge-base", "sources-manifest.json", "./uploads", 15_728_640L));
    }

    @Test
    void loadsAndChunksAllSixNativeFormatsFromRealPhase1Corpus() throws Exception {
        // 1. PDF
        KnowledgeDocument pdfMeta = sampleDoc("PHISH-001", DocumentCategory.PHISHING_SOCIAL_ENGINEERING, DocumentFormat.PDF, "en");
        List<ExtractedSegment> pdfSegs = registry.getLoader(DocumentFormat.PDF)
                .load(CORPUS_ROOT.resolve("phishing-social-engineering/cisa-phishing-guidance-stopping-attack-cycle.pdf"), pdfMeta);
        assertThat(pdfSegs).isNotEmpty();
        assertThat(pdfSegs.getFirst().pageOrSection()).startsWith("Page ");

        // 2. HTML (French Cybermalveillance)
        KnowledgeDocument htmlMeta = sampleDoc("PHISH-004", DocumentCategory.PHISHING_SOCIAL_ENGINEERING, DocumentFormat.HTML, "fr");
        List<ExtractedSegment> htmlSegs = registry.getLoader(DocumentFormat.HTML)
                .load(CORPUS_ROOT.resolve("phishing-social-engineering/cybermalveillance-hameconnage-phishing.html"), htmlMeta);
        assertThat(htmlSegs).isNotEmpty();
        assertThat(htmlSegs.stream().map(ExtractedSegment::text).reduce("", String::concat).toLowerCase())
                .contains("hameçonnage");

        // 3. Markdown (OWASP SQL Injection)
        KnowledgeDocument mdMeta = sampleDoc("WEB-001", DocumentCategory.WEB_APPLICATION_SECURITY, DocumentFormat.MARKDOWN, "en");
        List<ExtractedSegment> mdSegs = registry.getLoader(DocumentFormat.MARKDOWN)
                .load(CORPUS_ROOT.resolve("web-application-security/owasp-sql-injection-prevention-cheat-sheet.md"), mdMeta);
        assertThat(mdSegs).isNotEmpty();

        // 4. TXT (IETF RFC 9116 security.txt)
        KnowledgeDocument txtMeta = sampleDoc("AWARE-007", DocumentCategory.CYBERSECURITY_AWARENESS_BEST_PRACTICES, DocumentFormat.TXT, "en");
        List<ExtractedSegment> txtSegs = registry.getLoader(DocumentFormat.TXT)
                .load(CORPUS_ROOT.resolve("cybersecurity-awareness-best-practices/ietf-rfc9116-security-txt.txt"), txtMeta);
        assertThat(txtSegs).isNotEmpty();

        // 5. JSON (CISA KEV)
        KnowledgeDocument jsonMeta = sampleDoc("MALW-003", DocumentCategory.MALWARE_RANSOMWARE, DocumentFormat.JSON, "en");
        List<ExtractedSegment> jsonSegs = registry.getLoader(DocumentFormat.JSON)
                .load(CORPUS_ROOT.resolve("malware-ransomware/cisa-known-exploited-vulnerabilities.json"), jsonMeta);
        assertThat(jsonSegs).hasSizeGreaterThan(100);
        assertThat(jsonSegs.getFirst().text()).contains("CVE-");

        // 6. CSV (OWASP ASVS 4.0.3)
        KnowledgeDocument csvMeta = sampleDoc("WEB-005", DocumentCategory.WEB_APPLICATION_SECURITY, DocumentFormat.CSV, "en");
        List<ExtractedSegment> csvSegs = registry.getLoader(DocumentFormat.CSV)
                .load(CORPUS_ROOT.resolve("web-application-security/owasp-asvs-4.0.3-requirements.csv"), csvMeta);
        assertThat(csvSegs).isNotEmpty();
        assertThat(csvSegs.getFirst().text()).contains("OWASP ASVS");

        // Verify chunker produces deterministic IDs and complete ChromaDB metadata
        List<Document> chunks = chunker.chunk(mdSegs, mdMeta);
        assertThat(chunks).isNotEmpty();
        assertThat(chunks.getFirst().getId()).isEqualTo("WEB-001_0000");
        assertThat(chunks.getFirst().getMetadata())
                .containsEntry("documentCode", "WEB-001")
                .containsEntry("category", "WEB_APPLICATION_SECURITY")
                .containsEntry("language", "en")
                .containsKey("originalUrl")
                .containsKey("sha256");
    }

    @Test
    void uploadValidatorRejectsUnsafeFilesAndAcceptsValidPdf() {
        MockMultipartFile validPdf = new MockMultipartFile(
                "file", "guide.pdf", "application/pdf", "%PDF-1.7\nValid PDF body content".getBytes(StandardCharsets.US_ASCII)
        );
        assertThat(uploadValidator.validateAndDetectFormat(validPdf)).isEqualTo(DocumentFormat.PDF);

        MockMultipartFile fakePdf = new MockMultipartFile(
                "file", "malware.pdf", "application/pdf", "MZ\u0090\u0000NotAPdf".getBytes(StandardCharsets.US_ASCII)
        );
        assertThatThrownBy(() -> uploadValidator.validateAndDetectFormat(fakePdf))
                .isInstanceOf(InvalidFileUploadException.class);

        MockMultipartFile pathTraversal = new MockMultipartFile(
                "file", "../../etc/passwd.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8)
        );
        assertThatThrownBy(() -> uploadValidator.validateAndDetectFormat(pathTraversal))
                .isInstanceOf(InvalidFileUploadException.class);

        MockMultipartFile exeFile = new MockMultipartFile(
                "file", "payload.exe", "application/octet-stream", "binary".getBytes(StandardCharsets.UTF_8)
        );
        assertThatThrownBy(() -> uploadValidator.validateAndDetectFormat(exeFile))
                .isInstanceOf(InvalidFileUploadException.class);
    }

    private KnowledgeDocument sampleDoc(String code, DocumentCategory cat, DocumentFormat fmt, String lang) {
        return new KnowledgeDocument(
                code, "Test Title " + code, "Test Org", cat, fmt, lang,
                "https://example.org/" + code, "local/" + code, "2025-01-01", "Public Domain",
                "ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789", 1024L, false
        );
    }
}
