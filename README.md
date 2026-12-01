# Nooteen+ (N∞teen+)

Privacy-first Android digital wellbeing and recovery. **Foundation build only: no protection is active.** The app currently presents an honest status screen and stores the selected appearance locally.

## Build
Install JDK 17, Android SDK API 36 and Gradle 8.13. From the repository root:
```sh
gradle :core:domain:test :app:lintStandardDebug :app:assembleStandardDebug :app:assembleAdvancedDebug
```
CI uses a pinned Gradle distribution; a verified wrapper is pending. Debug APK outputs are in app/build/outputs/apk/. Install on a test device only. Run instrumented tests with an API 29+ emulator/device using `gradle :app:connectedStandardDebugAndroidTest :core:storage:connectedDebugAndroidTest`.

## Scope
No root, no accounts, no backend, no user tracking. Network/visual/audio shields, commitment and recovery features are future phases. Safe access and legitimate removal are required. No production credentials or capture permissions are present.

See [architecture](docs/ARCHITECTURE.md), [security](docs/SECURITY.md), [privacy](docs/PRIVACY.md) and [phase acceptance checklist](docs/PHASE-01.md).
