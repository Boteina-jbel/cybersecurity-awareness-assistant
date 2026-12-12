# Master Technical Documentation — AI-Powered Cybersecurity Knowledge & Awareness Assistant

**Author / Academic Context:** Master's in Software Quality Engineering Project  
**Version:** 1.0.0  
**Date:** 2026-12-07  

---

## A. Project Introduction
- **Context & Problem Statement:** Authoritative cybersecurity guidance is fragmented across dense government and standards publications, while generic LLM chatbots risk hallucinating outdated or unverifiable security advice.
- **Objectives:** Design, implement, test, evaluate, and deploy a full-stack mobile application powered by a genuine **Retrieval-Augmented Generation (RAG)** backend in Java/Spring Boot/Spring AI + ChromaDB + PostgreSQL + React Native (Expo/TypeScript).
- **Full Scope & Motivation:** Detailed in [REQUIREMENTS_AND_SCOPE.md](phase-2/REQUIREMENTS_AND_SCOPE.md).

## B. Requirements Analysis
- **Actors:** Guest User, Authenticated User (`ROLE_USER`), Administrator (`ROLE_ADMIN`).
- **Functional Requirements (`FR-01`–`FR-20`)** & **ISO/IEC 25010 Non-Functional Requirements (`NFR-01`–`NFR-11`)**: Documented in [REQUIREMENTS_AND_SCOPE.md](phase-2/REQUIREMENTS_AND_SCOPE.md).

## C. Architecture, UML & Database Design
- **Global Architecture, Component, Deployment, DFD, Ingestion Flow & 14-Step RAG Flow:** [SYSTEM_ARCHITECTURE.md](phase-3/SYSTEM_ARCHITECTURE.md).
- **UML Use Case, Domain & Service Class Diagrams, and 8 Sequence Diagrams:** [UML_DIAGRAMS.md](phase-3/UML_DIAGRAMS.md).
- **PostgreSQL 16 ERD, Flyway DDL & ChromaDB 1.0 v2 Schema:** [DATABASE_DESIGN.md](phase-4/DATABASE_DESIGN.md).
- **REST API Contracts (26 Endpoints, OpenAPI 3.1):** [REST_API_CONTRACTS.md](phase-4/REST_API_CONTRACTS.md).
- **Verified Technology Compatibility & AI Model Justification:** [TECHNOLOGY_STACK_AND_MODEL_SELECTION.md](phase-2/TECHNOLOGY_STACK_AND_MODEL_SELECTION.md).

## D. Implementation Summary

### 1. Backend Modules (`backend/src/main/java/com/project/cyberassistant/`)
- `config/`: Validated `@ConfigurationProperties` records (`JwtProperties`, `RagProperties`, `IngestionProperties`, `CorsProperties`, `AdminSeedProperties`), `SecurityConfiguration`, `AsyncConfiguration`, `OpenApiConfiguration`, `AdminBootstrapSeeder`.
- `common/`: Standardized `ApiErrorResponse`, `PageResponse<T>`, `AppException` hierarchy, and `GlobalExceptionHandler` (`@RestControllerAdvice`).
- `security/`: `JwtTokenProvider` (JJWT 0.12.6 HMAC-SHA256 + 48-byte opaque refresh tokens), `JwtAuthenticationFilter`, `CustomUserDetailsService`, `RateLimitFilter` (Bucket4j).
- `document/`: Strategy-pattern `DocumentLoader` + 6 native implementations (`PdfDocumentLoader`, `HtmlDocumentLoader`, `MarkdownDocumentLoader`, `TxtRfcDocumentLoader`, `JsonKevDocumentLoader`, `CsvAsvsDocumentLoader`), `DocumentLoaderRegistry`, `TextNormalizer`, `ConfigurableDocumentChunker`, `Sha256ChecksumService`, `FileUploadValidator`, async `DocumentIngestionWorker`, `DocumentIngestionService`.
- `rag/`: `VectorStoreAdapter` + `ChromaVectorStoreAdapter` (ChromaDB v2 batched upserts & filter deletes), `PromptGuardService` (offensive intent refusal + XML tag sanitization), `QueryContextualizer` (follow-up pronoun resolution), `RetrievalService`, `PromptBuilder` (`<retrieved_context>` isolation), `CitationExtractor`, `RagLlmClient` / `SpringAiRagLlmClient`, `RagService`.
- `user/`, `conversation/`, `chat/`, `knowledge/`, `feedback/`, `admin/`: Clean feature-modular Controllers, DTOs, Services, Entities, and Spring Data JPA Repositories with zero business logic in controllers or entities.

### 2. Mobile Modules (`mobile/src/`)
- `theme/`, `constants/`, `types/`, `utils/`: Cybersecurity palette (`#071426`, `#0B1F36`, `#00D4FF`, `#00E5A8`), platform-aware API URL resolver, strict TypeScript DTOs, client-side validation.
- `services/`: `tokenStorage` (Expo SecureStore), `apiClient` (Axios Bearer + single-flight 401 Refresh Token Rotation interceptor), `authService`, `chatService`, `knowledgeService`, `adminService`.
- `components/` & `screens/`: Reusable `CyberShieldLogo`, `CyberButton`, `CyberInput`, `MarkdownText`, `CitationModal`, `MessageBubble`, and all 10 screens (`Splash`, `Onboarding`, `Login`, `Register`, `Home`, `Chat`, `Knowledge`, `History`, `Profile`, `Admin`).

### 3. Key Security Decisions Implemented
1. BCrypt (cost 10) password hashing; SHA-256 hashed, rotatable refresh tokens in PostgreSQL.
2. Strict BOLA/IDOR ownership validation (`findByIdAndUserId` / `findByIdAndOwnerUserId`).
3. Role-based access control (`@PreAuthorize("hasRole('ADMIN')")` + HTTP security rules).
4. Bucket4j rate limiting on `/api/v1/auth/**` and `/api/v1/chat/ask`.
5. Upload hardening: 15 MB cap, extension + MIME allowlist, `%PDF-` magic-byte check, path-traversal prevention.
6. AI safety: dual-layer offensive refusal (`PromptGuardService` + system prompt) and `<retrieved_context>` untrusted-data isolation against indirect prompt injection.

## E. Testing & RAG Evaluation
- **Backend Automated Tests (`mvn -f backend/pom.xml test`):**
  - `CyberAssistantPhase5PersistenceTest`: Flyway `V1__init_schema.sql` + Hibernate `ddl-auto=validate` + cascade persistence.
  - `DocumentLoadersAndChunkerTest`: Real file parsing across all 6 native corpus formats + chunker metadata + malicious upload rejection.
  - `RagPipelineUnitTest`: Grounded citation deduplication, prompt-injection sanitization, insufficient-context fallback, EN/FR malicious refusal, pronoun contextualization.
  - `ApiSecurityAndChatIntegrationTest`: End-to-end MockMvc HTTP suite verifying 401/403 RBAC, 409 duplicate email, refresh token rotation & replay rejection, RAG chat persistence, feedback, BOLA/IDOR isolation, and admin stats.
  - `RagEvaluationBenchmarkTest`: 21-query independent evaluation across all 31 real Phase 1 corpus documents (2,232 chunks). Full results in [RAG_EVALUATION_REPORT.md](RAG_EVALUATION_REPORT.md).
- **Mobile Automated Tests:** `npm --prefix mobile run typecheck` (`tsc --noEmit`) + `npm --prefix mobile test` (Jest).

## F. Deployment & User Guide
- Docker Compose & Networking: [DEPLOYMENT_AND_NETWORKING_GUIDE.md](DEPLOYMENT_AND_NETWORKING_GUIDE.md).
- Application User Guide: [USER_GUIDE.md](USER_GUIDE.md).

## G. Verified Official Bibliography

### Technical Frameworks & Documentation
1. Spring Boot Reference Documentation (3.5.x): https://docs.spring.io/spring-boot/
2. Spring AI Reference Documentation (1.1.x — ChatClient, Google GenAI, Chroma VectorStore, Document Readers): https://docs.spring.io/spring-ai/reference/
3. ChromaDB Official Documentation (v2 API): https://docs.trychroma.com/
4. PostgreSQL 16 Official Documentation: https://www.postgresql.org/docs/16/
5. Flyway Database Migrations Documentation: https://documentation.red-gate.com/fd
6. Google Gemini API Documentation (`gemini-2.5-flash` & `gemini-embedding-001`): https://ai.google.dev/gemini-api/docs
7. Expo & Expo SecureStore Documentation: https://docs.expo.dev/versions/latest/sdk/securestore/
8. React Navigation Documentation: https://reactnavigation.org/docs/getting-started

### Authoritative Cybersecurity Knowledge Sources (31 Verified Documents)
All 31 verified original URLs, publication dates, licenses, and SHA-256 digests are formally cataloged in [dataset-catalog.csv](../cybersecurity-knowledge-base/dataset-catalog.csv) and [sources-manifest.json](../cybersecurity-knowledge-base/sources-manifest.json), originating from:
- **CISA:** https://www.cisa.gov/ (8 verified resources)
- **NIST:** https://csrc.nist.gov/ (7 verified resources including CSF 2.0, SP 800-63B-4, SP 800-61r3, SP 800-50r1)
- **OWASP Foundation:** https://cheatsheetseries.owasp.org/ & https://github.com/OWASP/ASVS (7 verified resources)
- **Cybermalveillance.gouv.fr:** https://www.cybermalveillance.gouv.fr/ (5 verified French resources)
- **ENISA:** https://www.enisa.europa.eu/publications/enisa-threat-landscape-2024 (1 verified EU report)
- **CERT/CC (CMU SEI):** https://certcc.github.io/CERT-Guide-to-CVD/ (1 verified guide)
- **IETF RFC Editor:** https://www.rfc-editor.org/rfc/rfc4949.txt & https://www.rfc-editor.org/rfc/rfc9116.txt (2 verified RFCs)
