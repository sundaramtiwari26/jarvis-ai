# JARVIS AI Architecture

## Module Graph (Phase 1)

```text
:app
 ├── :core:designsystem  ──► :core:model
 ├── :core:data          ──► :core:model
 └── :core:model
```

### Module Responsibilities

- **`:core:model`** (Pure Kotlin JVM):
  - Domain models (`AssistantStatus`, `ChatMessage`, `MessageRole`, `PermissionSpec`, `PermissionState`, `UserPreferences`, `AssistantLanguage`).
  - Zero Android framework dependencies for fast unit testing.
- **`:core:designsystem`** (Android Library):
  - `JarvisTheme` & `JarvisColors` (void black, deep navy, cyan/electric blue accents).
  - `JarvisHudBackground`, `JarvisArcVisualizer`, `JarvisHudCard`, `AssistantStatusBadge`.
- **`:core:data`** (Android Library):
  - `UserPreferencesRepository` (Jetpack DataStore Preferences).
  - `PermissionCatalog` & `AndroidPermissionInspector`.
- **`:app`** (Android Application):
  - `JarvisApplication` + `DefaultAppContainer` (explicit constructor dependency injection).
  - `MainActivity`, `JarvisNavHost`, `OnboardingScreen`, `HudScreen`, `SettingsScreen`.

- **`:feature:voice`** (Android Library — Phase 2):
  - `AndroidSpeechRecognizerEngine` (live speech recognition + RMS voice activity + partial transcripts).
  - `AndroidTextToSpeechEngine` (configurable speech speed, language, voice selection, instant interruption).
  - `WakeWordMatcher` & `JarvisVoiceForegroundService` (explicit microphone foreground service with persistent notification & Stop action).
  - `JarvisVoiceConversationalResponder` (English, Hindi, and Hinglish local voice responses).

## Planned Incremental Modules (Phases 3–9)

- `:feature:ai` (Phase 3): Configurable LLM provider clients + strictly typed Action Registry with argument validation.
- `:feature:actions` (Phases 4–7): Permission-gated Android Intent & ContentResolver integrations.
- `:feature:learning` (Phase 8): Interactive Coding/Math/AI tutor & Creator Lab.
- `:feature:memory` (Phase 9): Room Database for approved long-term memory, notes, and activity logs.
