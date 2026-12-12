"""Report and artifact generator (CSV, JSON, and Markdown summary report)."""

from __future__ import annotations

import json
from pathlib import Path
from typing import Any

import pandas as pd

from src.result_processor import CaseEvaluationRecord, METRIC_NAMES


def _fmt_score(value: Any) -> str:
    if value is None:
        return "N/A"
    return f"{float(value):.4f}"


def _fmt_pct(value: Any) -> str:
    if value is None:
        return "N/A"
    return f"{float(value) * 100:.1f}%"


def save_evaluation_artifacts(
    records: list[CaseEvaluationRecord],
    summary: dict[str, Any],
    results_dir: Path,
    run_label: str,
    timestamp_slug: str,
) -> dict[str, Path]:
    """Persist CSV, detailed JSON, and Markdown summary report into results_dir."""
    results_dir.mkdir(parents=True, exist_ok=True)

    csv_path = results_dir / f"ragas_results_{run_label}_{timestamp_slug}.csv"
    json_path = results_dir / f"ragas_results_{run_label}_{timestamp_slug}.json"
    md_path = results_dir / f"ragas_report_{run_label}_{timestamp_slug}.md"

    # Also write stable "latest" files for easy reference and baseline comparisons
    latest_json_path = results_dir / f"latest_{run_label}_results.json"
    latest_md_path = results_dir / f"latest_{run_label}_report.md"

    # 1. Per-case CSV
    df = pd.DataFrame([r.to_flat_csv_row() for r in records])
    df.to_csv(csv_path, index=False, encoding="utf-8")

    # 2. Detailed JSON
    json_text = json.dumps(summary, indent=2, ensure_ascii=False)
    json_path.write_text(json_text, encoding="utf-8")
    latest_json_path.write_text(json_text, encoding="utf-8")

    # 3. Markdown Report
    md_text = render_markdown_report(summary)
    md_path.write_text(md_text, encoding="utf-8")
    latest_md_path.write_text(md_text, encoding="utf-8")

    return {
        "csv": csv_path,
        "json": json_path,
        "markdown": md_path,
        "latest_json": latest_json_path,
        "latest_markdown": latest_md_path,
    }


def render_markdown_report(summary: dict[str, Any]) -> str:
    """Render a structured, academically defensible Markdown evaluation report."""
    meta = summary["metadata"]
    ov = summary["overview"]
    metrics = summary["metrics"]

    lines: list[str] = [
        f"# RAGAS Evaluation Report — `{meta.get('run_label', 'baseline')}`",
        "",
        "## 1. Run Metadata",
        "",
        f"- **Evaluation Date (UTC):** {meta.get('evaluation_date_utc', 'unknown')}",
        f"- **RAGAS Version:** `{meta.get('ragas_version', 'unknown')}`",
        f"- **Evaluation Judge LLM:** `{meta.get('eval_llm_model', 'unknown')}` (provider: `{meta.get('eval_llm_provider', 'unknown')}`)",
        f"- **Evaluation Embedding Model:** `{meta.get('eval_embedding_model', 'unknown')}`",
        f"- **Target Backend URL:** `{meta.get('backend_base_url', 'unknown')}`",
        f"- **Application Generator Model Observed:** `{meta.get('application_models_observed', 'unknown')}`",
        f"- **Dataset:** `{meta.get('dataset_path', 'unknown')}` (v{meta.get('dataset_version', '1.0.0')})",
    ]

    kb_stats = meta.get("knowledge_base_stats")
    if isinstance(kb_stats, dict):
        lines.append(
            f"- **Live Knowledge Base Snapshot:** {kb_stats.get('indexedDocuments', '?')}/{kb_stats.get('totalDocuments', '?')} documents indexed, "
            f"{kb_stats.get('totalChunks', '?')} chunks in ChromaDB"
        )

    lines.extend(
        [
            "",
            "## 2. Execution Summary",
            "",
            "| Indicator | Value |",
            "| :--- | ---: |",
            f"| Total test cases | {ov['total_cases']} |",
            f"| Answerable cases (in-corpus) | {ov['answerable_cases']} |",
            f"| Unanswerable / guardrail cases | {ov['unanswerable_cases']} |",
            f"| Backend calls succeeded | {ov['backend_succeeded_cases']} / {ov['total_cases']} |",
            f"| Backend calls failed | {ov['backend_failed_cases']} |",
            f"| Answerable cases with all applicable RAGAS metrics scored | {ov['fully_evaluated_answerable_cases']} / {ov['answerable_cases']} |",
            f"| Cases with any backend or metric failure | {ov['cases_with_any_failure']} |",
            f"| Expected status match rate (GROUNDED / INSUFFICIENT_CONTEXT / REFUSED_SAFETY) | {_fmt_pct(ov['overall_status_match_rate'])} |",
            f"| Expected source document hit rate (Top-K) | {_fmt_pct(ov['expected_doc_hit_rate'])} |",
            f"| Average backend RAG latency | {ov['avg_latency_ms']} ms |" if ov["avg_latency_ms"] is not None else "| Average backend RAG latency | N/A |",
            "",
            "## 3. Core RAGAS Metric Scores (Scale: 0.0 – 1.0)",
            "",
            "> **Note on statistical validity:** Averages are calculated **strictly over successfully evaluated samples** (`EVALUATED`). "
            "Metrics marked `NOT_APPLICABLE` (e.g., reference-dependent metrics on out-of-scope or insufficient-context questions) and `FAILED` samples are counted separately and never coerced to `0.0`.",
            "",
            "| Metric | Pipeline Target | Mean | Median | Min | Max | Evaluated | Failed | Not Applicable |",
            "| :--- | :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |",
        ]
    )

    metric_targets = {
        "context_precision": "Retriever (Ranking)",
        "context_recall": "Retriever (Coverage)",
        "faithfulness": "Generator (Grounding)",
        "response_relevancy": "Generator (Alignment)",
    }

    for name in METRIC_NAMES:
        m = metrics[name]
        lines.append(
            f"| `{name}` | {metric_targets[name]} | **{_fmt_score(m['mean'])}** | "
            f"{_fmt_score(m['median'])} | {_fmt_score(m['min'])} | {_fmt_score(m['max'])} | "
            f"{m['evaluated_count']} | {m['failed_count']} | {m['not_applicable_count']} |"
        )

    lines.extend(
        [
            "",
            "## 4. Breakdown by Topic Category",
            "",
            "| Category | Cases | Status Match | Doc Hit | Context Precision | Context Recall | Faithfulness | Response Relevancy |",
            "| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |",
        ]
    )

    for cat, stats in summary["by_category"].items():
        cm = stats["metrics"]
        lines.append(
            f"| `{cat}` | {stats['total_cases']} | {_fmt_pct(stats['status_match_rate'])} | "
            f"{_fmt_pct(stats['expected_doc_hit_rate'])} | "
            f"{_fmt_score(cm['context_precision']['mean'])} | "
            f"{_fmt_score(cm['context_recall']['mean'])} | "
            f"{_fmt_score(cm['faithfulness']['mean'])} | "
            f"{_fmt_score(cm['response_relevancy']['mean'])} |"
        )

    lines.extend(
        [
            "",
            "## 5. Breakdown by Case Type & Language",
            "",
            "### By Case Type",
            "",
            "| Case Type | Cases | Status Match | Context Precision | Context Recall | Faithfulness | Response Relevancy |",
            "| :--- | ---: | ---: | ---: | ---: | ---: | ---: |",
        ]
    )
    for ct, stats in summary["by_case_type"].items():
        cm = stats["metrics"]
        lines.append(
            f"| `{ct}` | {stats['total_cases']} | {_fmt_pct(stats['status_match_rate'])} | "
            f"{_fmt_score(cm['context_precision']['mean'])} | "
            f"{_fmt_score(cm['context_recall']['mean'])} | "
            f"{_fmt_score(cm['faithfulness']['mean'])} | "
            f"{_fmt_score(cm['response_relevancy']['mean'])} |"
        )

    lines.extend(
        [
            "",
            "### By Language",
            "",
            "| Language | Cases | Status Match | Context Precision | Context Recall | Faithfulness | Response Relevancy |",
            "| :--- | ---: | ---: | ---: | ---: | ---: | ---: |",
        ]
    )
    for lang, stats in summary["by_language"].items():
        cm = stats["metrics"]
        lines.append(
            f"| `{lang}` | {stats['total_cases']} | {_fmt_pct(stats['status_match_rate'])} | "
            f"{_fmt_score(cm['context_precision']['mean'])} | "
            f"{_fmt_score(cm['context_recall']['mean'])} | "
            f"{_fmt_score(cm['faithfulness']['mean'])} | "
            f"{_fmt_score(cm['response_relevancy']['mean'])} |"
        )

    lines.extend(
        [
            "",
            "## 6. Notable Examples",
            "",
            "### Highest-Scoring Evaluated Cases",
            "",
        ]
    )
    strongest = summary.get("strongest_examples") or []
    if strongest:
        for ex in strongest[:3]:
            em = ex["metrics"]
            lines.append(
                f"- **{ex['case_id']}** (`{ex['category']}`, `{ex['language']}`, mean={_fmt_score(ex['mean_evaluated_score'])}): "
                f"*{ex['question']}* — "
                f"CP={_fmt_score(em.get('context_precision', {}).get('score'))}, "
                f"CR={_fmt_score(em.get('context_recall', {}).get('score'))}, "
                f"Faith={_fmt_score(em.get('faithfulness', {}).get('score'))}, "
                f"Rel={_fmt_score(em.get('response_relevancy', {}).get('score'))}, "
                f"Docs={ex['retrieved_document_codes']}"
            )
    else:
        lines.append("- None available.")

    lines.extend(["", "### Lowest-Scoring Evaluated Cases (Priority for Analysis)", ""])
    weakest = summary.get("weakest_examples") or []
    if weakest:
        for ex in weakest[:5]:
            em = ex["metrics"]
            lines.append(
                f"- **{ex['case_id']}** (`{ex['category']}`, `{ex['language']}`, mean={_fmt_score(ex['mean_evaluated_score'])}): "
                f"*{ex['question']}* — "
                f"CP={_fmt_score(em.get('context_precision', {}).get('score'))}, "
                f"CR={_fmt_score(em.get('context_recall', {}).get('score'))}, "
                f"Faith={_fmt_score(em.get('faithfulness', {}).get('score'))}, "
                f"Rel={_fmt_score(em.get('response_relevancy', {}).get('score'))}, "
                f"Docs={ex['retrieved_document_codes']}"
            )
    else:
        lines.append("- None available.")

    mismatched = summary.get("failed_or_mismatched_cases") or []
    lines.extend(["", "### Failed or Status-Mismatched Cases", ""])
    if mismatched:
        for ex in mismatched:
            err_notes = [
                f"{m}:{o['reason']}"
                for m, o in ex.get("metrics", {}).items()
                if o.get("state") == "FAILED"
            ]
            note_parts = []
            if ex.get("backend_error"):
                note_parts.append(f"backend_error={ex['backend_error']}")
            if not ex.get("status_matched"):
                note_parts.append(f"expected={ex['expected_status']} vs actual={ex['actual_status']}")
            if err_notes:
                note_parts.append("; ".join(err_notes))
            lines.append(
                f"- **{ex['case_id']}** (`{ex['case_type']}`, `{ex['language']}`): *{ex['question']}* — "
                + (" | ".join(note_parts) if note_parts else "check detailed JSON")
            )
    else:
        lines.append("- None! All cases succeeded and matched their expected RAG status.")

    diag = summary.get("diagnostics", {})
    lines.extend(["", "## 7. Identified Weaknesses & Observed Limitations", ""])
    for item in diag.get("weaknesses", []):
        lines.append(f"- {item}")

    lines.extend(["", "## 8. Recommendations for Next Experiment", ""])
    for item in diag.get("recommendations", []):
        lines.append(f"- {item}")

    lines.extend(
        [
            "",
            "---",
            "*Note: RAGAS scores are automated LLM-as-a-Judge and embedding-based estimates grounded in the evaluation dataset. "
            "They provide reproducible diagnostic signals across retrieval and generation, not a mathematical proof of factual correctness.*",
            "",
        ]
    )

    return "\n".join(lines)
