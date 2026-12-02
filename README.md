# Nooteen+ (N∞teen+)
0.5.0 audio preview. Limited DNS protection; visual AI requires reviewed model; user-selected PCM WAV format checks and offline audio inference adapter (no trained audio weights). No live audio capture, no full-device locking or developer backend.
## Build
JDK 17, Android SDK 36, Gradle 8.13:
```sh
gradle :core:domain:test :protection-network:test :protection-visual:test :protection-audio:test :app:lintStandardDebug :app:assembleStandardDebug :app:assembleAdvancedDebug
```
[Phase 05](docs/PHASE-05.md) · [Phase 04](docs/PHASE-04.md) · [Phase 03](docs/PHASE-03.md) · [Privacy](docs/PRIVACY.md). Development only; no verified production release.
