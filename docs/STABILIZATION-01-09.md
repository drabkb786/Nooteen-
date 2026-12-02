# Pre-Phase-10 stabilization
Baseline: cumulative Phase 09 run 46828412486 passed configured builds, lint and JVM tests. Phase 08 callback error already fixed in that cumulative source.
Changes in this branch:
- Block VPN start during rule edits, require loaded rules and completed setup, publish starting immediately, avoid stale read error state. DNS resolver failure backoff and idle health checks; stop/revoke state improvement. Still UDP-only split tunnel, no unfiltered fallback.
- Visual model requires license/review files as well as weights and manifest; reset temporal evidence on capture surface change; stop if notifications/channel disabled; native linkage error handling.
- WAV accepts 22.05, 24 and 44.1 kHz in addition to original rates; area-weighted box-average conversion and unit tests. Not full codec support or a production quality low-pass filter.
- Partner self-pairing checks even when identity has not been generated. Before signing, explicit Android device credential confirmation; temporary challenge held in activity memory for two minutes. App-layer confirmation, existing signing keys not rotated or cryptographically auth-bound; existing public key identities retained. No remote control.
- Recovery mode changes cancel in-flight jobs and invalidate stale results; eager settings state, rounded urge slider and smaller-screen period layout. Nooteen+ UI uses FLAG_SECURE as privacy defense in depth. Reduce goal timer polling.
- Add actual connected Android tests job for API 29/36, both flavor unit tests and isolated encrypted store integration test. New workflow needs execution; compilation of tests alone is not device verification.
Remaining gates, not silently marked fixed: Gradle wrapper/checksum and schema review; external dependency and license audit; full DNS list and TCP/DoH coverage, benchmark and network transition tests; reviewed actual visual/audio weights and evaluation, live scoped playback analysis, compressed audio; in-app media interruption only (no device lock); system-level uninstall prevention is not available for ordinary apps, owner recovery retained; built-in QR scanner and hardware-auth-bound key migration; scheduled reminders; clinical/Urdu review; physical devices, signing/release. No Phase 10 release started.
Model candidates reviewed: GantMan weights redistribution clarification open; Marqo/nsfw-image-detection-384 (different architecture and preprocessing), Yahoo open_nsfw ONNX conversion (different runtime), LAION/audio-data-filter (different model and license). Do not bundle until independent model, data, license and mobile inference evaluation. HaGeZi list GPL-3.0; do not silently incorporate into app without redistribution review.
References:
https://github.com/GantMan/nsfw_model/issues/173
https://huggingface.co/Marqo/nsfw-image-detection-384
https://github.com/gawryco/opennsfw-onnx
https://huggingface.co/laion/audio-data-filter
https://github.com/hagezi/dns-blocklists
https://developer.android.com/reference/android/app/KeyguardManager
https://developer.android.com/privacy-and-security/risks/secure-flag
https://github.com/ReactiveCircus/android-emulator-runner

Additional fix: pinned Sinfonietta/hostfiles MIT list (61,157 normalized unique domains, 1,057,546 bytes) staged at build time; both hashes verified, source/license included in assets, local rule engine uses it and reports loaded count. CI stages before builds and instrumentation; no runtime network dependency for the list. Actual Android performance and filtering accuracy remain unverified. Other large lists and signed update mechanism are not yet integrated.
