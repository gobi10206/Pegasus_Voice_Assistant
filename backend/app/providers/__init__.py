"""Provider registry / factory. New providers register here without touching callers."""

from fastapi import Depends, HTTPException

from .. import config
from ..security import verify_api_key
from .base import LLMProvider, ProviderUnavailable
from .ollama import OllamaProvider
from .openai_compat import OpenAICompatProvider

__all__ = ["LLMProvider", "ProviderUnavailable", "get_provider", "list_providers"]


def _candidates() -> list[LLMProvider]:
    providers: list[LLMProvider] = []
    if config.ollama_url():
        providers.append(OllamaProvider(config.ollama_url(), config.ollama_model()))  # type: ignore[arg-type]
    if config.openai_base_url() and config.openai_api_key():
        providers.append(
            OpenAICompatProvider(
                config.openai_base_url(),  # type: ignore[arg-type]
                config.openai_api_key(),  # type: ignore[arg-type]
                config.openai_model(),
            )
        )
    return providers


def list_providers() -> list[str]:
    return [provider.name for provider in _candidates() if provider.available()]


def get_provider(_: None = Depends(verify_api_key)) -> LLMProvider:
    """FastAPI dependency: first configured, available provider wins.

    Auth runs inside this dependency too, so a missing/invalid API key is
    always rejected with 401 before provider availability is considered.
    """
    for provider in _candidates():
        if provider.available():
            return provider
    raise HTTPException(
        status_code=503,
        detail="No AI provider configured. Set OLLAMA_URL/OLLAMA_MODEL or "
        "OPENAI_BASE_URL/OPENAI_API_KEY/OPENAI_MODEL (see .env.example).",
    )


ProviderDependency = Depends(get_provider)
