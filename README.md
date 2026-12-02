# Nooteen+ (N∞teen+)
0.4.0 visual preview. Private voluntary digital wellbeing. Limited DNS filtering; optional visual-analysis source uses offline LiteRT, but no reviewed model is packaged so visual capture is unavailable. No audio, full-device locking or anti-uninstall implementation.
## Build
JDK 17, Android SDK 36, Gradle 8.13:
```sh
gradle :core:domain:test :protection-network:test :protection-visual:test :app:lintStandardDebug :app:assembleStandardDebug :app:assembleAdvancedDebug
```
See [Phase 04](docs/PHASE-04.md), [Phase 03](docs/PHASE-03.md), [Phase 02](docs/PHASE-02.md), [privacy](docs/PRIVACY.md). Debug builds only. No verified production release.
