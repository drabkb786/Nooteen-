# Nooteen+ (N∞teen+)
0.8.0 partner preview: limited DNS filtering, local recovery goals, optional trusted-person password or signed one-time approval for in-app rule edits. Both phones use the same app. No server, remote monitoring, system uninstall protection or automatic messages. Visual/audio models not bundled.
## Build
JDK 17, Android SDK 36, Gradle 8.13. Run CI or:
```sh
gradle :core:domain:test :protection-network:test :protection-visual:test :protection-audio:test :protection-response:test :commitment:test :accountability:test :app:lintStandardDebug :app:assembleStandardDebug :app:assembleAdvancedDebug
```
[Phase 08](docs/PHASE-08.md) · [Phase 07](docs/PHASE-07.md) · [Privacy](docs/PRIVACY.md). Debug preview only.
