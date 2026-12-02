<div align="center">

<img src="docs/readme-hero.svg" alt="N∞teen+ — A private, intentional approach to digital wellbeing" width="100%">

[![Local DNS protection](https://img.shields.io/badge/Local%20DNS-Protection-15803d?style=flat-square&logo=shield&logoColor=white&labelColor=0B1019)](#features)
[![Personal recovery](https://img.shields.io/badge/Personal-Recovery-15803d?style=flat-square&labelColor=0B1019)](#features)
[![Trusted accountability](https://img.shields.io/badge/Trusted-Accountability-15803d?style=flat-square&labelColor=0B1019)](#guardian-companion)

[![Download APK](https://img.shields.io/badge/Download-APK-15803d?style=for-the-badge&logo=android&logoColor=white)](https://github.com/drabkb786/Nooteen-/releases)
[![Build from source](https://img.shields.io/badge/Build_from-source-24292f?style=for-the-badge&logo=github&logoColor=white)](#getting-started)
[![Privacy](https://img.shields.io/badge/Privacy-Policy-2563eb?style=for-the-badge)](docs/PRIVACY.md)

[![Android](https://img.shields.io/badge/Android-9%2B-37E8A0?logo=android&logoColor=white&labelColor=0B1019)](docs/COMPATIBILITY.md)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white&labelColor=0B1019)](https://kotlinlang.org/)
[![Release](https://img.shields.io/github/v/release/drabkb786/Nooteen-?include_prereleases&label=Release&labelColor=0B1019)](https://github.com/drabkb786/Nooteen-/releases)
[![Android CI](https://github.com/drabkb786/Nooteen-/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/drabkb786/Nooteen-/actions/workflows/android.yml)

**Free to download · Public source code · Built for digital wellbeing**

</div>

> [!WARNING]
> **🧪 Public testing version — actively under development**
>
> Nooteen+ is currently a testing preview. We are continually improving its features, stability, compatibility and user experience. Bugs and incomplete features may be present. It is not yet a production-ready security product.
>
> Found a bug or have a suggestion? [Share your feedback on GitHub](https://github.com/drabkb786/Nooteen-/issues).

---

## Overview

Nooteen+ is a native Android application for voluntary digital wellbeing and recovery from unwanted online habits. It combines DNS-based adult-content filtering with self-reported progress, practical recovery exercises and optional accountability tools. No developer-hosted server, account or subscription is required.

## Features

| Feature | Description |
| :--- | :--- |
| **Network Shield** | Local DNS filtering with a packaged 61,157-domain list, custom rules and encrypted Cloudflare Families DNS. |
| **Recovery** | Private daily check-ins, journal, habits, trigger insights and recorded streaks. |
| **Black Shield** | Voluntary recovery breaks with a countdown and grounding guidance. |
| **Commitment** | Personal goals and optional password verification for in-app rule changes. |
| **Trusted Partner** | Offline public-key pairing, signed one-time approvals and user-directed support messages. |
| **Personal guidance** | Offline rule-based exercises and optional Islamic reflections. |
| **Languages** | English, Roman Urdu, Urdu, Arabic, Hindi, Spanish, Turkish, Simplified Chinese, German and Bengali (current source). |

### Availability

The current release is a **debug-signed testing preview**, not a production security product. Visual and audio AI adapters are present, but trained models are not bundled. Audio currently supports selected PCM WAV format checks only. DNS filtering does not cover every connection, app or page. No system-level uninstall prevention, device-wide lock or automatic partner surveillance is included.

## Guardian companion

Nooteen+ Guardian is a separate offline Android app for trusted-person approvals. It creates a public key compatible with Nooteen+, protects signing with a separate password and an Android Keystore device-authentication requirement, and exchanges approval tokens using QR display, copy/paste or explicit Android sharing. Both applications can run on one device or on separate devices. All ten interface languages are supported in the source.

Guardian does not request administrator, accessibility, network or monitoring permissions; it cannot prevent uninstall or control Android settings. Resetting Guardian removes its local password and signing key. The main app must then be paired with the new key. The device owner retains normal removal and recovery access. See the Releases page for published testing builds.

## Download

[**Download Nooteen+ and Guardian from Releases**](https://github.com/drabkb786/Nooteen-/releases)

Version 0.11.0 source includes ten languages and the Guardian companion. Version 0.10.0 predates these additions. Check the release tag and select the main app or Guardian APK as appropriate. The Advanced variant remains a development build. Check the release notes and SHA-256 checksums before installing. Debug signing keys may vary between builds.

Requires Android 9 (API 28) or later. See [compatibility and test coverage](docs/COMPATIBILITY.md) for limitations.

## Getting started

**Requirements:** JDK 17, Gradle 8.13, Android SDK 36, Build Tools 35.0.0 and Python 3.

```bash
git clone https://github.com/drabkb786/Nooteen-.git
cd Nooteen-
python3 tools/stage_dns_list.py
gradle :app:assembleStandardDebug
```

The APK is generated in `app/build/outputs/apk/standard/debug/`. The staging script verifies the pinned domain source and normalized asset before packaging. Gradle is installed separately; a wrapper is not currently included.

```bash
gradle test :app:lintStandardDebug :app:lintAdvancedDebug
```

See the [developer guide](docs/DEVELOPMENT.md) for architecture, model integration, testing and release procedures.

## Privacy and security

Sensitive records are encrypted locally using Android Keystore-backed AES-GCM. When DNS protection is enabled, permitted DNS queries are sent to the disclosed external resolver over TLS. No developer backend, advertising SDK, automatic browsing-history reports or hidden monitoring is used. The device owner can stop protection and uninstall at any time.

[Privacy policy](docs/PRIVACY.md) · [Security policy](SECURITY.md)

## Credits and licensing

The packaged domain source is derived from [Sinfonietta/hostfiles](https://github.com/Sinfonietta/hostfiles) under its MIT license; attribution is included in the application assets. Nooteen+ also uses AndroidX, Kotlin, Hilt, Room, LiteRT and ZXing under their respective licenses.

A repository-wide license has not yet been declared. Third-party licenses remain applicable to their respective components.

<div align="center">

**Make space for better choices.**

</div>
