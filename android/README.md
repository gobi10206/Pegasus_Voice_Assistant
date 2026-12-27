# PEGASUS AI — Android App

**Your Intelligence. Your Command.** A native Android personal assistant built with
Kotlin, Jetpack Compose, Material 3, and a black / deep-red / fiery-orange / gold theme.
The app icon and splash artwork use an original vector emblem
(`res/drawable/ic_pegasus_logo.xml`) — a flaming winged-horse crest with no text.

## Features (all implemented, no placeholder buttons)

| Area | Implementation |
|---|---|
| Voice assistant | Android `SpeechRecognizer` (real STT), `TextToSpeech` (real TTS), English + Tamil, male/female voice tuning, voice interruption, continuous conversation |
| Wake word | `WakeWordService` microphone foreground service; custom phrase; only runs when you enable it |
| Offline commands | `VoiceCommandParser` maps phrases to real device actions (alarm, timer, volume, maps, open app, dial, SMS…) without any network |
| AI brain | Chat with history + user-approved memory via the FastAPI backend; interchangeable providers (Ollama local, OpenAI-compatible); web search; document/PDF summarization; agent task planning |
| Autonomous agent | Backend plans steps; on-device execution with per-step confirmation, progress log, cancellation, history |
| Device integration | Dialer, contact picker, SMS composer, WhatsApp (open / prepare message), open apps, camera, alarms & timers, volume, Wi-Fi/Bluetooth/display/sound settings, maps, browser, share sheet, clipboard, battery & connectivity, last-known location (permission-gated), notification reader (user-authorized listener) |
| Screens (13) | Splash, Home dashboard (animated AI orb, mic, waveform, recents, quick actions, device status), Voice, Chat, Memory, App Control, Automation, Agent Tasks, Web Search, Files, Settings & Permissions, Voice & Language, Activity & History |
| Security & privacy | Biometric app lock, `EncryptedSharedPreferences` for the backend API key, runtime permission management, private conversation mode (nothing stored or sent), memory review/deletion, sensitive-action confirmation dialogs, on-device audit log, emergency stop |
| Local data | Room database (messages, memory facts, audit log, notifications), DataStore settings |

## Architecture

```
UI (Compose screens)  →  ViewModels  →  Repository / DeviceCommandExecutor / AgentManager
                                              │              │                   │
                                        Room + DataStore   Intents/APIs      FastAPI backend
```

Dependency injection is hand-rolled (`di/AppContainer.kt`) — no codegen plugins needed.

## Permissions (and why)

| Permission | Purpose | Required? |
|---|---|---|
| `RECORD_AUDIO` | Speech recognition and wake word | Yes, for voice features |
| `ACCESS_COARSE/FINE_LOCATION` | Last-known location for maps/location commands | Only for location features |
| `POST_NOTIFICATIONS` | Wake-word service notification (required on Android 13+) | For the foreground service |
| Notification listener (special access) | Read notifications you authorize | Optional, off by default |

Calls and SMS never execute silently: the system dialer / message composer opens and
**you** review and send. Files use the system Storage Access Framework — no broad
storage permission. Brightness is not written programmatically; the display settings
panel opens instead.

## Build & install

Requirements: Android Studio (current), JDK 17, Android SDK 35.

```bash
cd android
# If the Gradle wrapper jar is missing, let Android Studio sync once, or run:
#   gradle wrapper --gradle-version 8.9
./gradlew assembleDebug        # or: Build → Build APK(s) in Android Studio
```

- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK (minified): `./gradlew assembleRelease` → `app/build/outputs/apk/release/`
  (sign with your own keystore via `android/app/releaseSigning.properties` — not committed).
- Install: `adb install -r app/build/outputs/apk/debug/app-debug.apk`

## Backend connection

1. Start the backend (see `../backend/README.md`).
2. In the app: **Settings → Backend URL**. Emulator: `http://10.0.2.2:8000`.
   Physical device: your computer's LAN IP (both devices on the same network).
3. Set the same `BACKEND_API_KEY` in **Settings → API key** (stored encrypted).
4. Tap **Test connection**.

## Voice & wake word notes

- Wake-word detection uses the system speech service in a foreground service with a
  persistent notification. Always-on listening drains battery; disable it in
  **Voice & Language** when not needed. Offline wake-word models (e.g. on-device
  keyword spotting) can be added later behind the same service interface.
- Some devices route speech recognition through a network service; offline dictation
  depends on the device's installed recognition engine.

## Clearly unsupported / platform-limited operations

- Silent phone calls and silent SMS sending (system confirmation required by Android).
- Direct WhatsApp sending (WhatsApp does not expose a public API for this; the app
  copies the message and opens WhatsApp for you to send).
- Reading notifications without the user enabling notification-listener access.
- Writing screen brightness without the special `WRITE_SETTINGS` grant (settings panel opens instead).
- Text extraction from scanned PDFs / images (needs OCR or a vision provider); text PDFs
  are extracted by the backend with `pypdf`.
- True background always-on audio capture is restricted by Android; the wake-word
  service is user-started and visibly notified.

## Testing

- Backend unit/integration tests: `cd ../backend && pytest` (17 tests, offline).
- Android: add instrumented tests under `app/src/androidTest` with
  `./gradlew connectedAndroidTest` on an emulator/device.
