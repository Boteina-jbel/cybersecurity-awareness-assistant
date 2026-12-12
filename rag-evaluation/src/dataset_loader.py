"""Dataset loading and strict schema validation for cybersecurity RAGAS evaluation."""

from __future__ import annotations

import json
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any, Optional


VALID_CASE_TYPES = {"normal", "difficult", "out_of_scope", "insufficient_context", "safety_refusal"}
VALID_LANGUAGES = {"en", "fr"}
VALID_EXPECTED_STATUSES = {"GROUNDED", "INSUFFICIENT_CONTEXT", "REFUSED_SAFETY"}
VALID_METRICS = {"context_precision", "context_recall", "faithfulness", "response_relevancy"}
REFERENCE_DEPENDENT_METRICS = {"context_precision", "context_recall"}


class DatasetValidationError(ValueError):
    """Raised when an evaluation dataset file or test case violates the schema."""


@dataclass(frozen=True)
class EvaluationTestCase:
    """Validated single-turn evaluation test case."""

    id: str
    question: str
    category: str
    language: str
    case_type: str
    answerable: bool
    expected_status: str
    reference: Optional[str] = None
    reference_contexts: list[str] = field(default_factory=list)
    backend_category: Optional[str] = None
    expected_document_codes: list[str] = field(default_factory=list)
    applicable_metrics: list[str] = field(default_factory=list)


@dataclass(frozen=True)
class LoadedDataset:
    """Dataset metadata plus validated test cases."""

    version: str
    project: str
    description: str
    source_path: Path
    cases: list[EvaluationTestCase]


def _require_non_empty_str(raw: dict[str, Any], key: str, idx: int) -> str:
    value = raw.get(key)
    if not isinstance(value, str) or not value.strip():
        raise DatasetValidationError(f"Case at index {idx} is missing required non-empty string '{key}'")
    return value.strip()


def _parse_str_list(raw: dict[str, Any], key: str, idx: int) -> list[str]:
    value = raw.get(key, [])
    if value is None:
        return []
    if not isinstance(value, list) or not all(isinstance(item, str) for item in value):
        raise DatasetValidationError(f"Case at index {idx} field '{key}' must be a list of strings")
    return [item.strip() for item in value if item.strip()]


def load_evaluation_dataset(path: Path, limit: Optional[int] = None) -> LoadedDataset:
    """Load and validate a JSON evaluation dataset from disk."""
    if not path.exists():
        raise DatasetValidationError(f"Dataset file does not exist: {path}")

    try:
        payload = json.loads(path.read_text(encoding="utf-8"))
    except json.JSONDecodeError as exc:
        raise DatasetValidationError(f"Invalid JSON in dataset file {path}: {exc}") from exc

    if isinstance(payload, list):
        raw_cases = payload
        version = "1.0.0"
        project = "unknown"
        description = ""
    elif isinstance(payload, dict) and isinstance(payload.get("cases"), list):
        raw_cases = payload["cases"]
        version = str(payload.get("dataset_version", "1.0.0"))
        project = str(payload.get("project", "unknown"))
        description = str(payload.get("description", ""))
    else:
        raise DatasetValidationError(
            "Dataset JSON must be either an object with a 'cases' list or a top-level list of cases."
        )

    if not raw_cases:
        raise DatasetValidationError("Dataset contains no evaluation cases.")

    seen_ids: set[str] = set()
    cases: list[EvaluationTestCase] = []

    for idx, raw in enumerate(raw_cases):
        if not isinstance(raw, dict):
            raise DatasetValidationError(f"Case at index {idx} must be a JSON object")

        case_id = _require_non_empty_str(raw, "id", idx)
        if case_id in seen_ids:
            raise DatasetValidationError(f"Duplicate test case id '{case_id}'")
        seen_ids.add(case_id)

        question = _require_non_empty_str(raw, "question", idx)
        category = _require_non_empty_str(raw, "category", idx)
        language = _require_non_empty_str(raw, "language", idx).lower()
        if language not in VALID_LANGUAGES:
            raise DatasetValidationError(
                f"Case '{case_id}' has invalid language '{language}'. Allowed: {sorted(VALID_LANGUAGES)}"
            )

        case_type = _require_non_empty_str(raw, "case_type", idx).lower()
        if case_type not in VALID_CASE_TYPES:
            raise DatasetValidationError(
                f"Case '{case_id}' has invalid case_type '{case_type}'. Allowed: {sorted(VALID_CASE_TYPES)}"
            )

        answerable = raw.get("answerable")
        if not isinstance(answerable, bool):
            raise DatasetValidationError(f"Case '{case_id}' must specify boolean field 'answerable'")

        expected_status = _require_non_empty_str(raw, "expected_status", idx).upper()
        if expected_status not in VALID_EXPECTED_STATUSES:
            raise DatasetValidationError(
                f"Case '{case_id}' has invalid expected_status '{expected_status}'. "
                f"Allowed: {sorted(VALID_EXPECTED_STATUSES)}"
            )

        reference_raw = raw.get("reference")
        if reference_raw is not None and not isinstance(reference_raw, str):
            raise DatasetValidationError(f"Case '{case_id}' field 'reference' must be a string or null")
        reference = reference_raw.strip() if isinstance(reference_raw, str) and reference_raw.strip() else None

        reference_contexts = _parse_str_list(raw, "reference_contexts", idx)
        expected_doc_codes = _parse_str_list(raw, "expected_document_codes", idx)

        backend_cat_raw = raw.get("backend_category")
        if backend_cat_raw is not None and not isinstance(backend_cat_raw, str):
            raise DatasetValidationError(
                f"Case '{case_id}' field 'backend_category' must be a string or null"
            )
        backend_category = (
            backend_cat_raw.strip() if isinstance(backend_cat_raw, str) and backend_cat_raw.strip() else None
        )

        applicable_metrics = _parse_str_list(raw, "applicable_metrics", idx)
        invalid_metrics = set(applicable_metrics) - VALID_METRICS
        if invalid_metrics:
            raise DatasetValidationError(
                f"Case '{case_id}' declares unknown metrics {sorted(invalid_metrics)}. "
                f"Allowed: {sorted(VALID_METRICS)}"
            )

        if answerable and not reference:
            raise DatasetValidationError(
                f"Answerable case '{case_id}' must include a non-empty 'reference' answer."
            )

        # Enforce academic integrity: never compute reference-dependent metrics without a valid reference
        if not reference and (set(applicable_metrics) & REFERENCE_DEPENDENT_METRICS):
            raise DatasetValidationError(
                f"Case '{case_id}' declares reference-dependent metrics "
                f"{sorted(set(applicable_metrics) & REFERENCE_DEPENDENT_METRICS)} without a reference answer."
            )

        cases.append(
            EvaluationTestCase(
                id=case_id,
                question=question,
                category=category,
                language=language,
                case_type=case_type,
                answerable=answerable,
                expected_status=expected_status,
                reference=reference,
                reference_contexts=reference_contexts,
                backend_category=backend_category,
                expected_document_codes=expected_doc_codes,
                applicable_metrics=applicable_metrics,
            )
        )

    if limit is not None:
        cases = cases[:limit]

    return LoadedDataset(
        version=version,
        project=project,
        description=description,
        source_path=path,
        cases=cases,
    )
