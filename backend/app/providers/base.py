"""Common interface for interchangeable LLM providers (Strategy pattern)."""

from abc import ABC, abstractmethod


class ProviderUnavailable(Exception):
    pass


class LLMProvider(ABC):
    name: str

    @abstractmethod
    async def complete(self, messages: list[dict[str, str]]) -> str:
        """Return the assistant's reply for the given chat messages."""

    @abstractmethod
    def available(self) -> bool:
        """Whether this provider is configured and reachable in principle."""
