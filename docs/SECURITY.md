# Foundation threat model and test gates

Assets: private recovery data, future partner credentials, device integrity and safety.
Threats: accidental backups, leaked debug logs, corrupted ciphertext, malicious intents, dependency compromise, lost keys, misleading protection status.
Controls: minimal manifest permissions; only launcher activity exported by app code; no network permission; no data capture; local encrypted payloads; no secret literals; backup exclusions; fail on authentication/decryption errors; fixed versions and read-only CI token. Review merged manifests because libraries can add components. Debug builds are for development only.
Limitations: no guarantee against rooted/compromised OS, physical access, OEM backup variants or device reset. Metadata is not encrypted. Keystore hardware backing varies by device. No production signing or anti-uninstall functionality in this phase.
Gates: unit tests, lint, both debug flavors build, instrumentation tests on API 29 and 36, manual install/launch, appearance persistence, rotation, app data reset, and review of merged manifest. Do not claim completion until checks actually pass. Perform dependency vulnerability and license review before production distribution. Future phases must never collect other people's messages, calls, or audio; use explicit consent, scoped capture and safe exits.
