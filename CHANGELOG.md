# Changelog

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
