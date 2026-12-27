# PEGASUS AI — Backend (FastAPI)

Backend for the PEGASUS AI Android app: conversational chat with pluggable LLM
providers, keyless web search, document/PDF summarization, and autonomous-agent
task planning with persistent history.

## Setup

```bash
cd backend
python -m venv .venv && source .venv/bin/activate   # Windows: .venv\Scripts\activate
pip install -r requirements.txt
cp .env.example .env        # then edit: BACKEND_API_KEY + at least one AI provider
uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
```

`.env` is git-ignored. Export the variables in your shell or load them with your
process manager — the app reads environment variables, not the `.env` file itself.

## AI providers (interchangeable)

- **Ollama (local, private):** set `OLLAMA_URL` + `OLLAMA_MODEL`.
- **OpenAI-compatible:** set `OPENAI_BASE_URL`, `OPENAI_API_KEY`, `OPENAI_MODEL`
  (works with OpenAI, Mistral, Groq, vLLM, etc.).

New providers implement `providers/base.py::LLMProvider` and register in
`providers/__init__.py`. If no provider is configured, chat/plan endpoints return
`503` with a clear message; search still works (it is keyless).

## API (prefix `/api/v1`)

| Endpoint | Purpose |
|---|---|
| `GET /health` | Service status + configured providers (public) |
| `POST /chat` | Chat with history + user-approved memory context + language |
| `POST /search` | Web search (Wikipedia + DuckDuckGo) |
| `POST /documents/summarize` | Summarize supplied text |
| `POST /documents/summarize-file` | Multipart upload; PDF text extracted with `pypdf` |
| `POST /tasks/plan` | LLM plan → stored task with tool-mapped steps |
| `GET /tasks` | Task history |
| `PATCH /tasks/{id}` | Update status and/or step statuses |
| `POST /tasks/{id}/cancel` | Cancel a task |

All endpoints except `/health` require the `X-API-Key` header matching
`BACKEND_API_KEY` (when that variable is set; otherwise auth is disabled for dev).

The backend only **plans and stores** agent tasks. Device actions execute on the
Android device through `AgentManager`, which enforces per-step user confirmation —
the backend cannot touch the phone.

## Tests

```bash
pip install -r requirements-dev.txt
pytest -q
```

17 tests, fully offline: a fake provider replaces real LLMs, the database uses a
temporary file, and search parsing is tested against static HTML/JSON fixtures.

## Android emulator connection

The emulator reaches this backend at `http://10.0.2.2:8000`. For a physical phone,
use your computer's LAN IP and run uvicorn with `--host 0.0.0.0` on a trusted network.
