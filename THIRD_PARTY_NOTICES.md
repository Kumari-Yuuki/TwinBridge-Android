# Third-Party Notices — TwinBridge (Android)

This project is licensed under the **GNU General Public License v3.0 (GPL v3)** (see [LICENSE](LICENSE)).

The open-source libraries and protocol references used by this Android application are listed below with their licenses (all compatible with GPL v3).

---

## 1. Android & Kotlin Dependencies

### AndroidX (`Apache License 2.0`)
- `androidx.core:core-ktx`
- `androidx.lifecycle:lifecycle-runtime-ktx`
- `androidx.activity:activity-compose`
- `androidx.compose.*` (Jetpack Compose BOM: `ui`, `ui-graphics`, `ui-tooling-preview`, `material3`, `material-icons-extended`, debug `ui-tooling`)
- Upstream: <https://developer.android.com/jetpack/androidx>
- License: **Apache License 2.0**

### Kotlin & kotlinx.coroutines (`Apache License 2.0`)
- Kotlin standard library & Compose compiler plugin (`org.jetbrains.kotlin.*`)
- `org.jetbrains.kotlinx:kotlinx-coroutines-android`
- Upstream: <https://github.com/JetBrains/kotlin> / <https://github.com/Kotlin/kotlinx.coroutines>
- License: **Apache License 2.0**

### Shizuku API & Provider (`Apache License 2.0`)
- `dev.rikka.shizuku:api`
- `dev.rikka.shizuku:provider`
- Upstream: <https://github.com/RikkaApps/Shizuku-API>
- License: **Apache License 2.0**

### JUnit 4 (`Eclipse Public License 1.0`, test-only)
- `junit:junit`
- Upstream: <https://junit.org/junit4/>
- License: **Eclipse Public License 1.0 (EPL-1.0)** (unit tests only; not bundled in the application APK)

---

## 2. Protocol & Algorithm References
- **SDL3 (`SDL_hidapi_switch2.c`)** (`zlib License`) — Public reference for quaternion motion math and HD Rumble amplitude lookup tables.
- **DSU / Cemuhook UDP Protocol** — Publicly documented local motion-server wire format (`127.0.0.1:26760`).

---

## 3. Legal & Non-Affiliation Notice
This project is an independent open-source interoperability tool and is **not** affiliated with, endorsed by, sponsored by, or officially connected with **Nintendo Co., Ltd.（任天堂）**, **NYXI（星磁）**, **Valve Corporation**, **Apple Inc.**, or **Microsoft Corporation**. All trademarks and product names remain the property of their respective owners and are used solely for descriptive compatibility identification.

No proprietary manufacturer firmware, cryptographic keys, or copyrighted brand assets are included or redistributed in this repository.
