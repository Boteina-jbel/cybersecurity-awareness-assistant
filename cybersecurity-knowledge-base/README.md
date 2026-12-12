# Cybersecurity Knowledge Base — Initial RAG Corpus (v1.0.0)

This directory contains the curated, verified, and integrity-checked initial cybersecurity knowledge base for the **AI-Powered Cybersecurity Knowledge & Awareness Assistant**.

All resources were collected from authoritative governmental, standards-body, and non-profit cybersecurity organizations, verified for live accessibility and open reuse permissions, and preserved in their **native document formats** (without artificial conversion to PDF) so that the Spring AI ingestion pipeline processes heterogeneous real-world sources authentically.

---

## Corpus Summary

| Metric | Value |
|---|---:|
| **Total Verified Documents** | **31** |
| **Total Corpus Size** | **20.84 MB** |
| **Duplicate Files (SHA-256 Check)** | **0** |
| **Invalid / Corrupted Files** | **0** |
| **Supported Languages** | **English (`en`: 26), French (`fr`: 5)** |
| **Document Formats** | **PDF (10), HTML (11), Markdown (6), TXT (2), JSON (1), CSV (1)** |
| **Authoritative Organizations** | **CISA (8), NIST (7), OWASP (7), Cybermalveillance.gouv.fr (5), IETF (2), ENISA (1), CERT/CC CMU SEI (1)** |
| **Retrieval & Verification Date** | **2026-12-07** |

---

## Directory Structure

```text
cybersecurity-knowledge-base/
├── README.md                                  # Corpus overview and usage guide
├── SELECTION_METHODOLOGY.md                   # Selection criteria, quality audits, and RAG vectorization blueprint
├── dataset-catalog.csv                        # Tabular catalog of all 31 resources and metadata
├── dataset-catalog.json                       # Machine-readable full catalog with descriptions and assessments
├── sources-manifest.json                      # Ingestion manifest (IDs, URLs, SHA-256 hashes, ingestion strategies)
├── phishing-social-engineering/               # 5 documents (EN + FR; PDF, HTML)
├── passwords-authentication/                  # 5 documents (EN + FR; PDF, MD, HTML)
├── malware-ransomware/                        # 4 documents (EN + FR; PDF, JSON, HTML)
├── web-application-security/                  # 5 documents (EN; MD, CSV)
├── network-data-security/                     # 5 documents (EN + FR; PDF, HTML, TXT)
└── cybersecurity-awareness-best-practices/    # 7 documents (EN; PDF, HTML, TXT)
```

---

## Category Distribution

| Category | Directory | Initial Target | Actual Count | Languages | Formats |
|---|---|---:|---:|---|---|
| Phishing and Social Engineering | `phishing-social-engineering/` | 5 | **5** | EN (3), FR (2) | PDF, HTML |
| Passwords and Authentication | `passwords-authentication/` | 4 | **5** | EN (4), FR (1) | PDF, Markdown, HTML |
| Malware and Ransomware | `malware-ransomware/` | 4 | **4** | EN (3), FR (1) | PDF, JSON, HTML |
| Web Application Security | `web-application-security/` | 5 | **5** | EN (5) | Markdown, CSV |
| Network and Data Security | `network-data-security/` | 4 | **5** | EN (4), FR (1) | PDF, HTML, TXT |
| Cybersecurity Awareness and Best Practices | `cybersecurity-awareness-best-practices/` | 4 | **7** | EN (7) | PDF, HTML, TXT |
| **Total** | | **26** | **31** | **EN (26), FR (5)** | **6 formats** |

---

## Licensing & Reuse Summary

Every document in this corpus was verified for educational and non-commercial/open reuse:

- **U.S. Government Works (Public Domain, 17 U.S.C. § 105):** CISA and NIST publications (15 documents).
- **Creative Commons Attribution-ShareAlike 4.0 (CC BY-SA 4.0):** OWASP Cheat Sheet Series, OWASP ASVS 4.0.3, and CERT/CC Guide to CVD (8 documents). Attribution and original URLs are preserved in `sources-manifest.json` and returned as citations in RAG responses.
- **Licence Ouverte / Open Licence v2.0 (Etalab):** Cybermalveillance.gouv.fr French guides (5 documents). Source attribution and publication/update dates are preserved.
- **European Union Reuse Policy (CC BY 4.0 / Source Acknowledgement):** ENISA Threat Landscape 2024 (1 document).
- **IETF Trust Legal Provisions:** IETF RFC 4949 and RFC 9116 (2 documents). Educational/technical reproduction permitted with full attribution.

---

## Verifying Corpus Integrity

All files are tracked by cryptographic **SHA-256** hashes in `sources-manifest.json` to ensure idempotent ingestion and tamper/corruption detection. To verify every file on Windows PowerShell:

```powershell
$manifest = Get-Content "cybersecurity-knowledge-base/sources-manifest.json" -Raw | ConvertFrom-Json
$failures = 0
foreach ($s in $manifest.sources) {
    $path = Join-Path "cybersecurity-knowledge-base" $s.localPath
    $actual = (Get-FileHash -Path $path -Algorithm SHA256).Hash
    if ($actual -ne $s.sha256) {
        Write-Host "MISMATCH: $($s.documentId) ($path)" -ForegroundColor Red
        $failures++
    }
}
Write-Host "Verified $($manifest.sources.Count) files. Failures: $failures"
```

---

## Connection to the RAG Pipeline

In subsequent implementation phases, the Spring Boot + Spring AI backend reads `sources-manifest.json` to:
1. Track document ingestion state and SHA-256 hashes in **PostgreSQL** (avoiding duplicate re-ingestion on startup).
2. Route each file to its format-appropriate Java document loader (`PagePdfDocumentReader`, Jsoup HTML extractor, `MarkdownDocumentReader`, RFC `.txt` reader, Jackson `.json` reader, Apache Commons `.csv` reader).
3. Clean, normalize, and chunk the extracted text while attaching `documentId`, `title`, `organization`, `originalUrl`, `category`, `language`, `publicationDate`, and `pageNumber`/`section` metadata.
4. Generate multilingual vector embeddings and store chunks + embeddings + metadata in **ChromaDB** for semantic similarity search and grounded source citations.
