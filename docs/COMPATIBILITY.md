# Android compatibility

| Configuration | Value |
| --- | --- |
| Minimum Android version | Android 9 (API 28) |
| Compile and target SDK | API 36 |
| Runtime test matrix | API 28–37 |

## Published v0.10.0 preview

The build job and configured connected emulator tests passed on API 28, 29, 30, 31, 32, 34, 35 and 36 in [run 46833698318](https://github.com/drabkb786/Nooteen-/actions/runs/46833698318). API 33 was blocked by runner storage and API 37 by unavailable SDK packages in that run. These are infrastructure failures, not proof of either compatibility or incompatibility. Physical-device compatibility and production release audits are not established.

| Feature | Availability |
| --- | --- |
| DNS filtering, recovery, commitment, partner approvals | Intended for API 28+ |
| Visual sharing | API 34+; trained model not bundled |
| Selected PCM WAV format checks | API 28+ |
| Live audio AI | Not available |
| System-level uninstall lock | Not available |

Android 15 and later may use 16 KiB memory pages. Native alignment and actual execution on compatible devices are separate release checks. OEM power management, network policies and other VPN apps can affect behavior. Only one VPN can be active per Android profile.

See [developer guide](DEVELOPMENT.md) for testing and release requirements.
