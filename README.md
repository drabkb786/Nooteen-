# Nooteen+ (N∞teen+)
0.9.0 recovery preview. Local voluntary wellbeing, limited DNS filtering, encrypted recovery check-ins, rule-based support, commitment and optional offline partner approvals. AI weights not bundled. No developer backend or system uninstall lock.
## Build
JDK 17, SDK 36, Gradle 8.13. CI:
```sh
gradle :core:domain:test :protection-network:test :protection-visual:test :protection-audio:test :protection-response:test :commitment:test :accountability:test :recovery:test :app:lintStandardDebug :app:assembleStandardDebug :app:assembleAdvancedDebug
```
[Phase 09](docs/PHASE-09.md) · [Phase 08](docs/PHASE-08.md) · [Privacy](docs/PRIVACY.md). Debug preview only.

## Stabilization before Phase 10
See [stabilization report](docs/STABILIZATION-01-09.md). The latest changes require a fresh CI and connected-test pass. No production release or AI accuracy claims.
