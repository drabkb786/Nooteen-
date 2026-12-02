# Phase 02 — Design system and navigation (source implementation)
Implemented:
- Reusable design-system module with Material 3 semantic color roles, typography, shape tokens, custom infinity mark and icons, light/dark themes.
- Three-step onboarding (language, self/family interface, honest preview notice). Mode is an interface preference, not device authorization.
- English, Roman Urdu and Urdu resources, local explicit language and RTL selection; persist language/theme/mode via DataStore. Reset onboarding preserves theme and language.
- Home, shield overview, recovery, progress, settings, privacy, help, commitment, partner and a static supportive grounding exercise. Planned engines and empty stats explicitly unavailable. No faux activation or data.
- Compact bottom navigation and wide navigation rail, scrollable screens, accessible radio rows, headings and labeled navigation. Finite transitions, no persistent animations or hardware lockout.
- Compose UI test source and domain tests. Build still needs verification.

## Manual acceptance gates
- Build both flavors, lint and unit test; run instrumented tests API 29/36.
- Test first launch, orientation, process recreation, language/theme persistence, reset, every navigation/back path.
- Review 320dp width, 720dp+ landscape/tablet, 200% font, RTL Urdu, TalkBack, contrast and touch targets; adjust after real screenshots.
- Test reduced animation duration system setting and screen reader.
- No permission changes or collection of partner details, screens, audio, recovery history or account data.
- Review translations with fluent Urdu speaker before release. No medical or protection guarantees.
- Phase 01 CI failed initially because sdkmanager was absent; SDK setup corrected upstream but successful build must be confirmed separately.

## Research references
https://developer.android.com/develop/ui/compose/accessibility/api-defaults
https://developer.android.com/develop/adaptive-apps/guides/build-adaptive-navigation
https://developer.android.com/develop/ui/compose/state-saving
https://developer.android.com/develop/ui/compose/designsystems/material3

CI compile, unit tests and lint passed after padding fix in run 46721909352; physical-device and accessibility verification remain pending.
