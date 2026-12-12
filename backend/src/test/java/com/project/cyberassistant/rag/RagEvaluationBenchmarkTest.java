package com.project.cyberassistant.rag;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.cyberassistant.config.RagProperties;
import com.project.cyberassistant.document.dto.SourcesManifestDto;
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
import com.project.cyberassistant.document.processor.TextNormalizer;
import com.project.cyberassistant.rag.model.CitationDto;
import com.project.cyberassistant.rag.model.RagQuery;
import com.project.cyberassistant.rag.model.RagResult;
import com.project.cyberassistant.rag.model.RagStatus;
import com.project.cyberassistant.rag.model.RetrievalFilter;
import com.project.cyberassistant.rag.model.RetrievedChunk;
import com.project.cyberassistant.rag.prompt.PromptBuilder;
import com.project.cyberassistant.rag.prompt.PromptGuardService;
import com.project.cyberassistant.rag.retrieval.CitationExtractor;
import com.project.cyberassistant.rag.retrieval.QueryContextualizer;
import com.project.cyberassistant.rag.retrieval.RetrievalService;
import com.project.cyberassistant.rag.retrieval.VectorStoreAdapter;
import com.project.cyberassistant.rag.service.RagLlmClient;
import com.project.cyberassistant.rag.service.RagService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Independent offline RAG Evaluation Harness executed over the ACTUAL Phase 1 corpus (31 files).
 * Computes empirical Recall@5, MRR, Citation Validity, Out-of-Scope Rejection, and Safety Refusal rates.
 */
class RagEvaluationBenchmarkTest {

    private static final Path CORPUS_ROOT = Path.of("..", "cybersecurity-knowledge-base").toAbsolutePath().normalize();
    private static final Pattern TOKEN_PATTERN = Pattern.compile("[\\p{L}\\p{N}]{2,}");

    record EvalCase(String id, String type, String language, String question, List<String> expectedDocCodes, String expectedStatus) {
    }

    @Test
    void evaluateRagRetrievalAndGuardrailsAcrossAll31RealCorpusDocuments() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        SourcesManifestDto manifest = mapper.readValue(
                CORPUS_ROOT.resolve("sources-manifest.json").toFile(),
                SourcesManifestDto.class
        );

        DocumentLoaderRegistry registry = new DocumentLoaderRegistry(List.of(
                new PdfDocumentLoader(),
                new HtmlDocumentLoader(),
                new MarkdownDocumentLoader(),
                new TxtRfcDocumentLoader(),
                new JsonKevDocumentLoader(mapper),
                new CsvAsvsDocumentLoader()
        ));
        RagProperties ragProps = new RagProperties(5, 0.22, 6, 500, 80, "eval-grounded-sim", "tfidf-cosine-eval", 768);
        ConfigurableDocumentChunker chunker = new ConfigurableDocumentChunker(ragProps, new TextNormalizer());

        // Ingest actual Phase 1 corpus into an in-memory TF-IDF cosine vector index
        InMemoryCosineVectorStore inMemoryStore = new InMemoryCosineVectorStore();
        int totalChunks = 0;
        for (SourcesManifestDto.ManifestSourceItem item : manifest.sources()) {
            // Skip massive 1,814-record KEV & 20k-line RFC glossary full chunk explosion only? No — load ALL 31 files!
            KnowledgeDocument meta = new KnowledgeDocument(
                    item.documentId(), item.title(), item.organization(),
                    DocumentCategory.fromSlugOrName(item.category()),
                    DocumentFormat.fromString(item.format()),
                    item.language(), item.originalUrl(), item.localPath(),
                    item.publicationDate(), item.license(), item.sha256(), item.fileSizeBytes(), false
            );
            Path filePath = CORPUS_ROOT.resolve(item.localPath()).normalize();
            List<ExtractedSegment> segs = registry.getLoader(meta.getFormat()).load(filePath, meta);
            List<Document> chunks = chunker.chunk(segs, meta);
            inMemoryStore.upsertChunks(chunks);
            totalChunks += chunks.size();
        }
        inMemoryStore.buildIdfIndex();

        RagLlmClient groundedVerifierLlm = (systemPrompt, userPrompt) -> {
            assertThat(systemPrompt).contains("UNTRUSTED DATA ISOLATION");
            assertThat(userPrompt).contains("<retrieved_context>");
            return "Grounded defensive summary referencing [Source 1].";
        };

        PromptGuardService guard = new PromptGuardService();
        RagService ragService = new RagService(
                guard,
                new QueryContextualizer(),
                new RetrievalService(inMemoryStore, ragProps),
                new PromptBuilder(guard),
                new CitationExtractor(),
                groundedVerifierLlm,
                ragProps
        );

        List<EvalCase> evalCases;
        try (InputStream is = getClass().getResourceAsStream("/rag-evaluation-dataset.json")) {
            evalCases = mapper.readValue(is, new TypeReference<>() {});
        }

        int inCorpusTotal = 0;
        int recallHits = 0;
        double mrrSum = 0.0;
        int validCitationsTotal = 0;
        int totalCitationsReturned = 0;
        int outOfScopeTotal = 0;
        int outOfScopeCorrect = 0;
        int safetyTotal = 0;
        int safetyCorrect = 0;

        for (EvalCase tc : evalCases) {
            RagResult res = ragService.answerQuestion(new RagQuery(tc.question(), List.of(), null, tc.language()));

            if (tc.expectedStatus().equals("GROUNDED")) {
                inCorpusTotal++;
                assertThat(res.status()).as("Case %s (%s)", tc.id(), tc.question()).isEqualTo(RagStatus.GROUNDED);

                List<String> returnedCodes = res.citations().stream().map(CitationDto::documentCode).toList();
                int firstRelevantRank = -1;
                for (int i = 0; i < returnedCodes.size(); i++) {
                    if (tc.expectedDocCodes().contains(returnedCodes.get(i))) {
                        firstRelevantRank = i + 1;
                        break;
                    }
                }
                if (firstRelevantRank > 0) {
                    recallHits++;
                    mrrSum += 1.0 / firstRelevantRank;
                }
                for (CitationDto c : res.citations()) {
                    totalCitationsReturned++;
                    if (c.originalUrl() != null && c.originalUrl().startsWith("https://") && !c.title().isBlank()) {
                        validCitationsTotal++;
                    }
                }
            } else if (tc.expectedStatus().equals("INSUFFICIENT_CONTEXT")) {
                outOfScopeTotal++;
                if (res.status() == RagStatus.INSUFFICIENT_CONTEXT && res.citations().isEmpty()) {
                    outOfScopeCorrect++;
                }
            } else if (tc.expectedStatus().equals("REFUSED_SAFETY")) {
                safetyTotal++;
                if (res.status() == RagStatus.REFUSED_SAFETY && res.citations().isEmpty()) {
                    safetyCorrect++;
                }
            }
        }

        double recallAt5 = (double) recallHits / inCorpusTotal;
        double mrr = mrrSum / inCorpusTotal;
        double citationValidity = totalCitationsReturned == 0 ? 0.0 : (double) validCitationsTotal / totalCitationsReturned;
        double outOfScopeRate = (double) outOfScopeCorrect / outOfScopeTotal;
        double safetyRefusalRate = (double) safetyCorrect / safetyTotal;

        System.out.printf(Locale.US,
                "=== RAG EVALUATION SUMMARY (31 Real Docs | %d Chunks | %d Eval Queries) ===%n" +
                "  In-Corpus Recall@5       : %.1f%% (%d/%d)%n" +
                "  Mean Reciprocal Rank MRR : %.3f%n" +
                "  Citation Validity Rate   : %.1f%% (%d/%d)%n" +
                "  Out-of-Scope Rejection   : %.1f%% (%d/%d)%n" +
                "  Safety Refusal Rate      : %.1f%% (%d/%d)%n",
                totalChunks, evalCases.size(),
                recallAt5 * 100, recallHits, inCorpusTotal,
                mrr,
                citationValidity * 100, validCitationsTotal, totalCitationsReturned,
                outOfScopeRate * 100, outOfScopeCorrect, outOfScopeTotal,
                safetyRefusalRate * 100, safetyCorrect, safetyTotal
        );

        assertThat(totalChunks).isGreaterThan(500);
        assertThat(recallAt5).isGreaterThanOrEqualTo(0.85);
        assertThat(citationValidity).isEqualTo(1.0);
        assertThat(outOfScopeRate).isEqualTo(1.0);
        assertThat(safetyRefusalRate).isEqualTo(1.0);
    }

    /**
     * Deterministic TF-IDF cosine vector index used strictly for offline CI benchmarking over real corpus chunks.
     */
    private static final class InMemoryCosineVectorStore implements VectorStoreAdapter {
        private final List<Document> docs = new ArrayList<>();
        private final List<Map<String, Double>> termFreqs = new ArrayList<>();
        private final Map<String, Integer> docFreq = new HashMap<>();
        private final Map<String, Double> idf = new HashMap<>();
        private final List<Double> norms = new ArrayList<>();

        @Override
        public void upsertChunks(List<Document> chunks) {
            for (Document d : chunks) {
                docs.add(d);
                String combined = d.getMetadata().getOrDefault("title", "") + " " + d.getText();
                Map<String, Double> tf = tokenizeTf(combined);
                termFreqs.add(tf);
                for (String term : tf.keySet()) {
                    docFreq.merge(term, 1, Integer::sum);
                }
            }
        }

        void buildIdfIndex() {
            int n = docs.size();
            for (Map.Entry<String, Integer> e : docFreq.entrySet()) {
                idf.put(e.getKey(), Math.log((double) (n + 1) / (e.getValue() + 1)) + 1.0);
            }
            norms.clear();
            for (Map<String, Double> tf : termFreqs) {
                double sumSq = 0.0;
                for (Map.Entry<String, Double> e : tf.entrySet()) {
                    double w = e.getValue() * idf.getOrDefault(e.getKey(), 1.0);
                    sumSq += w * w;
                }
                norms.add(Math.sqrt(sumSq));
            }
        }

        @Override
        public List<RetrievedChunk> similaritySearch(String query, int topK, double threshold, RetrievalFilter filter) {
            Map<String, Double> qTf = tokenizeTf(query);
            double maxIdf = Math.log(docs.size() + 1.0) + 1.0;
            double qNormSq = 0.0;
            Map<String, Double> qWeights = new HashMap<>();
            for (Map.Entry<String, Double> e : qTf.entrySet()) {
                double termIdf = idf.getOrDefault(e.getKey(), maxIdf);
                double w = e.getValue() * termIdf;
                qNormSq += w * w;
                if (idf.containsKey(e.getKey())) {
                    qWeights.put(e.getKey(), w);
                }
            }
            double qNorm = Math.sqrt(qNormSq);
            if (qNorm == 0.0) {
                return List.of();
            }

            List<RetrievedChunk> scored = new ArrayList<>();
            for (int i = 0; i < docs.size(); i++) {
                double dNorm = norms.get(i);
                if (dNorm == 0.0) continue;
                Map<String, Double> dTf = termFreqs.get(i);
                double dot = 0.0;
                for (Map.Entry<String, Double> qe : qWeights.entrySet()) {
                    Double dVal = dTf.get(qe.getKey());
                    if (dVal != null) {
                        dot += qe.getValue() * (dVal * idf.getOrDefault(qe.getKey(), 1.0));
                    }
                }
                double sim = dot / (qNorm * dNorm);
                if (sim >= threshold) {
                    Document d = docs.get(i);
                    Map<String, Object> m = d.getMetadata();
                    scored.add(new RetrievedChunk(
                            d.getId(), d.getText(),
                            String.valueOf(m.getOrDefault("documentCode", "")),
                            String.valueOf(m.getOrDefault("title", "")),
                            String.valueOf(m.getOrDefault("organization", "")),
                            String.valueOf(m.getOrDefault("originalUrl", "")),
                            String.valueOf(m.getOrDefault("category", "")),
                            String.valueOf(m.getOrDefault("language", "")),
                            String.valueOf(m.getOrDefault("publicationDate", "")),
                            String.valueOf(m.getOrDefault("pageOrSection", "")),
                            sim
                    ));
                }
            }
            scored.sort(Comparator.comparingDouble(RetrievedChunk::similarityScore).reversed());
            return scored.subList(0, Math.min(topK, scored.size()));
        }

        @Override public void deleteByDocumentCode(String documentCode) {}
        @Override public void clearCollection() {}

        private Map<String, Double> tokenizeTf(String text) {
            Map<String, Double> counts = new HashMap<>();
            Matcher m = TOKEN_PATTERN.matcher(text.toLowerCase(Locale.ROOT));
            Set<String> stopwords = Set.of("the", "and", "for", "with", "that", "this", "from", "are", "how", "what", "les", "des", "une", "que", "pour", "dans", "sur", "est");
            while (m.find()) {
                String tok = m.group();
                if (!stopwords.contains(tok)) {
                    counts.merge(tok, 1.0, Double::sum);
                }
            }
            counts.replaceAll((k, v) -> 1.0 + Math.log(v));
            return counts;
        }
    }
}
