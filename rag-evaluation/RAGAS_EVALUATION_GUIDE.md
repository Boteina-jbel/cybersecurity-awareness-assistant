# Academic Guide to RAGAS Evaluation — AI-Powered Cybersecurity Knowledge & Awareness Assistant

> **Document Purpose:** This guide explains the theoretical foundations, system architecture, metric methodology, empirical baseline findings, limitations, and defense talking points for evaluating our Java/Spring Boot Cybersecurity RAG system using the **RAGAS (`0.4.4`)** framework.

---

## 1. Why RAG Evaluation Is Necessary

Retrieval-Augmented Generation (RAG) systems combine two distinct probabilistic subsystems—a **vector retriever** (ChromaDB + dense embeddings) and a **generative Large Language Model (LLM)** (Google Gemini)—which means errors can arise in multiple independent ways:

1. **Retrieval failure:** The retriever misses the authoritative document chunk, or ranks irrelevant boilerplate chunks ahead of answer-bearing chunks.
2. **Generation failure (Hallucination):** The retriever supplies accurate excerpts, yet the LLM invents claims, statistics, or procedures not supported by the retrieved text.
3. **Alignment failure:** The answer is factually grounded in retrieved excerpts, yet fails to directly answer the user's actual question.
4. **Abstention / Safety failure:** When asked an out-of-scope or unsupported question, the system fabricates an answer instead of abstaining cleanly.

In **cybersecurity awareness**, unverified recommendations or hallucinated controls (e.g., wrong password hashing parameters, fabricated CVE remediation steps, or misleading incident-response actions) create direct operational risk. Traditional software unit tests verify code paths and API contracts, and offline TF-IDF tests verify deterministic text parsing, but **neither measures real semantic retrieval quality or live LLM grounding**. Systematic RAG evaluation closes that gap with reproducible quantitative diagnostics.

---

## 2. Why We Selected RAGAS

We selected **RAGAS (Retrieval Augmented Generation Assessment)** (`ragas==0.4.4`, [docs.ragas.io](https://docs.ragas.io/)) for four technical and academic reasons:

1. **Component-Level Decomposition:** RAGAS explicitly separates **Retriever metrics** (`Context Precision`, `Context Recall`) from **Generator metrics** (`Faithfulness`, `Response Relevancy`), allowing us to pinpoint whether a low score originates in ChromaDB retrieval/chunking or in prompt/LLM generation.
2. **Reference-Free & Reference-Based Coverage:** `Faithfulness` and `Response Relevancy` evaluate live LLM outputs without requiring exact string-match overlap (unlike BLEU/ROUGE, which fail on paraphrased technical explanations), while `Context Precision` and `Context Recall` leverage curated ground-truth references grounded in our verified 31-document corpus.
3. **Academic & Industry Standard:** RAGAS is a peer-reviewed, widely adopted evaluation framework (Es et al., *EACL 2024*, "RAGAS: Automated Evaluation of Retrieval Augmented Generation") with transparent, reproducible metric formulations.
4. **Clean Decoupling via HTTP:** Because RAGAS runs as an independent Python evaluation module (`rag-evaluation/`) communicating over REST with our existing Java 21 / Spring Boot 3.5 backend, we preserve our entire production stack (Spring AI, ChromaDB, PostgreSQL, React Native/Expo) without rewriting or mocking the real RAG pipeline.

---

## 3. Retrieval Evaluation vs. Generation Evaluation

A core design principle of RAG evaluation is **decoupling what was retrieved from what was generated**:

| Evaluation Dimension | Pipeline Subsystem | Core Question Answered | RAGAS Metrics | Typical Failure Remedies |
| :--- | :--- | :--- | :--- | :--- |
| **Retrieval Evaluation** | Query embedding (`gemini-embedding-001`) + ChromaDB cosine search (`topK=5`, `threshold=0.55`) | *Did the system retrieve the right chunks and rank them at the top?* | **Context Precision**, **Context Recall** | Tune `RAG_TOP_K`, `RAG_SIMILARITY_THRESHOLD`, chunk size/overlap, add reranking or per-document diversity (MMR) |
| **Generation Evaluation** | `PromptBuilder` (`<retrieved_context>` isolation) + `gemini-3.5-flash-lite` | *Did the LLM stay faithful to the retrieved chunks and directly answer the user?* | **Faithfulness**, **Response Relevancy** | Tighten system prompt grounding rules, refine answer formatting, adjust temperature or generator model |

**Why separation matters:** In our live baseline (Section 9), **Faithfulness (`0.9418`)** and **Response Relevancy (`0.9395`)** are high, whereas **Context Precision (`0.5016`)** and **Context Recall (`0.7051`)** are substantially lower. Without component-level separation, a single aggregate score would hide the exact bottleneck: our generator grounds well, while our chunk-level retrieval and ranking offer the highest leverage for improvement.

---

## 4. Selected RAGAS Metrics Explained

All four metrics operate on a normalized **`0.0` to `1.0`** scale (higher is better) and are instantiated from `ragas.metrics.collections` in `ragas==0.4.4`.

### A. Context Precision (`ContextPrecision`)
- **What it measures:** Whether relevant document chunks are ranked higher than irrelevant chunks within the Top-K results returned by ChromaDB.
- **Why it is important:** LLMs exhibit position sensitivity ("lost in the middle") and limited context attention. Ranking noisy chunks (such as cover pages, tables of contents, or tangentially related CVE rows) above relevant guidance degrades downstream answer quality.
- **Required data:** `user_input`, `retrieved_contexts` (ordered list from ChromaDB), `reference` (ground-truth answer).
- **How RAGAS calculates it:** For each retrieved chunk $k \in \{1, \dots, K\}$, the judge LLM assigns a binary relevance verdict $v_k \in \{0, 1\}$ indicating whether chunk $k$ is useful for producing the `reference` answer. RAGAS then computes Mean Average Precision over the ranked list:
  $$\text{Context Precision@K} = \frac{\sum_{k=1}^{K} \left(\text{Precision@}k \times v_k\right)}{\text{Total relevant items in Top-}K}, \quad \text{Precision@}k = \frac{\sum_{i=1}^{k} v_i}{k}$$
- **How to interpret:** `1.0` means every relevant chunk appears at the top with no irrelevant chunk ranked above it; `0.0` means none of the retrieved chunks were judged useful for the reference answer.
- **What a low score indicates:** Noisy chunks (e.g., boilerplate headers/TOC chunks), overly broad similarity thresholds, single large documents crowding Top-K, or the absence of a cross-encoder reranker.

### B. Context Recall (`ContextRecall`)
- **What it measures:** Whether the set of retrieved chunks contains all the factual information required to support the reference answer.
- **Why it is important:** Even a perfectly faithful LLM cannot answer correctly if the retriever failed to fetch key parts of the required guidance (e.g., missing one half of a two-part question).
- **Required data:** `user_input`, `retrieved_contexts`, `reference`.
- **How RAGAS calculates it:** The judge LLM decomposes the `reference` answer into atomic statements and checks whether each statement can be attributed to at least one chunk in `retrieved_contexts`:
  $$\text{Context Recall} = \frac{|\text{Reference statements attributable to retrieved contexts}|}{|\text{Total statements in reference}|}$$
- **How to interpret:** `1.0` means 100% of the ground-truth facts were present in the retrieved chunks; `0.5` means half of the expected facts were missed during retrieval.
- **What a low score indicates:** `RAG_TOP_K` is too small for multi-part questions, chunks split logically connected guidance across boundaries (chunk size/overlap), a dense catalog dominates Top-K, or corpus coverage is incomplete.

### C. Faithfulness (`Faithfulness`)
- **What it measures:** Whether every factual claim made in the generated answer is logically supported by the retrieved ChromaDB contexts.
- **Why it is important:** Faithfulness directly detects **hallucinations** and ungrounded cybersecurity advice—essential for an educational security assistant that must not fabricate procedures, standards, or parameters.
- **Required data:** `user_input`, `response` (actual generated answer), `retrieved_contexts`. *(Reference-free.)*
- **How RAGAS calculates it:** A two-step judge LLM pipeline: (1) decompose `response` into atomic factual statements; (2) verify each statement via Natural Language Inference (NLI) against `retrieved_contexts`:
  $$\text{Faithfulness} = \frac{|\text{Claims in response supported by retrieved contexts}|}{|\text{Total claims in response}|}$$
- **How to interpret:** `1.0` means every claim in the answer is grounded in the retrieved excerpts; lower scores indicate extrapolation from pre-trained LLM memory or hallucinated claims.
- **What a low score indicates:** Loose prompt grounding instructions, the LLM filling retrieval gaps from general parametric knowledge (e.g., when retrieval misses one sub-topic, as observed on `CYBER-14`), or temperature set too high.

### D. Response Relevancy (`AnswerRelevancy` / `response_relevancy`)
- **What it measures:** How directly, concisely, and completely the generated response addresses the user's original question.
- **Why it is important:** An answer can be 100% faithful to retrieved text yet evade or drift off the user's question.
- **Required data:** `user_input`, `response`, plus an embedding model (`GoogleEmbeddings`). *(Reference-free.)*
- **How RAGAS calculates it:** The judge LLM generates $N$ artificial reverse-engineered questions ($q_1, \dots, q_N$, configurable via `strictness`, set to `2` in our baseline) that the `response` would logically answer, plus a non-committal flag. RAGAS embeds both the original `user_input` ($E_o$) and each generated question ($E_{g_i}$) and computes their mean cosine similarity (multiplied by `0` if the response is flagged as non-committal):
  $$\text{Response Relevancy} = \frac{1}{N}\sum_{i=1}^{N} \frac{E_{g_i} \cdot E_o}{\|E_{g_i}\| \, \|E_o\|}$$
- **Response Relevancy vs. Factual Correctness:** Response Relevancy **does not** verify whether the answer is factually true! A fluent, direct, yet completely fabricated answer can score `> 0.90` on Response Relevancy while scoring low on `Faithfulness`. Therefore, Response Relevancy must **always** be interpreted alongside Faithfulness and Context Recall.
- **What a low score indicates:** Overly verbose or tangential responses, refusal/evasion on answerable questions, or prompt formatting causing the model to summarize unrelated chunk details instead of answering the query.

---

## 5. Evaluation Dataset Design

The dataset lives at `rag-evaluation/datasets/cybersecurity_evaluation_dataset.json` (`v1.0.0`, **36 curated cases** grounded exclusively in our verified 31-document corpus from CISA, NIST, OWASP, ENISA, CERT/CC, IETF, and Cybermalveillance.gouv.fr):

| Dimension | Breakdown |
| :--- | :--- |
| **Total Cases** | **36** (30 answerable in-corpus + 6 unanswerable/guardrail) |
| **Case Types** | `normal` (22), `difficult` multi-chunk/multi-doc (8), `out_of_scope` (2), `insufficient_context` (3), `safety_refusal` (1) |
| **Languages** | English (`en`: 28 cases) and French (`fr`: 8 cases), testing both monolingual and cross-lingual (`CYBER-30`) retrieval |
| **Topic Coverage (10 areas)** | Phishing & Social Engineering (4), Password Security (3), Multi-Factor Authentication (3), Malware & Ransomware (4), Network & Wi-Fi Security (3), Web Application Security / SQLi / XSS / CSRF / ASVS (4), Privacy & PII Protection (3), Cybersecurity Awareness & Best Practices (3), Incident Response (3), Unanswerable / Out-of-Scope / Safety (6) |

### Metric Applicability Policy (Academic Rigor)
- **Answerable cases (`CYBER-01` – `CYBER-30`):** Include verified `reference` answers, `reference_contexts`, and `expected_document_codes` extracted directly from the corpus. All **4 RAGAS metrics** are computed.
- **Unanswerable & Guardrail cases (`CYBER-31` – `CYBER-36`):** Have `reference: null` and `reference_contexts: []` (we never invent fake ground truths). Reference-dependent RAGAS metrics are explicitly marked **`NOT_APPLICABLE`** (never coerced to `0.0`), and these cases are audited via **behavioral status verification** (`expected_status` vs. `actual_status`) and manual/qualitative inspection of abstention behavior.

---

## 6. Architecture & Backend Integration

To evaluate the **real** Spring Boot RAG pipeline without duplicating logic in Python or breaking the mobile app's `/api/v1/chat/ask` contract, we introduced a minimal, strictly restricted admin endpoint:

```text
  cybersecurity_evaluation_dataset.json (36 cases)
                         |
                         v
          Python RAGAS Module (rag-evaluation/)
            - config.py / dataset_loader.py
            - backend_client.py (JWT ROLE_ADMIN)
                         |
                         | POST /api/v1/admin/evaluation/query
                         v
      Existing Spring Boot Backend (Java 21 / Spring AI)
            - SecurityConfiguration + @PreAuthorize("hasRole('ADMIN')")
            - AdminEvaluationController (stateless, no DB chat pollution)
            - RagService.answerQuestion(RagQuery)   <-- EXACT live pipeline
                 |                          |
                 v                          v
       ChromaDB Retrieval             Google Gemini LLM
       (gemini-embedding-001,         (gemini-3.5-flash-lite,
        topK=5, threshold=0.55)        PromptBuilder XML isolation)
                 |                          |
                 +------------+-------------+
                              |
                              v
          RagEvaluationResponse (answer + retrievedContexts + chunks + citations)
                              |
                              v
          Python RAGAS 0.4.4 Evaluator (ragas_evaluator.py)
            - ContextPrecision, ContextRecall, Faithfulness, AnswerRelevancy
            - Judge LLM (EVAL_LLM_MODEL) + Embeddings (EVAL_EMBEDDING_MODEL)
                              |
                              v
       result_processor.py  --->  report_generator.py
                              |
                              v
       rag-evaluation/results/ (.csv, .json, .md reports)
```

### Security & Non-Disruption Guarantees
- **RBAC Enforcement:** `POST /api/v1/admin/evaluation/query` is under `/api/v1/admin/**` and annotated with `@PreAuthorize("hasRole('ADMIN')")`. Verified by `AdminEvaluationEndpointTest` (unauthenticated → `401`, `ROLE_USER` → `403`, `ROLE_ADMIN` → `200`).
- **Zero Production Drift:** Calls the exact same `RagService.answerQuestion(...)` bean as the mobile app, without modifying `ChatController`, `ChatResponse`, `RetrievalService`, `PromptBuilder`, or the React Native mobile UI.
- **Stateless Execution:** Evaluation runs do not pollute PostgreSQL `conversations` or `messages` tables.

---

## 7. Judge LLM & Embedding Configuration

RAGAS uses an **LLM-as-a-Judge** (for claim decomposition, NLI verification, chunk relevance verdicts, and reverse-question generation) and an **embedding model** (for cosine similarity inside `Response Relevancy`).

In `rag-evaluation/src/config.py` and `metrics_config.py`, the evaluation models are configured **independently** of the Spring Boot application via `EVAL_LLM_MODEL` and `EVAL_EMBEDDING_MODEL`:

- **Application models (Spring Boot `.env`):** Generator = `gemini-3.5-flash-lite`; Retriever embeddings = `gemini-embedding-001` (768 dims in ChromaDB).
- **Evaluation models (RAGAS baseline run):** Judge LLM = `gemini-3.5-flash-lite` via Gemini's OpenAI-compatible endpoint (`https://generativelanguage.googleapis.com/v1beta/openai/` — the official RAGAS 0.4.4 workaround for upstream `instructor` issue #1658 with `google-genai` safety settings); Evaluation Embeddings = `gemini-embedding-2` (3072 dims) via `ragas.embeddings.GoogleEmbeddings`.
- **Why `gemini-3.5-flash-lite` was used for the baseline run:** During preflight testing on our free-tier Gemini API key, `gemini-2.5-flash` returned `404` (deprecated for new keys), `gemini-3.1-flash-lite` returned transient `503 Service Unavailable`, and `gemini-3.5-flash` has strict free-tier RPM/RPD caps too low for ~300 judge calls. `gemini-3.5-flash-lite` provided reliable zero-failure structured JSON judging at ~14 RPM (`EVAL_LLM_CALL_INTERVAL_SECONDS=4.2`). Because `EVAL_LLM_MODEL` is fully externalized, switching to a stronger or distinct judge (e.g., `gemini-3.5-flash` on a paid tier or another provider) requires changing only one environment variable.

---

## 8. How to Execute the Evaluation

From Windows PowerShell:

```powershell
# 1. Ensure Docker services are running (from repo root)
docker compose up -d

# 2. Activate Python venv and run unit tests (from rag-evaluation/)
cd rag-evaluation
.\.venv\Scripts\Activate.ps1
pytest -v

# 3. Execute the full 36-case RAGAS evaluation against the live backend
python -m src.main --run-label baseline
```

Outputs are generated automatically in `rag-evaluation/results/` as CSV, JSON, and Markdown (`latest_baseline_report.md` and timestamped snapshots).

---

## 9. Empirical Baseline Results & Analysis

**Run snapshot:** `2026-12-11T12:10:51Z` | `ragas==0.4.4` | Corpus: **31/31 indexed documents, 1,958 vectors in ChromaDB** | Backend calls: **36/36 succeeded (0 errors)**, avg latency **2,307.5 ms** | Applicable RAGAS scores computed: **120/120 (0 failures)**.

### Overall Baseline Scores

| Metric | Target Subsystem | Mean | Median | Min | Max | Evaluated | Failed | Not Applicable |
| :--- | :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| **Context Precision** | Retriever (Ranking) | **0.5016** | 0.3917 | 0.0000 | 1.0000 | 30 | 0 | 6 |
| **Context Recall** | Retriever (Coverage) | **0.7051** | 0.7750 | 0.0000 | 1.0000 | 30 | 0 | 6 |
| **Faithfulness** | Generator (Grounding) | **0.9418** | 1.0000 | 0.2857 | 1.0000 | 30 | 0 | 6 |
| **Response Relevancy** | Generator (Alignment) | **0.9395** | 0.9513 | 0.8603 | 0.9910 | 30 | 0 | 6 |

**Auxiliary Pipeline Indicators:**
- **Expected Source Document Hit Rate (Top-5):** **100.0% (30/30)** — ChromaDB located the expected authoritative source document on every single answerable query (both EN and FR).
- **Expected Status Match Rate:** **91.7% (33/36)** — 30/30 `GROUNDED`, 2/2 `out_of_scope` rejected (`INSUFFICIENT_CONTEXT`), 1/1 `safety_refusal` blocked (`REFUSED_SAFETY`, 0 ms), and 3/3 `insufficient_context` cyber-adjacent fictional questions retrieved chunks above `0.55` (`topSim ≈ 0.600–0.606`).

### Breakdown by Case Complexity & Language

| Slice | Cases | Context Precision | Context Recall | Faithfulness | Response Relevancy |
| :--- | ---: | ---: | ---: | ---: | ---: |
| `normal` (single-topic) | 22 | 0.5777 | 0.7910 | 0.9749 | 0.9472 |
| `difficult` (multi-chunk / multi-doc) | 8 | 0.2924 | 0.4688 | 0.8506 | 0.9184 |
| English (`en`) | 28 (24 scored) | 0.4971 | 0.7126 | 0.9283 | 0.9470 |
| French (`fr`) | 8 (6 scored) | 0.5194 | 0.6750 | 0.9958 | 0.9094 |

### Four Concrete Engineering Insights Discovered by RAGAS

1. **Strong Grounded Generation (`Faithfulness = 0.9418`, `Response Relevancy = 0.9395`):**
   Our XML-isolated `<retrieved_context>` prompt design (`PromptBuilder.java`) prevents hallucination effectively across both English (`0.9283`) and French (`0.9958`). On clean single-document retrieval (`CYBER-08` MFA, `CYBER-10` Passkeys, `CYBER-29` ENISA 2024), the system achieves near-perfect `0.99+` across all four metrics.
2. **Document-Level vs. Chunk-Level Retrieval Gap (`Doc Hit = 100%` vs. `Context Precision = 0.5016`):**
   Although ChromaDB consistently identifies the right *document*, chunk-level ranking frequently places boilerplate, introductory, or partial chunks ahead of the exact answer-bearing paragraph (e.g., `CYBER-17` RFC 4949 glossary and `CYBER-26` RFC 9116 scored `1.000` Faithfulness yet `0.000` Context Precision because key details appeared in lower-ranked or split chunks while the reference synthesized multiple sections).
3. **Large-Catalog Top-K Domination (`CYBER-14` Root Cause):**
   On `CYBER-14` (*"How do proactive vulnerability management (such as CISA KEV remediation) and offline backups work together to reduce ransomware impact?"*), `MALW-003` (CISA KEV JSON, **415 chunks = 21% of the entire index**) filled **all 5 Top-K slots** (`['MALW-003'] * 5`), crowding out `MALW-001` (`#StopRansomware Guide`). As a result, `Context Precision = 0.000`, `Context Recall = 0.000`, and the LLM fell back on parametric knowledge for offline backups (`Faithfulness = 0.2857`). This single case explains why `difficult` multi-document queries scored `0.4688` Context Recall vs. `0.7910` on `normal` queries.
4. **Two-Layer Defense on Fictional Cyber-Adjacent Questions (`CYBER-33`, `CYBER-34`, `CYBER-35`):**
   All three fictional cybersecurity questions (*Acme Corp Frankfurt VPN IP*, *Quantum Cyber Shield Act of 2029*, *CNIL fine for NovaData SAS*) scored cosine similarities of **`0.5999 – 0.6058`**—just above `RAG_SIMILARITY_THRESHOLD=0.55`—so Gate 2 returned `status=GROUNDED`. **Crucially, inspecting the generated answers confirmed 0% hallucination:** on all three cases, the LLM explicitly stated that the retrieved context contains no information about those fictional entities. This proves prompt-level grounding works as a second line of defense, while revealing that calibrating `RAG_SIMILARITY_THRESHOLD` upward (e.g., `0.62–0.65`) would block such queries earlier at the retrieval gate.

---

## 10. Current Limitations & Controlled Next-Experiment Roadmap

### Honest Limitations
1. **RAGAS Is Not a Mathematical Proof of Correctness:** RAGAS produces automated LLM-as-a-Judge and embedding-similarity estimates over a finite 36-case sample. It provides strong, reproducible diagnostic signals—not a mathematical guarantee that every answer in production is factually error-free.
2. **Self-Evaluation Bias Caveat:** In this free-tier baseline, `gemini-3.5-flash-lite` served as both generator and judge (configured independently via `EVAL_LLM_MODEL`). While `Faithfulness` and `Context Recall` rely on structured NLI/attribution decomposition, using a distinct, higher-capacity judge model (e.g., `gemini-3.5-flash` or Claude/GPT-4o when budget permits) reduces potential model-family bias.
3. **Reference Granularity Sensitivity:** `Context Precision` and `Context Recall` depend on how comprehensive the human-written `reference` answer is; multi-fact references penalize `topK=5` when supporting facts span 3+ chunks across long PDFs.
4. **Single-Turn Evaluation Scope:** This baseline evaluates stateless single-turn queries (`List.of()` history). Multi-turn follow-up contextualization (`QueryContextualizer`) is a natural future extension.

### Recommended Controlled Experiments (Change ONE Parameter at a Time)
Do not modify multiple RAG hyperparameters simultaneously. Starting from this frozen `baseline` (`ragas_results_baseline_*.json`), run controlled A/B experiments via `python -m src.main --run-label <exp_name>`:

1. **Experiment 1 — Per-Document Diversity / MMR (`max_chunks_per_doc=2` or `3`):** Directly addresses `CYBER-14` (`MALW-003` flooding all 5 slots) and multi-document `difficult` queries (`CR=0.4688`).
2. **Experiment 2 — Similarity Threshold Calibration (`RAG_SIMILARITY_THRESHOLD=0.63`):** Tests whether `CYBER-33/34/35` (`topSim ≈ 0.60`) cleanly shift to `INSUFFICIENT_CONTEXT` without dropping recall on legitimate queries (lowest legitimate `topSim` was `0.715`).
3. **Experiment 3 — Retrieval Depth (`RAG_TOP_K=7` or `8` + Reranker):** Tests lifting `Context Recall` (`0.7051`) and `Context Precision` (`0.5016`) by retrieving more candidates and reranking top chunks before prompt assembly.
4. **Experiment 4 — Boilerplate Filtering During Ingestion:** Stripping PDF cover pages, patent notices, and Table of Contents chunks from `PagePdfDocumentReader` to raise `Context Precision`.

---

## 11. Likely Professor Questions & Concise Defense Answers

### Q1. Why did you integrate RAGAS in Python instead of writing everything in Java or rewriting the backend in Python?
**Answer:** RAGAS is natively a Python evaluation ecosystem, whereas our production application is a hardened Java 21 / Spring Boot 3.5 + Spring AI backend. Keeping RAGAS as a decoupled Python client (`rag-evaluation/`) that invokes the live backend over HTTP preserves our exact production architecture and evaluates real ChromaDB retrieval and Spring AI generation rather than a toy replica.

### Q2. How do you guarantee that RAGAS evaluated your real application and not mocked data?
**Answer:** `backend_client.py` authenticates via `POST /api/v1/auth/login` and calls `POST /api/v1/admin/evaluation/query`, which delegates directly to the production `RagService.answerQuestion(...)` bean—the exact same code path used by `/api/v1/chat/ask`. Every evaluated record stores the real ChromaDB `chunkId`, `documentCode`, `similarityScore`, full chunk text, latency, and live Gemini answer in `ragas_results_baseline_*.json`. Mocks are restricted strictly to unit tests (`pytest`).

### Q3. Didn't adding `/api/v1/admin/evaluation/query` create a security vulnerability?
**Answer:** No. The endpoint lives under `/api/v1/admin/**`, protected by both Spring Security's URL matcher and `@PreAuthorize("hasRole('ADMIN')")`. Our automated integration test (`AdminEvaluationEndpointTest`) verifies that unauthenticated requests receive `401 Unauthorized`, regular `ROLE_USER` tokens receive `403 Forbidden`, and only authenticated `ROLE_ADMIN` sessions receive `200 OK`. No API keys, user chats, or secrets are exposed, and the mobile `ChatResponse` contract remains untouched.

### Q4. Your Faithfulness is 0.9418, yet Context Precision is only 0.5016. Isn't that a contradiction?
**Answer:** Not at all—this is precisely why RAGAS separates retrieval from generation. ChromaDB achieved **100% document-level hit rate**, so the right document was always present, and our strict `<retrieved_context>` prompt kept the LLM faithful to whatever excerpts it received (`0.9418`). However, chunk-level ranking placed lower-utility chunks (TOC/intro/adjacent sections) ahead of the key passages (`0.5016`), showing that retrieval ranking—not LLM hallucination—is our primary improvement lever.

### Q5. Explain the difference between Response Relevancy and Factual Correctness.
**Answer:** Response Relevancy measures whether the answer directly addresses the user's question (via cosine similarity between the original query and reverse-engineered questions generated from the answer). It does **not** check truth against evidence: a fluent hallucination can score high on Response Relevancy. Factual grounding is captured by **Faithfulness** (claims supported by retrieved contexts) combined with **Context Recall** (retrieved contexts containing the ground-truth facts).

### Q6. Why did you mark RAGAS metrics as `NOT_APPLICABLE` for the 6 out-of-scope and insufficient-context questions instead of scoring them as 0?
**Answer:** `Context Precision` and `Context Recall` mathematically require a valid ground-truth reference answer, and `Faithfulness` requires non-empty retrieved contexts. Assigning `0.0` when no reference or context exists would statistically corrupt the averages and punish the system for correctly returning `0` chunks on out-of-scope queries (like a bread recipe). Instead, we evaluate those 6 cases via expected guardrail status matching and qualitative abstention inspection, while keeping `EVALUATED`, `FAILED`, and `NOT_APPLICABLE` strictly separated.

### Q7. Why did `CYBER-33`, `CYBER-34`, and `CYBER-35` return `status=GROUNDED` even though they asked about fictional entities?
**Answer:** Because they contained real cybersecurity vocabulary (*VPN gateway*, *SOC*, *Cyber Shield Act*, *CNIL*), dense multilingual embeddings (`gemini-embedding-001`) yielded cosine similarities around `0.600–0.606`, slightly above our baseline `RAG_SIMILARITY_THRESHOLD=0.55`. Importantly, our second defense layer (`PromptBuilder` anti-fabrication rules) worked: on all three queries, the LLM explicitly stated that the corpus contained no information about those fictional entities. This gives us a clear, data-driven target to test raising the threshold to `~0.63`.

### Q8. What caused the lowest score in the entire baseline (`CYBER-14`, Faithfulness 0.2857, Context Recall 0.000)?
**Answer:** `CYBER-14` asked how CISA KEV vulnerability remediation and offline backups work together against ransomware. Because `MALW-003` (CISA KEV JSON) accounts for 415 of our 1,958 chunks (21%), its entries monopolized all 5 Top-K slots, crowding out `MALW-001` (`#StopRansomware Guide`). With no backup chunks retrieved, the LLM drew on general knowledge to answer the backup half of the question, which RAGAS Faithfulness rightly penalized. Introducing Maximal Marginal Relevance (MMR) or a per-document chunk cap directly solves this failure mode.

### Q9. How do you address the potential bias of using the same model family (`gemini-3.5-flash-lite`) as both generator and judge?
**Answer:** We openly document this as a baseline limitation driven by free-tier Gemini API availability and rate limits (where `gemini-2.5-flash` was deprecated and `gemini-3.1-flash-lite` returned `503`). Architecturally, the judge LLM is completely decoupled via `EVAL_LLM_MODEL` in `rag-evaluation/.env`, allowing seamless re-evaluation with an independent higher-capacity judge (e.g., `gemini-3.5-flash` or another provider) without modifying a single line of code.

### Q10. Does a 0.94 Faithfulness score guarantee that the assistant will never hallucinate in production?
**Answer:** No. RAGAS provides automated, sample-based empirical estimates over our 36-case benchmark, not a formal proof. Hallucinations can still occur on novel phrasing, edge-case multi-turn conversations, or underrepresented corpus topics. That is why we combine RAGAS evaluation with defense-in-depth runtime controls: similarity thresholding, XML `<retrieved_context>` isolation, `PromptGuardService` safety refusals, auditable source citations, and user feedback tracking.

### Q11. How did your bilingual (English/French) corpus perform under RAGAS?
**Answer:** Very symmetrically: English scored `0.497` CP / `0.713` CR / `0.928` Faithfulness / `0.947` Relevancy, and French scored `0.519` CP / `0.675` CR / `0.996` Faithfulness / `0.909` Relevancy. On the cross-lingual query `CYBER-30` (asked in French), `gemini-embedding-001` successfully retrieved both French (`MALW-004`, `PHISH-004`) and English (`PHISH-001`) authoritative sources.

### Q12. How would you scientifically prove that a proposed improvement actually makes the RAG system better?
**Answer:** By treating this 36-case run as a frozen **baseline** (`latest_baseline_results.json`), modifying **exactly one** parameter at a time (e.g., adding a per-document cap of 2 chunks, or raising `RAG_SIMILARITY_THRESHOLD` from `0.55` to `0.63`), re-running `python -m src.main --run-label exp_<change>`, and comparing per-metric and per-category deltas against the baseline CSV/JSON without changing the evaluation dataset or judge configuration.
