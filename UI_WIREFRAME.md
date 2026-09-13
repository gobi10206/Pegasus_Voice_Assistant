# Pegasus Voice Assistant — UI Wireframe (Phase 1)

Style direction: dark glassmorphism, rounded panels, one accent color
(cyan/blue, "Jarvis-style"), minimal chrome. Actual visual design and
component build happens in the UI phase — this defines layout and
navigation only.

## Main Dashboard (default view)

```
┌──────────────────────────────────────────────────────────────────┐
│  ☰  PEGASUS               🟢 Online         🔒 Gobinath   ⚙  ─ □ ×│
├───────────────┬──────────────────────────────────┬───────────────┤
│  NAV RAIL      │        CENTER STAGE               │  SYSTEM PANEL │
│                │                                    │               │
│  ● Dashboard   │        ╭──────────────╮            │  CPU   ▓▓▓░ 41%│
│  ○ Chat        │       ╱   AI AVATAR    ╲           │  RAM   ▓▓░░ 55%│
│  ○ Files       │      │  (idle / listening│          │  GPU   ▓░░░ 12%│
│  ○ Automation  │      │   / speaking anim) │          │  DISK  ▓▓▓▓ 88%│
│  ○ Security    │       ╲                ╱           │  NET  ↑2.1 ↓14Mbps│
│  ○ Plugins     │        ╰──────────────╯            │  BATT  87% ⚡  │
│  ○ Settings    │                                    │               │
│                │   ▁▂▃▅▇▅▃▂▁  (voice waveform)       │  ⚠ Alerts: 0  │
│                │                                    │               │
│                │   "Listening..."                   │               │
├───────────────┴──────────────────────────────────┴───────────────┤
│  🎤 Tap to speak     [ Type a command...            ]        ➤     │
└──────────────────────────────────────────────────────────────────┘
```

- **Nav rail**: persistent left navigation between the six primary views.
- **Center stage**: animated avatar + live voice waveform + current
  state text ("Listening…", "Thinking…", "Speaking…", idle).
- **System panel**: live system_monitoring data (Phase updates via the
  event bus, no polling from the UI thread).
- **Bottom bar**: dual input — tap-to-talk mic button or type a command,
  always available regardless of which nav view is active.

## Chat / Conversation View

```
┌──────────────────────────────────────────────────────────────────┐
│  ← Back            Conversation: "Morning briefing"        🗑 ⋯    │
├──────────────────────────────────────────────────────────────────┤
│                                                                    │
│   You:  What's on my calendar today?              [09:02]        │
│                                                                    │
│              Pegasus:  You have two events —                      │
│              standup at 10 and a dentist appt      [09:02]        │
│              at 3. Want me to read the details?     🔊 online:claude│
│                                                                    │
│   You:  No thanks, remind me an hour before.       [09:03]        │
│                                                                    │
│              Pegasus:  Done — reminder set for      [09:03]        │
│              2:00 PM.                                🔊 offline:llama3│
│                                                                    │
├──────────────────────────────────────────────────────────────────┤
│  🎤   [ Type a command...                          ]        ➤     │
└──────────────────────────────────────────────────────────────────┘
```

- Each assistant reply is tagged with its AI source
  (`online:<provider>/<model>` or `offline:<model>`) — direct UI
  reflection of the `messages.ai_source` column, so the user can always
  see whether a given answer came from local or cloud AI.

## Settings Panel (tabbed)

```
┌──────────────────────────────────────────────────────────────────┐
│  Settings                                                    ×    │
├───────────────┬──────────────────────────────────────────────────┤
│ General        │  Wake phrase:   [ hello pegasus i am gobinath ]  │
│ Voice & Wake   │  Sensitivity:   ────●─────────  0.55             │
│ AI & Routing   │  Listen mode:   ( ) Always-on  (●) Low-power     │
│ Security       │                                                  │
│ Privacy/Memory │                                                  │
│ Plugins        │                                                  │
│ Network        │                                                  │
└───────────────┴──────────────────────────────────────────────────┘
```

- **Privacy/Memory tab** explicitly lists every stored `memory_facts`
  entry with per-item toggle (approved/revoked) and a delete button —
  this is the UI surface for the schema's `user_approved` gate, so
  consent is never just a backend flag the user can't see or reverse.

## Confirmation Dialog (used for destructive/system actions)

```
┌───────────────────────────────────┐
│   ⚠  Confirm Action                │
│                                     │
│   Shut down this computer now?     │
│                                     │
│        [ Cancel ]     [ Confirm ]  │
└───────────────────────────────────┘
```

Triggered for any command matching `security.require_confirmation_for`
in `config.yaml` — same dialog component reused for delete, shutdown,
restart, and network changes.
