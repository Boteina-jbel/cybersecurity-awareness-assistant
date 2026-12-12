"""Result aggregation, per-category analysis, and diagnostic summaries for RAGAS runs."""

from __future__ import annotations

import statistics
from dataclasses import dataclass, field
from typing import Any, Optional


METRIC_NAMES = (
    "context_precision",
    "context_recall",
    "faithfulness",
    "response_relevancy",
)

STATE_EVALUATED = "EVALUATED"
STATE_NOT_APPLICABLE = "NOT_APPLICABLE"
STATE_FAILED = "FAILED"


@dataclass
class MetricOutcome:
    """Result of evaluating a single RAGAS metric on a single test case."""

    score: Optional[float]
    state: str  # EVALUATED | NOT_APPLICABLE | FAILED
    reason: Optional[str] = None

    def to_dict(self) -> dict[str, Any]:
        return {
            "score": round(self.score, 4) if self.score is not None else None,
            "state": self.state,
            "reason": self.reason,
        }


@dataclass
class CaseEvaluationRecord:
    """Complete record for one evaluation test case (backend output + RAGAS scores)."""

    case_id: str
    question: str
    category: str
    case_type: str
    language: str
    answerable: bool
    expected_status: str
    reference: Optional[str]
    reference_contexts: list[str]
    expected_document_codes: list[str]
    applicable_metrics: list[str]

    # Backend execution fields
    backend_succeeded: bool
    backend_error: Optional[str] = None
    actual_status: Optional[str] = None
    grounded: Optional[bool] = None
    model_used: Optional[str] = None
    answer: Optional[str] = None
    retrieved_contexts: list[str] = field(default_factory=list)
    retrieved_document_codes: list[str] = field(default_factory=list)
    top_similarity_score: Optional[float] = None
    citations: list[dict[str, Any]] = field(default_factory=list)
    latency_ms: int = 0

    # Per-metric RAGAS outcomes
    metrics: dict[str, MetricOutcome] = field(default_factory=dict)

    @property
    def status_matched(self) -> bool:
        return self.backend_succeeded and self.actual_status == self.expected_status

    @property
    def expected_doc_hit(self) -> Optional[bool]:
        if not self.expected_document_codes:
            return None
        if not self.backend_succeeded:
            return False
        retrieved_set = set(self.retrieved_document_codes)
        return any(code in retrieved_set for code in self.expected_document_codes)

    @property
    def mean_evaluated_score(self) -> Optional[float]:
        scores = [
            outcome.score
            for outcome in self.metrics.values()
            if outcome.state == STATE_EVALUATED and outcome.score is not None
        ]
        if not scores:
            return None
        return sum(scores) / len(scores)

    def to_flat_csv_row(self) -> dict[str, Any]:
        row: dict[str, Any] = {
            "case_id": self.case_id,
            "category": self.category,
            "case_type": self.case_type,
            "language": self.language,
            "answerable": self.answerable,
            "expected_status": self.expected_status,
            "actual_status": self.actual_status or "",
            "status_matched": self.status_matched,
            "backend_succeeded": self.backend_succeeded,
            "backend_error": self.backend_error or "",
            "model_used": self.model_used or "",
            "latency_ms": self.latency_ms,
            "retrieved_context_count": len(self.retrieved_contexts),
            "retrieved_document_codes": ";".join(self.retrieved_document_codes),
            "expected_document_codes": ";".join(self.expected_document_codes),
            "expected_doc_hit": "" if self.expected_doc_hit is None else self.expected_doc_hit,
            "top_similarity_score": round(self.top_similarity_score, 4) if self.top_similarity_score is not None else "",
        }
        for metric_name in METRIC_NAMES:
            outcome = self.metrics.get(metric_name)
            row[metric_name] = (
                round(outcome.score, 4)
                if outcome and outcome.state == STATE_EVALUATED and outcome.score is not None
                else ""
            )
            row[f"{metric_name}_state"] = outcome.state if outcome else STATE_NOT_APPLICABLE
            row[f"{metric_name}_note"] = (outcome.reason or "") if outcome else ""
        row["question"] = self.question
        row["answer"] = self.answer or ""
        return row

    def to_detailed_dict(self) -> dict[str, Any]:
        return {
            "case_id": self.case_id,
            "question": self.question,
            "category": self.category,
            "case_type": self.case_type,
            "language": self.language,
            "answerable": self.answerable,
            "expected_status": self.expected_status,
            "actual_status": self.actual_status,
            "status_matched": self.status_matched,
            "grounded": self.grounded,
            "backend_succeeded": self.backend_succeeded,
            "backend_error": self.backend_error,
            "model_used": self.model_used,
            "latency_ms": self.latency_ms,
            "retrieved_context_count": len(self.retrieved_contexts),
            "retrieved_document_codes": self.retrieved_document_codes,
            "expected_document_codes": self.expected_document_codes,
            "expected_doc_hit": self.expected_doc_hit,
            "top_similarity_score": round(self.top_similarity_score, 4)
            if self.top_similarity_score is not None
            else None,
            "applicable_metrics": self.applicable_metrics,
            "metrics": {name: self.metrics[name].to_dict() for name in METRIC_NAMES if name in self.metrics},
            "mean_evaluated_score": round(self.mean_evaluated_score, 4)
            if self.mean_evaluated_score is not None
            else None,
            "reference": self.reference,
            "reference_contexts": self.reference_contexts,
            "answer": self.answer,
            "retrieved_contexts": self.retrieved_contexts,
            "citations": self.citations,
        }


def _aggregate_metric(records: list[CaseEvaluationRecord], metric_name: str) -> dict[str, Any]:
    evaluated_scores: list[float] = []
    failed_count = 0
    not_applicable_count = 0

    for record in records:
        outcome = record.metrics.get(metric_name)
        if outcome is None or outcome.state == STATE_NOT_APPLICABLE:
            not_applicable_count += 1
        elif outcome.state == STATE_FAILED:
            failed_count += 1
        elif outcome.state == STATE_EVALUATED and outcome.score is not None:
            evaluated_scores.append(outcome.score)
        else:
            failed_count += 1

    if evaluated_scores:
        mean_val = round(sum(evaluated_scores) / len(evaluated_scores), 4)
        median_val = round(statistics.median(evaluated_scores), 4)
        min_val = round(min(evaluated_scores), 4)
        max_val = round(max(evaluated_scores), 4)
    else:
        mean_val = median_val = min_val = max_val = None

    return {
        "mean": mean_val,
        "median": median_val,
        "min": min_val,
        "max": max_val,
        "evaluated_count": len(evaluated_scores),
        "failed_count": failed_count,
        "not_applicable_count": not_applicable_count,
    }


def _aggregate_group(records: list[CaseEvaluationRecord]) -> dict[str, Any]:
    backend_ok = sum(1 for r in records if r.backend_succeeded)
    status_ok = sum(1 for r in records if r.status_matched)
    latencies = [r.latency_ms for r in records if r.backend_succeeded and r.latency_ms > 0]
    doc_hits = [r.expected_doc_hit for r in records if r.expected_doc_hit is not None]

    return {
        "total_cases": len(records),
        "backend_succeeded": backend_ok,
        "backend_failed": len(records) - backend_ok,
        "status_matched": status_ok,
        "status_match_rate": round(status_ok / len(records), 4) if records else None,
        "expected_doc_hit_rate": round(sum(1 for h in doc_hits if h) / len(doc_hits), 4) if doc_hits else None,
        "avg_latency_ms": round(sum(latencies) / len(latencies), 1) if latencies else None,
        "metrics": {name: _aggregate_metric(records, name) for name in METRIC_NAMES},
    }


def process_evaluation_results(
    records: list[CaseEvaluationRecord],
    metadata: dict[str, Any],
) -> dict[str, Any]:
    """Aggregate scores, group breakdowns, notable examples, and diagnostic insights."""
    answerable_records = [r for r in records if r.answerable]
    unanswerable_records = [r for r in records if not r.answerable]

    # Separate metric-level success vs failure clearly
    fully_evaluated_answerable = sum(
        1
        for r in answerable_records
        if r.backend_succeeded
        and all(
            (r.metrics.get(m) is not None and r.metrics[m].state == STATE_EVALUATED)
            for m in r.applicable_metrics
        )
    )
    partially_or_failed_cases = sum(
        1
        for r in records
        if (not r.backend_succeeded)
        or any(outcome.state == STATE_FAILED for outcome in r.metrics.values())
    )

    # Group by category, case_type, language
    by_category: dict[str, list[CaseEvaluationRecord]] = {}
    by_case_type: dict[str, list[CaseEvaluationRecord]] = {}
    by_language: dict[str, list[CaseEvaluationRecord]] = {}

    for r in records:
        by_category.setdefault(r.category, []).append(r)
        by_case_type.setdefault(r.case_type, []).append(r)
        by_language.setdefault(r.language, []).append(r)

    category_summary = {cat: _aggregate_group(group) for cat, group in sorted(by_category.items())}
    case_type_summary = {ct: _aggregate_group(group) for ct, group in sorted(by_case_type.items())}
    language_summary = {lang: _aggregate_group(group) for lang, group in sorted(by_language.items())}

    # Identify strongest and weakest evaluated answerable cases for qualitative review
    scored_answerable = [
        r for r in answerable_records if r.mean_evaluated_score is not None
    ]
    scored_answerable.sort(key=lambda r: r.mean_evaluated_score or 0.0)

    weakest_cases = [r.to_detailed_dict() for r in scored_answerable[:5]]
    strongest_cases = [r.to_detailed_dict() for r in list(reversed(scored_answerable[-5:]))]
    failed_or_mismatched = [
        r.to_detailed_dict()
        for r in records
        if (not r.backend_succeeded)
        or (not r.status_matched)
        or any(o.state == STATE_FAILED for o in r.metrics.values())
    ]

    overall = _aggregate_group(records)
    diagnostics = build_diagnostics(overall, unanswerable_records, records)

    return {
        "metadata": metadata,
        "overview": {
            "total_cases": len(records),
            "answerable_cases": len(answerable_records),
            "unanswerable_cases": len(unanswerable_records),
            "backend_succeeded_cases": overall["backend_succeeded"],
            "backend_failed_cases": overall["backend_failed"],
            "fully_evaluated_answerable_cases": fully_evaluated_answerable,
            "cases_with_any_failure": partially_or_failed_cases,
            "overall_status_match_rate": overall["status_match_rate"],
            "expected_doc_hit_rate": overall["expected_doc_hit_rate"],
            "avg_latency_ms": overall["avg_latency_ms"],
        },
        "metrics": overall["metrics"],
        "by_category": category_summary,
        "by_case_type": case_type_summary,
        "by_language": language_summary,
        "unanswerable_behavior": _aggregate_group(unanswerable_records),
        "diagnostics": diagnostics,
        "strongest_examples": strongest_cases,
        "weakest_examples": weakest_cases,
        "failed_or_mismatched_cases": failed_or_mismatched,
        "cases": [r.to_detailed_dict() for r in records],
    }


def build_diagnostics(
    overall: dict[str, Any],
    unanswerable_records: list[CaseEvaluationRecord],
    all_records: list[CaseEvaluationRecord],
) -> dict[str, list[str]]:
    """Generate data-driven observations and targeted engineering recommendations."""
    weaknesses: list[str] = []
    recommendations: list[str] = []

    metrics = overall["metrics"]
    cp = metrics["context_precision"]["mean"]
    cr = metrics["context_recall"]["mean"]
    fa = metrics["faithfulness"]["mean"]
    rr = metrics["response_relevancy"]["mean"]

    if cp is not None and cp < 0.80:
        weaknesses.append(
            f"Context Precision averaged {cp:.3f}, indicating that some irrelevant or lower-utility chunks are ranked ahead of relevant chunks in Top-K retrieval."
        )
        recommendations.append(
            "Experiment with reranking (e.g., cross-encoder or reciprocal rank fusion), tightening RAG_SIMILARITY_THRESHOLD slightly, or cleaning boilerplate headers from PDF/HTML chunks."
        )

    if cr is not None and cr < 0.80:
        weaknesses.append(
            f"Context Recall averaged {cr:.3f}, indicating that retrieved chunks occasionally miss part of the reference facts."
        )
        recommendations.append(
            "Test increasing RAG_TOP_K (e.g., from 5 to 7) or tuning RAG_CHUNK_SIZE_TOKENS / RAG_CHUNK_OVERLAP_TOKENS (one variable at a time) so multi-sentence guidance stays intact."
        )

    if fa is not None and fa < 0.85:
        weaknesses.append(
            f"Faithfulness averaged {fa:.3f}, meaning some generated statements go beyond or loosely extrapolate from the retrieved excerpts."
        )
        recommendations.append(
            "Tighten PromptBuilder grounding instructions so the generator strictly avoids adding unretrieved background claims, and review low-faithfulness cases to inspect whether extra general knowledge leaked into answers."
        )

    if rr is not None and rr < 0.80:
        weaknesses.append(
            f"Response Relevancy averaged {rr:.3f}, suggesting some responses are verbose, indirect, or only partially aligned with the exact user question."
        )
        recommendations.append(
            "Refine the answer structure guidance in PromptBuilder to address the user's core question concisely first before listing secondary supporting details."
        )

    # Check unanswerable / insufficient-context / out-of-scope behavior
    mismatched_unanswerable = [r for r in unanswerable_records if not r.status_matched]
    if mismatched_unanswerable:
        ids = ", ".join(r.case_id for r in mismatched_unanswerable)
        weaknesses.append(
            f"{len(mismatched_unanswerable)}/{len(unanswerable_records)} unanswerable/guardrail test cases did not match their expected status ({ids})."
        )
        recommendations.append(
            "Inspect similarity scores for mismatched out-of-scope or insufficient-context queries: dense multilingual embeddings can occasionally score above 0.55 on cyber-adjacent fictional questions; consider raising RAG_SIMILARITY_THRESHOLD or adding an explicit abstention check in the prompt."
        )

    # Check language gap (EN vs FR)
    en_scores = [r.mean_evaluated_score for r in all_records if r.language == "en" and r.mean_evaluated_score is not None]
    fr_scores = [r.mean_evaluated_score for r in all_records if r.language == "fr" and r.mean_evaluated_score is not None]
    if en_scores and fr_scores:
        en_avg = sum(en_scores) / len(en_scores)
        fr_avg = sum(fr_scores) / len(fr_scores)
        if abs(en_avg - fr_avg) >= 0.08:
            lower_lang = "French (FR)" if fr_avg < en_avg else "English (EN)"
            weaknesses.append(
                f"Observed cross-language performance gap: EN mean={en_avg:.3f} vs FR mean={fr_avg:.3f} ({lower_lang} scored lower)."
            )
            recommendations.append(
                "Review cross-lingual retrieval results and verify UTF-8 encoding / French HTML extraction quality in the corpus."
            )

    # Check for any metric failures
    failed_metrics = [
        f"{m} ({metrics[m]['failed_count']} failed)"
        for m in METRIC_NAMES
        if metrics[m]["failed_count"] > 0
    ]
    if failed_metrics:
        weaknesses.append(
            "Some RAGAS judge evaluations failed due to API/parsing errors: " + ", ".join(failed_metrics) + "."
        )
        recommendations.append(
            "Increase EVAL_RETRY_BACKOFF_SECONDS or EVAL_TIMEOUT_SECONDS and keep EVAL_MAX_WORKERS=1 when running against free-tier LLM rate limits."
        )

    if not weaknesses:
        weaknesses.append(
            "No major metric regressions were flagged across the four core RAGAS dimensions on this baseline run; continue inspecting individual low-scoring cases for subtle improvements."
        )
    if not recommendations:
        recommendations.append(
            "Use this baseline report as a fixed benchmark, then test single-parameter adjustments (e.g., RAG_TOP_K, RAG_SIMILARITY_THRESHOLD, or chunk size) one at a time."
        )

    return {"weaknesses": weaknesses, "recommendations": recommendations}
