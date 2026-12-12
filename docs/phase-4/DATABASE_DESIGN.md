# Phase 4 — Database Design (PostgreSQL & ChromaDB)

**Project:** AI-Powered Cybersecurity Knowledge & Awareness Assistant  
**Phase:** Phase 4 — Relational & Vector Database Architecture  
**Version:** 1.0.0  
**Date:** 2026-12-07  

---

## 1. Why Both PostgreSQL and ChromaDB Are Used (Polyglot Persistence)

A professional RAG system separates **transactional application state** from **semantic vector retrieval**:

| Dimension | PostgreSQL 16 (Relational DB) | ChromaDB 1.0 (Vector DB) |
|---|---|---|
| **Primary Responsibility** | Users, roles, refresh tokens, conversations, messages, saved citations, feedback, document ingestion audit trail & async jobs | Document text chunks, 768-dimensional float embedding vectors, and filterable source metadata |
| **Query Paradigm** | Exact matches, relational `JOIN`s, pagination, filtering, ACID transactions | Approximate Nearest Neighbor (ANN) semantic similarity search via HNSW + **cosine distance** |
| **Schema Model** | Strict normalized relational tables managed by **Flyway** migrations | Flexible vector collection (`cybersecurity_knowledge`) with key-value chunk metadata |
| **Integrity & Consistency** | Foreign keys, `UNIQUE`, `CHECK` constraints, cascading deletes | Linked logically to PostgreSQL via `documentCode` (`PHISH-001`, etc.) and `sha256` |
| **Why Not One DB?** | Storing 31 documents' raw embeddings inside plain SQL tables without dedicated vector indexing scales poorly and mixes AI retrieval concerns with core user transactions. | ChromaDB is not an ACID relational database: it does not support relational joins, foreign-key constraints, user authentication integrity, or transactional pagination for chat history. |

---

## 2. PostgreSQL Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    USERS {
        uuid id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar role
        varchar preferred_language
        boolean enabled
        timestamptz created_at
        timestamptz updated_at
    }

    REFRESH_TOKENS {
        uuid id PK
        uuid user_id FK
        varchar token_hash UK
        timestamptz expires_at
        boolean revoked
        timestamptz created_at
    }

    CONVERSATIONS {
        uuid id PK
        uuid user_id FK
        varchar title
        varchar language
        timestamptz created_at
        timestamptz updated_at
    }

    MESSAGES {
        uuid id PK
        uuid conversation_id FK
        varchar role
        text content
        boolean grounded
        varchar model_used
        timestamptz created_at
    }

    MESSAGE_CITATIONS {
        uuid id PK
        uuid message_id FK
        varchar document_code
        varchar title
        varchar organization
        text original_url
        varchar page_or_section
        double_precision relevance_score
    }

    FEEDBACKS {
        uuid id PK
        uuid user_id FK
        uuid message_id FK
        varchar rating
        varchar comment
        timestamptz created_at
        timestamptz updated_at
    }

    KNOWLEDGE_DOCUMENTS {
        uuid id PK
        varchar document_code UK
        varchar title
        varchar organization
        varchar category
        varchar format
        varchar language
        text original_url
        text local_path
        varchar publication_date
        varchar license
        varchar sha256_hash
        bigint file_size_bytes
        int chunk_count
        varchar embedding_model
        int embedding_dimensions
        varchar status
        text error_message
        boolean admin_uploaded
        timestamptz ingested_at
        timestamptz created_at
        timestamptz updated_at
    }

    INGESTION_JOBS {
        uuid id PK
        varchar status
        int total_files
        int processed_files
        int skipped_files
        int failed_files
        boolean force_reindex
        varchar triggered_by
        text summary_message
        timestamptz started_at
        timestamptz finished_at
    }

    USERS ||--o{ REFRESH_TOKENS : "has"
    USERS ||--o{ CONVERSATIONS : "owns"
    USERS ||--o{ FEEDBACKS : "submits"
    CONVERSATIONS ||--o{ MESSAGES : "contains"
    MESSAGES ||--o{ MESSAGE_CITATIONS : "references"
    MESSAGES ||--o| FEEDBACKS : "rated_by"
```

### ERD Explanation
- **Purpose:** Defines every relational table, primary/foreign key, and cardinality stored in PostgreSQL 16.
- **Relationships & Cascade Behavior:**
  - `USERS (1) → (0..*) REFRESH_TOKENS`: Deleting a user cascades and invalidates all their refresh tokens (`ON DELETE CASCADE`).
  - `USERS (1) → (0..*) CONVERSATIONS`: Every conversation belongs strictly to one owner (`user_id`), enabling fast ownership checks to prevent BOLA/IDOR.
  - `CONVERSATIONS (1) → (0..*) MESSAGES`: Deleting a conversation cascades cleanly to all its messages.
  - `MESSAGES (1) → (0..*) MESSAGE_CITATIONS`: Snapshots the exact verified citations returned for an assistant message, preserving historical auditability even if a source document is updated later.
  - `MESSAGES (1) → (0..1) FEEDBACKS`: Unique constraint on `(user_id, message_id)` ensures one updatable rating per user per assistant response.
  - `KNOWLEDGE_DOCUMENTS` and `INGESTION_JOBS` are standalone operational/governance tables decoupling vector ingestion auditing from end-user chat history.

---

## 3. PostgreSQL Table Specifications, Constraints & Indexes

### 3.1 `users`
- **PK:** `id UUID`
- **Constraints:** `email` `UNIQUE NOT NULL` (stored lowercase); `role CHECK (role IN ('ROLE_USER', 'ROLE_ADMIN'))`; `preferred_language CHECK (preferred_language IN ('en', 'fr'))`.
- **Indexes:** `idx_users_email` (unique, fast authentication lookups).

### 3.2 `refresh_tokens`
- **PK:** `id UUID`; **FK:** `user_id → users(id) ON DELETE CASCADE`
- **Constraints:** `token_hash VARCHAR(64) UNIQUE NOT NULL` (SHA-256 hex digest of the opaque refresh token—never raw plaintext).
- **Indexes:** `idx_refresh_tokens_user_id`, `idx_refresh_tokens_expires_at` (for cleanup of expired tokens).

### 3.3 `conversations`
- **PK:** `id UUID`; **FK:** `user_id → users(id) ON DELETE CASCADE`
- **Columns:** `title VARCHAR(180) NOT NULL`, `language VARCHAR(10) NOT NULL DEFAULT 'en'`.
- **Indexes:** Composite index `idx_conversations_user_updated (user_id, updated_at DESC)` — directly accelerates `GET /api/v1/conversations` sorted by most recent activity.

### 3.4 `messages`
- **PK:** `id UUID`; **FK:** `conversation_id → conversations(id) ON DELETE CASCADE`
- **Constraints:** `role CHECK (role IN ('USER', 'ASSISTANT'))`; `content TEXT NOT NULL`.
- **Indexes:** Composite index `idx_messages_conv_created (conversation_id, created_at ASC)` — accelerates both full chat display and bounded history window retrieval (`LIMIT 6`).

### 3.5 `message_citations`
- **PK:** `id UUID`; **FK:** `message_id → messages(id) ON DELETE CASCADE`
- **Columns:** `document_code`, `title`, `organization`, `original_url`, `page_or_section`, `relevance_score DOUBLE PRECISION CHECK (relevance_score >= 0.0 AND relevance_score <= 1.0)`.
- **Indexes:** `idx_citations_message_id (message_id)`.

### 3.6 `feedbacks`
- **PK:** `id UUID`; **FKs:** `user_id → users(id) ON DELETE CASCADE`, `message_id → messages(id) ON DELETE CASCADE`
- **Constraints:** `UNIQUE (user_id, message_id)`; `rating CHECK (rating IN ('HELPFUL', 'NOT_HELPFUL'))`; `comment VARCHAR(500)`.
- **Indexes:** `idx_feedbacks_rating (rating)` (for Admin quality analytics).

### 3.7 `knowledge_documents`
- **PK:** `id UUID`
- **Constraints:** `document_code VARCHAR(64) UNIQUE NOT NULL` (matches `sources-manifest.json` IDs like `PHISH-001` or generated `UPLOAD-...`); `category`, `format`, and `status` constrained via `CHECK`.
- **Columns for Idempotency & Reindexing:** `sha256_hash VARCHAR(64) NOT NULL`, `embedding_model VARCHAR(100)`, `embedding_dimensions INTEGER`, `chunk_count INTEGER DEFAULT 0`.
- **Indexes:** `idx_kdocs_category (category)`, `idx_kdocs_status (status)`, `idx_kdocs_sha256 (sha256_hash)`.

### 3.8 `ingestion_jobs`
- **PK:** `id UUID`
- **Constraints:** `status CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'COMPLETED_WITH_ERRORS', 'FAILED'))`.
- **Indexes:** `idx_ingestion_jobs_started (started_at DESC)` (quick retrieval of latest ingestion run).

---

## 4. Flyway Initial Migration Blueprint (`V1__init_schema.sql`)

This exact DDL will be committed in Phase 5 at `backend/src/main/resources/db/migration/V1__init_schema.sql`:

```sql
CREATE TABLE users (
    id                 UUID PRIMARY KEY,
    full_name          VARCHAR(120) NOT NULL,
    email              VARCHAR(255) NOT NULL UNIQUE,
    password_hash      VARCHAR(255) NOT NULL,
    role               VARCHAR(32)  NOT NULL CHECK (role IN ('ROLE_USER', 'ROLE_ADMIN')),
    preferred_language VARCHAR(10)  NOT NULL DEFAULT 'en' CHECK (preferred_language IN ('en', 'fr')),
    enabled            BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT NOW()
);

CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY,
    user_id     UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    expires_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked     BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_expires_at ON refresh_tokens(expires_at);

CREATE TABLE conversations (
    id          UUID PRIMARY KEY,
    user_id     UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title       VARCHAR(180) NOT NULL,
    language    VARCHAR(10)  NOT NULL DEFAULT 'en' CHECK (language IN ('en', 'fr')),
    created_at  TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_conversations_user_updated ON conversations(user_id, updated_at DESC);

CREATE TABLE messages (
    id              UUID PRIMARY KEY,
    conversation_id UUID        NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
    role            VARCHAR(16) NOT NULL CHECK (role IN ('USER', 'ASSISTANT')),
    content         TEXT        NOT NULL,
    grounded        BOOLEAN     NOT NULL DEFAULT FALSE,
    model_used      VARCHAR(100),
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_messages_conv_created ON messages(conversation_id, created_at ASC);

CREATE TABLE message_citations (
    id              UUID PRIMARY KEY,
    message_id      UUID             NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
    document_code   VARCHAR(64)      NOT NULL,
    title           VARCHAR(300)     NOT NULL,
    organization    VARCHAR(160)     NOT NULL,
    original_url    TEXT             NOT NULL,
    page_or_section VARCHAR(160),
    relevance_score DOUBLE PRECISION NOT NULL CHECK (relevance_score >= 0.0 AND relevance_score <= 1.0)
);
CREATE INDEX idx_citations_message_id ON message_citations(message_id);

CREATE TABLE feedbacks (
    id          UUID PRIMARY KEY,
    user_id     UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    message_id  UUID        NOT NULL REFERENCES messages(id) ON DELETE CASCADE,
    rating      VARCHAR(16) NOT NULL CHECK (rating IN ('HELPFUL', 'NOT_HELPFUL')),
    comment     VARCHAR(500),
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_feedback_user_message UNIQUE (user_id, message_id)
);
CREATE INDEX idx_feedbacks_rating ON feedbacks(rating);

CREATE TABLE knowledge_documents (
    id                   UUID PRIMARY KEY,
    document_code        VARCHAR(64)  NOT NULL UNIQUE,
    title                VARCHAR(300) NOT NULL,
    organization         VARCHAR(160) NOT NULL,
    category             VARCHAR(64)  NOT NULL,
    format               VARCHAR(16)  NOT NULL CHECK (format IN ('PDF', 'HTML', 'MARKDOWN', 'TXT', 'JSON', 'CSV')),
    language             VARCHAR(10)  NOT NULL CHECK (language IN ('en', 'fr')),
    original_url         TEXT         NOT NULL,
    local_path           TEXT         NOT NULL,
    publication_date     VARCHAR(32),
    license              VARCHAR(200),
    sha256_hash          VARCHAR(64)  NOT NULL,
    file_size_bytes      BIGINT       NOT NULL DEFAULT 0,
    chunk_count          INTEGER      NOT NULL DEFAULT 0,
    embedding_model      VARCHAR(100),
    embedding_dimensions INTEGER,
    status               VARCHAR(24)  NOT NULL CHECK (status IN ('PENDING', 'PROCESSING', 'INDEXED', 'FAILED')),
    error_message        TEXT,
    admin_uploaded       BOOLEAN      NOT NULL DEFAULT FALSE,
    ingested_at          TIMESTAMP WITH TIME ZONE,
    created_at           TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_kdocs_category ON knowledge_documents(category);
CREATE INDEX idx_kdocs_status ON knowledge_documents(status);
CREATE INDEX idx_kdocs_sha256 ON knowledge_documents(sha256_hash);

CREATE TABLE ingestion_jobs (
    id              UUID PRIMARY KEY,
    status          VARCHAR(32)  NOT NULL CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'COMPLETED_WITH_ERRORS', 'FAILED')),
    total_files     INTEGER      NOT NULL DEFAULT 0,
    processed_files INTEGER      NOT NULL DEFAULT 0,
    skipped_files   INTEGER      NOT NULL DEFAULT 0,
    failed_files    INTEGER      NOT NULL DEFAULT 0,
    force_reindex   BOOLEAN      NOT NULL DEFAULT FALSE,
    triggered_by    VARCHAR(255) NOT NULL,
    summary_message TEXT,
    started_at      TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT NOW(),
    finished_at     TIMESTAMP WITH TIME ZONE
);
CREATE INDEX idx_ingestion_jobs_started ON ingestion_jobs(started_at DESC);
```

---

## 5. ChromaDB Vector Collection Design (`v2 API`)

### Collection Configuration
- **API Version:** ChromaDB `1.0.x` (`/api/v2`)
- **Tenant:** `default_tenant`
- **Database:** `default_database`
- **Collection Name:** `cybersecurity_knowledge`
- **Distance Metric:** Cosine (`hnsw:space = cosine`) — ideal for normalized semantic text embeddings where `similarity = 1.0 - cosine_distance`.
- **Embedding Model:** `gemini-embedding-001` configured at **768 dimensions**.

### Chunk Document & Metadata Schema

Every chunk upserted into ChromaDB follows this deterministic structure:

```json
{
  "id": "PHISH-001_0004",
  "document": "Phishing-resistant multifactor authentication (MFA), such as FIDO2/WebAuthn security keys or PKI-based smart cards, defends against adversary-in-the-middle phishing proxies...",
  "embedding": [0.0142, -0.0389, 0.0211, "... (768 floats)"],
  "metadata": {
    "documentCode": "PHISH-001",
    "title": "Phishing Guidance: Stopping the Attack Cycle at Phase One",
    "organization": "CISA, NSA, FBI, MS-ISAC",
    "originalUrl": "https://www.cisa.gov/sites/default/files/2023-10/Phishing%20Guidance%20-%20Stopping%20the%20Attack%20Cycle%20at%20Phase%20One_508c.pdf",
    "category": "PHISHING_SOCIAL_ENGINEERING",
    "language": "en",
    "format": "PDF",
    "publicationDate": "2023-10-18",
    "pageOrSection": "Page 6",
    "chunkIndex": 4,
    "sha256": "07F4A53BB3A6..."
  }
}
```

### Cross-Database Synchronization Rules
1. **Deterministic Chunk IDs (`<documentCode>_<zeroPaddedIndex>`):** Prevents silent duplicate chunks if a single upsert retries.
2. **Metadata Filtering:** Supports `where` filters on `category` (e.g., `WEB_APPLICATION_SECURITY`) and `language` (`en` / `fr`) while leaving language unfiltered by default to enable **cross-lingual retrieval** (e.g., a French user retrieving an English NIST 2025 standard).
3. **Delete-Before-Commit Consistency:** Deleting or updating a document first executes a ChromaDB filter deletion (`documentCode == X`) before updating/deleting the PostgreSQL row, preventing orphan ghost citations.
