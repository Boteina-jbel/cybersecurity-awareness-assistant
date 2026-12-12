"""HTTP client for querying the real Spring Boot RAG backend during evaluation."""

from __future__ import annotations

import logging
import time
from dataclasses import dataclass, field
from typing import Any, Optional

import requests

logger = logging.getLogger(__name__)


class BackendClientError(RuntimeError):
    """Base error for Spring Boot backend communication issues."""


class BackendConnectionError(BackendClientError):
    """Raised when the Spring Boot backend is unreachable or times out."""


class BackendAuthenticationError(BackendClientError):
    """Raised when admin authentication fails or access is denied."""


class BackendResponseError(BackendClientError):
    """Raised when the backend returns an unexpected status code or invalid payload."""


@dataclass(frozen=True)
class RetrievedChunkInfo:
    """Metadata and text of a chunk returned by ChromaDB via the Spring Boot backend."""

    chunk_id: str
    text: str
    document_code: str
    title: str
    organization: str
    original_url: str
    category: str
    language: str
    page_or_section: str
    similarity_score: float


@dataclass(frozen=True)
class BackendQueryResult:
    """Parsed response from POST /api/v1/admin/evaluation/query."""

    question: str
    answer: str
    grounded: bool
    status: str
    model_used: str
    retrieved_contexts: list[str]
    retrieved_chunks: list[RetrievedChunkInfo] = field(default_factory=list)
    citations: list[dict[str, Any]] = field(default_factory=list)
    latency_ms: int = 0
    evaluated_at: Optional[str] = None


class SpringBootRagClient:
    """Authenticated HTTP client targeting the real Spring Boot RAG pipeline."""

    def __init__(
        self,
        base_url: str,
        admin_email: str,
        admin_password: str,
        timeout_seconds: float = 60.0,
        max_retries: int = 2,
        retry_backoff_seconds: float = 2.0,
        session: Optional[requests.Session] = None,
    ) -> None:
        self.base_url = base_url.rstrip("/")
        self.admin_email = admin_email
        self.admin_password = admin_password
        self.timeout_seconds = timeout_seconds
        self.max_retries = max_retries
        self.retry_backoff_seconds = retry_backoff_seconds
        self.session = session or requests.Session()
        self._access_token: Optional[str] = None

    def check_health(self) -> dict[str, Any]:
        """Verify Spring Boot backend availability via /actuator/health."""
        url = f"{self.base_url}/actuator/health"
        try:
            response = self.session.get(url, timeout=min(self.timeout_seconds, 15.0))
        except requests.RequestException as exc:
            raise BackendConnectionError(
                f"Cannot reach Spring Boot backend at {url}: {exc}"
            ) from exc

        if response.status_code != 200:
            raise BackendResponseError(
                f"Backend health check failed with HTTP {response.status_code}: {response.text[:300]}"
            )
        try:
            data = response.json()
        except ValueError as exc:
            raise BackendResponseError(f"Health endpoint returned non-JSON body: {exc}") from exc

        if data.get("status") != "UP":
            raise BackendResponseError(f"Backend health status is not UP: {data}")
        return data

    def authenticate(self) -> str:
        """Obtain a ROLE_ADMIN JWT access token via POST /api/v1/auth/login."""
        url = f"{self.base_url}/api/v1/auth/login"
        payload = {"email": self.admin_email, "password": self.admin_password}
        try:
            response = self.session.post(url, json=payload, timeout=self.timeout_seconds)
        except requests.RequestException as exc:
            raise BackendConnectionError(
                f"Connection failure while authenticating at {url}: {exc}"
            ) from exc

        if response.status_code in (401, 403):
            raise BackendAuthenticationError(
                f"Admin authentication failed (HTTP {response.status_code}). "
                "Verify BACKEND_ADMIN_EMAIL and BACKEND_ADMIN_PASSWORD."
            )
        if response.status_code != 200:
            raise BackendResponseError(
                f"Unexpected login response HTTP {response.status_code}: {response.text[:300]}"
            )

        try:
            data = response.json()
        except ValueError as exc:
            raise BackendResponseError(f"Login endpoint returned invalid JSON: {exc}") from exc

        token = data.get("accessToken")
        if not isinstance(token, str) or not token.strip():
            raise BackendAuthenticationError("Login response did not contain a valid 'accessToken'.")

        user_role = (data.get("user") or {}).get("role")
        if user_role and user_role != "ROLE_ADMIN":
            raise BackendAuthenticationError(
                f"Authenticated user has role '{user_role}', but ROLE_ADMIN is required for evaluation."
            )

        self._access_token = token
        return token

    def fetch_admin_stats(self) -> dict[str, Any]:
        """Fetch knowledge base statistics from GET /api/v1/admin/stats."""
        if not self._access_token:
            self.authenticate()
        url = f"{self.base_url}/api/v1/admin/stats"
        try:
            response = self.session.get(
                url,
                headers={"Authorization": f"Bearer {self._access_token}"},
                timeout=self.timeout_seconds,
            )
        except requests.RequestException as exc:
            raise BackendConnectionError(f"Failed to query {url}: {exc}") from exc

        if response.status_code in (401, 403):
            raise BackendAuthenticationError(
                f"Access denied when fetching admin stats (HTTP {response.status_code})."
            )
        if response.status_code != 200:
            raise BackendResponseError(
                f"Unexpected status fetching admin stats: HTTP {response.status_code}"
            )
        return response.json()

    def query_rag(
        self,
        question: str,
        language: Optional[str] = None,
        category: Optional[str] = None,
    ) -> BackendQueryResult:
        """Send a single evaluation question to POST /api/v1/admin/evaluation/query."""
        if not self._access_token:
            self.authenticate()

        url = f"{self.base_url}/api/v1/admin/evaluation/query"
        body: dict[str, Any] = {"question": question}
        if language:
            body["language"] = language
        if category:
            body["category"] = category

        last_error: Optional[Exception] = None
        for attempt in range(self.max_retries + 1):
            try:
                response = self.session.post(
                    url,
                    json=body,
                    headers={"Authorization": f"Bearer {self._access_token}"},
                    timeout=self.timeout_seconds,
                )
            except requests.Timeout as exc:
                last_error = BackendConnectionError(
                    f"Timeout ({self.timeout_seconds}s) querying backend for question: {question[:80]}"
                )
                if attempt < self.max_retries:
                    sleep_s = self.retry_backoff_seconds * (2**attempt)
                    logger.warning("Backend timeout (attempt %d/%d); retrying in %.1fs...", attempt + 1, self.max_retries + 1, sleep_s)
                    time.sleep(sleep_s)
                    continue
                raise last_error from exc
            except requests.RequestException as exc:
                raise BackendConnectionError(f"Network error calling {url}: {exc}") from exc

            # Transparently refresh JWT once if access token expired mid-run
            if response.status_code == 401 and attempt < self.max_retries:
                logger.info("JWT access token expired; re-authenticating admin session...")
                self.authenticate()
                continue

            if response.status_code == 401:
                raise BackendAuthenticationError("Backend rejected JWT token (HTTP 401).")
            if response.status_code == 403:
                raise BackendAuthenticationError("Authenticated account lacks ROLE_ADMIN (HTTP 403).")

            if response.status_code in (429, 502, 503, 504) and attempt < self.max_retries:
                retry_after = response.headers.get("Retry-After")
                sleep_s = float(retry_after) if retry_after and retry_after.isdigit() else self.retry_backoff_seconds * (2**attempt)
                logger.warning(
                    "Backend returned HTTP %d (attempt %d/%d); retrying in %.1fs...",
                    response.status_code,
                    attempt + 1,
                    self.max_retries + 1,
                    sleep_s,
                )
                time.sleep(sleep_s)
                continue

            if response.status_code != 200:
                raise BackendResponseError(
                    f"Backend evaluation endpoint returned HTTP {response.status_code}: {response.text[:400]}"
                )

            return self._parse_evaluation_response(response, fallback_question=question)

        raise last_error or BackendResponseError("Failed to obtain backend response after retries.")

    @staticmethod
    def _parse_evaluation_response(
        response: requests.Response,
        fallback_question: str,
    ) -> BackendQueryResult:
        try:
            data = response.json()
        except ValueError as exc:
            raise BackendResponseError(f"Backend returned malformed JSON: {exc}") from exc

        if not isinstance(data, dict):
            raise BackendResponseError("Backend evaluation response must be a JSON object.")

        answer = data.get("answer")
        status = data.get("status")
        if not isinstance(answer, str) or not isinstance(status, str):
            raise BackendResponseError(
                f"Backend response missing required 'answer' or 'status' fields: keys={list(data.keys())}"
            )

        raw_contexts = data.get("retrievedContexts")
        if raw_contexts is None:
            retrieved_contexts: list[str] = []
        elif isinstance(raw_contexts, list) and all(isinstance(c, str) for c in raw_contexts):
            retrieved_contexts = raw_contexts
        else:
            raise BackendResponseError("Backend field 'retrievedContexts' must be a list of strings.")

        parsed_chunks: list[RetrievedChunkInfo] = []
        for chunk in data.get("retrievedChunks") or []:
            if isinstance(chunk, dict):
                parsed_chunks.append(
                    RetrievedChunkInfo(
                        chunk_id=str(chunk.get("chunkId", "")),
                        text=str(chunk.get("text", "")),
                        document_code=str(chunk.get("documentCode", "")),
                        title=str(chunk.get("title", "")),
                        organization=str(chunk.get("organization", "")),
                        original_url=str(chunk.get("originalUrl", "")),
                        category=str(chunk.get("category", "")),
                        language=str(chunk.get("language", "")),
                        page_or_section=str(chunk.get("pageOrSection", "")),
                        similarity_score=float(chunk.get("similarityScore", 0.0)),
                    )
                )

        # Fallback: derive retrieved_contexts from retrievedChunks if backend omitted retrievedContexts
        if not retrieved_contexts and parsed_chunks:
            retrieved_contexts = [chunk.text for chunk in parsed_chunks if chunk.text]

        return BackendQueryResult(
            question=str(data.get("question") or fallback_question),
            answer=answer,
            grounded=bool(data.get("grounded", False)),
            status=status,
            model_used=str(data.get("modelUsed", "unknown")),
            retrieved_contexts=retrieved_contexts,
            retrieved_chunks=parsed_chunks,
            citations=list(data.get("citations") or []),
            latency_ms=int(data.get("latencyMs", 0)),
            evaluated_at=data.get("evaluatedAt"),
        )
