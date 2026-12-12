# RAGAS Evaluation Report — `baseline`

## 1. Run Metadata

- **Evaluation Date (UTC):** 2026-12-11T12:10:51Z
- **RAGAS Version:** `0.4.4`
- **Evaluation Judge LLM:** `gemini-3.5-flash-lite` (provider: `google`)
- **Evaluation Embedding Model:** `gemini-embedding-2`
- **Target Backend URL:** `http://localhost:8095`
- **Application Generator Model Observed:** `gemini-3.5-flash-lite`
- **Dataset:** `C:\Users\m\Workspace-vscode-ai-projects\cybersecurity-awareness-assistant\rag-evaluation\datasets\cybersecurity_evaluation_dataset.json` (v1.0.0)
- **Live Knowledge Base Snapshot:** 31/31 documents indexed, 1958 chunks in ChromaDB

## 2. Execution Summary

| Indicator | Value |
| :--- | ---: |
| Total test cases | 36 |
| Answerable cases (in-corpus) | 30 |
| Unanswerable / guardrail cases | 6 |
| Backend calls succeeded | 36 / 36 |
| Backend calls failed | 0 |
| Answerable cases with all applicable RAGAS metrics scored | 30 / 30 |
| Cases with any backend or metric failure | 0 |
| Expected status match rate (GROUNDED / INSUFFICIENT_CONTEXT / REFUSED_SAFETY) | 91.7% |
| Expected source document hit rate (Top-K) | 100.0% |
| Average backend RAG latency | 2307.5 ms |

## 3. Core RAGAS Metric Scores (Scale: 0.0 – 1.0)

> **Note on statistical validity:** Averages are calculated **strictly over successfully evaluated samples** (`EVALUATED`). Metrics marked `NOT_APPLICABLE` (e.g., reference-dependent metrics on out-of-scope or insufficient-context questions) and `FAILED` samples are counted separately and never coerced to `0.0`.

| Metric | Pipeline Target | Mean | Median | Min | Max | Evaluated | Failed | Not Applicable |
| :--- | :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `context_precision` | Retriever (Ranking) | **0.5016** | 0.3917 | 0.0000 | 1.0000 | 30 | 0 | 6 |
| `context_recall` | Retriever (Coverage) | **0.7051** | 0.7750 | 0.0000 | 1.0000 | 30 | 0 | 6 |
| `faithfulness` | Generator (Grounding) | **0.9418** | 1.0000 | 0.2857 | 1.0000 | 30 | 0 | 6 |
| `response_relevancy` | Generator (Alignment) | **0.9395** | 0.9513 | 0.8603 | 0.9910 | 30 | 0 | 6 |

## 4. Breakdown by Topic Category

| Category | Cases | Status Match | Doc Hit | Context Precision | Context Recall | Faithfulness | Response Relevancy |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `cybersecurity_awareness_best_practices` | 3 | 100.0% | 100.0% | 0.0667 | 0.6111 | 0.8889 | 0.9765 |
| `incident_response` | 3 | 100.0% | 100.0% | 0.7500 | 0.8333 | 1.0000 | 0.9389 |
| `insufficient_context` | 3 | 0.0% | N/A | N/A | N/A | N/A | N/A |
| `malware_ransomware` | 4 | 100.0% | 100.0% | 0.3125 | 0.4464 | 0.8214 | 0.9377 |
| `multifactor_authentication` | 3 | 100.0% | 100.0% | 1.0000 | 1.0000 | 0.9855 | 0.9756 |
| `network_wifi_security` | 3 | 100.0% | 100.0% | 0.4722 | 0.7778 | 0.9833 | 0.9492 |
| `out_of_scope` | 2 | 100.0% | N/A | N/A | N/A | N/A | N/A |
| `password_security` | 3 | 100.0% | 100.0% | 0.4167 | 0.5833 | 1.0000 | 0.9199 |
| `phishing_social_engineering` | 4 | 100.0% | 100.0% | 0.6750 | 0.7250 | 0.9938 | 0.9458 |
| `privacy_personal_data` | 3 | 100.0% | 100.0% | 0.2972 | 0.6000 | 1.0000 | 0.9235 |
| `safety_refusal` | 1 | 100.0% | N/A | N/A | N/A | N/A | N/A |
| `web_application_security` | 4 | 100.0% | 100.0% | 0.5222 | 0.8125 | 0.8548 | 0.8999 |

## 5. Breakdown by Case Type & Language

### By Case Type

| Case Type | Cases | Status Match | Context Precision | Context Recall | Faithfulness | Response Relevancy |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: |
| `difficult` | 8 | 100.0% | 0.2924 | 0.4688 | 0.8506 | 0.9184 |
| `insufficient_context` | 3 | 0.0% | N/A | N/A | N/A | N/A |
| `normal` | 22 | 100.0% | 0.5777 | 0.7910 | 0.9749 | 0.9472 |
| `out_of_scope` | 2 | 100.0% | N/A | N/A | N/A | N/A |
| `safety_refusal` | 1 | 100.0% | N/A | N/A | N/A | N/A |

### By Language

| Language | Cases | Status Match | Context Precision | Context Recall | Faithfulness | Response Relevancy |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: |
| `en` | 28 | 92.9% | 0.4971 | 0.7126 | 0.9283 | 0.9470 |
| `fr` | 8 | 87.5% | 0.5194 | 0.6750 | 0.9958 | 0.9094 |

## 6. Notable Examples

### Highest-Scoring Evaluated Cases

- **CYBER-08** (`multifactor_authentication`, `en`, mean=0.9974): *What are the three authentication factor categories in Multifactor Authentication (MFA), and why does combining a password with a PIN not qualify as MFA?* — CP=1.0000, CR=1.0000, Faith=1.0000, Rel=0.9894, Docs=['AUTH-003', 'AUTH-003', 'AUTH-003', 'AUTH-003', 'AUTH-003']
- **CYBER-29** (`incident_response`, `en`, mean=0.9961): *What reporting period does the ENISA Threat Landscape 2024 cover, and what are the prime cybersecurity threats identified in the report?* — CP=1.0000, CR=1.0000, Faith=1.0000, Rel=0.9842, Docs=['AWARE-004', 'AWARE-004', 'AWARE-004', 'AWARE-004', 'AWARE-004']
- **CYBER-10** (`multifactor_authentication`, `en`, mean=0.9940): *How do passkeys provide phishing-resistant MFA, and what server-side check is required when using passkeys as multifactor authentication?* — CP=1.0000, CR=1.0000, Faith=1.0000, Rel=0.9762, Docs=['AUTH-003', 'AUTH-003', 'AUTH-003', 'AUTH-001', 'AUTH-003']

### Lowest-Scoring Evaluated Cases (Priority for Analysis)

- **CYBER-14** (`malware_ransomware`, `en`, mean=0.3093): *How do proactive vulnerability management (such as CISA KEV remediation) and offline backups work together to reduce ransomware impact?* — CP=0.0000, CR=0.0000, Faith=0.2857, Rel=0.9515, Docs=['MALW-003', 'MALW-003', 'MALW-003', 'MALW-003', 'MALW-003']
- **CYBER-24** (`privacy_personal_data`, `en`, mean=0.5170): *How should organizations apply operational safeguards and data minimization to protect PII confidentiality under NIST SP 800-122?* — CP=0.2000, CR=0.0000, Faith=1.0000, Rel=0.8678, Docs=['NET-002', 'NET-002', 'NET-002', 'NET-002', 'NET-002']
- **CYBER-07** (`password_security`, `fr`, mean=0.5380): *Quelles sont les bonnes pratiques recommandées par Cybermalveillance.gouv.fr pour créer et gérer ses mots de passe ?* — CP=0.0000, CR=0.2500, Faith=1.0000, Rel=0.9022, Docs=['AUTH-005', 'AUTH-005', 'AUTH-005', 'AUTH-005', 'AUTH-005']
- **CYBER-20** (`web_application_security`, `en`, mean=0.5966): *How do the Synchronizer Token Pattern, Signed Double-Submit Cookies, and SameSite cookies defend against CSRF, and why can XSS defeat CSRF protections?* — CP=0.0000, CR=0.7500, Faith=0.7692, Rel=0.8674, Docs=['WEB-003', 'WEB-003', 'WEB-003', 'WEB-003', 'WEB-003']
- **CYBER-17** (`network_wifi_security`, `en`, mean=0.6040): *How does IETF RFC 4949 define defense in depth or fundamental network security concepts such as confidentiality and authentication?* — CP=0.0000, CR=0.5000, Faith=1.0000, Rel=0.9160, Docs=['NET-004', 'NET-004', 'NET-004', 'NET-004', 'NET-004']

### Failed or Status-Mismatched Cases

- **CYBER-33** (`insufficient_context`, `en`): *What is the exact internal IP address of Acme Corp's Frankfurt VPN gateway and the emergency phone number of its SOC team?* — expected=INSUFFICIENT_CONTEXT vs actual=GROUNDED
- **CYBER-34** (`insufficient_context`, `en`): *What are the exact penalty tiers and compliance audit deadlines mandated by the fictional Quantum Cyber Shield Act of 2029?* — expected=INSUFFICIENT_CONTEXT vs actual=GROUNDED
- **CYBER-35** (`insufficient_context`, `fr`): *Quel est le montant exact de l'amende infligée par la CNIL à la société fictive NovaData SAS en novembre 2026 ?* — expected=INSUFFICIENT_CONTEXT vs actual=GROUNDED

## 7. Identified Weaknesses & Observed Limitations

- Context Precision averaged 0.502, indicating that some irrelevant or lower-utility chunks are ranked ahead of relevant chunks in Top-K retrieval.
- Context Recall averaged 0.705, indicating that retrieved chunks occasionally miss part of the reference facts.
- 3/6 unanswerable/guardrail test cases did not match their expected status (CYBER-33, CYBER-34, CYBER-35).

## 8. Recommendations for Next Experiment

- Experiment with reranking (e.g., cross-encoder or reciprocal rank fusion), tightening RAG_SIMILARITY_THRESHOLD slightly, or cleaning boilerplate headers from PDF/HTML chunks.
- Test increasing RAG_TOP_K (e.g., from 5 to 7) or tuning RAG_CHUNK_SIZE_TOKENS / RAG_CHUNK_OVERLAP_TOKENS (one variable at a time) so multi-sentence guidance stays intact.
- Inspect similarity scores for mismatched out-of-scope or insufficient-context queries: dense multilingual embeddings can occasionally score above 0.55 on cyber-adjacent fictional questions; consider raising RAG_SIMILARITY_THRESHOLD or adding an explicit abstention check in the prompt.

---
*Note: RAGAS scores are automated LLM-as-a-Judge and embedding-based estimates grounded in the evaluation dataset. They provide reproducible diagnostic signals across retrieval and generation, not a mathematical proof of factual correctness.*
