# Cybersecurity Knowledge Base — Selection Methodology & Vectorization Blueprint

**Project:** AI-Powered Cybersecurity Knowledge & Awareness Assistant  
**Phase:** Phase 1 — Cybersecurity Data Research and Collection  
**Version:** 1.0.0  
**Date:** 2026-12-07  

---

## 1. Purpose of This Report

In a Retrieval-Augmented Generation (RAG) system, answer quality is strictly bounded by the authority, freshness, diversity, and cleanliness of the underlying knowledge base (*"garbage in, garbage out"*). Even the strongest Large Language Model (LLM) will produce outdated, vague, or unsafe advice if its vector store is populated with unverified blog posts, duplicated documents, or poorly extracted files.

This report documents the systematic methodology used to discover, evaluate, select, download, verify, and organize our initial **31-document bilingual cybersecurity corpus**, and explains how these heterogeneous documents will be transformed into searchable vectors in **ChromaDB**.

---

## 2. Source Identification & Evaluation Criteria

### 2.1 Authoritative Organization Selection

We restricted candidate sourcing exclusively to recognized national cybersecurity agencies, international standards bodies, and peer-reviewed defensive security organizations:

| Organization | Role & Authority | Documents Selected |
|---|---|---:|
| **CISA** (U.S. Cybersecurity and Infrastructure Security Agency) | Federal operational defense, public awareness, and live KEV vulnerability catalog | 8 |
| **NIST** (National Institute of Standards and Technology) | Globally adopted security standards (CSF 2.0, SP 800-63B-4, SP 800-61r3, SP 800-50r1, SP 800-83r1, SP 800-122, SP 800-153) | 7 |
| **OWASP Foundation** | Open, peer-reviewed web application security engineering standards (Cheat Sheet Series, ASVS 4.0.3) | 7 |
| **Cybermalveillance.gouv.fr** (GIP ACYMA, France) | Official French government cyber awareness and victim-assistance platform | 5 |
| **IETF** (Internet Engineering Task Force) | Authoritative internet security terminology and disclosure RFC specifications | 2 |
| **ENISA** (European Union Agency for Cybersecurity) | European Union annual threat intelligence and risk analysis | 1 |
| **CERT/CC** (Carnegie Mellon University SEI) | Pioneering vulnerability coordination and responsible disclosure authority | 1 |

### 2.2 Inclusion & Exclusion Rubric

Every candidate resource was evaluated against six criteria before inclusion:

1. **Authority & Provenance:** Must originate directly from an official `.gov`, `.gouv.fr`, `.europa.eu`, `owasp.org` / official `OWASP` GitHub, `certcc.github.io`, or `rfc-editor.org` endpoint. Unverified blogs, vendor marketing whitepapers, and aggregator sites were excluded.
2. **Defensive & Educational Scope:** Must focus strictly on understanding threats, defensive engineering, awareness, prevention, and incident response. Offensive exploit tutorials or attack tool manuals were strictly excluded.
3. **Topical Coverage:** Must map cleanly to one of the six project categories (Phishing & Social Engineering, Passwords & Authentication, Malware & Ransomware, Web Application Security, Network & Data Security, Cybersecurity Awareness & Best Practices) and collectively cover all 13 required topics (phishing, passwords, MFA, malware/ransomware, web vulnerabilities, SQLi, XSS, network security, Wi-Fi, data privacy, identity theft, online scams, incident response).
4. **Freshness & Supersession Check:** Newer official revisions replace withdrawn standards. Where older foundational NIST guides remain active without a direct replacement (e.g., SP 800-83r1, SP 800-122, SP 800-153), they are paired with current 2023–2026 CISA/Cybermalveillance/NIST guides and tagged with `publicationDate` metadata.
5. **Format Diversity (Native Preservation):** Resources are kept in their native formats (**PDF, HTML, Markdown, TXT, JSON, CSV**) rather than artificially converted to PDF, ensuring our Spring AI ingestion pipeline demonstrates real multi-format engineering.
6. **Open Reuse & Verification:** URLs must resolve live (HTTP 200), pass file-format integrity checks, and permit educational reuse with attribution.

---

## 3. Data Quality Audits & Decisions Made During Collection

Rather than blindly downloading links, we performed automated HTTP verification, structural parsing, freshness auditing, and deduplication. Several real issues were detected and resolved:

### 3.1 Supersession Catch: Upgrading NIST SP 800-63B (2017) → NIST SP 800-63B-4 (2025)
- **Finding:** Our initial download retrieved `NIST.SP.800-63B.pdf` (published June 2017, updated March 2020). Verification against NIST CSRC revealed that this edition was **withdrawn and superseded** by **NIST SP 800-63B-4** (July/August 2025), which modernizes authentication guidance (passkeys, phishing-resistant authenticators, updated password length/composition rules).
- **Action Taken:** Downloaded `NIST.SP.800-63B-4.pdf` (993 KB, verified `%PDF-`) and removed the superseded 2017 PDF.

### 3.2 Redundancy & Duplicate Prevention
- **ENISA Threat Landscape 2024:** We initially fetched the HTML summary page (`enisa-threat-landscape-2024.html`) and then extracted the direct official PDF link (`ENISA Threat Landscape 2024_0.pdf`, 7.93 MB). Keeping both would introduce duplicate metadata/abstracts into ChromaDB. We deleted the HTML stub, retained the complete PDF, and preserved the landing page URL in `landingPageUrl`.
- **CISA KEV Catalog vs. OWASP ASVS (Avoiding Cross-Format Duplication):** CISA publishes the Known Exploited Vulnerabilities (KEV) catalog in both JSON and CSV. Including both would duplicate the exact same 1,814 vulnerability records across two files. We kept CISA KEV exclusively in **JSON** (`MALW-003`) and selected **OWASP ASVS 4.0.3** (`WEB-005`, 286 web security verification controls) as our authoritative **CSV** source.
- **Cryptographic Deduplication:** Every file's **SHA-256** hash was computed; all 31 hashes are unique (`duplicateCount = 0`).

### 3.3 Extraction Quality Catch: CERT/CC Guide to CVD
- **Finding:** Downloading `CERTCC/CERT-Guide-to-CVD/main/docs/tutorials/cvd_in_a_nutshell.md` revealed unresolved MkDocs include macros (`{% include-markdown "../topics/index.md" %}`), resulting in only 3 KB of incomplete text.
- **Action Taken:** Replaced it with the official fully rendered web edition (`https://certcc.github.io/CERT-Guide-to-CVD/tutorials/cvd_in_a_nutshell/`), which yields **39,889 characters** of clean, expanded educational text.

### 3.4 Inaccessible / Moved Candidate URLs (Documented Honestly)
During live verification, several legacy URLs returned HTTP 404 or connection failures:
- `https://www.ncsc.gov.uk/guidance/phishing-attacks-defending-your-organisation` → HTTP 404 (moved/restructured on NCSC UK). Replaced with CISA's verified *Recognize and Report Phishing* (`PHISH-003`) and *Phishing Guidance PDF* (`PHISH-001`).
- `https://consumer.ftc.gov/articles/how-recognize-and-avoid-phishing-scams` → HTTP 404. Covered via CISA's consumer-oriented phishing awareness guides (`PHISH-002`, `PHISH-003`) and Cybermalveillance.gouv.fr's scam/phishing sheets (`PHISH-004`, `PHISH-005`).
- `https://www.cisa.gov/sites/default/files/2023-10/CISA_MS_ISAC_Ransomware_Guide_Oct2023_508c.pdf` → HTTP 404 because CISA published an updated **March 2025** edition. Resolved dynamically from CISA's official landing page to `StopRansomware-Guide 508.pdf` (`MALW-001`, 1.05 MB).
- `https://nvlpubs.nist.gov/nistpubs/SpecialPublications/NIST.SP.800-153.pdf` and `NIST.SP.800-122.pdf` → HTTP 404 because NIST hosts pre-2013 Special Publications under `/Legacy/SP/`. Resolved from official NIST CSRC pages to `nistspecialpublication800-153.pdf` and `nistspecialpublication800-122.pdf`.

### 3.5 Temporal Awareness Note (Older Active NIST Standards)
Three retained NIST publications have older publication dates:
- `NIST SP 800-122` (2010, PII Confidentiality)
- `NIST SP 800-153` (2012, updated 2017, Wireless LAN Security — predates WPA3)
- `NIST SP 800-83 Rev. 1` (2013, Malware Incident Prevention)

These remain official, un-withdrawn NIST foundational references with high pedagogical value. To prevent outdated specifics (such as pre-WPA3 Wi-Fi details) from misleading users, they are explicitly paired with modern 2023–2026 resources (`CISA Home Network Security`, `CISA #StopRansomware Guide 2025`, `NIST SP 800-61r3 2025`, `Cybermalveillance.gouv.fr 2026`) and tagged with `publicationDate` metadata so both the RAG prompt and citations transparently convey document vintage.

---

## 4. Integrity Validation Results

Every downloaded resource passed automated format-specific verification on **2026-12-07**:

| Format | Count | Validation Checks Performed | Result |
|---|---:|---|---|
| **PDF** | 10 | Non-empty size, `%PDF-` magic header check, SHA-256 digest | **10/10 PASSED** |
| **HTML** | 11 | HTTP 200, non-error `<title>`, `<main>`/`<article>` text extraction (4,179–39,889 chars per file) | **11/11 PASSED** |
| **Markdown** | 6 | UTF-8 readability, line count > 100 lines, section structure check | **6/6 PASSED** |
| **TXT** | 2 | UTF-8/ASCII readability, RFC header verification (1,122 and 20,443 lines) | **2/2 PASSED** |
| **JSON** | 1 | Strict JSON deserialization (`catalogVersion=2026.12.04`, 1,814 records) | **1/1 PASSED** |
| **CSV** | 1 | RFC 4180 CSV parse check (11 columns, 286 requirement rows) | **1/1 PASSED** |

---

## 5. How These Resources Will Be Transformed into ChromaDB Vectors

In **Phase 6 (Document Ingestion & ChromaDB Integration)**, our Java / Spring Boot / Spring AI backend will execute a repeatable, idempotent ingestion pipeline transforming these raw files into searchable vector embeddings:

```mermaid
flowchart LR
    A["Raw Corpus (31 Files)\nPDF | HTML | MD | TXT | JSON | CSV"] --> B["Manifest & SHA-256 Check\n(PostgreSQL Deduplication)"]
    B -->|New or Changed| C["Format-Specific Readers\nPDFBox / Jsoup / MD / TXT / Jackson / CSV"]
    C --> D["Text Normalization &\nBoilerplate Removal"]
    D --> E["Configurable Chunking\n(e.g. 500-800 tokens,\n15-20% overlap)"]
    E --> F["Metadata Enrichment\ndocId, url, org, category,\nlanguage, date, page/section"]
    F --> G["Multilingual Embedding Model\n(Text -> Dense Float Vector)"]
    G --> H["ChromaDB Vector Store\n(Chunks + Vectors + Metadata)"]
    B -->|Unchanged SHA-256| I["Skip Re-ingestion\n(Idempotent)"]
```

### Step-by-Step Transformation Details

1. **Idempotent Change Detection (PostgreSQL + SHA-256):**
   - Before reading a file, the ingestion service compares the file's SHA-256 hash against the `ingested_documents` table in **PostgreSQL**. Unchanged files are skipped; modified files have their previous chunks deleted from ChromaDB before re-ingestion.

2. **Format-Specific Extraction (Java / Spring AI):**
   - **PDF (10 files):** `PagePdfDocumentReader` (Apache PDFBox via Spring AI) extracts text per page, preserving `page_number` metadata and stripping repeated headers/footers.
   - **HTML (11 files):** **Jsoup** extracts only the semantic `<main>` or `<article>` DOM subtree, discarding navigation bars, cookies banners, `<script>`, `<style>`, and footers while preserving headings and UTF-8 French diacritics.
   - **Markdown (6 files):** Spring AI `MarkdownDocumentReader` parses headings (`#`, `##`, `###`) so each chunk inherits its section title as metadata and avoids splitting inside fenced code blocks where possible.
   - **TXT (2 IETF RFCs):** A dedicated RFC preprocessor strips ASCII pagination headers (`Shirey ... [Page N]`) and form-feed characters (`\f`), splitting cleanly by numbered sections or glossary term definitions.
   - **JSON (CISA KEV):** A structured Jackson reader transforms each CVE object into a concise natural-language summary (`CVE-XXXX-XXXX affects Vendor Product... Required Action... Known Ransomware Use: ...`) rather than indexing raw JSON punctuation noise.
   - **CSV (OWASP ASVS):** An Apache Commons CSV reader groups rows by `chapter_name` and `section_name` (or turns each verification control into a structured sentence with `req_id`, `asvs_level`, and `cwe` metadata).

3. **Chunking (Splitting into Retrieval Units):**
   - **What is a chunk?** A contiguous segment of text (typically 500–800 tokens) extracted from a larger document.
   - **Why is chunking necessary?** Embedding models have maximum input length limits, and embedding an entire 100-page PDF into a single vector dilutes its meaning. Smaller, focused chunks allow ChromaDB to retrieve the *exact paragraph* answering a user's question while keeping the LLM prompt concise.
   - **Chunk overlap:** Adjacent chunks overlap by ~15–20% (e.g., 100 tokens) so a concept or sentence spanning a boundary is not cut in half and lost during retrieval. Parameters (`chunkSize`, `chunkOverlap`) will be externalized in `application.yml` and empirically evaluated in Phase 9.

4. **Multilingual Embedding Generation:**
   - Because our corpus and target users span **English and French**, we will select a **multilingual embedding model** (evaluated in Phase 2/3) that maps semantically equivalent English and French texts into nearby coordinates in the same high-dimensional vector space (e.g., 768 or 1,024 dimensions).
   - **Crucial rule:** The **exact same embedding model** must be used during both ingestion (indexing) and user querying; changing the embedding model requires triggering a full reindex of ChromaDB.

5. **Vector & Metadata Storage in ChromaDB:**
   - Each chunk is persisted in ChromaDB as a tuple:
     - `id`: Deterministic chunk ID (`<documentId>_<chunkIndex>`)
     - `document`: Cleaned chunk text
     - `embedding`: Dense numeric vector produced by the embedding model
     - `metadata`: `{ documentId, title, organization, originalUrl, category, language, format, publicationDate, pageOrSection, sha256 }`
   - At query time, ChromaDB computes **cosine similarity** between the user question's vector and stored chunk vectors, optionally applying metadata filters (`category`, `language`), and returns the Top-K most relevant passages above a minimum similarity threshold for grounded LLM answer generation and clickable source citations.
