"""Configuration loader and validator for the RAGAS evaluation module."""

from __future__ import annotations

import os
from dataclasses import dataclass
from pathlib import Path
from typing import Optional

from dotenv import load_dotenv


MODULE_ROOT = Path(__file__).resolve().parent.parent


class ConfigurationError(ValueError):
    """Raised when required evaluation configuration is missing or invalid."""


@dataclass(frozen=True)
class EvaluationConfig:
    """Strongly typed configuration for connecting to the backend and running RAGAS."""

    backend_base_url: str
    backend_admin_email: str
    backend_admin_password: str
    backend_timeout_seconds: float
    backend_request_delay_seconds: float

    eval_llm_provider: str
    eval_gemini_api_key: str
    eval_llm_model: str
    eval_embedding_model: str

    dataset_path: Path
    results_dir: Path
    max_workers: int
    eval_timeout_seconds: float
    max_retries: int
    retry_backoff_seconds: float
    llm_call_interval_seconds: float
    answer_relevancy_strictness: int
    run_label: str
    limit: Optional[int] = None

    def validate(self) -> None:
        errors: list[str] = []

        if not self.backend_base_url.startswith(("http://", "https://")):
            errors.append("BACKEND_BASE_URL must start with http:// or https://")
        if not self.backend_admin_email.strip():
            errors.append("BACKEND_ADMIN_EMAIL must not be empty")
        if not self.backend_admin_password.strip():
            errors.append("BACKEND_ADMIN_PASSWORD must not be empty")
        if self.backend_timeout_seconds <= 0:
            errors.append("BACKEND_TIMEOUT_SECONDS must be > 0")
        if self.backend_request_delay_seconds < 0:
            errors.append("BACKEND_REQUEST_DELAY_SECONDS must be >= 0")

        if self.eval_llm_provider.lower() != "google":
            errors.append(
                f"Unsupported EVAL_LLM_PROVIDER '{self.eval_llm_provider}'. Supported: 'google'."
            )
        if not self.eval_gemini_api_key.strip() or self.eval_gemini_api_key.strip() == "your_gemini_api_key_here":
            errors.append(
                "EVAL_GEMINI_API_KEY (or GEMINI_API_KEY) must be set to a valid Gemini API key."
            )
        if not self.eval_llm_model.strip():
            errors.append("EVAL_LLM_MODEL must not be empty")
        if not self.eval_embedding_model.strip():
            errors.append("EVAL_EMBEDDING_MODEL must not be empty")

        if not self.dataset_path.exists():
            errors.append(f"Evaluation dataset file not found: {self.dataset_path}")
        if self.max_workers < 1:
            errors.append("EVAL_MAX_WORKERS must be >= 1")
        if self.eval_timeout_seconds <= 0:
            errors.append("EVAL_TIMEOUT_SECONDS must be > 0")
        if self.max_retries < 0:
            errors.append("EVAL_MAX_RETRIES must be >= 0")
        if self.limit is not None and self.limit < 1:
            errors.append("EVAL_LIMIT must be >= 1 when specified")

        if errors:
            raise ConfigurationError("Invalid evaluation configuration:\n- " + "\n- ".join(errors))

    def redacted_summary(self) -> dict[str, object]:
        """Return safe non-secret config summary for logs and reports."""
        return {
            "backend_base_url": self.backend_base_url,
            "backend_admin_email": self.backend_admin_email,
            "eval_llm_provider": self.eval_llm_provider,
            "eval_llm_model": self.eval_llm_model,
            "eval_embedding_model": self.eval_embedding_model,
            "dataset_path": str(self.dataset_path),
            "results_dir": str(self.results_dir),
            "max_workers": self.max_workers,
            "run_label": self.run_label,
            "limit": self.limit,
        }


def _resolve_path(raw: str) -> Path:
    path = Path(raw)
    return path if path.is_absolute() else (MODULE_ROOT / path).resolve()


def _parse_optional_int(raw: Optional[str]) -> Optional[int]:
    if raw is None or not raw.strip():
        return None
    return int(raw.strip())


def load_config(env_file: Optional[Path] = None, override_env: bool = False) -> EvaluationConfig:
    """Load evaluation configuration from `.env` (and optional fallback root `.env` for non-overridden vars)."""
    target_env = env_file or (MODULE_ROOT / ".env")
    if target_env.exists():
        load_dotenv(dotenv_path=target_env, override=override_env)

    # Allow inheriting GEMINI_API_KEY from project root .env if EVAL_GEMINI_API_KEY is not explicitly set
    root_env = MODULE_ROOT.parent / ".env"
    if root_env.exists():
        load_dotenv(dotenv_path=root_env, override=False)

    api_key = os.getenv("EVAL_GEMINI_API_KEY") or os.getenv("GEMINI_API_KEY") or ""

    config = EvaluationConfig(
        backend_base_url=os.getenv("BACKEND_BASE_URL", "http://localhost:8095").rstrip("/"),
        backend_admin_email=os.getenv("BACKEND_ADMIN_EMAIL", "admin@cyberassistant.local"),
        backend_admin_password=os.getenv("BACKEND_ADMIN_PASSWORD", "ChangeMe!Admin2026"),
        backend_timeout_seconds=float(os.getenv("BACKEND_TIMEOUT_SECONDS", "60")),
        backend_request_delay_seconds=float(os.getenv("BACKEND_REQUEST_DELAY_SECONDS", "1.0")),
        eval_llm_provider=os.getenv("EVAL_LLM_PROVIDER", "google").strip().lower(),
        eval_gemini_api_key=api_key.strip(),
        eval_llm_model=os.getenv("EVAL_LLM_MODEL", "gemini-3.5-flash-lite").strip(),
        eval_embedding_model=os.getenv("EVAL_EMBEDDING_MODEL", "gemini-embedding-2").strip(),
        dataset_path=_resolve_path(
            os.getenv("EVAL_DATASET_PATH", "datasets/cybersecurity_evaluation_dataset.json")
        ),
        results_dir=_resolve_path(os.getenv("EVAL_RESULTS_DIR", "results")),
        max_workers=int(os.getenv("EVAL_MAX_WORKERS", "1")),
        eval_timeout_seconds=float(os.getenv("EVAL_TIMEOUT_SECONDS", "180")),
        max_retries=int(os.getenv("EVAL_MAX_RETRIES", "5")),
        retry_backoff_seconds=float(os.getenv("EVAL_RETRY_BACKOFF_SECONDS", "8.0")),
        llm_call_interval_seconds=float(os.getenv("EVAL_LLM_CALL_INTERVAL_SECONDS", "4.2")),
        answer_relevancy_strictness=int(os.getenv("EVAL_ANSWER_RELEVANCY_STRICTNESS", "2")),
        run_label=os.getenv("EVAL_RUN_LABEL", "baseline").strip() or "baseline",
        limit=_parse_optional_int(os.getenv("EVAL_LIMIT")),
    )
    config.validate()
    return config
