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

## Packaged offline list
Before local builds, run `python3 tools/stage_dns_list.py` (or `--source-file` with a previously saved exact pinned source). CI stages the MIT-licensed 61,157-domain list with both raw and normalized SHA-256 checks. No runtime list download or developer server. The UI shows the loaded count; unstaged local builds use the small starter list plus family resolver. List coverage and false-positive rates are not guaranteed.

## Android 9–17 release audit
Minimum SDK 28; compile/target 36. Runtime tests configured for API 28–37. See [compatibility](docs/ANDROID-COMPATIBILITY.md) and [release gates](docs/PHASE-10.md). 0.10.0 is a development candidate, not a released APK. CI builds unsigned minified artifacts after compatibility gates; no release keys in repository. AI weights still absent.
