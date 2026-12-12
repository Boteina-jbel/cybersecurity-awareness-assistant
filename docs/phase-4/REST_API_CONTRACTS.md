# Phase 4 — Complete REST API Contracts (OpenAPI 3.1 Specification Blueprint)

**Project:** AI-Powered Cybersecurity Knowledge & Awareness Assistant  
**Base URL:** `/api/v1`  
**Interactive Docs (Runtime):** `/swagger-ui.html` and `/v3/api-docs`  
**Version:** 1.0.0  
**Date:** 2026-12-07  

---

## 1. Global API Conventions

- **Transport & Encoding:** JSON (`Content-Type: application/json; charset=UTF-8`), except file uploads (`multipart/form-data`).
- **Authentication:** Stateless JWT Bearer token sent in `Authorization: Bearer <accessToken>`.
- **Timestamps:** ISO-8601 UTC (`2026-12-07T18:30:00Z`).
- **Identifiers:** RFC 4122 UUIDs (`550e8400-e29b-41d4-a716-446655440000`).
- **Rate Limiting:** Bucket4j sliding limits applied on `/api/v1/auth/**` (e.g., 10 req/min/IP) and `/api/v1/chat/ask` (e.g., 20 req/min/user), returning `429 Too Many Requests` with `Retry-After` header.

### Standardized Error Response (`ApiErrorResponse`)
Returned on all `4xx` / `5xx` errors by `GlobalExceptionHandler` without leaking Java stack traces:

```json
{
  "timestamp": "2026-12-07T18:35:00Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "path": "/api/v1/chat/ask",
  "fieldErrors": [
    {
      "field": "question",
      "message": "Question must not be blank and must be at most 2000 characters"
    }
  ]
}
```

### Standardized Paginated Wrapper (`PageResponse<T>`)

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 42,
  "totalPages": 3,
  "first": true,
  "last": false
}
```

---

## 2. Endpoint Summary Matrix

| Group | Method & Path | Auth / Role | Status Codes |
|---|---|---|---|
| **Auth** | `POST /api/v1/auth/register` | Public | `201`, `400`, `409`, `429` |
| **Auth** | `POST /api/v1/auth/login` | Public | `200`, `400`, `401`, `429` |
| **Auth** | `POST /api/v1/auth/refresh` | Public (Refresh Token) | `200`, `401` |
| **Auth** | `POST /api/v1/auth/logout` | Authenticated | `204`, `401` |
| **User** | `GET /api/v1/users/me` | Authenticated | `200`, `401` |
| **User** | `PATCH /api/v1/users/me` | Authenticated | `200`, `400`, `401` |
| **User** | `PATCH /api/v1/users/me/password` | Authenticated | `204`, `400`, `401` |
| **Chat (RAG)** | `POST /api/v1/chat/ask` | Authenticated | `200`, `400`, `401`, `404`, `429`, `503` |
| **Conversations** | `GET /api/v1/conversations` | Authenticated | `200`, `401` |
| **Conversations** | `GET /api/v1/conversations/{id}` | Authenticated (Owner) | `200`, `401`, `404` |
| **Conversations** | `GET /api/v1/conversations/{id}/messages` | Authenticated (Owner) | `200`, `401`, `404` |
| **Conversations** | `DELETE /api/v1/conversations/{id}` | Authenticated (Owner) | `204`, `401`, `404` |
| **Knowledge** | `GET /api/v1/knowledge/categories` | Authenticated | `200`, `401` |
| **Knowledge** | `GET /api/v1/knowledge/daily-tip` | Authenticated | `200`, `401` |
| **Knowledge** | `GET /api/v1/knowledge/suggested-prompts` | Authenticated | `200`, `401` |
| **Feedback** | `POST /api/v1/feedback` | Authenticated | `201`/`200`, `400`, `401`, `404` |
| **Admin Docs** | `GET /api/v1/admin/documents` | `ROLE_ADMIN` | `200`, `401`, `403` |
| **Admin Docs** | `POST /api/v1/admin/documents/upload` | `ROLE_ADMIN` | `201`, `400`, `401`, `403`, `413`, `415` |
| **Admin Docs** | `POST /api/v1/admin/documents/ingest` | `ROLE_ADMIN` | `202`, `401`, `403`, `409` |
| **Admin Docs** | `GET /api/v1/admin/ingestion/status` | `ROLE_ADMIN` | `200`, `401`, `403` |
| **Admin Docs** | `GET /api/v1/admin/ingestion/status/{jobId}` | `ROLE_ADMIN` | `200`, `401`, `403`, `404` |
| **Admin Docs** | `DELETE /api/v1/admin/documents/{id}` | `ROLE_ADMIN` | `204`, `401`, `403`, `404` |
| **Admin Stats** | `GET /api/v1/admin/stats` | `ROLE_ADMIN` | `200`, `401`, `403` |
| **Admin Users** | `GET /api/v1/admin/users` | `ROLE_ADMIN` | `200`, `401`, `403` |
| **Admin Users** | `PATCH /api/v1/admin/users/{id}/status` | `ROLE_ADMIN` | `200`, `400`, `401`, `403`, `404` |
| **Health** | `GET /actuator/health` | Public (basic status) | `200`, `503` |

---

## 3. Detailed Endpoint Contracts

### 3.1 Authentication (`/api/v1/auth`)

#### `POST /api/v1/auth/register`
- **Validation:** `fullName` (2–120 chars), `email` (valid email, unique), `password` (≥ 12 chars or ≥ 8 chars with upper/lower/digit/symbol aligned with modern password guidance), `preferredLanguage` (`en` or `fr`, default `en`).
- **Request:**
```json
{
  "fullName": "Amina Benali",
  "email": "amina.benali@example.edu",
  "password": "Strong!Passphrase2026",
  "preferredLanguage": "fr"
}
```
- **Response (`201 Created`):**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "rft_9f8a2e1d...",
  "tokenType": "Bearer",
  "expiresInSeconds": 1800,
  "user": {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "fullName": "Amina Benali",
    "email": "amina.benali@example.edu",
    "role": "ROLE_USER",
    "preferredLanguage": "fr"
  }
}
```

#### `POST /api/v1/auth/login`
- **Request:** `{ "email": "amina.benali@example.edu", "password": "Strong!Passphrase2026" }`
- **Response (`200 OK`):** Same `AuthResponse` structure. Returns generic `401 Unauthorized` on invalid credentials.

#### `POST /api/v1/auth/refresh`
- **Request:** `{ "refreshToken": "rft_9f8a2e1d..." }`
- **Response (`200 OK`):** Rotated `AuthResponse` (previous refresh token revoked).

#### `POST /api/v1/auth/logout`
- **Request:** `{ "refreshToken": "rft_9f8a2e1d..." }`
- **Response (`204 No Content`)**

---

### 3.2 User Profile (`/api/v1/users/me`)

#### `GET /api/v1/users/me` (`200 OK`)
Returns `{ id, fullName, email, role, preferredLanguage, createdAt }`.

#### `PATCH /api/v1/users/me` (`200 OK`)
Updates `fullName` and/or `preferredLanguage` (`en` | `fr`).

#### `PATCH /api/v1/users/me/password` (`204 No Content`)
Requires `{ currentPassword, newPassword }`; verifies `currentPassword` against BCrypt hash and revokes existing refresh tokens.

---

### 3.3 AI RAG Chat (`/api/v1/chat/ask`)

#### Request (`POST /api/v1/chat/ask`)
- **Validation:** `question` (`@NotBlank`, 3–2000 chars); `conversationId` (optional UUID; creates new conversation if omitted); `category` (optional `DocumentCategory` enum); `language` (optional `en` | `fr`; defaults to user preference or detected query language).

```json
{
  "question": "How does phishing-resistant MFA protect against credential theft?",
  "conversationId": null,
  "category": "PASSWORDS_AUTHENTICATION",
  "language": "en"
}
```

#### Response Case A — Grounded RAG Answer (`200 OK`)
```json
{
  "conversationId": "a1b2c3d4-0000-4000-8000-111122223333",
  "userMessageId": "b2c3d4e5-0000-4000-8000-111122223334",
  "assistantMessageId": "c3d4e5f6-0000-4000-8000-111122223335",
  "answer": "Phishing-resistant multifactor authentication (MFA), such as FIDO2/WebAuthn passkeys or hardware security keys, cryptographically binds authentication to the legitimate domain...",
  "grounded": true,
  "status": "GROUNDED",
  "modelUsed": "gemini-2.5-flash",
  "citations": [
    {
      "documentCode": "AUTH-001",
      "title": "NIST SP 800-63B-4: Digital Identity Guidelines - Authentication and Authenticator Management",
      "organization": "NIST (National Institute of Standards and Technology)",
      "originalUrl": "https://nvlpubs.nist.gov/nistpubs/SpecialPublications/NIST.SP.800-63B-4.pdf",
      "pageOrSection": "Page 34",
      "relevanceScore": 0.87
    },
    {
      "documentCode": "PHISH-001",
      "title": "Phishing Guidance: Stopping the Attack Cycle at Phase One",
      "organization": "CISA, NSA, FBI, MS-ISAC",
      "originalUrl": "https://www.cisa.gov/sites/default/files/2023-10/Phishing%20Guidance%20-%20Stopping%20the%20Attack%20Cycle%20at%20Phase%20One_508c.pdf",
      "pageOrSection": "Page 6",
      "relevanceScore": 0.82
    }
  ],
  "createdAt": "2026-12-07T18:40:12Z"
}
```

#### Response Case B — Insufficient Context / Out-of-Scope (`200 OK`)
```json
{
  "conversationId": "a1b2c3d4-0000-4000-8000-111122223333",
  "userMessageId": "...",
  "assistantMessageId": "...",
  "answer": "I could not find sufficient verified information in the cybersecurity knowledge base to answer that question reliably. Please ask a defensive cybersecurity question related to phishing, authentication, malware, web security, network security, or data privacy.",
  "grounded": false,
  "status": "INSUFFICIENT_CONTEXT",
  "modelUsed": "none",
  "citations": [],
  "createdAt": "2026-12-07T18:41:00Z"
}
```

#### Response Case C — Offensive / Malicious Request Refusal (`200 OK`)
Returns `"grounded": false`, `"status": "REFUSED_SAFETY"`, `"citations": []`, and an educational defensive redirection.

---

### 3.4 Conversations (`/api/v1/conversations`)

- `GET /api/v1/conversations?search=&page=0&size=20`: Returns `PageResponse<ConversationSummaryDto>` (`id`, `title`, `language`, `messageCount`, `lastMessagePreview`, `updatedAt`) filtered strictly to the authenticated user.
- `GET /api/v1/conversations/{id}`: Returns conversation metadata (404 if not owned by caller).
- `GET /api/v1/conversations/{id}/messages`: Returns ordered list of `MessageDto` (`id`, `role`, `content`, `grounded`, `citations[]`, `userFeedback`, `createdAt`).
- `DELETE /api/v1/conversations/{id}`: Deletes conversation and cascades to messages/citations (`204 No Content`).

---

### 3.5 Knowledge Explorer (`/api/v1/knowledge`)

- `GET /api/v1/knowledge/categories?lang=en`: Returns the 6 cybersecurity categories with localized titles, descriptions, icon keys, indexed document counts, and starter prompts.
- `GET /api/v1/knowledge/daily-tip?lang=en`: Returns a deterministic daily defensive tip grounded in our corpus (with source attribution).
- `GET /api/v1/knowledge/suggested-prompts?lang=en&category=`: Returns curated starter prompts for the Home Dashboard and empty Chat screen.

---

### 3.6 Feedback (`/api/v1/feedback`)

- `POST /api/v1/feedback`:
```json
{
  "messageId": "c3d4e5f6-0000-4000-8000-111122223335",
  "rating": "HELPFUL",
  "comment": "Clear explanation with official NIST SP 800-63B-4 citation."
}
```
- **Response (`200 OK` / `201 Created`):** `{ id, messageId, rating, comment, updatedAt }`.

---

### 3.7 Administrator Endpoints (`/api/v1/admin/**`, strictly `ROLE_ADMIN`)

- `GET /api/v1/admin/documents?category=&status=&page=0&size=20`: Paginated list of `KnowledgeDocumentDto` (`id`, `documentCode`, `title`, `organization`, `category`, `format`, `language`, `originalUrl`, `chunkCount`, `status`, `embeddingModel`, `ingestedAt`).
- `POST /api/v1/admin/documents/upload` (`multipart/form-data`):
  - Parts: `file` (max 15 MB; allowed: `.pdf`, `.html`, `.md`, `.txt`, `.json`, `.csv`, verified by magic bytes/MIME), `metadata` JSON (`title`, `organization`, `category`, `language`, `originalUrl`, `publicationDate`, `license`).
  - Returns `201 Created` with indexed `KnowledgeDocumentDto`.
- `POST /api/v1/admin/documents/ingest`:
  - Request: `{ "forceReindex": false }`
  - Returns `202 Accepted` with `IngestionJobDto` (`jobId`, `status`, `totalFiles`, `processedFiles`, `skippedFiles`, `failedFiles`, `startedAt`). Returns `409 Conflict` if an ingestion job is already `RUNNING`.
- `GET /api/v1/admin/ingestion/status` & `GET /api/v1/admin/ingestion/status/{jobId}`: Returns latest or specific `IngestionJobDto`.
- `DELETE /api/v1/admin/documents/{id}`: Removes vectors from ChromaDB first, then deletes metadata row from PostgreSQL (`204 No Content`).
- `GET /api/v1/admin/stats`: Returns KB statistics (`totalDocuments`, `indexedDocuments`, `failedDocuments`, `totalChunks`, `documentsByCategory`, `totalUsers`, `totalConversations`, `helpfulFeedbackRate`).
- `GET /api/v1/admin/users?page=0&size=20` & `PATCH /api/v1/admin/users/{id}/status` (`{ "enabled": false }`): Admin user listing and account enable/disable (guards against an admin disabling themselves).
