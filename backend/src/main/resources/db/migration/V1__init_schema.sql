-- ============================================================================
-- V1__init_schema.sql
-- Initial relational schema for AI-Powered Cybersecurity Knowledge Assistant
-- ============================================================================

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
