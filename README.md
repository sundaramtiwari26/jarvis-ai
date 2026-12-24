# JARVIS AI — Personal Android Voice Assistant

> **Your Personal AI Assistant** — Open-source, privacy-first, modular Kotlin + Jetpack Compose Android assistant inspired by JARVIS.

## Project Status: Phase 2 Complete

JARVIS AI is developed incrementally across 10 engineering phases. Every phase produces a real, compilable, testable Android application without fake placeholders.

| Phase | Scope | Status |
|---|---|---|
| **Phase 1** | Multi-module architecture, futuristic HUD, Arc Reactor visualizer, Onboarding & Permission Wizard, DataStore preferences, Settings & Permission Dashboard | **Implemented** |
| **Phase 2** | Android `SpeechRecognizer` & `TextToSpeech` voice loop (EN/HI/Hinglish), live RMS visualizer, TTS interruption, voice picker, foreground wake-word service | **Implemented** |
| Phase 3 | Modular AI Brain (Gemini / OpenAI / Compatible APIs) & validated Action Registry | Planned |
| Phase 4 | Contacts lookup & confirmation-gated calling | Planned |
| Phase 5 | Google & YouTube search intents + browser integration | Planned |
| Phase 6 | Installed app launcher & system settings actions | Planned |
| Phase 7 | Reminders, notes, alarms & user-authorized file access | Planned |
| Phase 8 | Personal Learning Mode & Creator/Experiment Mode | Planned |
| Phase 9 | Room Database long-term memory + activity log + export/delete | Planned |
| Phase 10 | Security audit, hardening & v1.0 GitHub release | Planned |

## Architecture & Tech Stack

- **Language:** Kotlin 2.0
- **UI:** Jetpack Compose + Material 3 (Custom Arc Reactor `Canvas` visualizer, dark navy & cyan HUD)
- **Architecture:** Clean Modular MVVM (`:app`, `:core:model`, `:core:designsystem`, `:core:data`)
- **State & Persistence:** Kotlin Coroutines, `StateFlow`, Jetpack DataStore Preferences
- **Target / Min SDK:** `compileSdk 35`, `targetSdk 35`, `minSdk 26`

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for module boundaries and future feature module plans.

## Build & Installation Instructions

### Prerequisites
- Android Studio Ladybug / Meerkat (or CLI with JDK 17+ and Android SDK Platform 35)
- Connected Android phone (API 26+) or Android Emulator

### Build Debug APK
```bash
./gradlew assembleDebug
```
The debug APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

### Install on Connected Phone (via ADB)
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Run Unit Tests
```bash
./gradlew testDebugUnitTest
```

### Signed Release APK
1. Generate a release keystore locally (never commit `.jks` or `.keystore` files to Git).
2. Configure `signingConfigs.release` in `app/build.gradle.kts` via untracked `keystore.properties` (already in `.gitignore`).
3. Run:
```bash
./gradlew assembleRelease
```

## Permissions & Privacy

JARVIS AI never silently requests permissions, never runs hidden background recording, and never hardcodes API keys.
See [docs/PERMISSIONS.md](docs/PERMISSIONS.md) for the complete permission audit table.

## API Configuration (Upcoming Phase 3)

No API keys are required or embedded in Phase 1. Phase 3 will store user-configured API keys securely on-device using Android Keystore encryption, outside version control.

## Troubleshooting

See [docs/TROUBLESHOOTING.md](docs/TROUBLESHOOTING.md).

## Screenshots

_Phase 1 screenshots from emulator/device (Onboarding Wizard, Main JARVIS HUD, Permission Dashboard) will be added here._

## License

Licensed under the [MIT License](LICENSE).
