"""Pydantic request/response models shared with the Android app (see data/remote/Models.kt)."""

from pydantic import BaseModel


class ChatMessage(BaseModel):
    role: str
    content: str


class MemoryFact(BaseModel):
    key: str
    value: str


class ChatRequest(BaseModel):
    message: str
    history: list[ChatMessage] = []
    memory: list[MemoryFact] = []
    language: str = "en"


class ChatResponse(BaseModel):
    reply: str
    provider: str


class SearchRequest(BaseModel):
    query: str


class SearchResult(BaseModel):
    title: str
    url: str
    snippet: str


class SearchResponse(BaseModel):
    query: str
    results: list[SearchResult] = []


class SummarizeRequest(BaseModel):
    filename: str
    text: str


class SummarizeResponse(BaseModel):
    summary: str


class TaskStep(BaseModel):
    title: str
    tool: str
    requiresConfirmation: bool = False
    status: str = "pending"


class Task(BaseModel):
    id: int = 0
    goal: str
    steps: list[TaskStep] = []
    status: str = "pending"


class TaskPlanRequest(BaseModel):
    goal: str


class TaskUpdate(BaseModel):
    status: str | None = None
    steps: list[TaskStep] | None = None


class HealthResponse(BaseModel):
    status: str
    providers: list[str] = []
