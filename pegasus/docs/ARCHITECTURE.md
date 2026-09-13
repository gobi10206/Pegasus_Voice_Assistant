# Pegasus Voice Assistant — Architecture (Phase 1)

## 1. Architectural Style

Pegasus is a **modular monolith**: a single desktop application, internally
divided into strictly-separated modules communicating through defined
interfaces and an internal event bus — not a distributed system. This is
the right choice because:

- It runs on one machine, controlled by one (or a few) users.
- Modules need low-latency access to shared local state (DB, mic buffer,
  window handles) that a network boundary would only slow down.
- It's easier to secure: no open ports by default, no inter-service auth
  to manage.
- FastAPI/Flask are still included in the stack, but only to expose a
  narrow, optional local API (e.g. for a companion mobile app later) —
  not to split Pegasus itself into services.

## 2. Layers

```
┌─────────────────────────────────────────────────────────┐
│  Presentation Layer (src/pegasus/ui)                     │
│  PySide6 windows/widgets. Subscribes to Event Bus.        │
│  Never imports from database/ or automation/ directly.    │
└───────────────────────────┬─────────────────────────────┘
                             │ calls
┌───────────────────────────▼─────────────────────────────┐
│  Service Layer (src/pegasus/services)                     │
│  ConversationService, AutomationService, SecurityService, │
│  MemoryService, SystemMonitorService, PluginService.       │
│  Orchestrates Core modules. This is the ONLY layer the     │
│  UI and Plugins are allowed to call into.                  │
└───────────────────────────┬─────────────────────────────┘
                             │ calls
┌───────────────────────────▼─────────────────────────────┐
│  Core Engine Layer                                         │
│  voice/  ai/  auth/  automation/  system/  core/            │
│  Each subsystem exposes one narrow interface (ABC) and      │
│  hides its internal implementation/library choice.          │
└───────────────────────────┬─────────────────────────────┘
                             │ calls
┌───────────────────────────▼─────────────────────────────┐
│  Infrastructure Layer                                       │
│  database/ (repositories, models, migrations),               │
│  config/, utils/ (logging), external SDKs/OS APIs.           │
└─────────────────────────────────────────────────────────┘

        ┌───────────────────────────────────────┐
        │  Plugin Layer (plugins/, src/.../plugins) │
        │  Loaded dynamically. Can ONLY call the      │
        │  Service Layer through a permissioned        │
        │  PluginContext — never Core or Infra directly.│
        └───────────────────────────────────────┘
```

**Rule enforced by code review / linting in later phases:** imports must
only point downward (UI → Services → Core → Infrastructure). Any module
importing "sideways" or "upward" is a design smell to fix immediately.

## 3. Core Design Patterns

| Pattern | Where | Why |
|---|---|---|
| **Facade** | `core/pegasus_core.py` (Phase 2) | Single entry point the UI/services use to start/stop subsystems, so nothing outside Core needs to know how many subsystems exist. |
| **Strategy** | `ai/router/` | Offline vs online vs hybrid is a swappable strategy selected per-request, not hardcoded branching. |
| **Observer / Event Bus** | `core/event_bus.py` (Phase 2) | Wake word, command results, system alerts are published as events. UI, logger, and plugins subscribe without coupling to the source. |
| **Repository** | `database/repositories/` | All SQL lives here. Swapping SQLite → MySQL touches zero business logic. |
| **Factory** | `ai/router/`, `plugins/loader.py` | New AI providers or plugins register themselves; the factory decides what to instantiate at runtime. |
| **Command** | `core/commands/` | Every voice/text instruction becomes a `Command` object (name, params, required auth level, confirmation flag) — uniform logging, permissioning, and undo/confirmation handling. |
| **Adapter** | `voice/stt/`, `voice/tts/`, `ai/offline/`, `ai/online/` | Each third-party engine (Whisper, Vosk, Coqui, Ollama, Anthropic, OpenAI...) is wrapped behind a common interface so engines can be swapped without touching callers. |
| **Singleton (minimal use)** | `config/settings.py`, `utils/logging_setup.py` | Config and logger are process-wide by nature; kept to just these two to avoid hidden global state elsewhere. |

## 4. Module Interaction Example

**Scenario: user says "shut down my laptop"**

1. `voice/wakeword` detects the wake phrase → publishes `WakeWordDetected` event.
2. `auth` subsystem verifies the speaker (voice profile match) → publishes `UserAuthenticated`.
3. `voice/stt` transcribes the follow-up audio → text passed to `services/ConversationService`.
4. `ConversationService` asks `ai/router` to classify + parse intent → resolves to a `Command(name="system_shutdown", requires_confirmation=True)`.
5. `services/SecurityService` checks `config.security.require_confirmation_for` → shutdown is listed → asks `ui` to show a confirmation dialog via the event bus.
6. User confirms (voice or click) → `services/AutomationService.execute(command)` calls `automation/desktop`.
7. `commands_log` and `security_audit_log` repositories record the event.
8. `voice/tts` confirms verbally: "Shutting down now."

No layer skipped a step, and every write to the OS went through exactly one path: `AutomationService → automation/desktop`.

## 5. Technology Stack (Phase 1 rationale)

| Concern | Choice | Why |
|---|---|---|
| UI | PySide6 | Native desktop performance, mature Qt widget set, good for a "Jarvis-style" animated dashboard. |
| Config | YAML + `.env` + Pydantic | Human-editable static config, secrets isolated in `.env`, Pydantic validates types/ranges at startup instead of failing deep in the code. |
| Database (dev) | SQLite | Zero-setup, file-based, perfect for a single-user desktop app. |
| Database (enterprise) | MySQL (optional) | Same repository interface; swapped in for multi-user/shared deployments. |
| ORM | SQLAlchemy + Alembic | Mature, supports both SQLite and MySQL with the same models; Alembic gives real migration history instead of ad-hoc schema patches. |
| Offline AI | Ollama-hosted local models (Llama 3, Mistral, etc.) | Local inference server with a simple HTTP API — easiest to swap models without re-architecting. |
| Online AI | Anthropic / OpenAI SDKs behind one adapter interface | Keeps Pegasus provider-agnostic; router picks based on task + connectivity. |
| STT | Vosk (offline) + Whisper (offline, higher accuracy) + cloud STT (online) | Layered accuracy/latency tradeoffs; offline always available as fallback. |
| TTS | Edge TTS (online, high quality) + pyttsx3 (offline fallback) | Same offline-first-with-online-upgrade pattern as STT. |
| Security | `cryptography` (AES-256-GCM) + `bcrypt` | Industry-standard, audited libraries — Pegasus never implements its own crypto primitives. |
| Testing | pytest + pytest-qt + pytest-mock | Standard, and pytest-qt specifically supports testing PySide6 widgets. |

## 6. What Phase 1 Deliberately Does NOT Include

- No business logic implementations (empty `__init__.py` files only).
- No actual wake-word/STT/TTS wiring — interfaces come in Phase 2+.
- No UI code — only the wireframe (see `docs/UI_WIREFRAME.md`).
- No real credentials anywhere — `.env.example` only, real `.env` is
  git-ignored.

This keeps Phase 1 reviewable as pure foundation: structure, contracts,
and configuration — before a single line of runtime logic exists.
