"""Offline test fixtures: temporary database + a fake LLM provider (no network)."""

import os
import tempfile

import pytest
from fastapi.testclient import TestClient

os.environ["PEGASUS_DB_PATH"] = tempfile.mktemp(suffix=".db")
os.environ.pop("BACKEND_API_KEY", None)
os.environ.pop("OLLAMA_URL", None)
os.environ.pop("OPENAI_BASE_URL", None)
os.environ.pop("OPENAI_API_KEY", None)

from app.main import app  # noqa: E402
from app import database  # noqa: E402
from app.providers import get_provider  # noqa: E402
from app.providers.base import LLMProvider  # noqa: E402


class FakeProvider(LLMProvider):
    name = "fake"
    last_messages: list[dict[str, str]] = []
    reply = "Fake Pegasus reply"

    def available(self) -> bool:
        return True

    async def complete(self, messages: list[dict[str, str]]) -> str:
        FakeProvider.last_messages = messages
        return self.reply


@pytest.fixture()
def client():
    database.init_db()
    app.dependency_overrides[get_provider] = lambda: FakeProvider()
    with TestClient(app) as test_client:
        yield test_client
    app.dependency_overrides.clear()


@pytest.fixture()
def fake_provider():
    FakeProvider.last_messages = []
    FakeProvider.reply = "Fake Pegasus reply"
    return FakeProvider
