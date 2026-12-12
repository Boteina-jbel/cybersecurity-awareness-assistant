"""RAGAS 0.4.4 judge LLM, embedding model, and core metric configuration."""

from __future__ import annotations

import asyncio
import logging
import random
import time
import typing as t
from dataclasses import dataclass

from google import genai
from openai import AsyncOpenAI
from pydantic import BaseModel
from ragas.embeddings import BaseRagasEmbedding, GoogleEmbeddings
from ragas.llms import InstructorBaseRagasLLM, llm_factory
from ragas.metrics.collections import (
    AnswerRelevancy,
    ContextPrecision,
    ContextRecall,
    Faithfulness,
)

from src.config import EvaluationConfig

logger = logging.getLogger(__name__)

GEMINI_OPENAI_COMPAT_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/openai/"

T = t.TypeVar("T", bound=BaseModel)


def _is_retryable_error(exc: Exception) -> bool:
    """Identify transient API rate-limit, overload, or timeout exceptions."""
    msg = str(exc).lower()
    retryable_markers = (
        "429",
        "rate limit",
        "ratelimit",
        "resource_exhausted",
        "quota",
        "500",
        "502",
        "503",
        "504",
        "internalservererror",
        "unavailable",
        "overloaded",
        "timeout",
        "timed out",
        "connection",
    )
    # Never retry hard daily quota exhaustion (requests per day) indefinitely
    if "per day" in msg or "free_tier_requests" in msg and "day" in msg:
        return False
    return any(marker in msg for marker in retryable_markers)


class RateLimitedRagasLLM(InstructorBaseRagasLLM):
    """Wraps a RAGAS 0.4.4 Instructor LLM with pacing and exponential backoff retries."""

    def __init__(
        self,
        inner: InstructorBaseRagasLLM,
        min_call_interval_seconds: float = 2.0,
        max_retries: int = 5,
        retry_backoff_seconds: float = 8.0,
    ) -> None:
        self._inner = inner
        self._min_interval = max(0.0, min_call_interval_seconds)
        self._max_retries = max(0, max_retries)
        self._retry_backoff = max(1.0, retry_backoff_seconds)
        self._lock: t.Optional[asyncio.Lock] = None
        self._last_call_monotonic: float = 0.0

    def _get_lock(self) -> asyncio.Lock:
        if self._lock is None:
            self._lock = asyncio.Lock()
        return self._lock

    def generate(self, prompt: str, response_model: t.Type[T]) -> T:
        last_exc: t.Optional[Exception] = None
        for attempt in range(self._max_retries + 1):
            try:
                now = time.monotonic()
                wait_for = self._min_interval - (now - self._last_call_monotonic)
                if wait_for > 0:
                    time.sleep(wait_for)
                self._last_call_monotonic = time.monotonic()
                return self._inner.generate(prompt, response_model)
            except Exception as exc:
                last_exc = exc
                if attempt < self._max_retries and _is_retryable_error(exc):
                    delay = min(65.0, self._retry_backoff * (2**attempt) + random.uniform(0.5, 2.0))
                    logger.warning(
                        "Judge LLM transient failure (attempt %d/%d): %s. Retrying in %.1fs...",
                        attempt + 1,
                        self._max_retries + 1,
                        str(exc)[:160],
                        delay,
                    )
                    time.sleep(delay)
                    continue
                raise
        raise last_exc or RuntimeError("Judge LLM call failed")

    async def agenerate(self, prompt: str, response_model: t.Type[T]) -> T:
        last_exc: t.Optional[Exception] = None
        for attempt in range(self._max_retries + 1):
            try:
                async with self._get_lock():
                    now = time.monotonic()
                    wait_for = self._min_interval - (now - self._last_call_monotonic)
                    if wait_for > 0:
                        await asyncio.sleep(wait_for)
                    self._last_call_monotonic = time.monotonic()
                return await self._inner.agenerate(prompt, response_model)
            except Exception as exc:
                last_exc = exc
                if attempt < self._max_retries and _is_retryable_error(exc):
                    delay = min(65.0, self._retry_backoff * (2**attempt) + random.uniform(0.5, 2.0))
                    logger.warning(
                        "Judge LLM async transient failure (attempt %d/%d): %s. Retrying in %.1fs...",
                        attempt + 1,
                        self._max_retries + 1,
                        str(exc)[:160],
                        delay,
                    )
                    await asyncio.sleep(delay)
                    continue
                raise
        raise last_exc or RuntimeError("Judge LLM async call failed")


class RateLimitedRagasEmbedding(BaseRagasEmbedding):
    """Wraps a RAGAS 0.4.4 embedding provider with retry handling for transient rate limits."""

    def __init__(
        self,
        inner: BaseRagasEmbedding,
        max_retries: int = 5,
        retry_backoff_seconds: float = 5.0,
    ) -> None:
        super().__init__()
        self._inner = inner
        self._max_retries = max(0, max_retries)
        self._retry_backoff = max(1.0, retry_backoff_seconds)

    def embed_text(self, text: str, **kwargs: t.Any) -> t.List[float]:
        last_exc: t.Optional[Exception] = None
        for attempt in range(self._max_retries + 1):
            try:
                return self._inner.embed_text(text, **kwargs)
            except Exception as exc:
                last_exc = exc
                if attempt < self._max_retries and _is_retryable_error(exc):
                    delay = min(60.0, self._retry_backoff * (2**attempt))
                    logger.warning("Embedding transient failure (attempt %d/%d): %s. Retrying in %.1fs...", attempt + 1, self._max_retries + 1, str(exc)[:140], delay)
                    time.sleep(delay)
                    continue
                raise
        raise last_exc or RuntimeError("Embedding call failed")

    async def aembed_text(self, text: str, **kwargs: t.Any) -> t.List[float]:
        last_exc: t.Optional[Exception] = None
        for attempt in range(self._max_retries + 1):
            try:
                return await self._inner.aembed_text(text, **kwargs)
            except Exception as exc:
                last_exc = exc
                if attempt < self._max_retries and _is_retryable_error(exc):
                    delay = min(60.0, self._retry_backoff * (2**attempt))
                    logger.warning("Async embedding transient failure (attempt %d/%d): %s. Retrying in %.1fs...", attempt + 1, self._max_retries + 1, str(exc)[:140], delay)
                    await asyncio.sleep(delay)
                    continue
                raise
        raise last_exc or RuntimeError("Async embedding call failed")


@dataclass(frozen=True)
class ConfiguredRagasMetrics:
    """Container holding the instantiated RAGAS 0.4.4 judge LLM, embeddings, and 4 core metrics."""

    judge_llm: InstructorBaseRagasLLM
    judge_embeddings: BaseRagasEmbedding
    context_precision: ContextPrecision
    context_recall: ContextRecall
    faithfulness: Faithfulness
    response_relevancy: AnswerRelevancy


def build_ragas_metrics(config: EvaluationConfig) -> ConfiguredRagasMetrics:
    """Create the RAGAS 0.4.4 Google Gemini judge LLM, embeddings, and 4 core metrics.

    Note: RAGAS 0.4.4 documents an upstream `instructor` safety-settings issue with
    `from_genai` (github.com/567-labs/instructor/issues/1658) and recommends calling
    Gemini via its official OpenAI-compatible endpoint (`generativelanguage.googleapis.com/v1beta/openai/`).
    Embeddings use the native `google-genai` SDK via `ragas.embeddings.GoogleEmbeddings`.
    """
    openai_compat_client = AsyncOpenAI(
        api_key=config.eval_gemini_api_key,
        base_url=GEMINI_OPENAI_COMPAT_BASE_URL,
        timeout=config.eval_timeout_seconds,
        max_retries=0,  # Retries handled explicitly by RateLimitedRagasLLM
    )
    raw_llm = llm_factory(
        config.eval_llm_model,
        provider="openai",
        client=openai_compat_client,
        max_tokens=4096,
    )
    judge_llm = RateLimitedRagasLLM(
        inner=raw_llm,
        min_call_interval_seconds=config.llm_call_interval_seconds,
        max_retries=config.max_retries,
        retry_backoff_seconds=config.retry_backoff_seconds,
    )

    genai_client = genai.Client(api_key=config.eval_gemini_api_key)
    raw_embeddings = GoogleEmbeddings(
        client=genai_client,
        model=config.eval_embedding_model,
    )
    judge_embeddings = RateLimitedRagasEmbedding(
        inner=raw_embeddings,
        max_retries=config.max_retries,
        retry_backoff_seconds=config.retry_backoff_seconds,
    )

    return ConfiguredRagasMetrics(
        judge_llm=judge_llm,
        judge_embeddings=judge_embeddings,
        context_precision=ContextPrecision(llm=judge_llm),
        context_recall=ContextRecall(llm=judge_llm),
        faithfulness=Faithfulness(llm=judge_llm),
        response_relevancy=AnswerRelevancy(
            llm=judge_llm,
            embeddings=judge_embeddings,
            name="response_relevancy",
            strictness=config.answer_relevancy_strictness,
        ),
    )
