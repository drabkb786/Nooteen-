# Nooteen+ (N∞teen+)
0.3.0 network preview: local, voluntary DNS filtering and recovery interface. No developer backend. **Not comprehensive protection.** The DNS shield uses a narrow Android VPN and encrypted Cloudflare Families resolver only after user consent. Screen/audio shields and commitment features are not implemented.
## Build
JDK 17, Android SDK 36, Gradle 8.13:
```sh
gradle :core:domain:test :protection-network:test :app:lintStandardDebug :app:assembleStandardDebug :app:assembleAdvancedDebug
```
CI provides pinned Gradle; wrapper and device testing pending. Debug APKs are not release builds. See [Phase 03](docs/PHASE-03.md), [Phase 02](docs/PHASE-02.md), [Phase 01](docs/PHASE-01.md), [privacy](docs/PRIVACY.md), [architecture](docs/ARCHITECTURE.md).
