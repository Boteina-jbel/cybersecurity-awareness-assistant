# Phase 3 — UML Design & Behavioral Modeling

**Project:** AI-Powered Cybersecurity Knowledge & Awareness Assistant  
**Phase:** Phase 3 — UML Design (Use Case, Class & Sequence Diagrams)  
**Version:** 1.0.0  
**Date:** 2026-12-07  

> **Note:** The Entity Relationship Diagram (ERD) and complete SQL/ChromaDB schemas are designed in **Phase 4 (Database Design & API Contracts)** and align 1:1 with the entities and controllers modeled below.

---

## 1. UML Use Case Diagram

```mermaid
flowchart LR
    Guest["Actor: Guest User"]
    User["Actor: Authenticated User\n(ROLE_USER)"]
    Admin["Actor: Administrator\n(ROLE_ADMIN)"]

    Admin -->|inherits| User

    subgraph System["AI-Powered Cybersecurity Knowledge & Awareness Assistant"]
        UC_Reg(["Register Account"])
        UC_Login(["Login"])
        UC_Logout(["Logout"])
        UC_AuthCheck(["Verify JWT Authentication"])

        UC_Ask(["Ask Cybersecurity Question"])
        UC_ViewAns(["View AI Grounded Response"])
        UC_Cite(["Consult Cited Sources"])
        UC_CreateConv(["Create Conversation"])
        UC_History(["View Conversation History"])
        UC_DelConv(["Delete Conversation"])
        UC_Explore(["Explore Knowledge Categories"])
        UC_Feedback(["Submit Answer Feedback"])
        UC_Prefs(["Manage Profile & Language"])

        UC_Upload(["Upload / Manage Documents"])
        UC_Ingest(["Trigger Document Ingestion"])
        UC_Status(["Monitor Ingestion Status"])
        UC_DelDoc(["Delete Document & Vectors"])
        UC_Users(["Manage Application Users"])
    end

    Guest --- UC_Reg
    Guest --- UC_Login

    User --- UC_Logout
    User --- UC_Ask
    User --- UC_History
    User --- UC_Explore
    User --- UC_Prefs

    Admin --- UC_Upload
    Admin --- UC_Ingest
    Admin --- UC_Status
    Admin --- UC_DelDoc
    Admin --- UC_Users

    UC_Ask -. "<<include>>" .-> UC_AuthCheck
    UC_Ask -. "<<include>>" .-> UC_ViewAns
    UC_CreateConv -. "<<extend>>\n(new chat)" .-> UC_Ask
    UC_Cite -. "<<extend>>\n(when sources returned)" .-> UC_ViewAns
    UC_Feedback -. "<<extend>>" .-> UC_ViewAns
    UC_DelConv -. "<<extend>>" .-> UC_History
    UC_Upload -. "<<include>>" .-> UC_AuthCheck
    UC_Ingest -. "<<include>>" .-> UC_AuthCheck
    UC_Status -. "<<extend>>" .-> UC_Ingest
```

### Use Case Diagram Explanation
- **Purpose:** Defines functional scope from the perspective of external actors without exposing internal implementation details.
- **Actors & Generalization:**
  - `Guest User` can only register or authenticate.
  - `Authenticated User (ROLE_USER)` interacts with the RAG assistant, explores cybersecurity topics, manages personal conversations, and submits feedback.
  - `Administrator (ROLE_ADMIN)` generalizes `Authenticated User` (inherits all user capabilities) and adds knowledge-base governance and user administration.
- **UML Relationships:**
  - `<<include>>` marks mandatory shared behavior: asking a question *always* includes JWT verification and returning an AI response.
  - `<<extend>>` marks conditional/optional behavior: consulting citations extends viewing an AI response (only when retrieved chunks exist); creating a new conversation extends asking a question when no `conversationId` is supplied; submitting feedback extends viewing a response; deleting a conversation extends viewing history.

---

## 2. Backend Class Diagrams

For clarity and academic presentation readability, the backend class architecture is presented in two cohesive diagrams that mirror our exact Spring Boot package structure (`com.project.cyberassistant.*`).

### 2.1 Class Diagram A — Domain Entities & Enumerations

```mermaid
classDiagram
    class Role {
        <<enumeration>>
        ROLE_USER
        ROLE_ADMIN
    }

    class MessageRole {
        <<enumeration>>
        USER
        ASSISTANT
    }

    class FeedbackRating {
        <<enumeration>>
        HELPFUL
        NOT_HELPFUL
    }

    class DocumentCategory {
        <<enumeration>>
        PHISHING_SOCIAL_ENGINEERING
        PASSWORDS_AUTHENTICATION
        MALWARE_RANSOMWARE
        WEB_APPLICATION_SECURITY
        NETWORK_DATA_SECURITY
        CYBERSECURITY_AWARENESS_BEST_PRACTICES
    }

    class DocumentFormat {
        <<enumeration>>
        PDF
        HTML
        MARKDOWN
        TXT
        JSON
        CSV
    }

    class IngestionStatus {
        <<enumeration>>
        PENDING
        PROCESSING
        INDEXED
        FAILED
    }

    class JobStatus {
        <<enumeration>>
        QUEUED
        RUNNING
        COMPLETED
        COMPLETED_WITH_ERRORS
        FAILED
    }

    class User {
        -UUID id
        -String fullName
        -String email
        -String passwordHash
        -Role role
        -String preferredLanguage
        -boolean enabled
        -Instant createdAt
        -Instant updatedAt
    }

    class RefreshToken {
        -UUID id
        -String tokenHash
        -Instant expiresAt
        -boolean revoked
        -Instant createdAt
    }

    class Conversation {
        -UUID id
        -String title
        -String language
        -Instant createdAt
        -Instant updatedAt
    }

    class Message {
        -UUID id
        -MessageRole role
        -String content
        -boolean grounded
        -String modelUsed
        -Instant createdAt
    }

    class MessageCitation {
        -UUID id
        -String documentId
        -String title
        -String organization
        -String originalUrl
        -String pageOrSection
        -double relevanceScore
    }

    class Feedback {
        -UUID id
        -FeedbackRating rating
        -String comment
        -Instant createdAt
    }

    class KnowledgeDocument {
        -UUID id
        -String documentCode
        -String title
        -String organization
        -DocumentCategory category
        -DocumentFormat format
        -String language
        -String originalUrl
        -String localPath
        -String publicationDate
        -String license
        -String sha256Hash
        -long fileSizeBytes
        -int chunkCount
        -String embeddingModel
        -IngestionStatus status
        -String errorMessage
        -Instant ingestedAt
        -Instant createdAt
    }

    class IngestionJob {
        -UUID id
        -JobStatus status
        -int totalFiles
        -int processedFiles
        -int skippedFiles
        -int failedFiles
        -boolean forceReindex
        -String triggeredBy
        -String summaryMessage
        -Instant startedAt
        -Instant finishedAt
    }

    User "1" --> "0..*" RefreshToken : owns
    User "1" --> "0..*" Conversation : owns
    User "1" --> "0..*" Feedback : submits
    Conversation "1" *-- "0..*" Message : contains
    Message "1" *-- "0..*" MessageCitation : cites
    Message "1" --> "0..1" Feedback : receives
    User --> Role
    Message --> MessageRole
    Feedback --> FeedbackRating
    KnowledgeDocument --> DocumentCategory
    KnowledgeDocument --> DocumentFormat
    KnowledgeDocument --> IngestionStatus
    IngestionJob --> JobStatus
```

#### Domain Class Diagram Explanation
- **Purpose:** Models the persistent domain entities stored in PostgreSQL via Spring Data JPA.
- **Design Decisions:**
  - **No business logic inside entities:** Entities hold state and relational invariants only, honoring SRP.
  - **Composition (`*--`)** between `Conversation → Message` and `Message → MessageCitation`: deleting a conversation cascades to its messages and citations cleanly.
  - **Hashed Refresh Tokens:** `RefreshToken` stores `tokenHash` (SHA-256), never raw plaintext tokens, preventing token theft if the database is compromised.
  - **Ingestion Provenance (`KnowledgeDocument`):** Stores `sha256Hash`, `embeddingModel`, and `chunkCount` to guarantee idempotent re-ingestion and clean reindexing.

---

### 2.2 Class Diagram B — Controllers, Services, RAG Pipeline, Ingestion & Security

```mermaid
classDiagram
    class AuthController {
        +register(RegisterRequest) ResponseEntity~AuthResponse~
        +login(LoginRequest) ResponseEntity~AuthResponse~
        +refresh(RefreshTokenRequest) ResponseEntity~AuthResponse~
        +logout(LogoutRequest) ResponseEntity~Void~
    }

    class ChatController {
        +ask(ChatRequest, Principal) ResponseEntity~ChatResponse~
    }

    class ConversationController {
        +list(Principal, Pageable) ResponseEntity~Page~ConversationSummaryDto~~
        +getMessages(UUID, Principal) ResponseEntity~List~MessageDto~~
        +delete(UUID, Principal) ResponseEntity~Void~
    }

    class FeedbackController {
        +submit(FeedbackRequest, Principal) ResponseEntity~FeedbackResponse~
    }

    class AdminDocumentController {
        +listDocuments(Pageable) ResponseEntity~Page~DocumentDto~~
        +uploadDocument(MultipartFile, DocumentUploadMetadata) ResponseEntity~DocumentDto~
        +triggerIngestion(IngestionTriggerRequest) ResponseEntity~IngestionJobDto~
        +getIngestionStatus(UUID) ResponseEntity~IngestionJobDto~
        +deleteDocument(UUID) ResponseEntity~Void~
    }

    class AuthService {
        +register(RegisterRequest) AuthResponse
        +login(LoginRequest) AuthResponse
        +refresh(String) AuthResponse
        +logout(String) void
    }

    class JwtTokenProvider {
        +generateAccessToken(User) String
        +generateRefreshToken() String
        +validateToken(String) boolean
        +extractEmail(String) String
    }

    class JwtAuthenticationFilter {
        +doFilterInternal(HttpServletRequest, HttpServletResponse, FilterChain) void
    }

    class ChatOrchestrationService {
        +handleQuestion(UUID userId, ChatRequest) ChatResponse
    }

    class ConversationService {
        +getOrCreateConversation(UUID userId, UUID convId, String firstQ) Conversation
        +getRecentMessages(UUID convId, int limit) List~Message~
        +saveExchange(Conversation, String question, RagResult) Message
        +deleteConversation(UUID userId, UUID convId) void
    }

    class RagService {
        +answerQuestion(RagQuery) RagResult
    }

    class QueryContextualizer {
        +contextualize(String question, List~Message~ history) String
    }

    class PromptGuardService {
        +isOffensiveOrMalicious(String question) boolean
        +sanitizeChunk(String rawChunk) String
    }

    class RetrievalService {
        +retrieveRelevantChunks(String query, RetrievalFilter) List~RetrievedChunk~
    }

    class PromptBuilder {
        +buildSystemPrompt(String language) String
        +buildUserPrompt(String question, List~RetrievedChunk~ chunks, List~Message~ history) String
    }

    class CitationExtractor {
        +extractVerifiedCitations(List~RetrievedChunk~ chunks) List~CitationDto~
    }

    class VectorStoreAdapter {
        <<interface>>
        +upsertChunks(List~Document~ chunks) void
        +similaritySearch(String query, int topK, double threshold, RetrievalFilter) List~RetrievedChunk~
        +deleteByDocumentCode(String documentCode) void
        +clearCollection() void
    }

    class ChromaVectorStoreAdapter {
        -VectorStore springAiChromaStore
        -ChromaApi chromaApi
        +upsertChunks(List~Document~) void
        +similaritySearch(String, int, double, RetrievalFilter) List~RetrievedChunk~
        +deleteByDocumentCode(String) void
        +clearCollection() void
    }

    class DocumentLoader {
        <<interface>>
        +supports(DocumentFormat) boolean
        +load(Path filePath, KnowledgeDocument metadata) List~ExtractedSegment~
    }

    class PdfDocumentLoader
    class HtmlDocumentLoader
    class MarkdownDocumentLoader
    class TxtRfcDocumentLoader
    class JsonKevDocumentLoader
    class CsvAsvsDocumentLoader

    class DocumentLoaderRegistry {
        -List~DocumentLoader~ loaders
        +getLoader(DocumentFormat) DocumentLoader
    }

    class TextNormalizer {
        +normalize(String rawText) String
    }

    class ConfigurableDocumentChunker {
        -int chunkSizeTokens
        -int chunkOverlapTokens
        +chunk(List~ExtractedSegment~, KnowledgeDocument) List~Document~
    }

    class DocumentIngestionService {
        +ingestManifestAsync(boolean forceReindex, String adminEmail) IngestionJob
        +ingestSingleDocument(KnowledgeDocument, Path, boolean force) void
        +deleteDocumentAndVectors(UUID id) void
    }

    AuthController --> AuthService
    AuthService --> JwtTokenProvider
    JwtAuthenticationFilter --> JwtTokenProvider

    ChatController --> ChatOrchestrationService
    ChatOrchestrationService --> ConversationService
    ChatOrchestrationService --> RagService

    RagService --> PromptGuardService
    RagService --> QueryContextualizer
    RagService --> RetrievalService
    RagService --> PromptBuilder
    RagService --> CitationExtractor
    RetrievalService --> VectorStoreAdapter

    VectorStoreAdapter <|.. ChromaVectorStoreAdapter

    AdminDocumentController --> DocumentIngestionService
    DocumentIngestionService --> DocumentLoaderRegistry
    DocumentIngestionService --> TextNormalizer
    DocumentIngestionService --> ConfigurableDocumentChunker
    DocumentIngestionService --> VectorStoreAdapter

    DocumentLoaderRegistry --> DocumentLoader
    DocumentLoader <|.. PdfDocumentLoader
    DocumentLoader <|.. HtmlDocumentLoader
    DocumentLoader <|.. MarkdownDocumentLoader
    DocumentLoader <|.. TxtRfcDocumentLoader
    DocumentLoader <|.. JsonKevDocumentLoader
    DocumentLoader <|.. CsvAsvsDocumentLoader
```

#### Service & RAG Architecture Class Diagram Explanation
- **SOLID Principles Applied:**
  - **Single Responsibility (SRP):** Controllers only validate HTTP payloads and delegate. `RagService` orchestrates RAG steps without parsing files or touching JPA repositories directly; `ChatOrchestrationService` coordinates persistence (`ConversationService`) and AI (`RagService`).
  - **Open/Closed Principle (OCP):** Adding a new document format (e.g., `.docx` or `.xml`) only requires adding a new `DocumentLoader` Spring `@Component`—`DocumentLoaderRegistry` discovers it automatically via constructor injection without modifying existing ingestion code.
  - **Dependency Inversion (DIP):** Both `RetrievalService` and `DocumentIngestionService` depend on our `VectorStoreAdapter` interface rather than low-level Chroma HTTP calls, making unit testing with Mockito trivial and cleanly isolating ChromaDB v2 specifics.

---

## 3. UML Sequence Diagrams (All 8 Core Flows)

### 3.1 Sequence 1 — User Registration

```mermaid
sequenceDiagram
    actor Guest as Mobile App (Guest)
    participant Ctrl as AuthController
    participant Svc as AuthService
    participant Repo as UserRepository
    participant Enc as PasswordEncoder (BCrypt)
    participant Jwt as JwtTokenProvider
    participant PG as PostgreSQL

    Guest->>Ctrl: POST /api/v1/auth/register (fullName, email, password, language)
    Ctrl->>Ctrl: Validate DTO (@Valid, email format, password strength)
    Ctrl->>Svc: register(RegisterRequest)
    Svc->>Repo: existsByEmail(normalizedEmail)
    Repo->>PG: SELECT EXISTS(... WHERE email = ?)
    PG-->>Repo: false

    alt Email already exists
        Svc-->>Ctrl: throw DuplicateResourceException (409 Conflict)
        Ctrl-->>Guest: 409 ApiError ("Email already registered")
    else Email is available
        Svc->>Enc: encode(rawPassword)
        Enc-->>Svc: bcryptHash
        Svc->>Repo: save(User with ROLE_USER)
        Repo->>PG: INSERT INTO users (...)
        PG-->>Repo: Saved User
        Svc->>Jwt: generateAccessToken(user) & generateRefreshToken()
        Svc->>PG: INSERT INTO refresh_tokens (tokenHash, expiresAt)
        Svc-->>Ctrl: AuthResponse (accessToken, refreshToken, userDto)
        Ctrl-->>Guest: 201 Created + AuthResponse
        Guest->>Guest: Save tokens in Expo SecureStore
    end
```

**Explanation:** Ensures server-side validation, case-insensitive email uniqueness, BCrypt password hashing (never plaintext), default least-privilege assignment (`ROLE_USER`), and immediate secure token storage on mobile.

---

### 3.2 Sequence 2 — User Authentication & Token Refresh

```mermaid
sequenceDiagram
    actor User as Mobile App
    participant Ctrl as AuthController
    participant Svc as AuthService
    participant AuthMgr as AuthenticationManager
    participant Jwt as JwtTokenProvider
    participant PG as PostgreSQL

    User->>Ctrl: POST /api/v1/auth/login (email, password)
    Ctrl->>Svc: login(LoginRequest)
    Svc->>AuthMgr: authenticate(email, password)
    AuthMgr->>PG: Load User by email & verify BCrypt hash

    alt Invalid credentials or disabled account
        AuthMgr-->>Svc: throw BadCredentialsException
        Svc-->>Ctrl: 401 Unauthorized (generic error message)
        Ctrl-->>User: 401 ApiError ("Invalid email or password")
    else Authentication succeeds
        AuthMgr-->>Svc: Authenticated User
        Svc->>Jwt: generateAccessToken(user)
        Svc->>Jwt: generateRefreshToken()
        Svc->>PG: INSERT INTO refresh_tokens (sha256Hash, expiresAt)
        Svc-->>Ctrl: AuthResponse (accessToken, refreshToken, expiresIn)
        Ctrl-->>User: 200 OK + AuthResponse
        User->>User: Persist tokens in Expo SecureStore
    end

    Note over User,PG: Later, when Access Token expires (HTTP 401):
    User->>Ctrl: POST /api/v1/auth/refresh (refreshToken)
    Ctrl->>Svc: refresh(refreshToken)
    Svc->>PG: Find non-revoked, non-expired RefreshToken by sha256Hash
    Svc->>PG: Mark old RefreshToken revoked=true (Token Rotation)
    Svc->>Jwt: Issue new accessToken + new refreshToken
    Svc->>PG: INSERT new RefreshToken
    Ctrl-->>User: 200 OK + Rotated AuthResponse
```

**Explanation:** Uses generic error messages on login failure to prevent account enumeration, and implements **refresh-token rotation** (revoking the consumed refresh token on every refresh) to mitigate replay attacks.

---

### 3.3 Sequence 3 — Sending a Cybersecurity Question (High-Level End-to-End)

```mermaid
sequenceDiagram
    actor User as Mobile App (Chat Screen)
    participant Filter as JwtAuthFilter & RateLimiter
    participant Ctrl as ChatController
    participant Orch as ChatOrchestrationService
    participant ConvSvc as ConversationService
    participant RagSvc as RagService
    participant PG as PostgreSQL

    User->>Filter: POST /api/v1/chat/ask (Bearer JWT, question, conversationId?, category?)
    Filter->>Filter: Verify JWT signature & check per-user rate limit
    Filter->>Ctrl: Forward authenticated request
    Ctrl->>Ctrl: Validate ChatRequest (@NotBlank, max 2000 chars)
    Ctrl->>Orch: handleQuestion(userId, request)
    Orch->>ConvSvc: getOrCreateConversation(userId, conversationId, question)
    ConvSvc->>PG: Verify ownership or INSERT new Conversation
    PG-->>ConvSvc: Conversation
    Orch->>ConvSvc: getRecentMessages(conversation.id, limit=6)
    ConvSvc->>PG: SELECT last 6 messages ORDER BY created_at DESC
    PG-->>ConvSvc: Bounded history list
    Orch->>RagSvc: answerQuestion(RagQuery(question, history, category, lang))
    RagSvc-->>Orch: RagResult(answer, citations, grounded, modelUsed)
    Orch->>ConvSvc: saveExchange(conversation, question, ragResult)
    ConvSvc->>PG: INSERT user Message + assistant Message + MessageCitations
    PG-->>ConvSvc: Persisted Assistant Message
    Orch-->>Ctrl: ChatResponse DTO
    Ctrl-->>User: 200 OK (conversationId, messageId, answer, citations, grounded)
    User->>User: Render Markdown answer & interactive Citation Cards
```

**Explanation:** Clearly separates HTTP security/validation (`Filter`/`Ctrl`), conversation persistence orchestration (`ChatOrchestrationService`/`ConversationService`), and AI retrieval/generation (`RagService`).

---

### 3.4 Sequence 4 — RAG Document Retrieval & Answer Generation (Deep Dive)

```mermaid
sequenceDiagram
    actor Mobile as Mobile App
    participant Ctrl as ChatController
    participant Orch as ChatOrchestrationService
    participant Rag as RagService
    participant Guard as PromptGuard & Contextualizer
    participant Emb as EmbeddingModel (gemini-embedding-001)
    participant Chroma as ChromaDB 1.0 (/api/v2)
    participant LLM as ChatModel (gemini-2.5-flash)
    participant PG as PostgreSQL

    Mobile->>Ctrl: POST /api/v1/chat/ask
    Ctrl->>Orch: handleQuestion(userId, request)
    Orch->>PG: Load bounded conversation history (max 6 msgs)
    PG-->>Orch: history
    Orch->>Rag: answerQuestion(question, history, filters)

    Rag->>Guard: isOffensiveOrMalicious(question)
    alt Offensive or Malicious Request
        Guard-->>Rag: true
        Rag-->>Orch: Safe defensive refusal (grounded=false, citations=[])
    else Defensive Educational Request
        Guard->>Guard: Resolve follow-up pronouns using history
        Guard-->>Rag: standaloneQuery
        Rag->>Emb: embed(standaloneQuery)
        Emb-->>Rag: queryVector (768 floats)
        Rag->>Chroma: similaritySearch(queryVector, topK=5, filters)
        Chroma-->>Rag: Candidate chunks + cosine scores + metadata
        Rag->>Rag: Filter chunks where score >= minThreshold (0.65)

        alt No Chunks Pass Threshold (Insufficient Context / Out-of-Scope)
            Rag-->>Orch: Honest fallback response (grounded=false, citations=[])
        else Relevant Chunks Retrieved
            Rag->>Rag: Sanitize chunk text & wrap in <retrieved_context> XML
            Rag->>LLM: System Prompt + Bounded History + Isolated Context + Question
            LLM-->>Rag: Grounded defensive answer (Markdown)
            Rag->>Rag: Extract deduplicated citations from ChromaDB metadata
            Rag-->>Orch: RagResult(answer, verifiedCitations, grounded=true)
        end
    end

    Orch->>PG: Persist User Message, Assistant Message & MessageCitations
    PG-->>Orch: Saved records
    Orch-->>Ctrl: ChatResponse
    Ctrl-->>Mobile: 200 OK (answer + verified clickable citations)
```

**Explanation:** Demonstrates the exact end-to-end RAG contract required by Section 8.3: `Mobile App → REST Controller → Application Service → RAG Service → Embedding Model → ChromaDB → LLM → PostgreSQL → Mobile App`, highlighting all three quality/safety branches (malicious refusal, insufficient-context fallback, and grounded cited generation).

---

### 3.5 Sequence 5 — Viewing & Managing Conversation History

```mermaid
sequenceDiagram
    actor User as Mobile App (History Screen)
    participant Ctrl as ConversationController
    participant Svc as ConversationService
    participant Repo as ConversationRepository
    participant PG as PostgreSQL

    User->>Ctrl: GET /api/v1/conversations?search=phishing&page=0&size=20
    Ctrl->>Svc: listUserConversations(userId, search, pageable)
    Svc->>Repo: findByUserIdAndTitleContainingIgnoreCase(userId, search, pageable)
    Repo->>PG: SELECT ... WHERE user_id = ? ORDER BY updated_at DESC
    PG-->>Repo: Page of Conversations
    Ctrl-->>User: 200 OK (Paginated ConversationSummaryDto list)

    User->>Ctrl: GET /api/v1/conversations/{id}/messages
    Ctrl->>Svc: getConversationMessages(userId, id)
    Svc->>PG: Verify conversation.user_id == userId (IDOR protection)
    PG-->>Svc: Ordered Messages + Citations
    Ctrl-->>User: 200 OK (List of MessageDto with citations)

    User->>Ctrl: DELETE /api/v1/conversations/{id}
    Ctrl->>Svc: deleteConversation(userId, id)
    Svc->>PG: Verify ownership & DELETE conversation (cascades messages & citations)
    Ctrl-->>User: 204 No Content
```

**Explanation:** Enforces strict ownership validation (`user_id == authenticatedUserId`) on every read/delete call to prevent **Broken Object Level Authorization (BOLA / IDOR)** vulnerabilities (OWASP API1).

---

### 3.6 Sequence 6 — Document Ingestion Pipeline (Idempotent & Asynchronous)

```mermaid
sequenceDiagram
    actor Admin as Mobile Admin / Swagger
    participant Ctrl as AdminDocumentController
    participant JobSvc as DocumentIngestionService
    participant Reg as DocumentLoaderRegistry
    participant Chunker as ConfigurableDocumentChunker
    participant Emb as EmbeddingModel (gemini-embedding-001)
    participant Chroma as ChromaDB 1.0
    participant PG as PostgreSQL

    Admin->>Ctrl: POST /api/v1/admin/documents/ingest (forceReindex=false)
    Ctrl->>Ctrl: Enforce @PreAuthorize("hasRole('ADMIN')")
    Ctrl->>JobSvc: startManifestIngestionAsync(forceReindex, adminEmail)
    JobSvc->>PG: INSERT IngestionJob (status=RUNNING)
    Ctrl-->>Admin: 202 Accepted (jobId, status=RUNNING)

    loop For each document in sources-manifest.json
        JobSvc->>JobSvc: Compute SHA-256 of file on disk
        JobSvc->>PG: Lookup KnowledgeDocument by documentCode
        alt Unchanged SHA-256 & Same EmbeddingModel & !forceReindex
            JobSvc->>JobSvc: Increment skippedFiles (Idempotent skip)
        else New, Modified, or Reindex Requested
            opt Previously Indexed
                JobSvc->>Chroma: deleteByDocumentCode(documentCode)
            end
            JobSvc->>Reg: getLoader(format) -> extract segments
            JobSvc->>JobSvc: Normalize text & verify non-empty
            JobSvc->>Chunker: Split into overlapping chunks + attach metadata
            Chunker-->>JobSvc: List<Document> chunks
            JobSvc->>Emb: Batch embed chunk texts (768 dims)
            Emb-->>JobSvc: Vectors
            JobSvc->>Chroma: Upsert chunks + vectors + metadata
            JobSvc->>PG: Upsert KnowledgeDocument (status=INDEXED, sha256, chunkCount)
        end
    end

    JobSvc->>PG: UPDATE IngestionJob (status=COMPLETED, counts, finishedAt)

    Admin->>Ctrl: GET /api/v1/admin/ingestion/status/{jobId}
    Ctrl->>PG: SELECT IngestionJob by id
    Ctrl-->>Admin: 200 OK (IngestionJobDto with progress & counts)
```

**Explanation:** Ingestion runs asynchronously (`202 Accepted`) so large PDFs (like the 7.56 MB ENISA report) never trigger HTTP client timeouts, while `GET /status/{jobId}` provides live progress observability.

---

### 3.7 Sequence 7 — Administrator Document Management (Upload & Delete)

```mermaid
sequenceDiagram
    actor Admin as Mobile Admin Panel
    participant Ctrl as AdminDocumentController
    participant Val as FileUploadValidator
    participant Svc as DocumentIngestionService
    participant FS as Local Storage Volume
    participant Chroma as ChromaDB 1.0
    participant PG as PostgreSQL

    Note over Admin,PG: Flow A — Secure Document Upload & Immediate Indexing
    Admin->>Ctrl: POST /api/v1/admin/documents/upload (multipart file + metadata)
    Ctrl->>Val: Validate size (<=15MB), extension, MIME & magic bytes, filename sanitization
    alt Invalid file type, oversized, or path traversal detected
        Val-->>Ctrl: throw InvalidFileUploadException (400 Bad Request)
        Ctrl-->>Admin: 400 ApiError
    else Valid file
        Svc->>FS: Save under safe UUID filename inside category directory
        Svc->>PG: Save KnowledgeDocument (status=PROCESSING, sha256)
        Svc->>Chroma: Extract -> Normalize -> Chunk -> Embed -> Upsert
        Svc->>PG: Update KnowledgeDocument (status=INDEXED, chunkCount)
        Ctrl-->>Admin: 201 Created (DocumentDto)
    end

    Note over Admin,PG: Flow B — Synchronized Document Deletion
    Admin->>Ctrl: DELETE /api/v1/admin/documents/{id}
    Ctrl->>Svc: deleteDocumentAndVectors(id)
    Svc->>PG: Find KnowledgeDocument by id (or 404)
    Svc->>Chroma: Delete all vector chunks matching documentCode
    Svc->>PG: DELETE FROM knowledge_documents WHERE id = ?
    Svc->>FS: Delete uploaded file (if admin-uploaded)
    Ctrl-->>Admin: 204 No Content
```

**Explanation:** Demonstrates defense-in-depth upload validation (OWASP Input Validation Cheat Sheet) and guarantees **cross-database consistency** by deleting vectors from ChromaDB *before* committing the PostgreSQL deletion so no orphan vectors ever appear in search results.

---

### 3.8 Sequence 8 — Feedback Submission

```mermaid
sequenceDiagram
    actor User as Mobile App (Chat Screen)
    participant Ctrl as FeedbackController
    participant Svc as FeedbackService
    participant MsgRepo as MessageRepository
    participant FbRepo as FeedbackRepository
    participant PG as PostgreSQL

    User->>Ctrl: POST /api/v1/feedback (messageId, rating=HELPFUL|NOT_HELPFUL, comment?)
    Ctrl->>Ctrl: Validate FeedbackRequest (@NotNull, max comment 500 chars)
    Ctrl->>Svc: submitFeedback(userId, request)
    Svc->>MsgRepo: findByIdAndConversationUserId(messageId, userId)
    MsgRepo->>PG: SELECT message JOIN conversation WHERE id=? AND user_id=?
    PG-->>MsgRepo: Message (must be role=ASSISTANT)

    alt Message not found, belongs to another user, or is USER message
        Svc-->>Ctrl: throw ResourceNotFoundException / BadRequestException
        Ctrl-->>User: 404 / 400 ApiError
    else Valid assistant message owned by user
        Svc->>FbRepo: Upsert Feedback (1 feedback per user/message)
        FbRepo->>PG: INSERT or UPDATE feedbacks (...)
        PG-->>FbRepo: Saved Feedback
        Svc-->>Ctrl: FeedbackResponse DTO
        Ctrl-->>User: 201 Created / 200 OK (FeedbackResponse)
    end
```

**Explanation:** Validates both message ownership (preventing cross-user tampering) and message role (users rate assistant responses, not their own questions), and uses upsert semantics so changing a thumbs-up to thumbs-down updates cleanly without duplicate rows.
