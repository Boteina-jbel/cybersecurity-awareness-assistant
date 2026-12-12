# AI-Powered Cybersecurity Knowledge & Awareness Assistant (CyberGuard AI)

A full-stack, academically defensible **Retrieval-Augmented Generation (RAG)** mobile application built for a Master's Software Quality engineering project. It combines a **Java 21 / Spring Boot 3.5 / Spring AI 1.1** backend, **ChromaDB 1.0** vector database, **PostgreSQL 16** relational database, **Google Gemini** (`gemini-2.5-flash` + multilingual `gemini-embedding-001`), and a **React Native (Expo + TypeScript)** mobile app grounded in a curated, verified **31-document bilingual (EN/FR)** cybersecurity corpus.

---

## Key Capabilities

- **True Multi-Format RAG Pipeline (Spring AI 1.1):** Natively parses and chunks **PDF, HTML, Markdown, TXT (IETF RFCs), JSON (CISA KEV), and CSV (OWASP ASVS)** without artificial PDF conversion.
- **Verified Bilingual Corpus (31 Documents, 20.84 MB, 2,232 Chunks):** Curated exclusively from **CISA, NIST, OWASP, ENISA, CERT/CC, IETF, and Cybermalveillance.gouv.fr** with SHA-256 deduplication and open licensing.
- **Grounded Answers & Auditable Citations:** Every grounded response returns verified citations (`documentCode`, `title`, `organization`, `originalUrl`, `pageOrSection`, `relevanceScore`) extracted directly from ChromaDB metadata.
- **Defense-in-Depth Security:** BCrypt password hashing, stateless JWT access tokens + hashed refresh-token rotation, RBAC (`ROLE_USER`, `ROLE_ADMIN`), Bucket4j rate limiting, BOLA/IDOR ownership enforcement, magic-byte file upload validation, XML-isolated `<retrieved_context>` indirect prompt-injection defense, and strict defensive cybersecurity ethics.
- **Cybersecurity-Identity Mobile App:** Built with React Native, Expo, TypeScript, React Navigation, Axios (with automatic 401 refresh interceptor), and OS-encrypted Expo SecureStore.

---

## Repository Structure

```text
cybersecurity-awareness-assistant/
├── cybersecurity-knowledge-base/   # Phase 1: 31 verified EN/FR resources + catalog + manifest
├── backend/                        # Phases 5-9: Java 21 + Spring Boot 3.5 + Spring AI 1.1 + Flyway + Tests
├── mobile/                         # Phases 10-11: React Native + Expo + TypeScript mobile app
├── docs/                           # Phases 2-4 & 13-14: Architecture, UML, ERD, API, RAG Eval, Guides
├── docker-compose.yml              # Phase 12: PostgreSQL 16 + ChromaDB 1.0 + Spring Boot backend
├── .env.example                    # Secret-free environment configuration template
└── README.md
```

---

## Quick Start

### 1. Configure Environment Secrets
```powershell
Copy-Item .env.example .env
# Edit .env and set GEMINI_API_KEY (from https://aistudio.google.com/apikey) and a strong JWT_SECRET
```

### 2. Launch Backend, PostgreSQL & ChromaDB via Docker Compose
```powershell
docker compose up --build -d
```
Verify backend health & Swagger UI:
- Health: `http://localhost:8080/actuator/health`
- OpenAPI / Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Trigger Idempotent Knowledge Base Ingestion (Admin)
Log in with the seeded admin account (`POST /api/v1/auth/login`) and trigger `POST /api/v1/admin/documents/ingest` (or tap **"Run Idempotent Corpus Ingestion"** inside the mobile app's Admin Console).

### 4. Start the React Native Mobile App
```powershell
cd mobile
Copy-Item .env.example .env
# Set EXPO_PUBLIC_API_BASE_URL (10.0.2.2 for Android Emulator, localhost for iOS Simulator, LAN IP for phone)
npm install
npx expo start
```

### 5. Run Automated Tests
```powershell
# Backend (JUnit 5 + Mockito + MockMvc + Flyway + 21-query RAG Evaluation over 31 real docs)
mvn -f backend/pom.xml test

# Mobile (TypeScript strict check + Jest tests)
npm --prefix mobile run typecheck
npm --prefix mobile test
```

---

## Documentation Index

- **Phase 1 Corpus:** [cybersecurity-knowledge-base/README.md](cybersecurity-knowledge-base/README.md) · [SELECTION_METHODOLOGY.md](cybersecurity-knowledge-base/SELECTION_METHODOLOGY.md)
- **Phase 2 Requirements & Stack:** [REQUIREMENTS_AND_SCOPE.md](docs/phase-2/REQUIREMENTS_AND_SCOPE.md) · [TECHNOLOGY_STACK_AND_MODEL_SELECTION.md](docs/phase-2/TECHNOLOGY_STACK_AND_MODEL_SELECTION.md)
- **Phase 3 Architecture & UML:** [SYSTEM_ARCHITECTURE.md](docs/phase-3/SYSTEM_ARCHITECTURE.md) · [UML_DIAGRAMS.md](docs/phase-3/UML_DIAGRAMS.md)
- **Phase 4 Databases & APIs:** [DATABASE_DESIGN.md](docs/phase-4/DATABASE_DESIGN.md) · [REST_API_CONTRACTS.md](docs/phase-4/REST_API_CONTRACTS.md)
- **Phase 9 RAG Evaluation:** [RAG_EVALUATION_REPORT.md](docs/RAG_EVALUATION_REPORT.md)
- **Phase 12 Deployment & Networking:** [DEPLOYMENT_AND_NETWORKING_GUIDE.md](docs/DEPLOYMENT_AND_NETWORKING_GUIDE.md)
- **Phase 14 Master Docs & Defense:** [TECHNICAL_DOCUMENTATION.md](docs/TECHNICAL_DOCUMENTATION.md) · [USER_GUIDE.md](docs/USER_GUIDE.md) · [ACADEMIC_PRESENTATION_GUIDE.md](docs/ACADEMIC_PRESENTATION_GUIDE.md)
