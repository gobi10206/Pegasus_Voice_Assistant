import importlib

import pytest
from fastapi.testclient import TestClient


def test_api_key_enforced_when_configured(monkeypatch):
    monkeypatch.setenv("BACKEND_API_KEY", "super-secret-test-key")
    from app import config
    from app.main import app
    from app.security import verify_api_key

    assert config.backend_api_key() == "super-secret-test-key"
    with TestClient(app) as client:
        missing = client.get("/api/v1/health")  # health is public
        assert missing.status_code == 200
        unauthorized = client.post("/api/v1/chat", json={"message": "hi"})
        assert unauthorized.status_code in (401, 503)  # 401 before provider wiring
        authorized = client.post(
            "/api/v1/chat",
            json={"message": "hi"},
            headers={"X-API-Key": "super-secret-test-key"},
        )
        # Authorized requests pass the key check; without a provider they get 503.
        assert authorized.status_code in (200, 503)
        wrong = client.post(
            "/api/v1/chat", json={"message": "hi"}, headers={"X-API-Key": "wrong"}
        )
        assert wrong.status_code == 401
    monkeypatch.delenv("BACKEND_API_KEY")
