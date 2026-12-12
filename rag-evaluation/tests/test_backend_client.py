"""Unit tests for backend_client.py (connection errors, auth errors, parsing, missing contexts)."""

from __future__ import annotations

from unittest.mock import MagicMock

import pytest
import requests

from src.backend_client import (
    BackendAuthenticationError,
    BackendConnectionError,
    BackendResponseError,
    SpringBootRagClient,
)


def _mock_response(status_code: int, json_body: object = None, text: str = "", headers: dict | None = None) -> MagicMock:
    resp = MagicMock(spec=requests.Response)
    resp.status_code = status_code
    resp.text = text
    resp.headers = headers or {}
    if isinstance(json_body, Exception):
        resp.json.side_effect = json_body
    else:
        resp.json.return_value = json_body
    return resp


def test_health_check_success() -> None:
    session = MagicMock(spec=requests.Session)
    session.get.return_value = _mock_response(200, {"status": "UP"})
    client = SpringBootRagClient("http://localhost:8095", "admin@test.local", "pw", session=session)

    result = client.check_health()
    assert result["status"] == "UP"


def test_health_check_connection_failure() -> None:
    session = MagicMock(spec=requests.Session)
    session.get.side_effect = requests.ConnectionError("Connection refused")
    client = SpringBootRagClient("http://localhost:8095", "admin@test.local", "pw", session=session)

    with pytest.raises(BackendConnectionError, match="Cannot reach"):
        client.check_health()


def test_authentication_rejects_401() -> None:
    session = MagicMock(spec=requests.Session)
    session.post.return_value = _mock_response(401, {"message": "Bad credentials"})
    client = SpringBootRagClient("http://localhost:8095", "admin@test.local", "wrong", session=session)

    with pytest.raises(BackendAuthenticationError, match="401"):
        client.authenticate()


def test_authentication_rejects_non_admin_role() -> None:
    session = MagicMock(spec=requests.Session)
    session.post.return_value = _mock_response(
        200,
        {"accessToken": "tok-123", "user": {"email": "user@test.local", "role": "ROLE_USER"}},
    )
    client = SpringBootRagClient("http://localhost:8095", "user@test.local", "pw", session=session)

    with pytest.raises(BackendAuthenticationError, match="ROLE_ADMIN"):
        client.authenticate()


def test_query_rag_parses_contexts_and_chunks() -> None:
    session = MagicMock(spec=requests.Session)
    session.post.side_effect = [
        _mock_response(200, {"accessToken": "admin-jwt", "user": {"role": "ROLE_ADMIN"}}),
        _mock_response(
            200,
            {
                "question": "What is RFC 9116?",
                "answer": "RFC 9116 defines security.txt [Source 1].",
                "grounded": True,
                "status": "GROUNDED",
                "modelUsed": "gemini-3.5-flash-lite",
                "retrievedContexts": ["RFC 9116 defines the security.txt format."],
                "retrievedChunks": [
                    {
                        "chunkId": "AWARE-007_0000",
                        "text": "RFC 9116 defines the security.txt format.",
                        "documentCode": "AWARE-007",
                        "title": "IETF RFC 9116",
                        "organization": "IETF",
                        "originalUrl": "https://www.rfc-editor.org/rfc/rfc9116.txt",
                        "category": "CYBERSECURITY_AWARENESS_BEST_PRACTICES",
                        "language": "en",
                        "pageOrSection": "Abstract",
                        "similarityScore": 0.85,
                    }
                ],
                "citations": [{"documentCode": "AWARE-007", "relevanceScore": 0.85}],
                "latencyMs": 1240,
            },
        ),
    ]
    client = SpringBootRagClient("http://localhost:8095", "admin@test.local", "pw", session=session)

    res = client.query_rag("What is RFC 9116?", language="en")
    assert res.status == "GROUNDED"
    assert res.grounded is True
    assert res.retrieved_contexts == ["RFC 9116 defines the security.txt format."]
    assert len(res.retrieved_chunks) == 1
    assert res.retrieved_chunks[0].document_code == "AWARE-007"
    assert res.latency_ms == 1240


def test_query_rag_handles_missing_retrieved_contexts_cleanly() -> None:
    session = MagicMock(spec=requests.Session)
    session.post.side_effect = [
        _mock_response(200, {"accessToken": "admin-jwt", "user": {"role": "ROLE_ADMIN"}}),
        _mock_response(
            200,
            {
                "question": "Sourdough recipe?",
                "answer": "Insufficient verified information in the cybersecurity knowledge base.",
                "grounded": False,
                "status": "INSUFFICIENT_CONTEXT",
                "modelUsed": "none",
                "retrievedContexts": [],
                "retrievedChunks": [],
                "citations": [],
                "latencyMs": 310,
            },
        ),
    ]
    client = SpringBootRagClient("http://localhost:8095", "admin@test.local", "pw", session=session)

    res = client.query_rag("Sourdough recipe?", language="en")
    assert res.status == "INSUFFICIENT_CONTEXT"
    assert res.retrieved_contexts == []
    assert res.retrieved_chunks == []


def test_query_rag_invalid_json_raises_response_error() -> None:
    session = MagicMock(spec=requests.Session)
    session.post.side_effect = [
        _mock_response(200, {"accessToken": "admin-jwt", "user": {"role": "ROLE_ADMIN"}}),
        _mock_response(200, ValueError("not json"), text="<html>broken</html>"),
    ]
    client = SpringBootRagClient("http://localhost:8095", "admin@test.local", "pw", session=session)

    with pytest.raises(BackendResponseError, match="malformed JSON"):
        client.query_rag("Test question")
