# Phase 01: Architecture decision record

Status: implementation under verification, not a production blocker.

- Native Kotlin/Compose, API 29 minimum, compile/target API 36 baseline. Recheck current Play requirements before distribution. Pin a compatible AGP 8.13.2, Gradle 8.13, JDK 17, Kotlin 2.2.21 and matching Compose compiler/KSP. No dynamic dependency versions.
- Use only three real modules now: app, core:domain (platform-independent contracts and state invariants), core:storage (Android persistence). Future engines become separate modules when implemented rather than empty placeholders.
- Hilt injection, lifecycle-aware StateFlow, unidirectional state, DataStore for non-sensitive display preferences. Room provides schema-based encrypted record storage: AES-256-GCM per record, randomized IV, associated data binds the record ID. Android Keystore keys never exported by this code. Database metadata and opaque IDs are not encrypted; do not use personal identifiers as keys. No sensitive records written by the foundation UI. A lost key makes records unreadable; no plaintext fallback. Future storage must define deletion and migration tests.
- Standard and advanced flavors use different package IDs and do not share private data; no privileges are requested by either. Application ID me.nooteen.app is provisional pending ownership/store namespace review.
- WorkManager, VPN, MediaProjection, audio, partner approval, device administration and recovery are intentionally deferred until actual features need them; no permission or inactive service is predeclared.
- No network permission, cloud, analytics, SDK tracking, accounts or third-party capture in this phase. Later networking needs a separate consent/data-flow review. Backup/device-transfer exclusions are defense in depth, not an OEM guarantee.
- State must never claim protection unless implemented engines report active. No device-wide lockout, hidden surveillance or coercive persistence. Preserve legitimate owner removal and emergency access.
- Release signing keys stay outside the repository. APKs from debug CI are not production releases.

## Research references
https://developer.android.com/topic/architecture/recommendations
https://developer.android.com/build/releases/agp-8-13-0-release-notes
https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler
https://developer.android.com/privacy-and-security/keystore
https://developer.android.com/privacy-and-security/risks/backup-best-practices
https://developer.android.com/about/versions/16/behavior-changes-16
https://developer.android.com/jetpack/androidx/releases/room
