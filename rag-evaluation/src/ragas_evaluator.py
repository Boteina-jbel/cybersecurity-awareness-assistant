"""Orchestrates live Spring Boot RAG querying and RAGAS 0.4.4 metric scoring."""

from __future__ import annotations

import asyncio
import logging
import math
import time
from typing import Optional

from ragas import EvaluationDataset
from ragas.dataset_schema import SingleTurnSample

from src.backend_client import BackendClientError, BackendQueryResult, SpringBootRagClient
from src.config import EvaluationConfig
from src.dataset_loader import EvaluationTestCase
from src.metrics_config import ConfiguredRagasMetrics
from src.result_processor import (
    CaseEvaluationRecord,
    METRIC_NAMES,
    MetricOutcome,
    STATE_EVALUATED,
    STATE_FAILED,
    STATE_NOT_APPLICABLE,
)

logger = logging.getLogger(__name__)


def _clamp_score(value: object) -> Optional[float]:
    if value is None:
        return None
    numeric = float(value)
    if math.isnan(numeric) or math.isinf(numeric):
        return None
    return max(0.0, min(1.0, numeric))


class CybersecurityRagasEvaluator:
    """Connects the real Spring Boot RAG backend to RAGAS 0.4.4 evaluation metrics."""

    def __init__(
        self,
        config: EvaluationConfig,
        backend_client: SpringBootRagClient,
        metrics: ConfiguredRagasMetrics,
    ) -> None:
        self.config = config
        self.backend_client = backend_client
        self.metrics = metrics

    def collect_backend_responses(
        self, cases: list[EvaluationTestCase]
    ) -> list[CaseEvaluationRecord]:
        """Send every evaluation question to the real Spring Boot backend without skipping failures."""
        records: list[CaseEvaluationRecord] = []
        total = len(cases)

        for idx, case in enumerate(cases, start=1):
            logger.info("[%d/%d] Querying backend for %s (%s, %s)...", idx, total, case.id, case.category, case.language)
            try:
                result: BackendQueryResult = self.backend_client.query_rag(
                    question=case.question,
                    language=case.language,
                    # Do NOT force backend_category filter so retrieval is evaluated end-to-end as in realistic chat
                    category=None,
                )
                doc_codes = [c.document_code for c in result.retrieved_chunks if c.document_code]
                top_sim = (
                    max((c.similarity_score for c in result.retrieved_chunks), default=None)
                    if result.retrieved_chunks
                    else None
                )
                records.append(
                    CaseEvaluationRecord(
                        case_id=case.id,
                        question=case.question,
                        category=case.category,
                        case_type=case.case_type,
                        language=case.language,
                        answerable=case.answerable,
                        expected_status=case.expected_status,
                        reference=case.reference,
                        reference_contexts=case.reference_contexts,
                        expected_document_codes=case.expected_document_codes,
                        applicable_metrics=case.applicable_metrics,
                        backend_succeeded=True,
                        actual_status=result.status,
                        grounded=result.grounded,
                        model_used=result.model_used,
                        answer=result.answer,
                        retrieved_contexts=result.retrieved_contexts,
                        retrieved_document_codes=doc_codes,
                        top_similarity_score=top_sim,
                        citations=result.citations,
                        latency_ms=result.latency_ms,
                    )
                )
                logger.info(
                    "  -> status=%s (expected=%s), contexts=%d, docs=%s, latency=%dms",
                    result.status,
                    case.expected_status,
                    len(result.retrieved_contexts),
                    doc_codes,
                    result.latency_ms,
                )
            except BackendClientError as exc:
                logger.error("  -> Backend query FAILED for %s: %s", case.id, exc)
                records.append(
                    CaseEvaluationRecord(
                        case_id=case.id,
                        question=case.question,
                        category=case.category,
                        case_type=case.case_type,
                        language=case.language,
                        answerable=case.answerable,
                        expected_status=case.expected_status,
                        reference=case.reference,
                        reference_contexts=case.reference_contexts,
                        expected_document_codes=case.expected_document_codes,
                        applicable_metrics=case.applicable_metrics,
                        backend_succeeded=False,
                        backend_error=str(exc),
                    )
                )

            if idx < total and self.config.backend_request_delay_seconds > 0:
                time.sleep(self.config.backend_request_delay_seconds)

        return records

    @staticmethod
    def build_ragas_dataset(records: list[CaseEvaluationRecord]) -> EvaluationDataset:
        """Convert backend-collected answerable records into a typed RAGAS EvaluationDataset."""
        samples: list[SingleTurnSample] = []
        for rec in records:
            if not rec.backend_succeeded or not rec.answerable:
                continue
            samples.append(
                SingleTurnSample(
                    user_input=rec.question,
                    response=rec.answer or "",
                    retrieved_contexts=rec.retrieved_contexts,
                    reference=rec.reference,
                    reference_contexts=rec.reference_contexts or None,
                )
            )
        return EvaluationDataset(samples=samples)

    async def _score_single_metric(
        self,
        metric_name: str,
        rec: CaseEvaluationRecord,
    ) -> MetricOutcome:
        # 1. Explicit applicability check (reference-dependent or unanswerable cases)
        if metric_name not in rec.applicable_metrics:
            return MetricOutcome(
                score=None,
                state=STATE_NOT_APPLICABLE,
                reason=f"Metric '{metric_name}' not applicable for case_type='{rec.case_type}'",
            )

        if not rec.backend_succeeded:
            return MetricOutcome(
                score=None,
                state=STATE_FAILED,
                reason=f"Skipped because backend call failed: {rec.backend_error}",
            )

        if metric_name in ("context_precision", "context_recall") and not rec.reference:
            return MetricOutcome(
                score=None,
                state=STATE_NOT_APPLICABLE,
                reason="Missing ground-truth reference answer",
            )

        if metric_name in ("context_precision", "context_recall", "faithfulness") and not rec.retrieved_contexts:
            return MetricOutcome(
                score=None,
                state=STATE_NOT_APPLICABLE,
                reason="Backend returned 0 retrieved contexts (empty retrieval)",
            )

        if metric_name in ("faithfulness", "response_relevancy") and not (rec.answer and rec.answer.strip()):
            return MetricOutcome(
                score=None,
                state=STATE_FAILED,
                reason="Backend returned an empty answer",
            )

        # 2. Execute the corresponding RAGAS 0.4.4 collection metric
        try:
            if metric_name == "context_precision":
                coro = self.metrics.context_precision.ascore(
                    user_input=rec.question,
                    reference=rec.reference or "",
                    retrieved_contexts=rec.retrieved_contexts,
                )
            elif metric_name == "context_recall":
                coro = self.metrics.context_recall.ascore(
                    user_input=rec.question,
                    retrieved_contexts=rec.retrieved_contexts,
                    reference=rec.reference or "",
                )
            elif metric_name == "faithfulness":
                coro = self.metrics.faithfulness.ascore(
                    user_input=rec.question,
                    response=rec.answer or "",
                    retrieved_contexts=rec.retrieved_contexts,
                )
            elif metric_name == "response_relevancy":
                coro = self.metrics.response_relevancy.ascore(
                    user_input=rec.question,
                    response=rec.answer or "",
                )
            else:
                return MetricOutcome(None, STATE_NOT_APPLICABLE, reason=f"Unknown metric '{metric_name}'")

            metric_result = await asyncio.wait_for(coro, timeout=self.config.eval_timeout_seconds)
            score = _clamp_score(getattr(metric_result, "value", metric_result))
            if score is None:
                return MetricOutcome(
                    score=None,
                    state=STATE_FAILED,
                    reason="RAGAS returned NaN or empty score",
                )
            return MetricOutcome(score=score, state=STATE_EVALUATED)
        except asyncio.TimeoutError:
            msg = f"Timed out after {self.config.eval_timeout_seconds}s"
            logger.error("  [%s] %s FAILED: %s", rec.case_id, metric_name, msg)
            return MetricOutcome(score=None, state=STATE_FAILED, reason=msg)
        except Exception as exc:
            msg = f"{type(exc).__name__}: {str(exc)[:220]}"
            logger.error("  [%s] %s FAILED: %s", rec.case_id, metric_name, msg)
            return MetricOutcome(score=None, state=STATE_FAILED, reason=msg)

    async def score_records_async(
        self, records: list[CaseEvaluationRecord]
    ) -> list[CaseEvaluationRecord]:
        """Run applicable RAGAS metrics sequentially per record to stay friendly with free-tier quotas."""
        total = len(records)
        for idx, rec in enumerate(records, start=1):
            logger.info(
                "[%d/%d] Scoring RAGAS metrics for %s (%s, applicable=%s)...",
                idx,
                total,
                rec.case_id,
                rec.case_type,
                rec.applicable_metrics,
            )
            for metric_name in METRIC_NAMES:
                outcome = await self._score_single_metric(metric_name, rec)
                rec.metrics[metric_name] = outcome

            scored_summary = ", ".join(
                f"{m}={rec.metrics[m].score:.3f}"
                if rec.metrics[m].state == STATE_EVALUATED and rec.metrics[m].score is not None
                else f"{m}={rec.metrics[m].state}"
                for m in METRIC_NAMES
            )
            logger.info("  -> %s: %s", rec.case_id, scored_summary)

        return records

    def run(self, cases: list[EvaluationTestCase]) -> tuple[list[CaseEvaluationRecord], EvaluationDataset]:
        """Execute full end-to-end backend querying + RAGAS scoring."""
        records = self.collect_backend_responses(cases)
        ragas_dataset = self.build_ragas_dataset(records)
        logger.info("Constructed RAGAS EvaluationDataset with %d answerable SingleTurnSample(s).", len(ragas_dataset))
        asyncio.run(self.score_records_async(records))
        return records, ragas_dataset
