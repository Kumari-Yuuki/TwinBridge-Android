<div align="center">

<img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/icon.png" alt="TwinBridge Icon" width="112" height="112" />

# TwinBridge

**Rootless · Low-Latency · Dual-Theme Split Controller Bridge for Android**

<p align="center">
  <a href="README.md">简体中文</a> &nbsp;|&nbsp; <b>English</b>
</p>

Connect compatible **Switch 2 Joy-Con 2 (L/R)** and third-party split BLE controllers (such as **NYXI Hyperion 3 Ultra**) natively on Android,<br />
bridging them to a kernel-level virtual **Xbox Wireless Controller (`/dev/uhid`)**, **multi-touch mapper**, and **DSU 6-axis motion server**.

[![Release](https://img.shields.io/badge/release-v2.2.0-00C8F8?style=flat-square&labelColor=0F172A)](../../releases)
[![License: GPL v3](https://img.shields.io/badge/license-GPL--3.0-30D158?style=flat-square&labelColor=0F172A)](LICENSE)
[![Android](https://img.shields.io/badge/Android-12%2B%20(API%2031)-3DDC84?style=flat-square&labelColor=0F172A)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&labelColor=0F172A)](gradle/libs.versions.toml)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&labelColor=0F172A)](app/src/main/java/com/hyperion3/android/ui/)
[![Shizuku](https://img.shields.io/badge/Privilege-Shizuku%20Rootless-FF5252?style=flat-square&labelColor=0F172A)](https://shizuku.rikka.app/)

[Features](#-features) · [Output Modes](#-output-modes) · [Screenshots](#-screenshots) · [Quick Start](#-quick-start) · [Architecture](#-architecture) · [Build & Test](#-building--testing) · [Support](#sponsor) · [Disclaimer](#-legal--non-affiliation-disclaimer)

</div>

> [!IMPORTANT]
> **Console Pairing Safety**: TwinBridge's BLE handshake **never sends `0x15` Bluetooth pairing commands**. Your existing Switch 2 console pairing remains intact so you can switch seamlessly between console and phone.

---

## ✨ Features

- **Dual-Protocol BLE Handshake**
  - Negotiates `Report 0x05` first (sequential `cmdId + subId` ACK matching, automatic retry on `00000000` rejection, feature mask `0x37`), and falls back cleanly to `Report 0x07 / 0x08` when needed, with optical mouse delta parsing.
- **Accurate Battery Calibration & IMU Self-Healing**
  - **Battery Fix**: Briefly samples `0x000E` (`NOTIFY`) after connection and every 90 seconds to read firmware `Power Info` (`0–8` level & charging state), preventing false `0%` readouts from raw `Report 0x05` voltage scaling.
  - **IMU Recovery**: Rejects all-zero IMU frames instead of falsely marking motion ready, and automatically re-sends `0x0C (0x37)` via the watchdog if gyro/accel remain inactive.
- **Rootless Multi-Mode Output**
  - Uses **Shizuku** to expose a kernel-level `/dev/uhid` virtual Xbox Wireless Controller (`045E:02FD`) or inject native multi-touch events (infinite right-stick camera pan + independent inner/outer foldable presets).
  - Built-in **DSU / Cemuhook UDP server (`127.0.0.1:26760`)** streams 6-axis IMU and buttons directly to emulators.
- **HD Rumble 2 & Precision Stick Calibration**
  - Supports GATT `0x0012` 3-subframe high/low-frequency modulation tests and crisp LRA haptic cues; 2D circular radial deadzone, `phys_travel` scaling, and Gamma curve tuning (protected against rim-shrinkage lockup).
- **Dual Design Languages & Foldable Adaptive UI**
  - Dedicated **Appearance / Skin** tab switches live between **Apple Liquid Glass** (WWDC25 / iOS 26 hierarchy: floating glass navigation chrome + calm frosted inset cards, no glass-on-glass glare) and **Steam Classic** (right-angled desktop-settings chrome with gliding accent rail).
  - Full **Light / Dark / System** polarity and **Clear / Tinted** glass material variants synced with Android system bar icons.
  - **Foldable-ready** (e.g., vivo X Fold 5): floating bottom pill bar on folded screens, floating left rail on `>= 600dp` unfolded widths (expanded full labels at `>= 820dp`).
- **Live Bilingual UI (Simplified Chinese / English) & Android 13–16 Per-App Language**
  - Zero-restart switching from the header banner quick toggle or the 3-way **App Language** card (`Follow System | 简体中文 | English`, native endonyms, no flags) in the Appearance tab, covering all 5 screens, notifications, dialogs, and logs.
  - Detects the system locale automatically on first launch and integrates bidirectional Android 13–16 `LocaleManager` per-app language sync via `locales_config.xml`.
- **60fps Leaf-Isolated Telemetry Rendering**
  - Throttled 16ms stick / 25-button / 6-axis IMU updates travel via an isolated `StateFlow<LiveTelemetryState>` collected solely inside the **Input Test** leaf screen, preventing full-app recomposition jank.

---

## 🎮 Output Modes

| Output Mode | Requires Shizuku | Native Buttons & Sticks | 6-Axis Motion (DSU) | HD Rumble | Best For |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Shizuku Virtual Gamepad (Xbox)** | ✅ | ✅ `/dev/uhid` (`045E:02FD`) | Optional parallel | ✅ | Azahar 3DS, melonDS, Winlator, native gamepad games |
| **Shizuku Touch Mapping** | ✅ | ✅ Multi-touch + infinite pan | Optional parallel | ✅ | Action RPG, FPS, MOBA mobile titles without controller support |
| **DSU Motion Only** | ❌ | ✅ UDP stream | ✅ `127.0.0.1:26760` | — | Dolphin, Citra, and Switch emulator gyro aiming |

> Switch output modes **live at any time**. DSU can run concurrently with either Shizuku mode.

---

## 📱 Screenshots

> Rendered directly from Jetpack Compose `@Preview` definitions for folded and unfolded form factors.

<table>
  <tr>
    <td align="center" width="50%">
      <img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/preview_folded_dark.webp" alt="Folded Liquid Glass Dark Clear" width="260" /><br />
      <sub><b>Folded Phone</b> · Liquid Glass (Dark / Clear)</sub>
    </td>
    <td align="center" width="50%">
      <img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/preview_folded_light_skin.webp" alt="Folded Appearance Light Clear" width="260" /><br />
      <sub><b>Appearance Tab</b> · Liquid Glass (Light / Clear)</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/preview_unfolded_glass.webp" alt="Unfolded Liquid Glass Dark Clear" width="400" /><br />
      <sub><b>Unfolded Foldable</b> · Floating Glass Rail (Dark / Clear)</sub>
    </td>
    <td align="center" width="50%">
      <img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/preview_unfolded_steam.webp" alt="Unfolded Steam Classic Dark" width="400" /><br />
      <sub><b>Unfolded Foldable</b> · Steam Classic (Right-Angled Docked Rail)</sub>
    </td>
  </tr>
</table>

---

## 🚀 Quick Start

### 1. Requirements
- **Android 12+** (API 31+) with Bluetooth Low Energy (BLE)
- *(Optional)* **[Shizuku](https://shizuku.rikka.app/)** (activated rootlessly via Wireless Debugging) for virtual Xbox gamepad and touch mapping

### 2. Install & Connect
1. Download and install `TwinBridge-Android-v2.2.0-release.apk` from GitHub Releases (or build from source below).
2. Grant **Bluetooth Scan / Connect / Notification** permissions (plus **Display over other apps** if using the overlay touch layout editor).
3. **For Virtual Gamepad / Touch Mapping**: start Shizuku, then tap **Authorize Shizuku** on the Overview tab.
4. Tap **Start BLE Scan**, wake both controller halves (press any button, or hold SYNC for pairing broadcast on first use), and wait a few seconds to connect.

> **Upgrade Note**: TwinBridge preserves the internal package ID `com.hyperion3.android` so earlier builds upgrade cleanly with settings and Shizuku authorization intact.

<details>
<summary><b>❓ Troubleshooting & FAQ (click to expand)</b></summary>

- **Official Joy-Con 2 disconnects repeatedly or stalls during handshake?**
  Open Android **System Bluetooth → Paired Devices** and **unpair / forget** the controller if previously bonded. TwinBridge connects directly over BLE without OS-level encrypted bonding.
- **No gyroscope / accelerometer movement after connecting?**
  Check the source badge in the **Input Test** tab. Under `Report 0x05`, the watchdog auto-retries `0x0C (0x37)` whenever all-zero IMU packets arrive; if still idle, stop and restart the BLE bridge service once.
- **vivo / OriginOS shows `INSTALL_FAILED_ABORTED: User rejected permissions` on ADB install?**
  Unlock and keep the screen awake while running `adb install -r`, and tap **Continue / Allow** on the system installation confirmation dialog.
- **How do GL / GR back buttons work?**
  TwinBridge detects and highlights `GL / GR` states in real time; map them via your controller's onboard button-programming or compatible touch profile as needed.
- **Separate touch layouts for inner & outer foldable screens?**
  Open the floating overlay editor—TwinBridge automatically stores independent outer and inner screen presets based on display aspect ratio.

</details>

---

## 🏗️ Architecture

```mermaid
flowchart LR
    JC["Split BLE Controllers (L / R)<br/>0x05 / 0x07·0x08"] --> BLE["SplitBleManager & Jc2Protocol<br/>ACK Retry · 0x000E Battery · Radio Receiver"]
    BLE --> REPO["BridgeRepository<br/>AppConfigStore · Calibration · HD Rumble 2"]
    REPO -->|"Low-freq state"| UI["Jetpack Compose UI<br/>components / navigation / screens"]
    REPO -->|"16ms lifecycle-aware flow"| TEST["InputTestScreen<br/>Scopes · 25 Buttons · 6-Axis IMU"]
    REPO -->|"OutputRouter / Shizuku"| UHID["UhidXboxGamepad<br/>/dev/uhid (045E:02FD)"]
    REPO -->|"OutputRouter / Shizuku"| TOUCH["TouchMappingEngine<br/>Multi-Touch & Infinite Pan"]
    REPO -->|"OutputRouter / UDP :26760"| DSU["DsuUdpServer<br/>Cemuhook 6-Axis Motion"]
```

### 📁 Project Layout

```text
TwinBridge-Android/
├── .github/                          # GitHub Actions CI, Issue & PR templates
├── app/
│   ├── proguard-rules.pro            # R8 / Shizuku AIDL keep rules
│   └── src/
│       ├── main/java/com/hyperion3/android/
│       │   ├── MainActivity.kt       # Runtime permissions & lifecycle-aware theme host
│       │   ├── data/AppConfigStore.kt    # SharedPreferences persistence & range sanitization
│       │   ├── ble/SplitBleManager.kt    # BLE scanner, dual protocol, battery, IMU & BT receiver
│       │   ├── protocol/             # Jc2Protocol / HdRumble2 / StickCalibrator
│       │   ├── model/BridgeState.kt  # UiTheme / ColorMode / GlassVariant / Telemetry models
│       │   ├── output/               # OutputRouter / GamepadKeyEngine / TouchMapping / DSU
│       │   ├── overlay/              # Floating touch layout editor overlay
│       │   ├── service/              # BridgeRepository & lean HyperionBridgeService
│       │   ├── shizuku/              # Shizuku Binder, InputInjectorService & UHID gamepad
│       │   └── ui/                   # theme / components / navigation / screens / MainScreen
│       ├── main/res/                 # Flat adaptive launcher icons (+ Android 13+ Monochrome)
│       └── test/                     # TwinBridgeCoreTest unit test suite (11 tests)
├── docs/assets/                      # Icon & Compose preview screenshots
├── CONTRIBUTING.md                   # Contribution guide & architecture rules
├── CHANGELOG.md                      # Release changelog
├── LICENSE                           # GNU General Public License v3.0
├── README.md                         # Simplified Chinese Documentation
├── README.en.md                      # English Documentation
└── THIRD_PARTY_NOTICES.md            # Third-party open-source license notices
```

---

## 🛠️ Building & Testing

### Prerequisites
- **JDK 17**
- **Android SDK 35** (`minSdk = 31`, `targetSdk = 35`)
- Add a local `local.properties` (ignored by `.gitignore`) pointing to your SDK:
  ```properties
  sdk.dir=YOUR_ANDROID_SDK_PATH
  ```
  *(or configure the `ANDROID_HOME` environment variable)*

### Build Commands (Windows PowerShell)

```powershell
# Run unit tests and assemble Debug / R8-shrunk Release APKs
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease

# Optional Aliyun mirror acceleration (Mainland China)
.\gradlew.bat testDebugUnitTest assembleDebug -PuseCnMirror=true

# Output APKs
# app\build\outputs\apk\debug\app-debug.apk
# app\build\outputs\apk\release\app-release-unsigned.apk (when signing env vars are unset)
```

---

<a id="sponsor"></a>
## ☕ Support & Sponsorship

TwinBridge is free and open-source software licensed under **GPL-3.0**, maintained in spare time. If it saves you time pairing split controllers on Android without root, consider leaving a ⭐ **Star** or supporting ongoing development:

- **International · Ko-fi**: [https://ko-fi.com/kumariyuuki](https://ko-fi.com/kumariyuuki)

<details>
<summary><b>WeChat Pay / Alipay QR Codes</b></summary>
<br/>
<div align="center">
<table>
  <tr>
    <td align="center">
      <img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/sponsor-wechat.png" width="200" alt="WeChat Pay QR" /><br/>
      <sub><b>WeChat Pay</b></sub>
    </td>
    <td align="center">
      <img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/sponsor-alipay.png" width="200" alt="Alipay QR" /><br/>
      <sub><b>Alipay</b></sub>
    </td>
  </tr>
</table>
</div>
</details>

> Sponsorship is entirely voluntary and comes with no commercial obligations; all features of TwinBridge remain free under GPL-3.0.

---

## 📄 License & Third-Party Notices

- Source code is licensed under the **[GNU General Public License v3.0 (GPL v3)](LICENSE)**.
- See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for open-source dependency licenses (AndroidX, Kotlin, Coroutines, Shizuku API, JUnit 4, and SDL3 math reference).

---

## ⚖️ Legal & Non-Affiliation Disclaimer

1. **No Affiliation**: **TwinBridge** is an **independent, community-developed open-source interoperability project**. It is **not affiliated with, endorsed by, sponsored by, authorized by, or in any way officially connected with** **Nintendo Co., Ltd.**, **NYXI**, **Valve Corporation**, **Apple Inc.**, **Microsoft Corporation**, **vivo**, or any of their subsidiaries or affiliates.
2. **Trademarks**: All product names, logos, brands, and registered trademarks (`Nintendo`, `Switch`, `Joy-Con`, `NYXI`, `Hyperion`, `Steam`, `Xbox`, `Apple`, `Android`, `Shizuku`, etc.) are the property of their respective owners and are used solely for descriptive compatibility and interoperability identification.
3. **Personal Interoperability & Research Only**: This software is intended strictly for personal hardware interoperability, accessibility, and educational research on devices legally owned by the user. This repository does **not** contain, extract, or redistribute proprietary firmware, cryptographic keys, or copyrighted brand assets from any manufacturer.
4. **No Warranty / Limitation of Liability**: Consistent with Sections 15–16 of the GNU General Public License v3.0, this software is provided **"AS IS"**, without warranty of any kind, express or implied. Users assume all risks arising from its use, including hardware/firmware behavior, Bluetooth stack quirks, Shizuku privileged operations, and compliance with third-party game or online service terms of service (including anti-cheat policies).

> 需要简体中文文档？点击切换至 **[简体中文 README](README.md)**。
