# Android 9–17 compatibility gate
Minimum SDK 28 across app, design and storage. Compile/target SDK 36 deliberately retained as the existing supported stable toolchain and current Play submission baseline; running on API 37 does not require targeting 37. Android 17 released June 16, 2026. Runtime matrix API 28–37 on PR, including 12L. Emulator system image availability and results must be verified. No declaration of device compatibility until execution.
- Android 9: DNS, recovery, commitment, offline signature and selected PCM file checks intended; visual session disabled below API 34 by design; no live audio capture implemented.
- Android 10–13: same core scope. AudioPlaybackCapture introduced API 29 but not implemented. 
- Android 14–17: optional visual session requires actual reviewed model, notification and explicit consent; no weights shipped.
- Android 15+ devices may use 16 KiB pages; native LiteRT library alignment and actual execution are separate release gates.
- Existing Android 16 target, no changes to permissions or emergency access. No guarantee of OEM background service behavior or old device security.
- Correct prior normalized DNS SHA-256 transcription error (original raw source hash unchanged) and incorrect onboarding property reference. CI must verify.
References: https://android-developers.googleblog.com/2026/06/Android-17.html
https://developer.android.com/about/versions/17/setup-sdk
https://developer.android.com/about/versions/17/behavior-changes-all
https://developer.android.com/guide/practices/page-sizes
https://support.google.com/googleplay/android-developer/answer/11926878
