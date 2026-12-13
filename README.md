<div align="center">

<img src="brand/cyberguard-icon-192.png" width="104" alt="CyberGuard AI" />

# CyberGuard AI

**AI-Powered Cybersecurity Knowledge & Awareness Assistant**

*Grounded answers. Auditable citations. Defensive by design.*

<img alt="Java 21" src="https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white">
<img alt="Spring Boot 3.5" src="https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?style=flat-square&logo=springboot&logoColor=white">
<img alt="Spring AI 1.1" src="https://img.shields.io/badge/Spring_AI-1.1-6DB33F?style=flat-square">
<img alt="ChromaDB 1.0" src="https://img.shields.io/badge/ChromaDB-1.0-00D4FF?style=flat-square">
<img alt="PostgreSQL 16" src="https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql&logoColor=white">
<br/>
<img alt="React Native 0.88" src="https://img.shields.io/badge/React_Native-0.88-61DAFB?style=flat-square&logo=react&logoColor=071426">
<img alt="Expo 58" src="https://img.shields.io/badge/Expo-58-000020?style=flat-square&logo=expo&logoColor=white">
<img alt="TypeScript 5.9" src="https://img.shields.io/badge/TypeScript-5.9-3178C6?style=flat-square&logo=typescript&logoColor=white">
<img alt="RAGAS 0.4.4" src="https://img.shields.io/badge/RAGAS-0.4.4-7C3AED?style=flat-square">

</div>

---

A full-stack **Retrieval-Augmented Generation (RAG)** assistant that answers cybersecurity questions from a curated, verified corpus of **31 official EN/FR documents** — and shows you exactly which document, page and section each answer came from.

Instead of trusting a language model to remember security advice, CyberGuard AI retrieves the relevant passages from source documents first, constrains the model to those passages, and builds the citation block from database metadata rather than from the model's text. When the corpus has nothing relevant, it says so instead of improvising.

Built as a Master's Software Quality engineering project, with the security, testing and evaluation depth that implies.

## Architecture at a glance

![CyberGuard AI system architecture](images/figure-1-system-architecture.png)

*One backend owns the RAG path. The mobile client only talks to `/api/v1`; PostgreSQL is the system of record and ChromaDB is a rebuildable index. API keys, retrieval logic and safety checks never leave the server.*

| Layer | Responsibility |
|---|---|
| **React Native (Expo + TypeScript)** | Chat, knowledge browser, history, feedback, admin console. Tokens in OS-encrypted Expo SecureStore. |
| **Spring Boot 3.5 / Spring AI 1.1** | `/api/v1` REST API, JWT auth, orchestration, ingestion, prompt building, citation extraction. |
| **PostgreSQL 16** | Users, conversations, messages, citations, knowledge documents, ingestion jobs (Flyway-owned schema). |
| **ChromaDB 1.0** | 1,958 chunk vectors at 768 dimensions, cosine similarity search. |
| **Google Gemini** | `gemini-embedding-001` for embeddings; chat model configurable via `GEMINI_CHAT_MODEL`. |

## Key capabilities

- **True multi-format RAG pipeline** — natively parses and chunks **PDF, HTML, Markdown, TXT (IETF RFCs), JSON (CISA KEV) and CSV (OWASP ASVS)** through six format-specific loaders. No "convert everything to PDF" shortcut.
- **Verified bilingual corpus** — 31 documents, 20.84 MB, 1,958 chunks, sourced from **CISA, NIST, OWASP, ENISA, CERT/CC, IETF and Cybermalveillance.gouv.fr**, with SHA-256 deduplication and documented licensing.
- **Answers that can be audited** — every grounded response returns `documentCode`, `title`, `organization`, `originalUrl`, `pageOrSection` and `relevanceScore`, extracted from ChromaDB metadata and de-duplicated server-side. The model never supplies a URL.
- **Three explicit outcomes** — `GROUNDED` (answer + citations), `INSUFFICIENT_CONTEXT` (retrieval found nothing above threshold) and `REFUSED_SAFETY` (offensive or malicious intent). No silent empty answers, no hallucinated confidence.
- **Defensive-only ethics** — a prompt guard rejects exploitation requests before a single token is spent on retrieval or generation.
- **Defense-in-depth security** — BCrypt hashing, stateless JWT with rotating refresh tokens, RBAC, Bucket4j rate limiting, BOLA/IDOR ownership checks, magic-byte upload validation, XML-isolated `<retrieved_context>` against indirect prompt injection.
- **Measured, not asserted** — a Python RAGAS harness scores the live Java pipeline; results are published in the repo rather than described in prose.

## How a question is answered

![CyberGuard AI RAG request lifecycle](images/figure-2-rag-workflow.png)

*One straight path, three explicit exits. Rate limiting, ownership, safety and sufficiency are enforced in code — not in the prompt alone.*

1. **`POST /api/v1/chat/ask`** — JWT, 25 req/min rate limit, validation, conversation ownership.
2. **`PromptGuardService`** — blocks offensive or malicious intent and returns `REFUSED_SAFETY`.
3. **`QueryContextualizer`** — rewrites follow-ups ("what about SMS codes?") into a standalone query using the last six messages.
4. **Embed & retrieve** — `gemini-embedding-001`, top-K = 5, similarity threshold 0.55, optional category filter.
5. **`PromptBuilder`** — system guardrails plus retrieved text wrapped in `<retrieved_context>`.
6. **Gemini generation** — the answer may only use the supplied context.
7. **`CitationExtractor`** — builds verified citations from metadata, persists them, returns `ChatResponse` with `GROUNDED`.

## Ingestion pipeline

![CyberGuard AI ingestion pipeline](images/figure-3-ingestion-pipeline.png)

*Manifest-driven and idempotent: 31 documents become 1,958 searchable chunks, and re-running ingestion is safe.*

- `sources-manifest.json` drives the run; each entry is routed to the loader for its format.
- The idempotency key is the file's SHA-256 plus the embedding model name and dimensions — unchanged files are skipped, changed files are re-indexed.
- Text is normalised, then chunked at **600 tokens with 100 tokens of overlap**.
- Embeddings are requested in **batches of 20** with retry and backoff, then written to ChromaDB while PostgreSQL records the audit trail and `INDEXED` status.
- Interrupted jobs are marked `FAILED` on startup and can be re-run without duplicating data.

## Knowledge base

| | |
|---|---|
| **Documents** | 31 (EN 26 · FR 5) |
| **Size** | 20.84 MB |
| **Chunks** | 1,958 at 768 dimensions |
| **Formats** | 10 PDF · 11 HTML · 6 Markdown · 2 TXT/RFC · 1 JSON (KEV) · 1 CSV (ASVS) |
| **Publishers** | CISA · NIST · OWASP · ENISA · CERT/CC · IETF · Cybermalveillance.gouv.fr |
| **Integrity** | SHA-256 per file, 0 corrupted, 0 duplicates |
| **Catalog** | [`dataset-catalog.csv`](cybersecurity-knowledge-base/dataset-catalog.csv) · [`sources-manifest.json`](cybersecurity-knowledge-base/sources-manifest.json) |

Selection criteria, licensing and reliability scoring are documented in [`SELECTION_METHODOLOGY.md`](cybersecurity-knowledge-base/SELECTION_METHODOLOGY.md).

## Mobile application

![CyberGuard AI mobile screens](images/figure-4-mobile-screens.png)

*Home, a grounded chat answer with source chips, and the citation sheet — rendered from the app's shipped component styles and copy, not a device screenshot.*

- **Home** — daily security tip, topic grid, recent conversations.
- **Chat** — topic filters, `GROUNDED` badge, tappable source chips, helpful/not-helpful feedback, bounded conversation history.
- **Citation sheet** — organisation, location, semantic match, official reference URL and a single tap to the publisher's document.
- **Client security** — tokens only in Expo SecureStore, single-flight 401 refresh rotation, strict TypeScript (`tsc --noEmit`).

## Measured results

![CyberGuard AI RAGAS baseline results](images/figure-5-ragas-results.png)

*RAGAS 0.4.4 against the live backend: 36 cases, 30 answerable and scored.*

| Metric | Mean | Median | Reading |
|---|---:|---:|---|
| Context precision | 0.50 | 0.39 | **Weakest link** — relevant chunks are not always ranked first |
| Context recall | 0.71 | 0.78 | Some reference facts are missed by top-5 retrieval |
| Faithfulness | 0.94 | 1.00 | Answers stay inside the retrieved context |
| Response relevancy | 0.94 | 0.95 | Answers address the question asked |

| Run fact | Value |
|---|---|
| Backend calls succeeded | 36 / 36 |
| Answerable cases scored | 30 / 30 |
| Expected status matched | 91.7 % |
| Expected source present in top-5 | 100 % |
| Average RAG latency | 2.31 s |

**Known limitation, stated plainly:** 3 of 6 guardrail cases (CYBER-33, 34, 35) returned `GROUNDED` where `INSUFFICIENT_CONTEXT` was expected. Similarity is not sufficiency. Reranking and a second-stage relevance check are the next experiments — the failure is reported here rather than tuned out of the dataset.

## Security model

| Control | Implementation |
|---|---|
| Authentication | Stateless JWT (HMAC-SHA256, 30 min) + opaque refresh token (7 days) stored as SHA-256 hash, rotated on use, replay rejected |
| Passwords | BCrypt, cost 10 |
| Authorization | `ROLE_USER` / `ROLE_ADMIN`, `@PreAuthorize` on admin endpoints |
| BOLA / IDOR | Every read and write scoped by `findByIdAndUserId` / `findByIdAndOwnerUserId` |
| Rate limiting | Bucket4j: 15 req/min per IP on `/auth/**`, 25 req/min per client on `/chat/ask`, `429` + `Retry-After` |
| Uploads | 15 MB cap, extension + MIME allowlist, `%PDF-` magic-byte check, path-traversal rejection |
| Prompt injection | Retrieved text isolated in `<retrieved_context>`, tag breakouts sanitised, context treated as data never instructions |
| AI ethics | Offensive or malicious requests refused before retrieval; no exploitation guidance is ever produced |
| Error handling | Single `ApiErrorResponse` shape, no stack traces or internal details leaked |

## Technology stack

| Area | Choices |
|---|---|
| Backend | Java 21 · Spring Boot 3.5.11 · Spring AI 1.1.1 · Spring Security · Flyway · springdoc-openapi 2.8.15 |
| Data | PostgreSQL 16 · ChromaDB 1.0.9 · H2 (tests) |
| AI | Google GenAI — `gemini-embedding-001` (768-d), configurable chat model |
| Document parsing | Spring AI readers · jsoup 1.18.3 · commons-csv 1.12.0 · custom TXT/RFC and JSON loaders |
| Security libraries | JJWT 0.12.6 · BCrypt · Bucket4j 8.10.1 |
| Mobile | React Native 0.88.1 · Expo 58.1.1 · TypeScript 5.9 · React Navigation 7 · Axios 1.7.9 · expo-secure-store |
| Testing | JUnit 5 · Mockito · MockMvc · AssertJ · Testcontainers · Jest 29 · pytest |
| Evaluation | Python 3.10+ · RAGAS 0.4.4 · pandas · pydantic |
| Orchestration | Docker Compose (`cyber-postgres`, `cyber-chroma`, `cyber-backend`) |

## Repository structure

```text
cybersecurity-awareness-assistant/
├── cybersecurity-knowledge-base/   # Phase 1: 31 verified EN/FR documents, catalog, manifest
├── backend/                        # Java 21 + Spring Boot 3.5 + Spring AI 1.1 + Flyway + tests
├── mobile/                         # React Native + Expo + strict TypeScript app
├── rag-evaluation/                 # Python RAGAS harness scoring the live backend
├── docs/                           # Architecture, UML, ERD, API contracts, guides
├── images/                         # Article figures and cover (PNG + SVG sources)
├── brand/                          # Logo, mark, wordmark, app icon, social preview
├── docker-compose.yml              # PostgreSQL 16 + ChromaDB 1.0 + backend
├── .env.example                    # Secret-free environment template
└── README.md
```

## Quick start

### 1. Configure environment secrets

```powershell
Copy-Item .env.example .env
# Set GEMINI_API_KEY (https://aistudio.google.com/apikey) and a strong JWT_SECRET
```

### 2. Launch PostgreSQL, ChromaDB and the backend

```powershell
docker compose up --build -d
```

- Health: `http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Ingest the corpus (admin)

Log in with the seeded admin account (`POST /api/v1/auth/login`), then trigger `POST /api/v1/admin/documents/ingest` — or tap **Run Idempotent Corpus Ingestion** in the mobile Admin Console.

### 4. Start the mobile app

```powershell
cd mobile
Copy-Item .env.example .env
# EXPO_PUBLIC_API_BASE_URL: 10.0.2.2 for the Android emulator, localhost for iOS simulator, LAN IP for a phone
npm install
npx expo start
```

### 5. Run the evaluations

```powershell
# Backend: JUnit 5 + MockMvc integration + offline RAG benchmark over all 31 documents
mvn -f backend/pom.xml test

# Mobile: strict type check + Jest
npm --prefix mobile run typecheck
npm --prefix mobile test

# RAGAS (requires the running stack and an indexed corpus)
cd rag-evaluation
python -m src.main
```

## API surface

| Group | Endpoints |
|---|---|
| Auth | `POST /api/v1/auth/register` · `login` · `refresh` · `logout` |
| Users | `GET /api/v1/users/me` · `PATCH /api/v1/users/me` · `PATCH /api/v1/users/me/password` |
| Chat | `POST /api/v1/chat/ask` |
| Conversations | `GET /api/v1/conversations` · `GET /api/v1/conversations/{id}` · `GET /api/v1/conversations/{id}/messages` · `DELETE /api/v1/conversations/{id}` |
| Knowledge | `GET /api/v1/knowledge/categories` · `daily-tip` · `suggested-prompts` |
| Feedback | `POST /api/v1/feedback` |
| Admin (ADMIN only) | `POST /api/v1/admin/documents/ingest` · `documents/upload` · `GET /api/v1/admin/ingestion/status` · `GET /api/v1/admin/stats` · `PATCH /api/v1/admin/users/{id}/status` · `POST /api/v1/admin/evaluation/query` |

Full request/response contracts: [`docs/phase-4/REST_API_CONTRACTS.md`](docs/phase-4/REST_API_CONTRACTS.md).

## Documentation

- **Corpus:** [README](cybersecurity-knowledge-base/README.md) · [Selection methodology](cybersecurity-knowledge-base/SELECTION_METHODOLOGY.md)
- **Requirements & stack:** [REQUIREMENTS_AND_SCOPE.md](docs/phase-2/REQUIREMENTS_AND_SCOPE.md) · [TECHNOLOGY_STACK_AND_MODEL_SELECTION.md](docs/phase-2/TECHNOLOGY_STACK_AND_MODEL_SELECTION.md)
- **Architecture & UML:** [SYSTEM_ARCHITECTURE.md](docs/phase-3/SYSTEM_ARCHITECTURE.md) · [UML_DIAGRAMS.md](docs/phase-3/UML_DIAGRAMS.md)
- **Database & API:** [DATABASE_DESIGN.md](docs/phase-4/DATABASE_DESIGN.md) · [REST_API_CONTRACTS.md](docs/phase-4/REST_API_CONTRACTS.md)
- **Evaluation:** [RAG_EVALUATION_REPORT.md](docs/RAG_EVALUATION_REPORT.md)
- **Deployment:** [DEPLOYMENT_AND_NETWORKING_GUIDE.md](docs/DEPLOYMENT_AND_NETWORKING_GUIDE.md)
- **Guides:** [TECHNICAL_DOCUMENTATION.md](docs/TECHNICAL_DOCUMENTATION.md) · [USER_GUIDE.md](docs/USER_GUIDE.md) · [ACADEMIC_PRESENTATION_GUIDE.md](docs/ACADEMIC_PRESENTATION_GUIDE.md)

## Brand assets

The app icon, mark, wordmark and both logo lockups live in [`brand/`](brand/README.md):

<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="brand/cyberguard-logo.png" width="420">
  <img src="brand/cyberguard-logo-light.png" width="420" alt="CyberGuard AI logo">
</picture>

</div>

| Need | File |
|---|---|
| App icon, favicon, avatar | `brand/cyberguard-icon-1024.png` (`-512`, `-192`, `-64`, `-32`) |
| Mark without text | `brand/cyberguard-mark.png` · `cyberguard-mark-light.png` |
| Horizontal logo (dark / light) | `brand/cyberguard-logo.png` · `cyberguard-logo-light.png` |
| Vertical lockup | `brand/cyberguard-logo-stacked.png` · `-light` |
| Social preview | `brand/cyberguard-social-1280x640.png` |

All assets exist as SVG (transparent) and PNG. Regenerate with `node brand/source/build.mjs`; preview everything in `brand/preview.html`.

## Academic context

Developed for a Master's in Software Quality engineering. The project deliberately measures what it claims: a 36-case RAGAS baseline, an offline retrieval benchmark over the real corpus, integration tests covering RBAC and BOLA attacks, and a documented list of known weaknesses.

> **Scope:** CyberGuard AI provides defensive, educational cybersecurity guidance only. It does not assist with exploitation, malware development or unauthorised access, and refusals are a designed outcome rather than a failure.
