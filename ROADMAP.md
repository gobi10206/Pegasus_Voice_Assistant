# Pegasus Voice Assistant — Development Roadmap

Each phase below is delivered as complete, tested, integrated code and
requires explicit approval before the next phase starts, per the
project's working agreement.

## Phase 1 — Project Architecture & Foundation ✅ (this delivery)
- Layered architecture, design patterns, module interaction model
- Full folder/package skeleton with docstubs
- `config.yaml`, `logging.yaml`, `.env.example`
- `requirements.txt` / `requirements-dev.txt` / `pyproject.toml`
- Database schema (13 tables), validated against SQLite
- UI wireframes (dashboard, chat, settings, confirmation dialog)
- This roadmap

## Phase 2 — Core Foundation Code
- `config/settings.py`: Pydantic-validated settings loader (YAML + `.env`)
- `utils/logging_setup.py`: wires `logging.yaml` via `dictConfig`
- `core/event_bus.py`: pub/sub event bus (Observer pattern)
- `database/models/`: SQLAlchemy models matching `schema.sql`
- `database/repositories/`: repository classes per table
- First Alembic migration (`0001_initial`)
- Unit tests for config loading, event bus, and repositories

## Phase 3 — Security & Authentication
- `auth/`: password auth (bcrypt) end to end
- Voice profile enrollment + matching (embedding pipeline)
- Face profile enrollment + matching
- Session management, lockout policy, `security_audit_log` writes
- `SecurityService` in the service layer
- Confirmation-required command gating

## Phase 4 — Voice Pipeline
- Wake-word detection loop (`voice/wakeword`)
- STT adapters: Vosk (offline), Whisper (offline), cloud STT (online)
- TTS adapters: pyttsx3 (offline), Edge TTS (online)
- `VoiceService` orchestrating listen → transcribe → respond → speak

## Phase 5 — Hybrid AI Engine
- `ai/offline/`: Ollama adapter
- `ai/online/`: Anthropic + OpenAI adapters behind a common interface
- `ai/router/`: Strategy implementation (offline-first, escalate-on-low-confidence, always-online-for-live-data)
- `ConversationService` tying router + memory + message history together
- `memory_facts` read/write path with the `user_approved` consent gate enforced in code

## Phase 6 — Desktop, File & Web Automation
- `automation/desktop/`: app control, window control, volume/brightness/power, screenshots
- `automation/files/`: search, CRUD, organize, PDF/Word/Excel readers, summarization
- `automation/web/`: browser automation, site shortcuts, search
- `Command` objects + confirmation flow wired to `security.require_confirmation_for`

## Phase 7 — System Monitoring & Network Diagnostics
- `system/`: CPU/RAM/GPU/disk/battery/network pollers → event bus
- Authorized-network-only diagnostics (local IP, connected devices,
  ping, port checks on the user's own machine, speed test)
- Alerting thresholds from `config.yaml`

## Phase 8 — Desktop UI (PySide6)
- Implement the Phase 1 wireframes: Dashboard, Chat, Files, Automation,
  Security, Plugins, Settings
- Live system panel bound to the event bus
- Voice waveform + avatar state animation
- Confirmation dialog component

## Phase 9 — Plugin System
- Plugin manifest spec + loader (Factory pattern)
- `PluginContext` — the only surface plugins can call (Service layer only)
- Sample plugin + plugin developer docs

## Phase 10 — Multilingual Support
- Language auto-detection, STT/TTS language switching
- Translation pipeline (offline + online)
- Per-user preferred language persisted via `users.preferred_language`

## Phase 11 — Packaging, Testing & Documentation
- Full unit + integration test suite, CI config
- PyInstaller build → Windows executable + installer
- Sphinx-generated developer docs, user manual
- Final security review pass (encryption at rest, secrets handling, audit logs)

---

**Next step:** approve Phase 1, or request changes to the architecture,
schema, or wireframes before Phase 2 begins.
