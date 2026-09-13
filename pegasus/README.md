# Pegasus Voice Assistant

A modular, hybrid offline/online AI desktop voice assistant, built as a
layered Python application with a PySide6 interface.

**Status:** Phase 1 — Architecture & Foundation complete. No runtime
logic yet; see `docs/ROADMAP.md` for what's next.

## Documentation

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — layers, design patterns, module interaction
- [`docs/DATABASE_DESIGN.md`](docs/DATABASE_DESIGN.md) — schema and ER diagram
- [`docs/UI_WIREFRAME.md`](docs/UI_WIREFRAME.md) — dashboard, chat, settings layout
- [`docs/ROADMAP.md`](docs/ROADMAP.md) — phase-by-phase build plan

## Project Layout

```
pegasus/
├── src/pegasus/        # application source (see subpackage docstrings)
│   ├── core/            # facade, event bus, command dispatch
│   ├── config/           # settings loader
│   ├── database/          # models, repositories, migrations
│   ├── voice/              # STT, TTS, wake word
│   ├── ai/                  # offline models, online models, router
│   ├── auth/                 # voice/face/password authentication
│   ├── automation/            # desktop, files, web
│   ├── system/                 # monitoring
│   ├── plugins/                 # plugin loader/registry
│   ├── ui/                       # PySide6 interface
│   ├── services/                  # orchestration layer
│   └── utils/                      # logging, shared helpers
├── tests/               # unit/ and integration/
├── config/              # config.yaml, logging.yaml
├── database/            # schema.sql, seeds/
├── docs/                # architecture, design, roadmap docs
├── resources/            # icons, sounds, local model files
├── plugins/               # installed plugin packages
├── scripts/                # build/install scripts
├── logs/                    # runtime logs (git-ignored)
├── requirements.txt
├── requirements-dev.txt
├── pyproject.toml
└── .env.example
```

## Setup (once Phase 2 lands runtime code)

```bash
python -m venv .venv
source .venv/bin/activate        # or .venv\Scripts\activate on Windows
pip install -r requirements.txt -r requirements-dev.txt
cp .env.example .env             # then fill in real secrets
```

## Security Notes

- Real secrets belong only in `.env` (git-ignored). `config.yaml` never
  contains a plaintext secret.
- The master password is stored as a bcrypt **hash**, never plaintext.
- Voice/face authentication stores vector embeddings only — never raw
  audio or images.
- Every destructive or system-level command (delete, shutdown, restart,
  network change) requires explicit confirmation before execution.
