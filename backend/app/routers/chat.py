"""Conversational chat endpoint. Memory facts are injected as approved context."""

from fastapi import APIRouter, Depends, HTTPException

from ..providers import LLMProvider, ProviderUnavailable, get_provider
from ..schemas import ChatRequest, ChatResponse
from ..security import verify_api_key

router = APIRouter(dependencies=[Depends(verify_api_key)])

LANGUAGE_NAMES = {"en": "English", "ta": "Tamil"}


def build_messages(request: ChatRequest) -> list[dict[str, str]]:
    language = LANGUAGE_NAMES.get(request.language, "English")
    system = (
        f"You are PEGASUS AI, a precise, concise personal assistant on an Android phone. "
        f"Always respond in {language}. Keep answers short unless detail is requested."
    )
    if request.memory:
        facts = "\n".join(f"- {fact.key}: {fact.value}" for fact in request.memory)
        system += f"\nUser-approved long-term memory:\n{facts}"
    messages = [{"role": "system", "content": system}]
    messages.extend(message.model_dump() for message in request.history[-10:])
    messages.append({"role": "user", "content": request.message})
    return messages


@router.post("/chat", response_model=ChatResponse)
async def chat(request: ChatRequest, provider: LLMProvider = Depends(get_provider)) -> ChatResponse:
    try:
        reply = await provider.complete(build_messages(request))
    except ProviderUnavailable as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    return ChatResponse(reply=reply, provider=provider.name)
