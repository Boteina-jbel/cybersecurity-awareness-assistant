# Cybersecurity RAGAS Evaluation Module

Independent Python evaluation harness for the **AI-Powered Cybersecurity Knowledge & Awareness Assistant**, using the **RAGAS (`0.4.4`)** framework to evaluate the **real Spring Boot + Spring AI + ChromaDB + Google Gemini** RAG pipeline.

> **Architectural boundary:** This module does **not** re-implement RAG in Python. It authenticates against the live Java/Spring Boot backend (`POST /api/v1/auth/login`), sends each test question to the restricted admin evaluation endpoint (`POST /api/v1/admin/evaluation/query`), receives the real generated answer and exact ChromaDB retrieved chunks, and scores retrieval and generation quality with RAGAS.

---

## Directory Layout

```text
rag-evaluation/
├── README.md                              # Windows PowerShell setup & runbook (this file)
├── RAGAS_EVALUATION_GUIDE.md              # Academic guide + 10+ professor Q&A
├── requirements.txt                       # Pinned Python dependencies (ragas==0.4.4)
├── .env.example                           # Secret-free configuration template
├── datasets/
│   └── cybersecurity_evaluation_dataset.json   # 36 EN/FR cybersecurity & guardrail cases
├── src/
│   ├── config.py                          # Environment loading & validation
│   ├── backend_client.py                  # Authenticated Spring Boot HTTP client
│   ├── dataset_loader.py                  # Dataset schema validation
│   ├── metrics_config.py                  # RAGAS 0.4.4 LLM, embeddings & 4 metrics setup
│   ├── ragas_evaluator.py                 # End-to-end RAGAS execution & error handling
│   ├── result_processor.py                # Score aggregation, breakdowns & diagnostics
│   ├── report_generator.py                # CSV, JSON, and Markdown report generation
│   └── main.py                            # CLI entry point (`python -m src.main`)
├── results/                               # Generated CSV, JSON & Markdown reports
└── tests/
    ├── test_dataset_loader.py
    ├── test_backend_client.py
    └── test_result_processor.py
```

---

## Prerequisites (Windows / PowerShell)

- **Python 3.10+** (verified on **Python 3.12.2**)
- **Docker Desktop** running with the project stack (`cyber-postgres`, `cyber-chroma`, `cyber-backend`)
- All 31 cybersecurity documents indexed in PostgreSQL + ChromaDB
- A valid **Google Gemini API key** (can reuse the project's Gemini key or provide a dedicated `EVAL_GEMINI_API_KEY`)

---

## Step-by-Step Windows PowerShell Execution

### 1. Start the Existing Docker Services (from repository root)

Open PowerShell in `C:\Users\m\Workspace-vscode-ai-projects\cybersecurity-awareness-assistant`:

```powershell
docker compose up -d
Invoke-RestMethod http://localhost:8095/actuator/health
```

Confirm `"status": "UP"`.

### 2. Create and Activate the Python Virtual Environment (from `rag-evaluation/`)

```powershell
cd rag-evaluation
python -m venv .venv
.\.venv\Scripts\Activate.ps1
```

*(If PowerShell blocks script execution, run `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass` first.)*

### 3. Install Pinned Dependencies (from `rag-evaluation/`)

```powershell
python -m pip install --upgrade pip
pip install -r requirements.txt
```

### 4. Configure Evaluation Environment Variables (from `rag-evaluation/`)

```powershell
Copy-Item .env.example .env
```

Edit `rag-evaluation\.env` and set `EVAL_GEMINI_API_KEY` (or leave it pointing to your Gemini key — if omitted, `config.py` can also fall back to `GEMINI_API_KEY` from the root `.env`):

```ini
BACKEND_BASE_URL=http://localhost:8095
BACKEND_ADMIN_EMAIL=admin@cyberassistant.local
BACKEND_ADMIN_PASSWORD=ChangeMe!Admin2026
EVAL_LLM_PROVIDER=google
EVAL_GEMINI_API_KEY=your_gemini_api_key_here
EVAL_LLM_MODEL=gemini-3.5-flash-lite
EVAL_EMBEDDING_MODEL=gemini-embedding-2
EVAL_RUN_LABEL=baseline
```

> **Judge vs. Generator Separation:** The Spring Boot application generates answers with `gemini-3.5-flash-lite` and retrieves via `gemini-embedding-001`. The RAGAS evaluator is configured independently (`EVAL_LLM_MODEL=gemini-3.5-flash-lite`, `EVAL_EMBEDDING_MODEL=gemini-embedding-2`) so the judge LLM is decoupled from the application model.

### 5. Run the Unit Tests (from `rag-evaluation/`)

```powershell
pytest -v
```

### 6. Execute the Complete RAGAS Evaluation (from `rag-evaluation/`)

Full 36-case evaluation against the live Spring Boot backend:

```powershell
python -m src.main
```

Optional CLI flags (no source code edits required):

```powershell
# Run a quick 5-case smoke test
python -m src.main --limit 5 --run-label smoke

# Run an experiment comparison after changing ONE backend parameter (e.g. RAG_TOP_K=7)
python -m src.main --run-label exp_topk_7
```

---

## Where to Find Generated Results

All outputs are saved under `rag-evaluation/results/`:

1. `ragas_results_<run_label>_<timestamp>.csv` — Per-case tabular scores (`0.0–1.0`), metric states (`EVALUATED`, `NOT_APPLICABLE`, `FAILED`), latency, and retrieved document codes.
2. `ragas_results_<run_label>_<timestamp>.json` (and `latest_<run_label>_results.json`) — Complete structured run metadata, aggregate metrics, per-category/case-type/language breakdowns, retrieved contexts, and generated answers.
3. `ragas_report_<run_label>_<timestamp>.md` (and `latest_<run_label>_report.md`) — Human-readable evaluation summary report with strengths, weaknesses, failed/mismatched cases, and improvement recommendations.

---

## Interpreting the Metrics

| Metric | Range | What It Evaluates | What a Low Score Suggests |
| :--- | :---: | :--- | :--- |
| **Context Precision** | `0.0 – 1.0` | Whether ChromaDB ranks relevant chunks higher than irrelevant chunks | Noisy chunks, boilerplate headers, loose similarity threshold, or need for reranking |
| **Context Recall** | `0.0 – 1.0` | Whether retrieved chunks contain all facts required by the reference answer | `RAG_TOP_K` too small, suboptimal chunking/overlap, or missing corpus coverage |
| **Faithfulness** | `0.0 – 1.0` | Whether claims in the generated answer are supported by retrieved contexts | Hallucination, over-extrapolation beyond `<retrieved_context>`, or prompt weakness |
| **Response Relevancy** | `0.0 – 1.0` | Whether the generated answer directly and completely addresses the user query | Off-topic verbosity, incomplete answers, or misaligned prompt structure |

For full academic explanations, mathematical intuition, and professor defense Q&A, see [RAGAS_EVALUATION_GUIDE.md](RAGAS_EVALUATION_GUIDE.md).
