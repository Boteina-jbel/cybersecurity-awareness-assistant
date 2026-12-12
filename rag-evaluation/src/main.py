"""CLI entry point for running reproducible RAGAS evaluations against the live Spring Boot backend."""

from __future__ import annotations

import argparse
import dataclasses
import logging
import sys
from datetime import datetime, timezone
from pathlib import Path
from typing import Optional

import ragas

from src.backend_client import BackendClientError, SpringBootRagClient
from src.config import ConfigurationError, EvaluationConfig, load_config
from src.dataset_loader import DatasetValidationError, load_evaluation_dataset
from src.metrics_config import build_ragas_metrics
from src.ragas_evaluator import CybersecurityRagasEvaluator
from src.report_generator import save_evaluation_artifacts
from src.result_processor import METRIC_NAMES, process_evaluation_results


def _configure_logging(verbose: bool = False) -> None:
    level = logging.DEBUG if verbose else logging.INFO
    logging.basicConfig(
        level=level,
        format="%(asctime)s | %(levelname)-7s | %(name)s | %(message)s",
        datefmt="%H:%M:%S",
    )
    # Reduce noisy HTTP client debug chatter while preserving errors
    logging.getLogger("httpx").setLevel(logging.WARNING)
    logging.getLogger("httpx2").setLevel(logging.WARNING)
    logging.getLogger("httpcore").setLevel(logging.WARNING)
    logging.getLogger("httpcore2").setLevel(logging.WARNING)
    logging.getLogger("urllib3").setLevel(logging.WARNING)


def _parse_args(argv: Optional[list[str]] = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Evaluate the live Cybersecurity Spring Boot RAG backend using RAGAS."
    )
    parser.add_argument("--env-file", type=Path, default=None, help="Path to custom .env file")
    parser.add_argument("--dataset", type=Path, default=None, help="Override evaluation dataset JSON path")
    parser.add_argument("--results-dir", type=Path, default=None, help="Override output results directory")
    parser.add_argument("--run-label", type=str, default=None, help="Label for output files (e.g. baseline, exp_topk_7)")
    parser.add_argument("--limit", type=int, default=None, help="Evaluate only the first N test cases (smoke testing)")
    parser.add_argument("--llm-model", type=str, default=None, help="Override RAGAS judge LLM model")
    parser.add_argument("--embedding-model", type=str, default=None, help="Override RAGAS embedding model")
    parser.add_argument("--verbose", action="store_true", help="Enable debug logging")
    return parser.parse_args(argv)


def _apply_cli_overrides(config: EvaluationConfig, args: argparse.Namespace) -> EvaluationConfig:
    updates: dict[str, object] = {}
    if args.dataset is not None:
        updates["dataset_path"] = args.dataset.resolve()
    if args.results_dir is not None:
        updates["results_dir"] = args.results_dir.resolve()
    if args.run_label is not None:
        updates["run_label"] = args.run_label.strip()
    if args.limit is not None:
        updates["limit"] = args.limit
    if args.llm_model is not None:
        updates["eval_llm_model"] = args.llm_model.strip()
    if args.embedding_model is not None:
        updates["eval_embedding_model"] = args.embedding_model.strip()

    if not updates:
        return config

    updated = dataclasses.replace(config, **updates)
    updated.validate()
    return updated


def main(argv: Optional[list[str]] = None) -> int:
    args = _parse_args(argv)
    _configure_logging(verbose=args.verbose)
    logger = logging.getLogger("rag_eval.main")

    # 1. Validate configuration
    try:
        config = load_config(env_file=args.env_file)
        config = _apply_cli_overrides(config, args)
    except ConfigurationError as exc:
        logger.error("Configuration error: %s", exc)
        return 2

    logger.info("Loaded evaluation config: %s", config.redacted_summary())

    # 2. Check Spring Boot backend reachability & authenticate as ROLE_ADMIN
    backend_client = SpringBootRagClient(
        base_url=config.backend_base_url,
        admin_email=config.backend_admin_email,
        admin_password=config.backend_admin_password,
        timeout_seconds=config.backend_timeout_seconds,
    )
    try:
        health = backend_client.check_health()
        logger.info("Backend health verified: %s", health)
        backend_client.authenticate()
        logger.info("Authenticated ROLE_ADMIN session against %s", config.backend_base_url)
        kb_stats = backend_client.fetch_admin_stats()
        logger.info(
            "Knowledge base snapshot: %s/%s documents indexed, %s chunks",
            kb_stats.get("indexedDocuments"),
            kb_stats.get("totalDocuments"),
            kb_stats.get("totalChunks"),
        )
    except BackendClientError as exc:
        logger.error("Backend preflight check failed: %s", exc)
        return 3

    # 3 & 4. Load and validate evaluation dataset
    try:
        dataset = load_evaluation_dataset(config.dataset_path, limit=config.limit)
    except DatasetValidationError as exc:
        logger.error("Dataset validation failed: %s", exc)
        return 4

    logger.info(
        "Loaded dataset '%s' (v%s): %d test cases (%d answerable, %d unanswerable/guardrail)",
        dataset.source_path.name,
        dataset.version,
        len(dataset.cases),
        sum(1 for c in dataset.cases if c.answerable),
        sum(1 for c in dataset.cases if not c.answerable),
    )

    # 5-9. Configure RAGAS 0.4.4 judge LLM + embeddings + 4 metrics & run evaluation
    metrics = build_ragas_metrics(config)
    evaluator = CybersecurityRagasEvaluator(
        config=config,
        backend_client=backend_client,
        metrics=metrics,
    )
    records, _ragas_dataset = evaluator.run(dataset.cases)

    # 10. Aggregate results & build report metadata
    now_utc = datetime.now(timezone.utc)
    timestamp_slug = now_utc.strftime("%Y%m%d_%H%M%S")
    observed_models = sorted(
        {
            r.model_used
            for r in records
            if r.backend_succeeded and r.model_used and r.model_used not in ("none", "safety-guard")
        }
    )

    metadata = {
        "run_label": config.run_label,
        "evaluation_date_utc": now_utc.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "ragas_version": getattr(ragas, "__version__", "unknown"),
        "eval_llm_provider": config.eval_llm_provider,
        "eval_llm_model": config.eval_llm_model,
        "eval_embedding_model": config.eval_embedding_model,
        "answer_relevancy_strictness": config.answer_relevancy_strictness,
        "backend_base_url": config.backend_base_url,
        "application_models_observed": ", ".join(observed_models) if observed_models else "none",
        "dataset_path": str(dataset.source_path),
        "dataset_version": dataset.version,
        "knowledge_base_stats": kb_stats,
    }

    summary = process_evaluation_results(records, metadata=metadata)

    # 11 & 12. Persist CSV, JSON, and Markdown artifacts
    artifacts = save_evaluation_artifacts(
        records=records,
        summary=summary,
        results_dir=config.results_dir,
        run_label=config.run_label,
        timestamp_slug=timestamp_slug,
    )

    print("\n" + "=" * 76)
    print(f"RAGAS EVALUATION COMPLETE  |  run_label={config.run_label}  |  ragas=={metadata['ragas_version']}")
    print("=" * 76)
    ov = summary["overview"]
    print(
        f"Cases: {ov['total_cases']} total ({ov['answerable_cases']} answerable, {ov['unanswerable_cases']} guardrail) | "
        f"Backend OK: {ov['backend_succeeded_cases']}/{ov['total_cases']} | "
        f"Status Match: {(ov['overall_status_match_rate'] or 0) * 100:.1f}%"
    )
    print("-" * 76)
    for m in METRIC_NAMES:
        ms = summary["metrics"][m]
        mean_str = f"{ms['mean']:.4f}" if ms["mean"] is not None else "N/A"
        print(
            f"  {m:<22} mean={mean_str:<8} "
            f"(evaluated={ms['evaluated_count']}, failed={ms['failed_count']}, n/a={ms['not_applicable_count']})"
        )
    print("-" * 76)
    print(f"  CSV Report      : {artifacts['csv']}")
    print(f"  JSON Details    : {artifacts['json']}")
    print(f"  Markdown Report : {artifacts['markdown']}")
    print("=" * 76 + "\n")

    return 0


if __name__ == "__main__":
    sys.exit(main())
