# AGENTS.md — AI-Powered Cybersecurity Knowledge & Awareness Assistant (CyberGuard AI)

This file instructs AI coding agents working on this repository. Every rule below is based on the actual project structure, source code, configuration, and documentation. Do not invent technologies, dependencies, or conventions. If something is unclear, flag it as "needs confirmation" rather than assuming.

## 1. Project Overview

**Application:** AI-Powered Cybersecurity Knowledge & Awareness Assistant — a full-stack, academically defensible Retrieval-Augmented Generation (RAG) mobile application built for a Master's Software Quality engineering project.

**Main functionalities:**
- Multi-format RAG pipeline (Spring AI 1.1) that natively parses and chunks PDF, HTML, Markdown, TXT (IETF RFCs), JSON (CISA KEV), and CSV (OWASP ASVS) documents — no artificial PDF conversion.
- Verified bilingual (EN/FR) cybersecurity corpus: 31 curated documents from CISA, NIST, OWASP, ENISA, CERT/CC, IETF, Cybermalveillance.gouv.fr, with SHA-256 deduplication (see `cybersecurity-knowledge-base/`).
- Grounded answers with auditable citations (`documentCode`, `title`, `organization`, `originalUrl`, `pageOrSection`, `relevanceScore`) extracted directly from ChromaDB metadata.
- Stateless JWT authentication, RBAC (`ROLE_USER`, `ROLE_ADMIN`), BCrypt password hashing, refresh-token rotation, Bucket4j rate limiting, BOLA/IDOR ownership enforcement, magic-byte file upload validation, XML-isolated `<retrieved_context>` indirect prompt-injection defense, and defensive cybersecurity ethics (offensive/malicious requests are refused).
- React Native (Expo + TypeScript) mobile app with OS-encrypted Expo SecureStore token storage and an automatic 401 refresh-token interceptor.
- Admin console for corpus ingestion, user management, and RAG evaluation triggers.
- RAGAS evaluation harness (Python) scoring the live Java backend pipeline.

**Repository layout (root):**
```
cybersecurity-awareness-assistant/
├── cybersecurity-knowledge-base/   # Phase 1: 31 verified EN/FR documents + catalog + manifest
├── backend/                        # Phases 5-9: Java 21 + Spring Boot 3.5 + Spring AI 1.1 + Flyway + tests
├── mobile/                         # Phases 10-11: React Native + Expo + TypeScript app
├── docs/                           # Phases 2-4 & 13-14: architecture, UML, ERD, API contracts, RAG eval, guides
├── rag-evaluation/                 # Python RAGAS 0.4.4 evaluation harness
├── docker-compose.yml              # Phase 12: PostgreSQL 16 + ChromaDB 1.0 + Spring Boot backend
├── .env.example                    # Secret-free environment template (root)
├── .gitignore
└── README.md
```

## 2. Technology Stack

| Layer | Technology | Version / notes |
|-------|-----------|-----------------|
| Backend language | Java | 21 (Temurin JRE 21 Alpine in Docker) |
| Backend framework | Spring Boot | 3.5.11 (`spring-boot-starter-parent`) |
| RAG / AI | Spring AI | 1.1.1 (BOM `spring-ai-bom`) |
| LLM / embeddings | Google GenAI (Gemini) | `gemini-2.5-flash` chat + `gemini-embedding-001` (768 dims) |
| Vector store | ChromaDB | 1.0.9 (Spring AI `spring-ai-starter-vector-store-chroma`, v2 API) |
| Relational DB | PostgreSQL | 16-alpine |
| Schema migration | Flyway | `flyway-core` + `flyway-database-postgresql`, `classpath:db/migration` |
| Document loading | Spring AI readers + custom loaders | PDF, Markdown, HTML (jsoup 1.18.3), CSV (commons-csv 1.12.0), TXT, JSON |
| JWT | JJWT | 0.12.6 (api/impl/jackson) |
| Password hashing | BCrypt | cost 10 (`spring-security-crypto`) |
| Rate limiting | Bucket4j | 8.10.1 |
| API docs | springdoc-openapi | 2.8.15 (OpenAPI 3.1, Swagger UI at `/swagger-ui.html`) |
| Testing (backend) | JUnit 5 + Mockito + MockMvc + AssertJ + H2 + Testcontainers | `spring-boot-starter-test` scope test |
| Mobile | React Native | 0.88.1 |
| Mobile framework | Expo | 58.1.1 |
| Mobile language | TypeScript | ~5.9.3, strict mode (`tsc --noEmit`) |
| Navigation | React Navigation | 7.x (native-stack + bottom-tabs) |
| HTTP client | Axios | 1.7.9 |
| Secure storage | expo-secure-store | ~58.0.3 |
| Mobile testing | Jest | 29.7.0 + ts-jest |
| Evaluation | Python | 3.10+ (verified 3.12.2), RAGAS 0.4.4, google-genai, requests, pandas, pydantic, pytest |
| Container orchestration | Docker Compose | PostgreSQL + ChromaDB + backend |

**Build tools:** Maven (backend `pom.xml`), npm/Expo (mobile `package.json`), pip/venv (rag-evaluation `requirements.txt`).

## 3. Project Architecture

### 3.1 High-level architecture
Three deployable parts wired together at runtime:
1. **Backend** (Spring Boot): exposes REST API under `/api/v1`, serves OpenAPI/Swagger, acts as the RAG orchestrator between ChromaDB (vector), PostgreSQL (relational), and Google Gemini (LLM + embeddings).
2. **Mobile** (Expo/React Native): consumes `/api/v1` via Axios with Bearer JWT + refresh-token rotation; tokens stored in Expo SecureStore.
3. **Infrastructure** (Docker Compose): `postgres:16-alpine`, `chromadb/chroma:1.0.9`, backend image built from `backend/Dockerfile` (non-root `cyberuser`, JRE 21 Alpine, healthcheck on `/actuator/health`).

Docker Compose service names: `cyber-postgres`, `cyber-chroma`, `cyber-backend`. Backend mounts `./cybersecurity-knowledge-base` read-only at `/app/cybersecurity-knowledge-base`.

### 3.2 Backend package structure (`com.project.cyberassistant`)
Feature-modular layered architecture. Every feature package follows `controller → service → repository/entity → dto`, with zero business logic in controllers.

```
com.project.cyberassistant
├── CyberAssistantApplication          # @SpringBootApplication, @EnableAsync, @ConfigurationPropertiesScan
├── common/
│   ├── constants/ApiPaths              # /api/v1 + endpoint prefix constants (final class, private ctor)
│   ├── exception/                      # AppException hierarchy + @RestControllerAdvice GlobalExceptionHandler
│   └── response/                       # ApiErrorResponse, PageResponse<T>
├── config/                             # @ConfigurationProperties records: JwtProperties, RagProperties, IngestionProperties,
│                                       # CorsProperties, AdminSeedProperties; SecurityConfiguration, AsyncConfiguration,
│                                       # OpenApiConfiguration, AdminBootstrapSeeder
├── security/                           # JwtTokenProvider (JJWT HMAC-SHA256), JwtAuthenticationFilter, CustomUserDetailsService,
│                                       # UserPrincipal, RateLimitFilter (Bucket4j OncePerRequestFilter)
├── user/                               # User, Role, RefreshToken entities; UserRepository, RefreshTokenRepository;
│                                       # UserService, AuthService; UserController, AuthController; dto/*
├── document/                           # KnowledgeDocument, DocumentCategory, DocumentFormat, IngestionJob, IngestionStatus, JobStatus
│                                       # entities; KnowledgeDocumentRepository, IngestionJobRepository;
│                                       # DocumentIngestionService, DocumentIngestionWorker (@Async);
│                                       # processor/* (FileUploadValidator, TextNormalizer, ConfigurableDocumentChunker,
│                                       # Sha256ChecksumService); loader/* (DocumentLoaderRegistry + 6 native loaders:
│                                       # Pdf, Html, Markdown, TxtRfc, JsonKev, CsvAsvs); dto/*
├── rag/                                # RagQuery, RagResult, RagStatus, RetrievedChunk, CitationDto, RetrievalFilter models
│                                       # RagService, RagLlmClient (interface), SpringAiRagLlmClient;
│                                       # retrieval/* (VectorStoreAdapter, ChromaVectorStoreAdapter, RetrievalService,
│                                       # CitationExtractor, QueryContextualizer); prompt/* (PromptBuilder, PromptGuardService)
├── conversation/                       # Conversation, Message, MessageRole, MessageCitation entities;
│                                       # ConversationRepository, MessageRepository; ConversationService;
│                                       # ConversationController; dto/*
├── chat/                               # ChatController; ChatOrchestrationService; dto/*
├── knowledge/                          # KnowledgeController; dto/*
├── feedback/                           # Feedback, FeedbackRating entities; FeedbackRepository; FeedbackService; FeedbackController; dto/*
└── admin/                              # AdminUserController, AdminEvaluationController, AdminDocumentController; AdminService; dto/*
```

**Responsibilities:**
- Controllers: HTTP handling only (validation via `@Valid`, security principal via `@AuthenticationPrincipal UserPrincipal`), return `ResponseEntity`/`PageResponse`.
- Services: business logic, transactions (`@Transactional`), coordinate repositories and external adapters.
- Repositories: Spring Data JPA interfaces (`JpaRepository`) with derived query methods and `@Query` where needed.
- Entities: JPA `@Entity`, UUID ids, `Instant` timestamps with `@PrePersist`/`@PreUpdate`, UTC time zone.
- `common/`: cross-cutting concerns — standardized `ApiErrorResponse` (timestamp, status, error, code, message, path, fieldErrors), `PageResponse<T>` paginated wrapper, `AppException` hierarchy, `GlobalExceptionHandler` (no stack traces leaked).
- `config/`: validated `@ConfigurationProperties` records bound to `app.*` in `application.yml`; all configuration is externalized via environment variables.

### 3.3 Mobile package structure (`mobile/src/`)
```
src/
├── __tests__/            # Jest tests: validation.test.ts
├── components/           # CyberShieldLogo, CyberButton, CyberInput, MarkdownText, CitationModal, MessageBubble
├── constants/            # config.ts (API_BASE_URL resolver: EXPO_PUBLIC_API_BASE_URL > 10.0.2.2 android > localhost)
├── contexts/             # AuthContext.tsx (AuthProvider, useAuth)
├── navigation/           # AppNavigator.tsx (Splash → Onboarding → AuthStack → RootStack with tabs)
├── screens/              # Splash, Onboarding, Login, Register, Home, Chat, Knowledge, History, Profile, Admin
├── services/
│   ├── api/apiClient.ts         # Axios instance: baseURL, timeout, Bearer header from SecureStore, single-flight 401 refresh interceptor
│   ├── storage/tokenStorage.ts  # Expo SecureStore wrapper (accessToken / refreshToken)
│   ├── auth/authService.ts
│   ├── chat/chatService.ts
│   ├── knowledge/knowledgeService.ts
│   └── admin/adminService.ts
├── theme/                # colors.ts (palette: #071426 background, #00D4FF primary, #00E5A8 accent)
├── types/                # api.ts (strict TypeScript DTOs mirroring backend contracts)
└── utils/                # validation.ts (validateEmail, validatePassword, validateFullName, validateQuestion, extractApiErrorMessage)
```

Entry point: `App.tsx` → `SafeAreaProvider` → `AuthProvider` → `StatusBar` → `AppNavigator`. TypeScript path alias: `@/*` → `src/*`.

### 3.4 rag-evaluation package (`rag-evaluation/`)
Independent Python harness — does NOT re-implement RAG. It authenticates against the live backend (`POST /api/v1/auth/login`), calls the admin evaluation endpoint (`POST /api/v1/admin/evaluation/query`), receives real answers + real ChromaDB chunks, and scores with RAGAS 0.4.4.
- `src/`: config.py, backend_client.py, dataset_loader.py, metrics_config.py, ragas_evaluator.py, result_processor.py, report_generator.py, main.py (CLI: `python -m src.main`)
- `tests/`: pytest unit tests (test_dataset_loader, test_backend_client, test_result_processor)
- `datasets/cybersecurity_evaluation_dataset.json` (36 EN/FR cases), `results/` outputs, `pytest.ini` (`pythonpath = .`, `testpaths = tests`), `requirements.txt` (pinned).

### 3.5 Key data flows
- **Ingestion:** `DocumentIngestionService` reads `sources-manifest.json` from the corpus directory, uses `DocumentLoaderRegistry` to pick the format-specific loader, `ConfigurableDocumentChunker` + `TextNormalizer` chunk, `Sha256ChecksumService` for dedup, `VectorStoreAdapter` (`ChromaVectorStoreAdapter`) upserts to ChromaDB; metadata persisted to PostgreSQL via `KnowledgeDocumentRepository`/`IngestionJobRepository`. Async `DocumentIngestionWorker`; `AdminBootstrapSeeder` seeds admin on empty DB; `recoverInterruptedIngestionJobs` on `ApplicationReadyEvent`.
- **RAG chat:** `ChatOrchestrationService` resolves conversation + bounded history → `RagService.answerQuestion`: PromptGuard safety gate → `QueryContextualizer` → `RetrievalService` (ChromaDB similarity with threshold + category filter) → insufficient-context fallback → `PromptBuilder` builds XML-isolated `<retrieved_context>` prompt → `SpringAiRagLlmClient` (Gemini) → `CitationExtractor` builds verified citations from ChromaDB metadata → persisted to `messages`/`message_citations` tables.
- **Auth:** BCrypt(10) password hash; JJWT HMAC-SHA256 access token (1800s) + opaque 48-byte refresh token, SHA-256 hashed in DB, rotated on refresh; `RateLimitFilter` (Bucket4j) on `/api/v1/auth/**` and `/api/v1/chat/ask`.

## 4. Coding Standards

### Backend (Java 21)
- **Package convention:** `com.project.cyberassistant.<feature>.<layer>` (e.g. `com.project.cyberassistant.rag.service`). All lower-case.
- **Naming:** Classes/interfaces `PascalCase`; methods/variables `camelCase`; constants `UPPER_SNAKE_CASE`; packages lower-case; records for DTOs (confirmed: `AuthResponse`, `ChatRequest`/`ChatResponse` used with accessor syntax `request.conversationId()`).
- **Dependency injection:** Constructor injection with `final` fields only. No `@Autowired` on fields. Controller/service/repository injected via constructors.
- **Stereotypes:** `@Service`, `@Repository`, `@RestController`, `@Component`, `@Configuration`; `@Transactional` on service methods performing writes; `@Async` on ingestion worker.
- **Logging:** SLF4J `private static final Logger log = LoggerFactory.getLogger(X.class);`.
- **Validation:** Jakarta Bean Validation (`jakarta.validation.Valid`, `@RequestBody` DTOs); `GlobalExceptionHandler` converts `MethodArgumentNotValidException` → `VALIDATION_ERROR` with `fieldErrors`.
- **Exceptions:** Extend `AppException` (carries `HttpStatus` + error `code`). Throw domain-specific subclasses (`BadRequestException`, `ResourceNotFoundException`, `ForbiddenOperationException`, `UnauthorizedException`, `ConflictException`, `DuplicateResourceException`, `ExternalServiceException`, `InvalidFileUploadException`). Never leak stack traces — `GlobalExceptionHandler` returns `ApiErrorResponse`.
- **Entities:** `@Entity` + `@Table(name = "snake_case")`, UUID `@Id`, `@Column(name = "snake_case")`, `Instant` timestamps, `@PrePersist`/`@PreUpdate` for `createdAt`/`updatedAt`, `protected` no-arg constructor.
- **Records for DTOs:** public records in `dto/` subpackages matching API request/response shapes.
- **API constants:** `common/constants/ApiPaths.java` (`final` class, private constructor, `public static final String` endpoints like `/api/v1/auth`). Controllers use `@RequestMapping(ApiPaths.X)` + relative `@PostMapping("/ask")`.
- **OpenAPI annotations:** `@Operation(summary = ...)`, `@Tag(name = ...)` on controllers/endpoints.
- **Formatting:** Follow existing file style (4-space indentation, braces on same line, javadoc-style block comments on public services). No formatter config found in the repo — match surrounding files.

### Mobile (TypeScript + React Native)
- **Strict TypeScript:** `tsc --noEmit` (`npm run typecheck`) must pass; `strict: true` in `tsconfig.json`.
- **Naming:** `PascalCase` components/screens (`ChatScreen`, `CyberButton`), `camelCase` functions/variables, `PascalCase` types/interfaces in `types/api.ts`.
- **Modules:** barrel-less named exports; service objects (`export const authService = { async register(...) {...} }`); axios-typed responses `apiClient.post<AuthResponse>(...)`.
- **State/Auth:** `AuthContext` provides `user`, `isLoading`, `isOnboarded`; `tokenStorage` (Expo SecureStore) is the only token persistence — never AsyncStorage or plain state for tokens.
- **HTTP:** Single shared `apiClient` (axios) with `baseURL` from `constants/config.ts`, `Content-Type: application/json`, Bearer interceptor, single-flight 401 refresh-token rotation.
- **Styles:** `StyleSheet.create` with theme colors from `theme/colors.ts`; consistent cybersecurity palette.
- **Tests:** Jest + ts-jest, `testMatch: ["**/__tests__/**/*.test.ts"]`, `describe`/`it`/`expect`, AssertJ-equivalent `expect(...).toBeNull()/not.toBeNull()`.

### Python (rag-evaluation)
- Pinned dependencies in `requirements.txt` (ragas==0.4.4, etc.); do not loosen pins without updating the file.
- `pytest` configuration in `pytest.ini` (`pythonpath = .`, `testpaths = tests`); tests under `tests/test_*.py`.
- CLI entry `python -m src.main`; optional flags `--limit`, `--run-label`.

## 5. Architecture Guidelines

- **Separation of concerns:** Controllers handle HTTP only; services own business logic; repositories own data access; `common/` owns cross-cutting concerns. Do not put business logic in controllers or entities.
- **SOLID:** Depend on interfaces where the project does (`RagLlmClient` interface, `VectorStoreAdapter` interface) so implementations can be swapped/mocked (tests mock `VectorStoreAdapter` and `RagLlmClient` with `@MockitoBean`). Prefer composition over inheritance.
- **Defense in depth (security is a first-class architectural concern in this project):**
  - Stateless sessions (`SessionCreationPolicy.STATELESS`), CSRF disabled (JWT API).
  - RBAC: `@EnableMethodSecurity`, `@PreAuthorize("hasRole('ADMIN')")` on admin endpoints; HTTP rules in `SecurityConfiguration`.
  - BOLA/IDOR: ownership-enforced repository methods (`findByIdAndUserId` / `findByIdAndOwnerUserId` pattern) — always scope data access to the authenticated user.
  - Rate limiting: `RateLimitFilter` (Bucket4j) on auth and chat endpoints; `429` with `Retry-After`.
  - File upload: 15 MB cap, extension + MIME allowlist, `%PDF-` magic-byte validation, path-traversal filename rejection (`..`, `/`, `\`).
  - AI safety: `PromptGuardService` offensive/refusal gate + system-prompt guardrails; `<retrieved_context>` XML isolation against indirect prompt injection; zero-hallucination insufficient-context fallback; defensive cybersecurity ethics only.
- **Transactions:** `@Transactional` on write services; `hibernate.ddl-auto: validate` — schema is owned by Flyway migrations in `db/migration/`; never rely on Hibernate to create/alter tables.
- **Observability:** Actuator `/actuator/health` (details when_authorized); Slf4j logging; structured `ApiErrorResponse`.
- **Feature modules stay cohesive:** do not create cross-package dependencies that leak layer responsibilities (e.g. no repository imports in controllers).

## 6. Development Rules

### Adding a new backend feature
1. Create package `com.project.cyberassistant.<feature>/` with `controller/`, `service/`, `repository/`, `dto/`, `entity/` subpackages as needed.
2. Add endpoint constants to `common/constants/ApiPaths.java` if introducing a new top-level path group.
3. Controller: `@RestController` + `@RequestMapping(ApiPaths.X)`, constructor injection, `@Valid` on request bodies, `@Operation`/`@Tag` docs, return `ResponseEntity`.
4. Service: `@Service`, `@Transactional` for writes, coordinate repositories/adapters.
5. Entity + repository if persistent state is needed; Flyway migration `V<N>__description.sql` in `db/migration/` for schema changes (ddl-auto=validate requires migration to match entities).
6. Register any new `@ConfigurationProperties` in `config/`; they are auto-scanned via `@ConfigurationPropertiesScan`.
7. Add tests: JUnit 5 + MockMvc (`@SpringBootTest`, `@AutoConfigureMockMvc`, `@ActiveProfiles("test")`, `@MockitoBean` for external adapters), AssertJ assertions.
8. Run `mvn -f backend/pom.xml test` and verify the full suite passes.

### Adding a new mobile screen/feature
1. Screen → `src/screens/<feature>/<FeatureScreen.tsx>`; reusable UI → `src/components/`.
2. API calls → add to existing service in `src/services/` (e.g. `authService`, `chatService`) using shared `apiClient`; types → `src/types/api.ts`.
3. Register navigation route in `src/navigation/AppNavigator.tsx` (stack or tab as appropriate).
4. Client-side validation → `src/utils/validation.ts`; add test to `src/__tests__/validation.test.ts`.
5. Run `npm --prefix mobile run typecheck` and `npm --prefix mobile test`.

### General
- Never commit secrets: `.env`, `.env.local`, `.env.*.local` are gitignored; copy from `*.env.example` and fill real values locally.
- Backend `application.yml` defaults reference environment variables; do not hardcode credentials.
- Environment-specific values (CORS origins, CORS, URLs) come from env; defaults are localhost/emulator-oriented.
- Do not modify existing source files unless implementing an assigned change; do not refactor for the sake of it.
- Keep diffs small and feature-scoped; update documentation in `docs/` only when behavior/contracts change.

## 7. Testing Guidelines

### Backend (`mvn -f backend/pom.xml test`)
- **Framework:** JUnit 5 (junit-jupiter), AssertJ (`org.assertj.core.api.Assertions.assertThat`), Mockito (`org.mockito.Mockito`), MockMvc, Spring Boot Test.
- **Test location:** `backend/src/test/java/com/project/cyberassistant/<area>/<Name>Test.java`, mirroring main package structure.
- **Naming:** `*Test` suffix; package-private `class XTest` is acceptable (existing convention: `class RagEvaluationBenchmarkTest`, `class ApiSecurityAndChatIntegrationTest`).
- **Annotations:** `@SpringBootTest`, `@AutoConfigureMockMvc`, `@ActiveProfiles("test")`, `@MockitoBean` for `VectorStoreAdapter`/`RagLlmClient` (external adapters mocked; real Spring context otherwise), H2 is the test DB (Flyway migrations still run against it via `ddl-auto: validate`).
- **Existing test classes:**
  - `CyberAssistantPhase5PersistenceTest` — Flyway schema + Hibernate `validate` + cascade persistence.
  - `DocumentLoadersAndChunkerTest` — real parsing of all 6 corpus formats, chunker metadata, malicious upload rejection.
  - `RagPipelineUnitTest` — citation dedup, prompt-injection sanitization, insufficient-context fallback, EN/FR refusal, pronoun contextualization.
  - `ApiSecurityAndChatIntegrationTest` — end-to-end MockMvc: 401/403 RBAC, 409 duplicate email, refresh rotation & replay, RAG persistence, feedback, BOLA/IDOR isolation, admin stats.
  - `RagEvaluationBenchmarkTest` — offline 21-query evaluation over all 31 real corpus documents (in-memory TF-IDF index), asserts Recall@5 ≥ 0.85, citation validity 1.0, out-of-scope 1.0, safety refusal 1.0.
- **Assertions:** `assertThat(...)`; use `jsonPath` + `status()` for MockMvc HTTP assertions.
- **Do not** call real Google Gemini or ChromaDB in unit/integration tests; mock adapters (`@MockitoBean`) or use the in-memory TF-IDF store pattern from `RagEvaluationBenchmarkTest`.

### Mobile (`npm --prefix mobile test`)
- **Framework:** Jest 29 + ts-jest; `testMatch: ["**/__tests__/**/*.test.ts"]`; `testEnvironment: node`.
- **Location:** `mobile/src/__tests__/`; existing: `validation.test.ts`.
- **Style:** `describe(...)`, `it(...)`, `expect(...)`. Validate both invalid (expect not null) and valid (expect null) cases.
- Run typecheck first: `npm --prefix mobile run typecheck` (`tsc --noEmit`, strict).

### rag-evaluation (`cd rag-evaluation && pytest -v`)
- Requires running Docker stack (`cyber-postgres`, `cyber-chroma`, `cyber-backend`) and indexed corpus.
- `pytest -v` runs unit tests; `python -m src.main` runs the full 36-case RAGAS evaluation against the live backend.
- Do not re-implement RAG logic in Python; the module is an evaluation client only.

## 8. Security Guidelines

- **Secrets:** Never commit `.env`, `.env.local`, `backend/.env`, mobile `.env`, or `rag-evaluation/.env`. Generate `JWT_SECRET` with `openssl rand -base64 48` (256-bit+). Real values only in local gitignored `.env` files.
- **Authentication:** Stateless JWT Bearer (`Authorization: Bearer <accessToken>`); access token 1800s, refresh token 604800s, SHA-256 hashed refresh tokens with rotation on `/auth/refresh`; replayed refresh tokens are rejected and sessions invalidated.
- **Passwords:** BCrypt cost 10; `password_hash` column, never plaintext.
- **Authorization:** RBAC `ROLE_USER` / `ROLE_ADMIN`; `@PreAuthorize("hasRole('ADMIN')")` for admin endpoints; all other authenticated endpoints require a valid token.
- **BOLA/IDOR:** Scope every data access to the authenticated user (`findByIdAndUserId` / `findByIdAndOwnerUserId`); enforce ownership in services, not just controllers.
- **Rate limiting:** `RateLimitFilter` (Bucket4j) on `/api/v1/auth/**` (15 req/min/IP) and `/api/v1/chat/ask` (25 req/min/client); returns `429` + `Retry-After: 60`.
- **File uploads:** 15 MB max (servlet + `IngestionProperties`); extension allowlist (`.pdf .html .htm .md .txt .json .csv`); MIME allowlist; `%PDF-` magic-byte check for PDFs; reject filenames with `..`, `/`, `\`; max-request-size 16MB.
- **AI safety:** `PromptGuardService` blocks offensive/malicious requests with a safe refusal (no exploitation assistance); `<retrieved_context>` XML isolation in system prompts defends against indirect prompt injection; insufficient-context → refusal rather than hallucination; defensive cybersecurity ethics only.
- **CORS:** Configured origins via `CORS_ALLOWED_ORIGINS` (default localhost/Expo origins); credentials allowed.
- **Error responses:** `GlobalExceptionHandler` returns `ApiErrorResponse` without stack traces or internal details.
- **Mobile:** Tokens only in Expo SecureStore (`tokenStorage`); no keys/API secrets in the mobile app or `.env` (comment in `.env.example`: "NEVER put LLM or database API keys in this file!"); automatic refresh rotation with single-flight in-flight guard.
- **Changes touching security** (auth filters, rate limits, validation, upload handling, prompt guards) must be reviewed against existing patterns in `security/`, `common/exception/`, `document/processor/FileUploadValidator.java`, `rag/prompt/PromptGuardService.java`.

## 9. Build and Execution

All commands run from the repository root (`C:\Users\m\Workspace-vscode-ai-projects\cybersecurity-awareness-assistant`) unless noted. Examples use PowerShell syntax; adapt for your shell.

### One-time setup
1. `Copy-Item .env.example .env` — edit `.env` and set `GEMINI_API_KEY` (https://aistudio.google.com/apikey) and a strong `JWT_SECRET`.
2. Mobile: `cd mobile`, `Copy-Item .env.example .env`, set `EXPO_PUBLIC_API_BASE_URL` (`10.0.2.2:8080` for Android Emulator, `localhost` for iOS Simulator, LAN IP for physical device), then `cd ..`.
3. rag-evaluation: `cd rag-evaluation`, `Copy-Item .env.example .env`, set `EVAL_GEMINI_API_KEY` or leave fallback to root `GEMINI_API_KEY`, then `cd ..`.

### Infrastructure (Docker Compose)
- `docker compose up --build -d` — builds backend image, starts PostgreSQL 16 + ChromaDB 1.0 + backend.
- Verify: `http://localhost:8080/actuator/health` and Swagger UI `http://localhost:8080/swagger-ui.html`.
- Stop: `docker compose down`.

### Backend
- Install/build: `mvn -f backend/pom.xml -o package -DskipTests` (offline `-o` once dependencies are cached).
- Run tests: `mvn -f backend/pom.xml test`.
- Run locally (outside Docker): ensure PostgreSQL + ChromaDB are running, then `mvn -f backend/pom.xml spring-boot:run` with `.env` loaded.

### Mobile
- `cd mobile && npm install && npx expo start` (android: `npx expo start --android`; ios: `npx expo start --ios`; web: `npx expo start --web`).
- Type check: `npm --prefix mobile run typecheck`.
- Tests: `npm --prefix mobile test`.

### rag-evaluation
- `cd rag-evaluation && python -m venv .venv && .\.venv\Scripts\Activate.ps1` (Windows) — execution policy may need `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass`.
- `pip install --upgrade pip && pip install -r requirements.txt`.
- Unit tests: `pytest -v`.
- Full evaluation: `python -m src.main` (requires live backend stack + indexed corpus). Outputs to `results/`.

### Seeded admin account (dev)
- `POST /api/v1/auth/login` with `ADMIN_SEED_EMAIL`/`ADMIN_SEED_PASSWORD` from `.env` (defaults: `admin@cyberassistant.local` / `ChangeMe!Admin2026`) when `ADMIN_SEED_ENABLED=true`.
- Trigger ingestion: `POST /api/v1/admin/documents/ingest` or mobile Admin Console "Run Idempotent Corpus Ingestion".

## 10. Important Restrictions

- **Do not modify existing source files** unless implementing an assigned change. Do not refactor or restructure the application.
- **Do not create unnecessary documentation files.** `AGENTS.md` is the only new documentation artifact to add at root.
- **Never commit secrets:** `.env` files are gitignored; real `GEMINI_API_KEY`, `JWT_SECRET`, DB passwords belong only in local ignored `.env` files.
- **Schema is Flyway-owned:** `spring.jpa.hibernate.ddl-auto=validate`. Do not rely on Hibernate auto-DDL; schema changes require a `V<N>__description.sql` migration in `backend/src/main/resources/db/migration/` that matches entities.
- **Do not call real external AI/vector services in tests:** mock `VectorStoreAdapter` and `RagLlmClient` (as existing tests do) or use the in-memory TF-IDF harness pattern.
- **TypeScript must remain strict:** `npm --prefix mobile run typecheck` must pass (`tsc --noEmit`).
- **Python pins are fixed:** do not loosen `requirements.txt` versions without editing the file deliberately.
- **Do not hardcode credentials or API keys** in source; all configuration is externalized via environment variables / `@ConfigurationProperties`.
- **No offensive cybersecurity functionality:** the assistant is defensive/educational only; `PromptGuardService` refuses exploitation requests — do not add capabilities that violate this.
- **`node_modules/`, `backend/target/`, `*.jar`, `.venv/`, `__pycache__/`, `build/` outputs are gitignored** — never add them to version control.

### Needs confirmation (not assumed)
- Whether DTOs besides `AuthResponse` are Java records or classes — convention appears to be records; verify per file before converting.
- Whether a code formatter (spotless/google-java-format) is enforced — none found in `pom.xml`; match existing formatting manually.
- The rag-evaluation README references `http://localhost:8095/actuator/health` while `docker-compose.yml` maps backend to 8080 — confirm the intended backend port for evaluation runs before documenting commands.

---

## Summary

This `AGENTS.md` covers the CyberGuard AI RAG assistant: a Java 21 / Spring Boot 3.5 + Spring AI 1.1 backend with ChromaDB + PostgreSQL + Google Gemini, a React Native/Expo/TypeScript mobile app, a 31-document bilingual corpus, Docker Compose deployment, and a Python RAGAS evaluation harness. It documents the technology stack, feature-modular backend architecture (`com.project.cyberassistant.<feature>.<layer>`), mobile `src/` layout, coding conventions (constructor injection, records for DTOs, strict TypeScript, SLF4J, `ApiErrorResponse`), architecture guidelines (SOLID, defense-in-depth security patterns actually implemented), development workflows for adding features, testing rules per stack (JUnit 5/MockMvc, Jest/ts-jest, pytest/RAGAS), security rules (secrets, BCrypt, JWT rotation, RBAC, BOLA/IDOR, upload hardening, prompt-injection defense), exact build/test/run commands, and project-specific restrictions. Two items are flagged as needing confirmation (DTO record convention detail and backend port discrepancy between docs and compose).