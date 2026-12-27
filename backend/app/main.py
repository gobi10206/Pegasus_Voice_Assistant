"""PEGASUS AI backend — FastAPI entrypoint.

Run:  uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
Android emulator reachability: use http://10.0.2.2:8000 as the backend URL.
"""

from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from . import database
from .providers import list_providers
from .routers import chat, documents, search, tasks
from .schemas import HealthResponse


@asynccontextmanager
async def lifespan(_: FastAPI):
    database.init_db()
    yield


app = FastAPI(title="PEGASUS AI Backend", version="1.0.0", lifespan=lifespan)

# The app talks to a user-run backend on a private network. Restrict origins in
# production; permissive CORS keeps local development simple.
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(chat.router, prefix="/api/v1", tags=["chat"])
app.include_router(search.router, prefix="/api/v1", tags=["search"])
app.include_router(documents.router, prefix="/api/v1", tags=["documents"])
app.include_router(tasks.router, prefix="/api/v1", tags=["tasks"])


@app.get("/api/v1/health", response_model=HealthResponse)
def health() -> HealthResponse:
    return HealthResponse(status="ok", providers=list_providers())
