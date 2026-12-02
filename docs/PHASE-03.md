# Phase 03 — DNS shield preview
## Implementation
- Consent-based Android VpnService, narrow IPv4/IPv6 virtual resolver routes only. Foreground notification, explicit stop, revoke/close cleanup, no always-on or lockdown claim.
- Pure Kotlin DNS question parser and IPv4/IPv6 UDP response codec, domain normalization, exact/subdomain matching and allow precedence. Small manually curated starter set, not a complete domain database.
- Custom local block/allow rules, encrypted payload storage via existing Room/Keystore. Rules apply on next start; no query history. In-memory counters distinguish local block decisions from upstream replies, not total adult sites or unique visits.
- Cloudflare Families DNS-over-TLS on user connection, verified TLS hostname and platform trust store, protected sockets, response question/ID checks, no cleartext or unfiltered fallback. Normal browsing is not tunneled by Nooteen+. Provider sees forwarded questions and client IP. Fixed provider choice requires explicit disclosure; not zero external services.
- Limited Google SafeSearch IPv4 VIP for selected hosts, no AAAA/HTTPS alternatives returned for those names. Not a guarantee for all Google domains, DNSSEC clients or browsers. Allow rules do not override provider filtering.
- Status from service lifecycle/probe and last resolver result, not guaranteed whole-phone protection. Three localizations, no new capture/admin permissions.
## Known gaps (do not release as a full protection engine)
- UDP DNS only. TCP DNS, IP fragments, IPv6 extension headers, large answers, independent DoH/DoT, direct IP access, cached DNS, app-level firewall, tethering and VPN coexistence not supported. Strict Private DNS and some networks can interfere. VPN replacement/stop remains available. IPv6 tunnel codec is implemented; actual IPv6-only/NAT64 connectivity unverified.
- Resolver uses TCP/853; some networks block it. No plaintext fallback. Health status updates on queries, not a continuous monitor. Single sequential worker can delay DNS under load; benchmark and improve concurrency before production.
- No signed static updates, full licensed adult list, YouTube restriction, app-level rules, or automatic restart yet. No interception of HTTPS content, no root, no screen/audio detection. No use of third-party blocklist code yet.
- No real-device/Android instrumentation run yet. Unit test source added for parser, checksums/header shape, rules and synthetic response. Test both debug builds, VPN consent denied/revoked, restart, IPv4/IPv6, network switches, blocked resolver, DNSSEC, malformed packets, safe sites, battery/speed, and stop recovery. Check current Play VPN/FGS requirements before submission.
## Research
https://developer.android.com/develop/connectivity/vpn
https://developer.android.com/reference/android/net/VpnService.Builder
https://developers.cloudflare.com/1.1.1.1/infrastructure/network-operators/
https://developers.cloudflare.com/1.1.1.1/privacy/public-dns-resolver/
https://support.google.com/websearch/answer/186669

CI compile, configured unit tests and lint passed in run 46721918846. VPN device testing remains pending.
