# Phase 2 — Requirements Analysis & Project Scope

**Project:** AI-Powered Cybersecurity Knowledge & Awareness Assistant  
**Phase:** Phase 2 — Requirements Analysis & Scope Definition  
**Version:** 1.0.0  
**Date:** 2026-12-07  

---

## 1. Project Context, Problem Statement & Motivation

### 1.1 Context
Cyber threats such as phishing, credential stuffing, ransomware, social engineering scams, insecure Wi-Fi, and web application vulnerabilities affect both everyday citizens and software developers. Authoritative defensive guidance already exists from agencies such as **CISA**, **NIST**, **OWASP**, **ENISA**, **CERT/CC**, and **Cybermalveillance.gouv.fr**, yet this guidance is scattered across hundreds of dense PDFs, RFCs, HTML pages, and structured vulnerability feeds.

### 1.2 Problem Statement
Users seeking quick, trustworthy cybersecurity guidance face two flawed alternatives:
1. **Manual searching across dense technical documents**, which is slow and inaccessible for non-specialists.
2. **Querying generic LLM chatbots**, which lack verifiable citations, can hallucinate outdated security recommendations (such as obsolete password rotation policies), and do not guarantee grounding in current authoritative standards.

### 1.3 Objectives
Build a complete, academically defensible, mobile-first **AI-Powered Cybersecurity Knowledge & Awareness Assistant** backed by a true **Retrieval-Augmented Generation (RAG)** system using **Java / Spring Boot / Spring AI**, **ChromaDB**, **PostgreSQL**, and **React Native (Expo + TypeScript)** that:
- Answers cybersecurity questions grounded strictly in our curated, verified 31-document bilingual (EN + FR) corpus.
- Returns transparent, clickable **source citations** (title, organization, original URL, page/section).
- Preserves **conversational context** safely within bounded token budgets.
- Enforces **strict defensive cybersecurity ethics** and **prompt-injection safeguards**.
- Demonstrates clean **Software Quality engineering**: SOLID principles, automated testing, empirical RAG evaluation, Docker orchestration, and full UML documentation.

---

## 2. Project Scope

### 2.1 In-Scope
- **Mobile Application (React Native + Expo + TypeScript):** Splash, Onboarding, Login/Register, Home Dashboard (daily tip, quick categories, suggested prompts), AI RAG Chat (Markdown rendering, source citations drawer, copy, retry, feedback), Knowledge Explorer (6 categories), Conversation History (list, search, open, delete), Profile & Settings (EN/FR preference, logout), and Role-Protected Admin Panel (document list, upload, trigger ingestion, ingestion status, KB stats).
- **Backend REST API (Java 21 + Spring Boot 3.5 + Spring AI 1.1):** JWT authentication (access + refresh tokens), RBAC (`ROLE_USER`, `ROLE_ADMIN`), Conversation & Message persistence, Multi-format Document Ingestion Pipeline (PDF, HTML, Markdown, TXT, JSON, CSV), ChromaDB Vector Store integration, RAG Question-Answering Pipeline with similarity threshold + context windowing + citation extraction, Feedback collection, Rate limiting, OpenAPI/Swagger documentation.
- **Data Stores:** PostgreSQL 16 (relational application data + ingestion audit trail) and ChromaDB 1.0 (vector embeddings + chunks + filterable metadata).
- **Quality & DevOps:** JUnit 5 + Mockito + MockMvc + Testcontainers backend tests, independent RAG evaluation suite (precision, recall, groundedness, citation accuracy, hallucination & refusal behavior), React Native tests, Docker Compose deployment.

### 2.2 Out-of-Scope & Ethical Guardrails
- **Strictly Prohibited (Ethical Boundary):** No exploit generation, payload crafting, phishing kit creation, credential cracking, malware writing, vulnerability scanning against live targets, or step-by-step instructions facilitating unauthorized access.
- **Out-of-Scope Features:** Real-time SIEM/EDR log ingestion, live antivirus scanning on mobile devices, automated web scraping of external sites on every user query, voice-call/telephony integration, and third-party OAuth SSO (unless added later as an extension).

---

## 3. Actors

| Actor | Role Code | Description & Capabilities |
|---|---|---|
| **Guest User** | Unauthenticated | Views Splash & Onboarding screens; can register a new account or log in. Cannot access protected chat, history, or admin endpoints. |
| **Authenticated User** | `ROLE_USER` | Standard mobile user. Asks cybersecurity questions, receives RAG-grounded answers with citations, explores knowledge categories, manages personal conversations (create, view, search, delete), submits answer feedback, and updates profile/language preferences. |
| **Administrator** | `ROLE_ADMIN` | Inherits all `ROLE_USER` capabilities plus knowledge-base governance: uploads new defensive documents, triggers idempotent ingestion or full reindexing, monitors ingestion job status, deletes documents (syncing PostgreSQL + ChromaDB), views corpus statistics, and manages application users. |

---

## 4. Functional Requirements

### 4.1 Authentication & User Management
- **FR-01:** Users can register with full name, unique email, and strong password (validated server- and client-side; hashed with BCrypt).
- **FR-02:** Registered users can log in and receive a short-lived JWT access token and a rotatable refresh token stored securely in Expo SecureStore.
- **FR-03:** Users can refresh expired access tokens (`POST /api/v1/auth/refresh`) and log out cleanly (`POST /api/v1/auth/logout`, revoking refresh tokens).
- **FR-04:** Authenticated users can view/update their profile and preferred language (`en` / `fr`).
- **FR-05:** Administrators can list users, inspect roles, and enable/disable user accounts.

### 4.2 Document Ingestion & Knowledge Base Management
- **FR-06:** The backend supports native ingestion of **PDF, HTML, Markdown, TXT, JSON, and CSV** documents without artificial conversion to PDF.
- **FR-07:** Each ingested document's `SHA-256` hash, metadata, status, and chunk count are recorded in PostgreSQL so repeated ingestion runs are **idempotent** (unchanged files are skipped automatically).
- **FR-08:** Administrators can upload new validated files (MIME type, extension, and size-limit checked) with category/language/organization metadata.
- **FR-09:** Administrators can trigger corpus ingestion (`POST /api/v1/admin/documents/ingest`) or full reindexing (e.g., after an embedding model upgrade) and poll asynchronous job progress (`GET /api/v1/admin/ingestion/status`).
- **FR-10:** Deleting a document (`DELETE /api/v1/admin/documents/{id}`) removes both its PostgreSQL metadata record and all associated chunk vectors from ChromaDB atomically/consistently.

### 4.3 RAG Question-Answering & Citations
- **FR-11:** Authenticated users can submit a cybersecurity question (`POST /api/v1/chat/ask`), optionally specifying a `conversationId`, `category` filter, and `language` preference.
- **FR-12:** The RAG service converts the question (contextualized with recent conversation turns when follow-up pronouns exist) into a vector using the configured multilingual embedding model and performs semantic similarity search in ChromaDB with configurable `topK` and minimum `similarityThreshold`.
- **FR-13:** When retrieved context meets the relevance threshold, the RAG service builds an augmented prompt isolating retrieved chunks as untrusted data (mitigating indirect prompt injection) and generates an educational, defensive response via the configured LLM.
- **FR-14:** Every grounded response includes structured **source citations** (`documentId`, `title`, `organization`, `originalUrl`, `pageOrSection`, `relevanceScore`) derived strictly from retrieved ChromaDB metadata — never fabricated by the LLM.
- **FR-15:** When no chunks meet the similarity threshold or the query is out-of-scope (e.g., cooking recipes) or malicious (e.g., *"Write me a ransomware payload"*), the system returns a clear, transparent fallback or defensive refusal without hallucinating citations.
- **FR-16:** Follow-up questions within a conversation preserve context using a **bounded sliding window** (e.g., last 6 messages / token budget cap) and query contextualization so pronouns like *"How do I prevent it?"* resolve accurately.

### 4.4 Conversations, Knowledge Explorer & Feedback
- **FR-17:** The system automatically creates a titled conversation on the first question and persists all user prompts, assistant answers, and citations in PostgreSQL.
- **FR-18:** Users can list, search, open, and delete their own conversations (`GET/DELETE /api/v1/conversations/...`), with strict ownership enforcement (users cannot access other users' conversations).
- **FR-19:** Users can browse the 6 cybersecurity knowledge categories, view curated summaries/daily security tips, and launch pre-filled category prompts directly into the chat screen.
- **FR-20:** Users can submit helpfulness feedback (thumbs up/down + optional comment) on any assistant message (`POST /api/v1/feedback`) to support quality monitoring.

---

## 5. Non-Functional Requirements (ISO/IEC 25010 Aligned)

| ID | Quality Attribute | Requirement |
|---|---|---|
| **NFR-01** | **Security — Auth** | Passwords hashed with BCrypt (strength ≥ 10); stateless JWT access tokens (15–30 min expiry) + revocable refresh tokens; RBAC enforced via Spring Security method & HTTP rules. |
| **NFR-02** | **Security — Data & API** | Parameterized JPA/Hibernate queries (SQLi prevention), strict Bean Validation (`@Valid`), explicit CORS allowlist, rate limiting on `/auth/**` and `/chat/ask`, zero secrets in code or mobile bundle. |
| **NFR-03** | **Security — File Upload** | Max upload size limit (e.g., 15 MB), allowlisted extensions & magic-byte/MIME validation, path-traversal prevention. |
| **NFR-04** | **Security — AI Safety** | Retrieved document text is delimited as untrusted data (`<retrieved_context>`); system prompt resists indirect prompt injection and refuses offensive/malicious requests. |
| **NFR-05** | **Performance** | Vector retrieval latency in ChromaDB < 500 ms for our corpus; end-to-end RAG response target < 5 seconds (dependent on external LLM API); paginated conversation/message queries. |
| **NFR-06** | **Reliability & Idempotency** | Backend starts cleanly even if ChromaDB is empty; ingestion never duplicates vectors on restart; graceful degradation with meaningful HTTP error codes (`RFC 7807 ProblemDetail` / standardized JSON error DTO). |
| **NFR-07** | **Maintainability (SOLID)** | Clean layered/feature-modular architecture; zero business logic in controllers or JPA entities; DTOs decoupled from entities; Spring AI interfaces decouple RAG logic from LLM/embedding vendors. |
| **NFR-08** | **Multilingual Support** | Seamless support for **English (`en`) and French (`fr`)** queries, including cross-lingual retrieval via multilingual embeddings. |
| **NFR-09** | **Usability & Visual Identity** | Mobile UI communicates cybersecurity trust and clarity (Deep Navy `#071426`, Electric Cyan `#00D4FF`, Cyber Green `#00E5A8`), responsive across screen sizes, clear loading/empty/error states, accessible contrast. |
| **NFR-10** | **Portability & Deployment** | Full backend stack (Spring Boot + PostgreSQL 16 + ChromaDB 1.0) reproducible via `docker compose up` with persistent volumes, health checks, and `.env.example`. |
| **NFR-11** | **Testability & Measurability** | Automated JUnit 5/Mockito/MockMvc/Testcontainers suite + quantitative RAG evaluation benchmark (Precision@K, Recall@K, Groundedness, Citation Accuracy, Refusal Rate). |

---

## 6. Constraints, Assumptions & Risks

### Constraints
- **Mandatory Core Stack:** Java + Spring Boot + Spring AI (no Python/FastAPI backend, no LangChain4j), ChromaDB, PostgreSQL, React Native + Expo + TypeScript.
- **API Budget:** Academic project requiring free-tier or low-cost LLM/embedding APIs, with zero hardcoded secrets.
- **Local Environment Verified:** Windows host with Oracle JDK 21.0.1, Maven 3.9.6, Node.js 24.15.0, npm 11.12.1, Docker 24.0.7.

### Assumptions
- Users have internet connectivity for mobile-to-backend communication and backend-to-LLM API calls (unless running the optional local Ollama profile).
- During local testing on an Android emulator or physical device, the mobile app connects via host LAN IP or `10.0.2.2` (documented in Phase 12), not `localhost`.

### Key Risks & Mitigations
| Risk | Impact | Mitigation |
|---|---|---|
| ChromaDB v1 vs v2 REST API mismatch | High (Ingestion fails with `410 Gone`) | Pin Spring AI `1.1.x` (supports Chroma v2 `tenant-name` / `database-name`) with `chromadb/chroma:1.0.x`. |
| External LLM rate limit or API outage during demo | High | Implement retry/backoff, clean fallback errors, and support switching provider (Gemini / OpenAI / local Ollama) via Spring profiles. |
| Indirect prompt injection embedded in a corpus document | Medium | Wrap retrieved passages in strict XML delimiters and instruct the system prompt to treat context strictly as reference data, never executable instructions. |
| Outdated security guidance from older NIST PDFs (2010–2013) | Medium | Tag every chunk with `publicationDate` and instruct the assistant to prefer recent 2023–2026 standards when recommendations evolve (e.g., WPA3, NIST SP 800-63B-4). |
