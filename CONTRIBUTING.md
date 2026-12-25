# Contributing to TwinBridge

Thank you for contributing to **TwinBridge**!

## Development Environment
- **JDK 17**
- **Android SDK 35** (`minSdk = 31`, `targetSdk = 35`)
- Optional mirror acceleration (for contributors in Mainland China): pass `-PuseCnMirror=true` to Gradle or set `USE_CN_MIRROR=true`.

## Architecture Overview
- `data/AppConfigStore.kt` — `SharedPreferences` config persistence and range sanitization.
- `ble/SplitBleManager.kt` — BLE scanning, dual-protocol handshake, battery sampling, IMU watchdog, and `ACTION_STATE_CHANGED` receiver.
- `protocol/` — Frame decoding (`Jc2Protocol`), HD Rumble 2 modulation (`HdRumble2`), and radial stick calibration (`StickCalibrator`).
- `output/` — `OutputRouter`, `GamepadKeyEngine`, `TouchMappingEngine`, `TouchProfile`, and `DsuUdpServer`.
- `service/` — `BridgeRepository` coordinator and thin foreground `HyperionBridgeService`.
- `shizuku/` — Privileged `InputInjectorService` AIDL service, `ShizukuBridge`, and `/dev/uhid` Xbox controller (`UhidXboxGamepad`).
- `ui/` — Modular Jetpack Compose UI (`theme/`, `components/`, `navigation/`, `screens/`).

## Hard Rules
1. **Never send `0x15` Bluetooth pairing commands** — preserving existing Switch 2 console pairing records is mandatory.
2. **Keep high-frequency telemetry isolated** — collect `BridgeRepository.telemetry` only inside leaf composables using `collectAsStateWithLifecycle()`.
3. **Zero glass-on-glass** — reserve `LiquidGlassChrome` exclusively for floating navigation chrome; content cards use calm frosted `HyperionCardSurface`.
4. **No proprietary assets** — do not commit vendor firmware, keys, or `local.properties`.

## Verification Before Opening a PR
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease --no-daemon
```
