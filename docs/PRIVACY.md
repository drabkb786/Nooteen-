# Privacy policy

Nooteen+ is designed for voluntary personal digital wellbeing. It has no developer-operated account, analytics, advertising or synchronization service.

## Local data

The application stores display preferences, setup choices, custom DNS rules, voluntary commitment goals, an optional password verifier, public-key pairing information and optional recovery records. Recovery records may include self-reported outcomes, urge intensity, triggers, habits, notes, motivation and a faith preference. Sensitive record payloads are encrypted using Android Keystore-backed AES-GCM; record identifiers and database metadata are not encrypted.

## DNS filtering

When enabled, Nooteen+ sends permitted DNS questions to Cloudflare Families over TLS using the device's internet connection. The resolver receives forwarded domains and the connection IP. Locally blocked and synthesized SafeSearch queries are not forwarded. A periodic example.org query checks resolver health. Session counters are held in memory; no persistent browsing history is maintained. See [Cloudflare's resolver privacy policy](https://developers.cloudflare.com/1.1.1.1/privacy/public-dns-resolver/).

## Optional media analysis

Trained visual and audio models are not included. If reviewed models are packaged, optional visual sessions process explicitly shared frames locally in memory and require Android 14+, consent and a visible notification. The user should choose a single app and avoid sensitive information; the platform may also offer full-display sharing. Sessions expire after ten minutes or stop on screen-off, notification disablement or user request.

Selected PCM WAV files are processed locally without retaining raw media, filenames or persistent file access. Document providers may use their own network. No microphone, private-call capture or continuous playback monitoring is implemented.

## Accountability

The user's paired public key is stored locally. The partner's signing key stays in Android Keystore. Sharing a token or generic support message is explicit through the Android Sharesheet, and the receiving application may retain it. No automatic history, media, uninstall alerts or partner surveillance is sent.

## User control

The device owner can stop filtering, end recovery breaks, remove commitments, unpair partners, delete recovery records, clear app data or uninstall. Deletion is logical, not guaranteed forensic erasure. App-level screenshot restrictions and Android backup exclusions reduce exposure, but cannot guarantee protection on compromised devices, shared unlocked devices or every OEM implementation.

Recovery guidance is educational self-help, not medical treatment. The application does not infer a clinical condition or claim guaranteed abstinence.

For privacy or security concerns, use the private reporting route in the [security policy](../SECURITY.md).

## Guardian companion

Guardian uses a separate application sandbox. Its optional approval password verifier is encrypted locally and its signing key is protected by Android device authentication. Approval requests and responses are handled in memory and shared only by explicit user action. No network, administrator or accessibility permission is requested. Guardian does not collect browsing activity, remote status or uninstall events. Reset deletes the local signing key and password verifier and requires re-pairing in Nooteen+. Screen lock confirmation uses Android system UI. Other apps receiving shared tokens follow their own privacy policies.
