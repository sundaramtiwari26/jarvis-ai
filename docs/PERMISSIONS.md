# JARVIS AI Permissions & Security Policy

JARVIS AI follows strict **least-privilege** and **explicit-consent** rules:

| Permission | Purpose | Phase Activated | Confirmation Policy |
|---|---|---|---|
| `RECORD_AUDIO` | Voice command capture via Android `SpeechRecognizer` when tapped or in user-enabled foreground mode | Phase 2 | Requested only on user action or wizard step |
| `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_MICROPHONE` | Explicit foreground wake-word listener (`JarvisVoiceForegroundService`) with a persistent Android notification and Stop button | Phase 2 | Only runs when toggled on by the user with `RECORD_AUDIO` granted |
| `POST_NOTIFICATIONS` | Visible foreground-service notification & reminder alerts (Android 13+) | Phase 2 / 7 | Optional; skipped cleanly if denied |
| `READ_CONTACTS` | Search contacts by name and disambiguate duplicate names | Phase 4 | Optional; never uploaded off-device without user action |
| `CALL_PHONE` | Initiate phone calls via Android telephony | Phase 4 | **Always** requires explicit user confirmation before dialing |

## Security Guarantees
- Users can skip every permission during onboarding and still use the HUD.
- Users can inspect grant status and jump directly to Android System Settings to revoke any permission at any time.
- `android:allowBackup="false"` is configured in `AndroidManifest.xml` to prevent unintended cloud backup of local app data.
- An always-visible **STOP** button on the main HUD immediately halts active HUD operations and resets status to `Idle`.
