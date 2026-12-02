# Development guide

## Architecture

Nooteen+ uses Kotlin, Jetpack Compose, Hilt, Coroutines/Flow, Room and DataStore. Minimum SDK is 28; compile and target SDK are 36.

| Module | Responsibility |
| --- | --- |
| `app` | Android lifecycle, UI, consent flows and platform services |
| `core:domain` | Shared state and contracts |
| `core:storage` | Preferences and encrypted records |
| `design-system` | Theme and UI components |
| `protection-network` | Domain matching, DNS and UDP packet handling |
| `protection-visual` | Visual score validation and temporal decisions |
| `protection-audio` | PCM parsing and acoustic advisory logic |
| `protection-response` | Recovery pause and independent advisory policy |
| `commitment` | Goal timing and password verification |
| `accountability` | Signed requests and approval verification |
| `recovery` | Self-reports, statistics and exercise selection |

Standard and Advanced flavors currently share functionality and use separate application IDs. Preserve the Standard package ID for future compatible releases.

## Build and verification

Install JDK 17, Gradle 8.13, SDK 36 and Build Tools 35.0.0. Stage the domain asset using `python3 tools/stage_dns_list.py`. For an offline build, pass `--source-file` with the exact pinned source. The build-time asset is not fetched at runtime. See the [README](../README.md) for basic commands.

```bash
gradle test :app:lintStandardDebug :app:lintAdvancedDebug
gradle :app:assembleStandardDebug :app:assembleAdvancedDebug
gradle :app:connectedStandardDebugAndroidTest :core:storage:connectedDebugAndroidTest
```

Connected tests require a running emulator or device. CI covers API levels 28–37 where images are available. The release audit exports Maven runtime coordinates, checks OSV advisories, builds unsigned minified APK/AAB files and verifies APK metadata, domain integrity and 16 KiB native alignment. These checks do not replace manual review, device benchmarking, a complete license audit or runtime 16 KiB testing.

## Filtering

DNS uses a narrow IPv4/IPv6 UDP VPN route and Cloudflare Families over TLS; no developer-hosted VPN. Domain matching supports suffixes and local exceptions; exceptions cannot override upstream family filtering. The pinned list is MIT-licensed and contains 61,157 normalized entries. TCP DNS, independent encrypted DNS, direct IP connections and caches can bypass or disrupt filtering. SafeSearch is limited to selected Google hosts. No always-on or device-wide lockdown is implemented.

## Offline model adapters

No trained AI weights are distributed. Use only independently reviewed, redistributable models with documented provenance, evaluation and independently verified SHA-256 hashes. Do not include private media or training images in this repository.

| Adapter | Contract |
| --- | --- |
| Visual | `rgb224-f32-softmax5-v1`; float32 RGB [1,224,224,3] normalized to [0,1]; output [1,5], order drawings, hentai, neutral, porn, sexy |
| Audio | `pcm16k-f32-16000-softmax2-v1`; float32 normalized 16 kHz mono [1,16000]; output [1,2], order other, adult-associated signal |

```bash
python3 tools/stage_visual_model.py --help
python3 tools/stage_audio_model.py --help
```

Adapters require packaged model, hash metadata, license and review. Visual sessions require Android 14+, explicit consent, visible notification and stop on screen-off or after ten minutes. Audio processes selected PCM16 WAV files up to 30 seconds; no microphone or live playback capture. Neither adapter provides validated detection without independent model evaluation. Current thresholds are provisional. Test medical, educational, sports and ordinary media false positives before release.

## Security design

Record payloads use AES-256-GCM with randomized IVs and associated data bound to record IDs. Metadata is not encrypted. Commitment passwords use salted PBKDF2-HMAC-SHA256 (600,000 iterations); retry throttling is process-local. Owner recovery remains available. Partner approvals use P-256 ECDSA, a random nonce, exact edit binding, ten-minute monotonic expiry and single-use verification. Partner signing requests device credential confirmation; the signing key is not cryptographically authentication-bound. Neither feature grants system administrator privileges.

## Release requirements

- Verify builds, unit tests, lint, device/emulator tests, two-device pairing and network behavior.
- Review resolved dependencies, third-party notices, privacy and Android compatibility.
- Evaluate models if bundled; otherwise keep AI availability clearly disabled.
- Use an owner-controlled release signing key stored outside source control.
- Verify signed APKs with Android Build Tools `apksigner`; publish hashes and truthful release notes.

The current published APKs are debug-signed testing artifacts. Production signing and release gates are not complete.

## References

- [Android architecture](https://developer.android.com/topic/architecture/recommendations)
- [VPN service](https://developer.android.com/develop/connectivity/vpn)
- [MediaProjection](https://developer.android.com/media/grow/media-projection)
- [Android Keystore](https://developer.android.com/privacy-and-security/keystore)
- [Android 16 KiB pages](https://developer.android.com/guide/practices/page-sizes)
- [OWASP password storage](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)
- [OWASP transaction authorization](https://cheatsheetseries.owasp.org/cheatsheets/Transaction_Authorization_Cheat_Sheet.html)
- [WHO stress-management guide](https://www.who.int/publications/i/item/9789240003927)
- [Quran 39:53](https://quran.com/39/53) and [24:30–31](https://quran.com/24/30-31)

## Localization

Interface language is selected during onboarding or in Settings and saved locally. Each supported language has a complete string resource set; new keys must be added to all translations. Urdu and Arabic use right-to-left layout. Roman Urdu uses Latin script. Android system dialogs and service notifications follow the device language; in-app text follows the selected language. Translations require native-speaker review before production release.

## Guardian companion

The `guardian` application module reuses the existing P-256 approval protocol, commitment password verifier and AES-GCM record cipher. It provides offline public-key QR display, manual request entry, password verification, request-bound one-use authorization in memory and an Android device-authenticated signing key. A valid password grants a signing authorization for the exact request for up to two minutes; the key itself requires recent device authentication (30 seconds). Password retry throttling is process-local. No administrator APIs or remote access are used.

Build with `gradle :guardian:assembleDebug :guardian:lintDebug :guardian:testDebugUnitTest`. Install `guardian/build/outputs/apk/debug/guardian-debug.apk` alongside the main app. In Guardian, set a password, show the public key and compare its full fingerprint with the Nooteen+ user. In Nooteen+, use Trusted partner to pair that key, create an exact DNS-rule approval request, paste it into Guardian, approve with password and screen lock, and return the signed response. Main-app requests expire after ten minutes and are single-use. Resetting Guardian invalidates its old signing identity but does not stop or change DNS filtering. A physical phone with a secure screen lock is required to verify the complete signing flow. Do not equate companion approval with device management or anti-uninstall protection.
