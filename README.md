# Pegasus_Voice_Assistant

Two PEGASUS AI products live in this repository:

## PEGASUS AI for Android 🤖 (new)

A complete native Android personal assistant — **Think. Speak. Command. Execute.**
Kotlin + Jetpack Compose app with voice control, on-device AI memory, autonomous
agent tasks, and deep (permission-respecting) Android integration, backed by a
FastAPI AI service.

- App source, setup and build instructions: [`android/README.md`](android/README.md)
- Backend source and API docs: [`backend/README.md`](backend/README.md)
- Backend tests: `cd backend && pytest -q` (17 tests, offline)

## Pegasus Desktop Voice Assistant (existing)

AI-powered desktop voice assistant that enables hands-free control of laptop
applications, system functions, files, and online services through natural voice
commands. Modular, hybrid offline/online Python application with a PySide6
interface — currently at **Phase 1: Architecture & Foundation**.

- [`pegasus/README.md`](pegasus/README.md) — setup and project layout
- [`pegasus/docs/ARCHITECTURE.md`](pegasus/docs/ARCHITECTURE.md) — layers and design patterns
- [`pegasus/docs/ROADMAP.md`](pegasus/docs/ROADMAP.md) — phase-by-phase plan
