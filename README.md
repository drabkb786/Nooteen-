# Nooteen+ (N∞teen+)
Privacy-first Android digital wellbeing and recovery. **0.2.0 design preview — no protection engines active.**
Phase 02 builds on the foundation with a reusable Material 3 design system, three-step onboarding, local English/Roman Urdu/Urdu UI, adaptive navigation, appearance controls, honest feature states and a short grounding exercise. No backend or capture permissions.

## Build
JDK 17, Android SDK 36 and Gradle 8.13:
```sh
gradle :core:domain:test :app:lintStandardDebug :app:assembleStandardDebug :app:assembleAdvancedDebug
```
CI provisions the pinned Gradle distribution; verified wrapper pending. On a test emulator/device run `gradle :app:connectedStandardDebugAndroidTest :core:storage:connectedDebugAndroidTest`. No production APK until verification.
See [architecture](docs/ARCHITECTURE.md), [security](docs/SECURITY.md), [privacy](docs/PRIVACY.md), [phase 01](docs/PHASE-01.md) and [phase 02](docs/PHASE-02.md).
