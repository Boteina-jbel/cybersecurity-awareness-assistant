"""Unit tests for dataset_loader.py (schema validation, missing fields, reference integrity)."""

from __future__ import annotations

import json
from pathlib import Path

import pytest

from src.dataset_loader import DatasetValidationError, load_evaluation_dataset


def _write_json(tmp_path: Path, payload: object) -> Path:
    path = tmp_path / "dataset.json"
    path.write_text(json.dumps(payload), encoding="utf-8")
    return path


def test_load_real_cybersecurity_dataset_succeeds() -> None:
    dataset_path = Path(__file__).resolve().parent.parent / "datasets" / "cybersecurity_evaluation_dataset.json"
    loaded = load_evaluation_dataset(dataset_path)

    assert len(loaded.cases) >= 30
    answerable = [c for c in loaded.cases if c.answerable]
    unanswerable = [c for c in loaded.cases if not c.answerable]
    assert len(answerable) >= 25
    assert len(unanswerable) >= 5

    case_types = {c.case_type for c in loaded.cases}
    assert {"normal", "difficult", "out_of_scope", "insufficient_context"}.issubset(case_types)

    languages = {c.language for c in loaded.cases}
    assert {"en", "fr"}.issubset(languages)


def test_missing_required_question_field_raises(tmp_path: Path) -> None:
    path = _write_json(
        tmp_path,
        {
            "cases": [
                {
                    "id": "T-1",
                    "category": "phishing",
                    "language": "en",
                    "case_type": "normal",
                    "answerable": True,
                    "expected_status": "GROUNDED",
                    "reference": "Some answer",
                    "applicable_metrics": ["faithfulness"],
                }
            ]
        },
    )
    with pytest.raises(DatasetValidationError, match="question"):
        load_evaluation_dataset(path)


def test_answerable_case_without_reference_raises(tmp_path: Path) -> None:
    path = _write_json(
        tmp_path,
        {
            "cases": [
                {
                    "id": "T-2",
                    "question": "What is MFA?",
                    "category": "mfa",
                    "language": "en",
                    "case_type": "normal",
                    "answerable": True,
                    "expected_status": "GROUNDED",
                    "reference": None,
                    "applicable_metrics": ["faithfulness"],
                }
            ]
        },
    )
    with pytest.raises(DatasetValidationError, match="reference"):
        load_evaluation_dataset(path)


def test_reference_dependent_metric_without_reference_raises(tmp_path: Path) -> None:
    path = _write_json(
        tmp_path,
        {
            "cases": [
                {
                    "id": "T-3",
                    "question": "What is the weather tomorrow?",
                    "category": "out_of_scope",
                    "language": "en",
                    "case_type": "out_of_scope",
                    "answerable": False,
                    "expected_status": "INSUFFICIENT_CONTEXT",
                    "reference": None,
                    "applicable_metrics": ["context_recall"],
                }
            ]
        },
    )
    with pytest.raises(DatasetValidationError, match="reference-dependent"):
        load_evaluation_dataset(path)


def test_duplicate_case_ids_raise(tmp_path: Path) -> None:
    sample = {
        "id": "DUP-1",
        "question": "How does WPA3 protect Wi-Fi?",
        "category": "network_wifi_security",
        "language": "en",
        "case_type": "normal",
        "answerable": True,
        "expected_status": "GROUNDED",
        "reference": "WPA3 provides stronger encryption.",
        "applicable_metrics": ["faithfulness"],
    }
    path = _write_json(tmp_path, {"cases": [sample, sample]})
    with pytest.raises(DatasetValidationError, match="Duplicate"):
        load_evaluation_dataset(path)


def test_limit_slices_loaded_cases(tmp_path: Path) -> None:
    cases = [
        {
            "id": f"T-{i}",
            "question": f"Question {i}?",
            "category": "password_security",
            "language": "en",
            "case_type": "normal",
            "answerable": True,
            "expected_status": "GROUNDED",
            "reference": "Use Argon2id.",
            "applicable_metrics": ["faithfulness"],
        }
        for i in range(5)
    ]
    path = _write_json(tmp_path, {"cases": cases})
    loaded = load_evaluation_dataset(path, limit=2)
    assert len(loaded.cases) == 2
    assert [c.id for c in loaded.cases] == ["T-0", "T-1"]
