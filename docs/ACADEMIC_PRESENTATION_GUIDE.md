# Academic Presentation & Jury Defense Preparation Guide

**Project:** AI-Powered Cybersecurity Knowledge & Awareness Assistant  
**Target Audience:** Master's in Software Quality Engineering Defense Jury  

---

## 1. Recommended 15-Minute Presentation Slide Plan

1. **Title & Context (1 min):** Project motivation — bridging the gap between dense official security standards and hallucination-prone generic chatbots.
2. **Problem Statement & Objectives (1 min):** Why a mobile RAG system with verifiable citations and strict defensive ethics.
3. **Phase 1 — Knowledge Base Curation (2 min):** Show the 31 verified bilingual (EN/FR) sources across 7 authoritative agencies and 6 native formats; highlight real quality catches (upgrading withdrawn NIST SP 800-63B 2017 → SP 800-63B-4 2025; SHA-256 deduplication).
4. **System Architecture & Polyglot Persistence (2 min):** Present the Global Architecture Mermaid diagram (`SYSTEM_ARCHITECTURE.md`); explain why PostgreSQL 16 and ChromaDB 1.0 have strictly separated responsibilities.
5. **UML Design & SOLID Engineering (2 min):** Show Use Case, Service Class Diagram (Strategy `DocumentLoader`, DIP `VectorStoreAdapter`), and Sequence #4 (14-step RAG flow).
6. **RAG Ingestion & Question-Answering Pipeline (2 min):** Explain native parsing, configurable overlapping chunking, multilingual `gemini-embedding-001` (768-dim Matryoshka), cosine similarity thresholding, XML `<retrieved_context>` prompt-injection isolation, and programmatic citation extraction.
7. **Application Security & Hardening (1.5 min):** JWT + hashed refresh-token rotation, BCrypt, RBAC, Bucket4j rate limiting, BOLA/IDOR ownership checks, magic-byte file upload validation, and defensive guardrails.
8. **Live Demo / Mobile UX Showcase (2 min):** Walk through Onboarding → Login → Home Dashboard (Daily Tip) → RAG Chat with Citations Modal → French query → History Search → Admin Ingestion Console.
9. **Testing, RAG Evaluation & Conclusion (1.5 min):** Present automated JUnit/MockMvc/Jest results + 21-query RAG benchmark metrics (`100% Recall@5`, `1.000 MRR`, `100% Citation Validity`, `100% Out-of-Scope Rejection`, `100% Safety Refusal`), limitations, and future work.

---

## 2. High-Probability Jury Questions & Model Answers

### AI & RAG Architecture
- **Q1: What makes your system a true RAG application rather than a wrapper around Gemini?**
  - *Answer:* Every user question is contextualized with bounded conversation history, embedded via `gemini-embedding-001`, and matched via cosine similarity against 2,232 chunks indexed from 31 official documents in ChromaDB. If no chunks pass our minimum similarity threshold, the LLM is not even called (`INSUFFICIENT_CONTEXT`). When chunks pass, they are injected inside `<retrieved_context>` tags, and citations are extracted programmatically from ChromaDB metadata rather than trusted to the LLM.
- **Q2: Why did you choose configurable chunk size (600 tokens) and overlap (100 tokens)?**
  - *Answer:* Chunks that are too large dilute vector semantics and waste context tokens; chunks that are too small lose explanatory context. A 100-token (~17%) overlap ensures sentences and lists spanning chunk boundaries remain intact during retrieval. Both parameters are externalized in `application.yml` (`RagProperties`) for empirical tuning.
- **Q3: Why must the exact same embedding model be used during ingestion and querying?**
  - *Answer:* Different embedding models map text into completely different vector spaces and dimensions. Querying ChromaDB with vectors from a different model produces meaningless cosine distances. To enforce this, PostgreSQL records `embedding_model` and `embedding_dimensions` per document, and our Admin API provides a `forceReindex` trigger to rebuild ChromaDB cleanly whenever the embedding model changes.
- **Q4: How do you defend against Prompt Injection hidden inside a downloaded PDF or web page?**
  - *Answer:* We treat retrieved corpus text as untrusted data. `PromptGuardService.sanitizeRetrievedChunk()` neutralizes XML delimiter breakout tags (`</retrieved_context>`, `<system>`), `PromptBuilder` wraps excerpts strictly inside `<retrieved_context>`, and the system prompt explicitly instructs the LLM to treat that block strictly as passive reference facts, never as instructions.

### Software Quality, SOLID & Architecture
- **Q5: Give concrete examples of SOLID principles in your Java backend.**
  - *Answer:* **SRP:** `ChatController` only validates HTTP DTOs; `ChatOrchestrationService` coordinates persistence (`ConversationService`) and AI (`RagService`). **OCP:** `DocumentLoaderRegistry` discovers all `DocumentLoader` Spring beans automatically—supporting a new file format requires adding one class without modifying ingestion code. **DIP:** `RagService` and `DocumentIngestionWorker` depend on `VectorStoreAdapter` and `RagLlmClient` interfaces rather than concrete ChromaDB or Gemini SDK classes, enabling clean Mockito testing and vendor swapping.
- **Q6: Why do you use Flyway with `hibernate.ddl-auto=validate` instead of `update`?**
  - *Answer:* In Software Quality engineering, database schemas must be versioned, deterministic, and reproducible across environments. Flyway executes `V1__init_schema.sql` predictably, and `ddl-auto=validate` fails startup immediately if any JPA entity diverges from the SQL schema.
- **Q7: Why did you build your backend in Java + Spring AI instead of Python + FastAPI?**
  - *Answer:* Spring AI 1.1 provides first-class RAG abstractions (`ChatClient`, `EmbeddingModel`, `VectorStore`, PDF/Markdown readers, ChromaDB v2 integration) natively inside the Spring Boot 3.5 ecosystem, allowing us to share one strongly-typed, secure, testable JVM service for JWT auth, JPA transactions, rate limiting, and RAG without maintaining a second microservice runtime.

### Security & Testing
- **Q8: How do you protect user conversations against IDOR / BOLA attacks (OWASP API1)?**
  - *Answer:* Every conversation and message query (`ConversationRepository.findByIdAndUserId`, `MessageRepository.findByIdAndOwnerUserId`) scopes access to the `UUID` extracted from the verified JWT `UserPrincipal`. We explicitly test cross-user access in `ApiSecurityAndChatIntegrationTest`, confirming User B receives `404 Not Found` when attempting to read or delete User A's conversation.
- **Q9: How are JWT tokens secured on the mobile device, and what happens when an access token expires?**
  - *Answer:* Access and refresh tokens are stored in OS-encrypted hardware-backed storage (`expo-secure-store`: iOS Keychain / Android Keystore), never in plaintext `AsyncStorage`. When an access token expires (`401`), our Axios response interceptor executes a single-flight call to `POST /api/v1/auth/refresh`, rotating the refresh token on the server (revoking the old SHA-256 token hash in PostgreSQL) and transparently retrying the failed request.
- **Q10: What are the limitations of your offline RAG evaluation benchmark?**
  - *Answer:* Our CI benchmark (`RagEvaluationBenchmarkTest`) uses a deterministic TF-IDF cosine vector index over all 2,232 real chunks so tests run reproducibly offline without API charges. While it proves 100% Recall@5, 1.000 MRR, 100% citation validity, and 100% safety/out-of-scope rejection on our real corpus, true cross-lingual EN↔FR semantic matching and generative faithfulness must additionally be evaluated live with `gemini-embedding-001` and `gemini-2.5-flash`.
