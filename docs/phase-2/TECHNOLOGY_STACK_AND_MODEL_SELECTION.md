# Phase 2 — Verified Technology Stack & AI Model Selection

**Project:** AI-Powered Cybersecurity Knowledge & Awareness Assistant  
**Date:** 2026-12-07  

---

## 1. Verified Local Development Environment

Checked directly on the development workstation:

| Tool | Installed Version | Compatibility Status |
|---|---|---|
| **Java (JDK)** | Oracle JDK `21.0.1` | Fully compatible with Spring Boot 3.5.x & Spring AI 1.1.x (requires Java 17+; Java 21 LTS recommended) |
| **Apache Maven** | `3.9.6` | Fully compatible |
| **Node.js / npm** | `v24.15.0` / `11.12.1` | Fully compatible with Expo / React Native |
| **Docker** | `24.0.7` | Compatible with PostgreSQL 16 & ChromaDB 1.0 containers |

---

## 2. Verified Framework & Dependency Compatibility Matrix

Per official Spring (`docs.spring.io`), ChromaDB, PostgreSQL, and Expo (`docs.expo.dev`) documentation:

| Layer | Technology | Selected Stable Version | Justification & Verified Compatibility |
|---|---|---|---|
| **Language / JVM** | Java | **Java 21 (LTS)** | Matches local JDK 21.0.1; provides records, pattern matching, and virtual-thread readiness. |
| **Backend Framework** | Spring Boot | **3.5.x (GA)** | Mature, stable Spring Boot 3.x baseline officially targeted by **Spring AI 1.1.x** (unlike Spring Boot 4.0 / Spring AI 2.0 which introduces breaking Jackson 3 / Spring Framework 7 migrations). |
| **RAG Framework** | Spring AI | **1.1.x (GA via `spring-ai-bom`)** | Official GA release aligned with Spring Boot 3.5.x; includes unified Google GenAI starters, `ChatClient`, `VectorStore`, PDF/Markdown readers, and ChromaDB v2 multi-tenant support. |
| **Vector Database** | ChromaDB | **`chromadb/chroma:1.0.x` (Docker)** + `spring-ai-starter-vector-store-chroma` | **Critical compatibility verification:** ChromaDB ≥ 1.0 deprecated `/api/v1` (`410 Gone`). Spring AI 1.1.x supports Chroma's `/api/v2` API via `tenant-name=default_tenant` and `database-name=default_database`. |
| **Relational Database** | PostgreSQL + Flyway | **PostgreSQL 16 (Alpine)** + **Flyway** | Industry-standard ACID RDBMS with versioned SQL migrations (`src/main/resources/db/migration/`). |
| **Security & Auth** | Spring Security 6 + JJWT | **Spring Security 6.5.x** + **JJWT 0.12.6** | Stateless JWT Bearer authentication, BCrypt password hashing, RBAC (`ROLE_USER`, `ROLE_ADMIN`), Bucket4j rate limiting. |
| **Document Parsing** | Spring AI + Jsoup + Jackson + Commons CSV | `spring-ai-pdf-document-reader`, `spring-ai-markdown-document-reader`, **Jsoup 1.18.x**, **Jackson**, **Apache Commons CSV 1.12.x** | Native Java parsers for all 6 corpus formats (PDF, HTML, Markdown, TXT, JSON, CSV) without Python dependencies. |
| **API Docs** | Springdoc OpenAPI | **2.8.x** (`springdoc-openapi-starter-webmvc-ui`) | Verified compatible with Spring Boot 3.5.x; auto-generates Swagger UI & OpenAPI 3.1 JSON. |
| **Testing** | JUnit 5, Mockito, MockMvc, Testcontainers | Bundled with Spring Boot 3.5 + **Testcontainers 1.20.x** | Real PostgreSQL & ChromaDB integration tests plus fast isolated unit tests. |
| **Mobile App** | React Native + Expo + TypeScript | **Expo SDK 54 / 55** (React Native 0.81–0.83), **TypeScript 5.x**, **React Navigation 7**, **Axios**, **Expo SecureStore** | Official stable Expo managed workflow with built-in TypeScript definitions and OS-encrypted token storage (iOS Keychain / Android Keystore). |

---

## 3. LLM Provider Comparison (Chat Generation Model)

The LLM is responsible for **synthesizing retrieved ChromaDB passages** into clear, educational, defensive cybersecurity explanations in English or French.

| Provider & Model | Advantages | Limitations | Cost & API Requirements | Spring AI 1.1 Starter |
|---|---|---|---|---|
| **Google Gemini (`gemini-2.5-flash`)** *(Recommended Default)* | Very fast response latency; strong grounded reasoning; high English & French fluency; large context window; **free developer tier** via Google AI Studio; low paid cost ($0.30/1M input, $2.50/1M output) | Free tier enforces rate limits (RPM/RPD) and permits Google telemetry; production privacy requires paid billing | `GEMINI_API_KEY` from [aistudio.google.com](https://aistudio.google.com) | `spring-ai-starter-model-google-genai` |
| **OpenAI (`gpt-4o-mini`)** | Very strong instruction adherence, Markdown formatting, and EN/FR quality; stable enterprise API | No free API tier (requires credit card & prepaid balance) | `OPENAI_API_KEY` (~$0.15/1M in, $0.60/1M out) | `spring-ai-starter-model-openai` |
| **Anthropic (`claude-3-5-haiku` / `sonnet`)** | Industry-leading safety alignment and prompt-injection resistance | No native embedding model (requires pairing with a second vendor); no free API tier | `ANTHROPIC_API_KEY` (paid) | `spring-ai-starter-model-anthropic` |
| **Mistral AI (`mistral-small-latest`)** | Excellent French and European language nuance; EU-hosted | Narrower developer free quota than Gemini | `MISTRAL_API_KEY` | `spring-ai-starter-model-mistral-ai` |
| **Ollama Local (`qwen2.5:7b` / `llama3.1:8b`)** | 100% free, offline, full data privacy, zero API keys | High RAM/GPU requirement (8–16 GB); slow generation on CPU-only laptops | Local Ollama daemon (`http://localhost:11434`) | `spring-ai-starter-model-ollama` |

---

## 4. Multilingual Embedding Model Comparison (Selected Separately)

Because our knowledge base contains **26 English + 5 French documents** and users may ask questions in **either English or French** (including cross-lingual queries where a French question retrieves an English NIST/OWASP passage), a **multilingual embedding model** is mandatory.

| Embedding Model | EN + FR Cross-Lingual Quality | Vector Dimensions | Context Window | Cost & Requirements | Spring AI 1.1 Starter |
|---|---|---|---|---|---|
| **Google `gemini-embedding-001`** *(Recommended Default)* | **Top-tier** (100+ languages; strong MTEB multilingual retrieval benchmark) | 3,072 default; supports Matryoshka reduction to **768 dims** (compact & fast in ChromaDB) | 2,048 tokens (ample for 500–800 token chunks) | Free developer tier in Google AI Studio; $0.15/1M tokens paid; shares `GEMINI_API_KEY` | `spring-ai-starter-model-google-genai-embedding` |
| **OpenAI `text-embedding-3-small`** | Strong EN/FR multilingual semantic alignment | 1,536 (reducible to 512) | 8,191 tokens | $0.02/1M tokens (paid account required) | `spring-ai-starter-model-openai` |
| **Mistral `mistral-embed`** | Good EN/FR retrieval | 1,024 | 8,192 tokens | $0.10/1M tokens | `spring-ai-starter-model-mistral-ai` |
| **Ollama `bge-m3`** *(Local Open-Source Alternative)* | **Excellent** (100+ languages, open-weights dense retrieval benchmark) | 1,024 | 8,192 tokens | 100% free & offline; requires ~2.2 GB RAM | `spring-ai-starter-model-ollama` |

---

## 5. Final Recommended Model Selection & Architectural Decoupling

### Recommended Default Configuration
- **Chat LLM:** **Google Gemini (`gemini-2.5-flash`)** via `spring-ai-starter-model-google-genai`
- **Embedding Model:** **Google `gemini-embedding-001`** (configured at **768 dimensions** using Matryoshka output dimensionality) via `spring-ai-starter-model-google-genai-embedding`

### Why This Selection Is Academically & Practically Optimal
1. **Separate Purpose-Built Models:** Chat synthesis (`gemini-2.5-flash`) and semantic vectorization (`gemini-embedding-001`) are explicitly separated by responsibility, yet managed cleanly under a single `GEMINI_API_KEY` environment variable.
2. **True Bilingual (EN + FR) Cross-Lingual Retrieval:** `gemini-embedding-001` embeds both English NIST/OWASP/CISA standards and French Cybermalveillance.gouv.fr guides into a unified semantic space.
3. **Zero Barrier for Academic Evaluation:** Offers a free Google AI Studio developer tier with generous prototyping limits and minimal cost ($0.15–$0.30/1M tokens) if upgraded.
4. **Vendor Independence via Spring AI:** Our backend RAG services will inject Spring AI's `ChatClient` and `EmbeddingModel` interfaces—never vendor-specific SDK classes—allowing clean switching to **OpenAI** or **Ollama (`qwen2.5:7b` + `bge-m3`)** via Spring profiles without modifying business logic.
5. **Reindexing Safeguard:** Because switching the embedding model changes vector geometry and dimensionality, our `ingested_documents` table in PostgreSQL will record the `embedding_model` and `embedding_dimensions` used, and our Admin API will expose a dedicated reindex trigger whenever the embedding model changes.

### Secret Management Strategy
- **Never hardcode API keys** in `application.yml`, Java source, Dockerfiles, or React Native bundles.
- All secrets (`GEMINI_API_KEY`, `JWT_SECRET`, `POSTGRES_PASSWORD`, `ADMIN_INITIAL_PASSWORD`) are injected exclusively through environment variables documented in `.env.example` (`.env` added to `.gitignore`).
- The mobile application **never** possesses any LLM or ChromaDB credentials; it communicates solely with our Spring Boot REST API over HTTPS/HTTP using the user's JWT.
