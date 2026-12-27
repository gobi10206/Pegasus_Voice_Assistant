"""Runtime configuration, read from environment variables (see .env.example)."""

import os


def db_path() -> str:
    return os.environ.get("PEGASUS_DB_PATH", "./pegasus_backend.db")


def backend_api_key() -> str | None:
    """Shared secret with the Android app. If unset, auth is disabled (dev only)."""
    return os.environ.get("BACKEND_API_KEY") or None


def ollama_url() -> str | None:
    return os.environ.get("OLLAMA_URL") or None


def ollama_model() -> str:
    return os.environ.get("OLLAMA_MODEL", "llama3.2")


def openai_base_url() -> str | None:
    return os.environ.get("OPENAI_BASE_URL") or None


def openai_api_key() -> str | None:
    return os.environ.get("OPENAI_API_KEY") or None


def openai_model() -> str:
    return os.environ.get("OPENAI_MODEL", "gpt-4o-mini")
