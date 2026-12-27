"""Local model provider via an Ollama server (http://localhost:11434 by default)."""

import httpx

from .base import LLMProvider, ProviderUnavailable


class OllamaProvider(LLMProvider):
    name = "ollama"

    def __init__(self, url: str, model: str):
        self.url = url.rstrip("/")
        self.model = model

    def available(self) -> bool:
        return bool(self.url and self.model)

    async def complete(self, messages: list[dict[str, str]]) -> str:
        try:
            async with httpx.AsyncClient(timeout=120) as client:
                response = await client.post(
                    f"{self.url}/api/chat",
                    json={"model": self.model, "messages": messages, "stream": False},
                )
                response.raise_for_status()
                return response.json()["message"]["content"]
        except (httpx.HTTPError, KeyError, ValueError) as exc:
            raise ProviderUnavailable(f"Ollama provider failed: {exc}") from exc
