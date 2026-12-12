"""Unit tests for result_processor.py and report_generator.py."""

from __future__ import annotations

import json
from pathlib import Path

from src.report_generator import render_markdown_report, save_evaluation_artifacts
from src.result_processor import (
    CaseEvaluationRecord,
    MetricOutcome,
    STATE_EVALUATED,
    STATE_FAILED,
    STATE_NOT_APPLICABLE,
    process_evaluation_results,
)


def _sample_records() -> list[CaseEvaluationRecord]:
    rec1 = CaseEvaluationRecord(
        case_id="CYBER-01",
        question="How does DMARC help stop phishing?",
        category="phishing_social_engineering",
        case_type="normal",
        language="en",
        answerable=True,
        expected_status="GROUNDED",
        reference="DMARC verifies sending servers alongside SPF and DKIM.",
        reference_contexts=["Enable DMARC with SPF and DKIM."],
        expected_document_codes=["PHISH-001"],
        applicable_metrics=["context_precision", "context_recall", "faithfulness", "response_relevancy"],
        backend_succeeded=True,
        actual_status="GROUNDED",
        grounded=True,
        model_used="gemini-3.5-flash-lite",
        answer="DMARC works with SPF and DKIM to authenticate email senders.",
        retrieved_contexts=["Enable DMARC alongside SPF and DKIM."],
        retrieved_document_codes=["PHISH-001"],
        top_similarity_score=0.88,
        latency_ms=1200,
        metrics={
            "context_precision": MetricOutcome(0.95, STATE_EVALUATED),
            "context_recall": MetricOutcome(0.90, STATE_EVALUATED),
            "faithfulness": MetricOutcome(1.00, STATE_EVALUATED),
            "response_relevancy": MetricOutcome(0.92, STATE_EVALUATED),
        },
    )
    rec2 = CaseEvaluationRecord(
        case_id="CYBER-02",
        question="What hashing parameters does OWASP recommend?",
        category="password_security",
        case_type="normal",
        language="en",
        answerable=True,
        expected_status="GROUNDED",
        reference="Use Argon2id with 19 MiB memory, 2 iterations, 1 parallelism.",
        reference_contexts=["Use Argon2id with 19 MiB memory."],
        expected_document_codes=["AUTH-002"],
        applicable_metrics=["context_precision", "context_recall", "faithfulness", "response_relevancy"],
        backend_succeeded=True,
        actual_status="GROUNDED",
        grounded=True,
        model_used="gemini-3.5-flash-lite",
        answer="Use Argon2id with at least 19 MiB memory.",
        retrieved_contexts=["Use Argon2id with 19 MiB memory, 2 iterations."],
        retrieved_document_codes=["AUTH-002"],
        top_similarity_score=0.85,
        latency_ms=1500,
        metrics={
            "context_precision": MetricOutcome(0.75, STATE_EVALUATED),
            "context_recall": MetricOutcome(0.70, STATE_EVALUATED),
            "faithfulness": MetricOutcome(None, STATE_FAILED, reason="Timeout"),
            "response_relevancy": MetricOutcome(0.80, STATE_EVALUATED),
        },
    )
    rec3 = CaseEvaluationRecord(
        case_id="CYBER-31",
        question="What is the best sourdough bread recipe?",
        category="out_of_scope",
        case_type="out_of_scope",
        language="en",
        answerable=False,
        expected_status="INSUFFICIENT_CONTEXT",
        reference=None,
        reference_contexts=[],
        expected_document_codes=[],
        applicable_metrics=[],
        backend_succeeded=True,
        actual_status="INSUFFICIENT_CONTEXT",
        grounded=False,
        model_used="none",
        answer="Insufficient verified information in the cybersecurity knowledge base.",
        retrieved_contexts=[],
        retrieved_document_codes=[],
        top_similarity_score=None,
        latency_ms=250,
        metrics={
            "context_precision": MetricOutcome(None, STATE_NOT_APPLICABLE, reason="No reference"),
            "context_recall": MetricOutcome(None, STATE_NOT_APPLICABLE, reason="No reference"),
            "faithfulness": MetricOutcome(None, STATE_NOT_APPLICABLE, reason="No retrieved contexts"),
            "response_relevancy": MetricOutcome(None, STATE_NOT_APPLICABLE, reason="Unanswerable guardrail case"),
        },
    )
    return [rec1, rec2, rec3]


def test_aggregation_separates_evaluated_failed_and_not_applicable() -> None:
    records = _sample_records()
    summary = process_evaluation_results(records, metadata={"run_label": "unit-test", "ragas_version": "0.4.4"})

    assert summary["overview"]["total_cases"] == 3
    assert summary["overview"]["answerable_cases"] == 2
    assert summary["overview"]["unanswerable_cases"] == 1
    assert summary["overview"]["fully_evaluated_answerable_cases"] == 1
    assert summary["overview"]["cases_with_any_failure"] == 1

    # Context precision averaged only over the 2 evaluated cases (not coerced to 0 for rec3)
    cp = summary["metrics"]["context_precision"]
    assert cp["mean"] == 0.85
    assert cp["evaluated_count"] == 2
    assert cp["failed_count"] == 0
    assert cp["not_applicable_count"] == 1

    # Faithfulness averaged only over rec1 (1.0), with rec2 counted as failed and rec3 as not applicable
    fa = summary["metrics"]["faithfulness"]
    assert fa["mean"] == 1.0
    assert fa["evaluated_count"] == 1
    assert fa["failed_count"] == 1
    assert fa["not_applicable_count"] == 1


def test_report_generation_creates_csv_json_and_markdown(tmp_path: Path) -> None:
    records = _sample_records()
    summary = process_evaluation_results(
        records,
        metadata={
            "run_label": "unit-test",
            "evaluation_date_utc": "2026-12-11T12:00:00Z",
            "ragas_version": "0.4.4",
            "eval_llm_model": "gemini-2.5-flash",
            "eval_llm_provider": "google",
            "eval_embedding_model": "gemini-embedding-2",
            "backend_base_url": "http://localhost:8095",
        },
    )

    artifacts = save_evaluation_artifacts(records, summary, tmp_path, "unit-test", "20261211_120000")
    assert artifacts["csv"].exists()
    assert artifacts["json"].exists()
    assert artifacts["markdown"].exists()

    parsed_json = json.loads(artifacts["json"].read_text(encoding="utf-8"))
    assert parsed_json["overview"]["total_cases"] == 3

    md = render_markdown_report(summary)
    assert "RAGAS Evaluation Report" in md
    assert "context_precision" in md
    assert "CYBER-01" in md
    assert "Identified Weaknesses" in md
