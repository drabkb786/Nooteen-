# Phase 04 — Local visual analysis preview
## Implemented in source
- Pure Kotlin five-class output validation and conservative advisory gate: explicit score >= .90, three temporally spaced samples, 30-second advisory cooldown. These are provisional engineering thresholds, not calibrated clinical or accuracy claims.
- LiteRT standalone CPU interpreter, two threads, bounded 32 MiB packaged model, SHA-256 and exact input/output shape and dtype checks. RGB 224x224 float32 [0,1], softmax order drawings, hentai, neutral, porn, sexy. Suggestive-only output is never a high signal. No arbitrary runtime models, no downloads. Uniform frames treated as unavailable.
- Android 14+ optional own-app MediaProjection session. User must choose a single app window and avoid private screens. Platform chooser can also allow full display; API cannot guarantee selected scope. Explicit consent, notification permission, non-exported foreground service, visible stop controls, ten-minute expiry, screen-off/revoke cleanup, no restart. Family mode cannot start it. Android 10–13 visual screen capture not enabled in this preview to avoid full-display-only capture. Other shields retain existing minimum API 29.
- Bounded capture resolution, latest-frame sampling at most one per second, image closure, input buffer wipe, no saved frame/audio, no partner alerts, no external transfer, no touch interception, no force-stop or overlays. Advisory only. Android protected surfaces cannot be inspected. No assurance that every displayed video frame is sampled.
- UI resources in three languages, honest availability, session counters in RAM and test source. No model means start disabled. Model failure does not claim protection.
## Model selection blocker
GantMan MobileNetV2 is a candidate; upstream project has an MIT notice, but explicit model-weight redistribution clarification remains open (issue #173). Training provenance, class order, model artifact hash and accuracy require review. Do not ship unverified model weights or substitute a dummy classifier. A separately licensed candidate can be staged using tools/stage_visual_model.py with reviewed source, license, evaluation and independently verified SHA256. The script does not train or certify a model. Model assets and review should be code-reviewed before any release.
## Verification gates
CI must pass compilation/unit tests/lint; emulator and physical-device tests pending. Evaluate model on properly licensed, age-appropriate safe and permitted adult-only evaluation material without storing private user screens. Measure precision, recall, false positives for medical/sports/art/education, latency, memory, battery, notification permission denial, consent denial/revocation, rotation, lock, timeout and secure surfaces; verify 16 KiB native alignment and current Play rules. No production-ready claim. No automatic closing of third-party apps; response features are separate Phase 06.
## Research
https://developer.android.com/media/grow/media-projection
https://developer.android.com/about/versions/14/behavior-changes-14
https://ai.google.dev/edge/litert/migration
https://github.com/GantMan/nsfw_model
https://github.com/GantMan/nsfw_model/issues/173
