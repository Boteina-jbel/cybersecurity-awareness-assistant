# Phase 3 — Complete System Architecture

**Project:** AI-Powered Cybersecurity Knowledge & Awareness Assistant  
**Phase:** Phase 3 — System Architecture Design  
**Version:** 1.0.0  
**Date:** 2026-12-07  

---

## 1. Architectural Vision & Design Principles

This system implements a **decoupled, layered, feature-modular client-server architecture** centered around a genuine **Retrieval-Augmented Generation (RAG)** backend in **Java 21 / Spring Boot 3.5 / Spring AI 1.1**.

Key architectural tenets:
1. **Strict Separation of Responsibilities:** The mobile client handles presentation, local validation, and SecureStore token persistence—never AI calls or API secrets. The Spring Boot backend owns security, orchestration, persistence, and RAG.
2. **Polyglot Persistence (PostgreSQL vs. ChromaDB):** Transactional relational state (users, conversations, messages, citations, feedback, ingestion audit metadata) lives in **PostgreSQL 16**. High-dimensional semantic vectors and searchable document chunks live in **ChromaDB 1.0**.
3. **SOLID & Dependency Inversion:** Business services depend on Spring AI abstractions (`ChatClient`, `EmbeddingModel`, `VectorStore`) and custom Java interfaces (`DocumentLoader`, `VectorStoreAdapter`), isolating vendor specifics (`Google Gemini`, `ChromaDB`).
4. **Defense-in-Depth Security:** Stateless JWT authentication, RBAC (`ROLE_USER`, `ROLE_ADMIN`), input validation, rate limiting, safe file uploads, and indirect prompt-injection isolation (`<retrieved_context>`).

---

## 2. Global System Architecture Diagram

This diagram illustrates all 9 major architectural components and their exact communication protocols.

```mermaid
flowchart TB
    subgraph ExternalSources["9. External Cybersecurity Knowledge Sources"]
        S1["CISA / NIST / ENISA"]
        S2["OWASP / CERT-CC / IETF"]
        S3["Cybermalveillance.gouv.fr (FR)"]
    end

    subgraph MobileTier["1. Mobile Frontend (React Native + Expo + TypeScript)"]
        UI["Cybersecurity UI Screens\n(Home, Chat, Knowledge, History, Profile, Admin)"]
        Axios["Axios HTTP Client +\nJWT Interceptor"]
        SecStore["Expo SecureStore\n(Keychain / Keystore)"]
        UI --> Axios
        Axios <--> SecStore
    end

    subgraph BackendTier["2. Backend REST API (Java 21 + Spring Boot 3.5)"]
        SecFilter["Spring Security 6 +\nJWT Filter + Rate Limiter"]
        Controllers["REST Controllers\n(Auth, Chat, Conversations, Feedback, Admin)"]
        AppServices["Application Services\n(Auth, User, Conversation, Feedback)"]

        subgraph RagCore["3. RAG Orchestration (Spring AI 1.1)"]
            Contextualizer["Query Contextualizer\n(Bounded History Window)"]
            Retriever["Retrieval Service\n(Top-K + Threshold + Metadata Filter)"]
            PromptEng["Prompt Builder +\nPrompt-Injection Guard"]
            CiteExt["Citation Extractor"]
        end

        subgraph IngestionCore["8. Document Ingestion Pipeline"]
            Loaders["Multi-Format Loaders\n(PDF, HTML, MD, TXT, JSON, CSV)"]
            Prep["Text Normalizer +\nSHA-256 Deduplicator"]
            Chunker["Configurable Chunker\n(Size & Overlap)"]
        end

        SecFilter --> Controllers
        Controllers --> AppServices
        Controllers --> RagCore
        Controllers --> IngestionCore
    end

    subgraph DataTier["Persistence Layer (Docker Volumes)"]
        PG[("7. PostgreSQL 16\nUsers, Roles, Conversations,\nMessages, Citations, Feedback,\nDocument Ingestion Audit")]
        Chroma[("5. ChromaDB 1.0\nDocument Chunks,\n768-dim Embeddings,\nFilterable Metadata")]
    end

    subgraph AiProviders["External AI Providers (Google Gemini API via HTTPS)"]
        EmbModel["4. Embedding Model\ngemini-embedding-001\n(Multilingual EN/FR, 768 dims)"]
        LLM["6. LLM Provider\ngemini-2.5-flash\n(Grounded Generation)"]
    end

    ExternalSources -. "Phase 1 Verified Corpus\n(31 Files + Manifest)" .-> Loaders
    Axios -- "HTTPS / REST JSON\nBearer JWT" --> SecFilter

    AppServices <--> PG
    IngestionCore <--> PG
    Loaders --> Prep --> Chunker
    Chunker -- "Text Batches" --> EmbModel
    EmbModel -- "768-dim Vectors" --> Chroma
    Chunker -- "Chunks + Metadata" --> Chroma

    RagCore <--> PG
    Contextualizer --> Retriever
    Retriever -- "Query Text" --> EmbModel
    EmbModel -- "Query Vector" --> Retriever
    Retriever <-- "Cosine Similarity Search\n(v2 REST API)" --> Chroma
    Retriever --> PromptEng
    PromptEng -- "System Prompt +\nRetrieved Context + Question" --> LLM
    LLM -- "Grounded Answer" --> CiteExt
```

### Component Responsibilities & Design Explanation
- **Purpose:** Gives a bird's-eye view of every runtime tier, external API, and data boundary.
- **Communication Flow:** The mobile app communicates *exclusively* with the Spring Boot REST API over HTTP/HTTPS with a JWT token. The backend mediates every interaction with PostgreSQL, ChromaDB, the Embedding Model, and the LLM.
- **Key Architectural Decision:** Never exposing `GEMINI_API_KEY` or ChromaDB directly to the mobile client prevents API key theft, enforces rate limits, guarantees audit logging, and ensures every answer passes through our prompt-injection guardrails.

---

## 3. Component Diagram (Backend & Mobile Modularity)

```mermaid
flowchart LR
    subgraph MobileApp["Mobile Application (mobile/src/)"]
        MNav["navigation/\n(AuthStack, MainTabs, AdminStack)"]
        MScreens["screens/\n(auth, home, chat, knowledge, history, profile, admin)"]
        MComp["components/\n(CyberCard, MessageBubble, CitationSheet)"]
        MServ["services/\n(apiClient, authService, chatService, adminService)"]
        MCtx["contexts/\n(AuthContext, ThemeContext)"]
        MNav --> MScreens --> MComp
        MScreens --> MCtx
        MScreens --> MServ
    end

    subgraph SpringBackend["Spring Boot Backend (com.project.cyberassistant)"]
        Config["config/\n(AiConfig, ChromaConfig, SecurityConfig, CorsConfig)"]
        Common["common/\n(GlobalExceptionHandler, ApiError, RateLimitFilter)"]
        Security["security/\n(JwtTokenProvider, JwtAuthFilter, UserDetailsService)"]
        UserMod["user/\n(Controller, Service, Repository, Entity, DTO)"]
        ConvMod["conversation/\n(Controller, Service, Repository, Entity, DTO)"]
        ChatMod["chat/\n(ChatController, ChatOrchestrationService, DTO)"]
        RagMod["rag/\n(RagService, RetrievalService, PromptBuilder, CitationExtractor)"]
        DocMod["document/\n(Loaders, Normalizer, Chunker, IngestionService, ChromaAdapter)"]
        FeedMod["feedback/\n(Controller, Service, Repository, Entity)"]
        AdminMod["admin/\n(AdminDocumentController, AdminUserController, IngestionJobService)"]

        Security --> UserMod
        ChatMod --> ConvMod
        ChatMod --> RagMod
        RagMod --> DocMod
        AdminMod --> DocMod
        AdminMod --> UserMod
        FeedMod --> ConvMod
    end

    MServ -- "REST API /api/v1/**" --> Security
```

### Explanation
- **Purpose:** Shows how both the React Native client and Spring Boot server are organized by **business capability (feature-based modularity)** rather than flat technical buckets, while still preserving clean internal layering (`Controller → Service → Repository`).
- **SOLID Compliance:** Each module has a single reason to change (SRP); `ChatMod` coordinates conversation persistence and `RagMod` without leaking vector logic into controllers; `DocMod` encapsulates all 6 file readers behind a `DocumentLoader` strategy interface (OCP).

---

## 4. Deployment Diagram (Docker Compose & Mobile Networking)

```mermaid
flowchart TB
    subgraph ClientDevices["Client Tier"]
        Emu["Android Emulator\n(Reaches host via 10.0.2.2:8080)"]
        Phys["Physical Smartphone\n(Expo Go via Host LAN IP:8080)"]
    end

    subgraph DockerHost["Docker Host (docker-compose.yml / Network: cyber-net)"]
        subgraph BackendC["Container: cyber-backend\n(Eclipse Temurin JRE 21)"]
            BootApp["Spring Boot 3.5 + Spring AI 1.1\nPort 8080 (Exposed)"]
        end

        subgraph PostgresC["Container: cyber-postgres\n(postgres:16-alpine)"]
            PgDB[("PostgreSQL 16\nPort 5432")]
        end

        subgraph ChromaC["Container: cyber-chroma\n(chromadb/chroma:1.0.x)"]
            ChromaDB[("ChromaDB Server\nPort 8000 /api/v2")]
        end

        VolPG[("Named Volume:\npostgres_data")]
        VolChroma[("Named Volume:\nchroma_data")]
        VolCorpus[("Bind Mount (RO):\n./cybersecurity-knowledge-base")]

        BootApp -- "JDBC postgres:5432" --> PgDB
        BootApp -- "HTTP chroma:8000/api/v2" --> ChromaDB
        BootApp -- "Read Corpus" --> VolCorpus
        PgDB --- VolPG
        ChromaDB --- VolChroma
    end

    subgraph CloudAI["External Cloud API (HTTPS / TLS 1.3)"]
        GeminiCloud["Google Gemini API\ngemini-2.5-flash &\ngemini-embedding-001"]
    end

    Emu -- "HTTP :8080" --> BootApp
    Phys -- "HTTP :8080" --> BootApp
    BootApp -- "HTTPS + GEMINI_API_KEY\n(via env var)" --> GeminiCloud
```

### Explanation
- **Purpose:** Clarifies container isolation, persistent volumes, service discovery (`postgres`, `chroma` on internal Docker bridge `cyber-net`), and the crucial difference between Docker `localhost`, host `localhost`, Android emulator `10.0.2.2`, and physical device LAN IP.
- **Security Decision:** Only the backend port (`8080`) needs host exposure for mobile clients in production; PostgreSQL (`5432`) and ChromaDB (`8000`) communicate over the private Docker network (optionally mapped locally only during development). Secrets are injected at runtime via `.env`, never baked into the Docker image.

---

## 5. Data Flow Diagram (DFD — Separation of Relational vs. Vector Data)

```mermaid
flowchart LR
    User(["Authenticated User"])
    Admin(["Administrator"])

    P1["1.0 Auth & Access Control"]
    P2["2.0 Document Ingestion Engine"]
    P3["3.0 RAG Query & Grounding Engine"]
    P4["4.0 Conversation & Feedback Manager"]

    D1[("D1: PostgreSQL\nUsers, Conversations,\nMessages, Citations,\nFeedback, Doc Metadata")]
    D2[("D2: ChromaDB\nText Chunks,\n768-dim Vectors,\nSource Metadata")]
    D3["D3: Gemini API\nEmbeddings + LLM"]

    User -- "Credentials / Refresh" --> P1
    P1 <--> D1
    P1 -- "JWT Access + Refresh" --> User

    Admin -- "Upload Doc / Trigger Ingest" --> P2
    P2 -- "Check SHA-256 & Save Audit" --> D1
    P2 -- "Text Chunks" --> D3
    D3 -- "Embedding Vectors" --> P2
    P2 -- "Upsert Chunks + Vectors" --> D2

    User -- "Question + ConvID + Filters" --> P3
    P3 -- "Load Bounded History" --> D1
    P3 -- "Embed Query & Generate Answer" --> D3
    P3 <-- "Top-K Similar Chunks" --> D2
    P3 -- "Persist Q&A + Citations" --> P4
    P4 <--> D1
    P3 -- "Grounded Answer + Sources" --> User
    User -- "Feedback Rating" --> P4
```

### Explanation
- **Purpose:** Traces how data crosses trust boundaries and confirms zero mixing between relational entities (`D1`) and semantic vector embeddings (`D2`).
- **Key Observation:** Notice that `P2` writes document provenance metadata (`SHA-256`, chunk count, ingestion status) to `D1` *and* chunk vectors to `D2` using the same logical `documentId` key, keeping both databases synchronized on updates and deletions.

---

## 6. RAG Document Ingestion Flow Diagram

```mermaid
flowchart TD
    Start(["Admin Triggers Ingestion\n(Startup-safe, On-Demand)"]) --> Scan["Load sources-manifest.json\nor Uploaded File Metadata"]
    Scan --> Hash["Compute SHA-256 Checksum\n& Validate File Integrity"]
    Hash --> CheckPG{"Exists in PostgreSQL\nwith SAME SHA-256\nand SAME Embedding Model?"}

    CheckPG -- "Yes (Unchanged)" --> Skip["Skip Document\n(Idempotent No-Op)"]
    CheckPG -- "No (New or Updated)" --> CleanOld{"Previously Ingested\n(Updated or Reindex)?"}

    CleanOld -- "Yes" --> DelChroma["Delete Old Chunks by\ndocumentId in ChromaDB"]
    CleanOld -- "No" --> RouteLoader
    DelChroma --> RouteLoader["Select Format Loader via Registry\n(PDF | HTML | MD | TXT | JSON | CSV)"]

    RouteLoader --> Extract["Extract Raw Text +\nStructural Metadata (page/section)"]
    Extract --> EmptyCheck{"Non-Empty Text\nExtracted?"}
    EmptyCheck -- "No" --> MarkFailed["Mark FAILED in PostgreSQL\nLog Extraction Error"]
    EmptyCheck -- "Yes" --> Normalize["Normalize Whitespace,\nStrip Boilerplate & Control Chars"]

    Normalize --> Chunk["Split into Configurable Chunks\n(chunkSize=600 tokens, overlap=100)"]
    Chunk --> Enrich["Attach Metadata to Each Chunk\n(docId, title, org, url, category,\nlang, pubDate, pageOrSection, sha256)"]
    Enrich --> Embed["Generate 768-dim Embeddings\n(gemini-embedding-001 in batches)"]
    Embed --> Upsert["Upsert Chunks + Vectors + Metadata\ninto ChromaDB Collection"]
    Upsert --> AuditPG["Save Status=INDEXED, chunkCount,\nembeddingModel in PostgreSQL"]
    AuditPG --> Done(["Update Async IngestionJob Progress"])
    Skip --> Done
    MarkFailed --> Done
```

### Explanation
- **Purpose:** Documents the exact lifecycle of every document from raw file to searchable ChromaDB vectors.
- **Design Decision (Idempotency):** The backend never blindly re-ingests all 31 files on every application restart. SHA-256 + `embeddingModel` checking guarantees zero duplicate vectors while automatically detecting modified files or embedding model upgrades.

---

## 7. RAG Question-Answering Pipeline Flow Diagram (14-Step Process)

```mermaid
flowchart TD
    S1["1. Receive POST /api/v1/chat/ask\nfrom Mobile App"] --> S2["2. Validate Request DTO,\nJWT Auth & Rate Limit"]
    S2 --> GuardIn{"Offensive / Malicious\nIntent Detected?"}
    GuardIn -- "Yes" --> SafeRefusal["Return Defensive Refusal\n(Educational Safe Alternative)"]

    GuardIn -- "No" --> S3["3. Load Bounded Conversation\nHistory (Last 6 Messages)\n& Resolve Follow-up Pronouns"]
    S3 --> S4["4. Generate Query Embedding\n(gemini-embedding-001, 768 dims)"]
    S4 --> S5["5. Search ChromaDB Collection\n(Cosine Similarity)"]
    S5 --> S6["6-7. Retrieve Top-K Chunks (K=5)\nwith Optional Metadata Filters\n(category / language)"]
    S6 --> S8{"8. Any Chunks Above\nMin Similarity Threshold\n(e.g. >= 0.65)?"}

    S8 -- "No (Out-of-Scope or\nInsufficient Context)" --> Fallback["Return Transparent Insufficient-Context\nFallback (Zero Fabricated Citations)"]

    S8 -- "Yes" --> S9["9. Build Augmented Prompt\n(System Guardrails + Bounded History +\nXML-Isolated Retrieved Chunks)"]
    S9 --> S10["10. Invoke LLM (gemini-2.5-flash)\nwith Low Temperature (0.2)"]
    S10 --> S11["11. Receive Grounded,\nEducational Defensive Answer"]
    S11 --> S12["12. Extract & Deduplicate\nVerified Citations from\nRetrieved Chunk Metadata"]
    S12 --> S13["13. Persist User Message,\nAssistant Answer & Citations\nin PostgreSQL"]
    S13 --> S14["14. Return ChatResponse DTO\n(answer, citations, conversationId)\nto Mobile App"]

    SafeRefusal --> S13
    Fallback --> S13
```

### Explanation
- **Purpose:** Maps directly to the 14 steps in Section 6 of the specification, explicitly illustrating our three safety gates: (1) offensive-intent guard, (2) minimum similarity threshold check preventing hallucination on out-of-scope questions, and (3) XML-isolated `<retrieved_context>` preventing indirect prompt injection from document text.
- **Citation Integrity Decision:** Source citations are extracted programmatically from the verified **ChromaDB chunk metadata** returned in Step 6 — never parsed blindly from LLM-invented URLs — guaranteeing 100% authentic, clickable references.
