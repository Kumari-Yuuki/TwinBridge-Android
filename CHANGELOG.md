# Changelog

## v2.1.0
### UI / UX Parity & Fixes
- **Power Info battery & charging fix**: Corrected `Jc2Parser.decodePowerByte` to scale `0..8` levels (full batteries no longer report `89%`) and detect external power via `bit 0` (`(power and 0x03) != 0`).
- **Steam Classic right-angled redesign**: Updated Steam Light/Dark corner tokens to `0.dp / 0.dp / 2.dp` across theme, navigation chrome, buttons, chips, preview cards, and IMU progress bars.
- **Smooth Steam navigation & tab transitions**: Replaced static `SteamSideRail` and M3 `SteamBottomBar` with gliding `0.dp` highlight bars and `3.dp` accent strips, and switched Steam `AnimatedContent` tab transitions to a clean pure crossfade without overlapping sliding text.
- **Liquid Glass light-mode & shadow polish**: Removed interior-muddying `Modifier.shadow` from `HyperionCardSurface` (adding crisp dual hairline border on Clear Light cards) and replaced `LiquidGlassChrome` shadow with an outer-only cached Gaussian `BlurMaskFilter` drop shadow.
- **Performance & stability optimizations**: Hardened BLE, DSU, Shizuku UHID, input mapping, and repository dispatch paths with expanded unit tests (`TwinBridgeCoreTest`, 16 tests).
- **Voluntary sponsorship integration**: Added `.github/FUNDING.yml`, activated Ko-fi (`https://ko-fi.com/kumariyuuki`) and privacy-stripped WeChat Pay / Alipay QR codes in bilingual READMEs, and added an in-app **SponsorDialog** in the Diagnostics → About TwinBridge card.

## v2.0.0
### Architecture & Reliability
- Decomposed monolithic service into `AppConfigStore`, `OutputRouter`, `BridgeRepository`, and lean `HyperionBridgeService`.
- Renamed `NyxiBleManager` to vendor-neutral `SplitBleManager` and added `BluetoothAdapter.ACTION_STATE_CHANGED` receiver for clean radio off/on recovery.
- Switched UI state & high-frequency telemetry collection to lifecycle-aware `collectAsStateWithLifecycle()`.
- Modularized Jetpack Compose UI into `ui/components/`, `ui/navigation/`, and `ui/screens/`.
- Enabled R8 minification & resource shrinking for release builds with dedicated Shizuku/AIDL `app/proguard-rules.pro`.
- Added GitHub Actions CI workflow (`.github/workflows/android-ci.yml`), issue/PR templates, and `CONTRIBUTING.md`.
- Made Aliyun Maven mirror opt-in (`-PuseCnMirror=true` / `USE_CN_MIRROR=true`) so global builds & CI use official repositories by default.
- Expanded unit test suite (`TwinBridgeCoreTest`, 11 tests) covering `OutputRouter` and `AppConfigStore.sanitize()`.

### Features & Branding
- Rebranded project display name to **TwinBridge** (`TB` emblem) with flat adaptive launcher icon + Android 13+ monochrome themed icon.
- Added Report `0x05` authoritative `0x000E` 90s battery sampling and `0x37` IMU self-healing watchdog.
- Dual-style UI: Apple WWDC25 Liquid Glass + Steam Classic with Light/Dark/System polarity, Clear/Tinted variants, and foldable adaptive layout.
- Added bilingual `README.md` (简体中文) ↔ `README.en.md` (English) documentation with GPL v3.0 license and non-affiliation disclaimers.
