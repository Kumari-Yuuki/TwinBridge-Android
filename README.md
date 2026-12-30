<div align="center">

<img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/icon.png" alt="TwinBridge Icon" width="112" height="112" />

# TwinBridge

**免 Root · 低延迟 · 双风格 UI 的 Android 分体手柄桥接中心**

<p align="center">
  <b>简体中文</b> &nbsp;|&nbsp; <a href="README.en.md">English</a>
</p>

通过蓝牙 LE（BLE）原生直连兼容的 **Switch 2 Joy-Con 2（L/R）** 及第三方分体手柄（如 **NYXI霓汐星磁Ultra**），<br />
将其桥接为系统内核级 **Xbox 无线手柄（`/dev/uhid`）**、**多点触屏映射**与 **DSU 六轴体感服务器**。

[![Release](https://img.shields.io/badge/release-v2.2.0-00C8F8?style=flat-square&labelColor=0F172A)](../../releases)
[![License: GPL v3](https://img.shields.io/badge/license-GPL--3.0-30D158?style=flat-square&labelColor=0F172A)](LICENSE)
[![Android](https://img.shields.io/badge/Android-12%2B%20(API%2031)-3DDC84?style=flat-square&labelColor=0F172A)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&labelColor=0F172A)](gradle/libs.versions.toml)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square&labelColor=0F172A)](app/src/main/java/com/hyperion3/android/ui/)
[![Shizuku](https://img.shields.io/badge/Privilege-Shizuku%20免%20Root-FF5252?style=flat-square&labelColor=0F172A)](https://shizuku.rikka.app/)

[核心特性](#-核心特性) · [输出模式](#-输出模式对比) · [界面预览](#-界面预览) · [快速上手](#-快速上手) · [系统架构](#-系统架构) · [构建测试](#-从源码构建与测试) · [支持项目](#sponsor) · [免责声明](#-免责声明与商标声明)

</div>

> [!IMPORTANT]
> **主机配对安全保障**：TwinBridge 的 BLE 握手流程**绝不发送 `0x15` 蓝牙配对指令**，不会覆盖或破坏手柄原有的 Switch 2 主机配对记录，可随时在主机与手机之间无缝切换使用。

---

## ✨ 核心特性

- **双协议自动握手（BLE 原生直连）**
  - 优先协商 `Report 0x05`（逐条校验 `cmdId + subId` ACK，收到 `00000000` 拒绝时自动重试，特征掩码 `0x37`），未响应时自动回退至 `Report 0x07 / 0x08` 协议，并同步支持光学鼠标位移字段解析。
- **真实电量校准 & 体感自愈**
  - **电量修复**：连接后及每 90 秒短暂订阅 `0x000E`（`NOTIFY`）读取固件 `Power Info` 字节（0–8 档位映射与充电状态），解决 `Report 0x05` 电压换算误显 `0%` 的问题。
  - **IMU 自愈**：过滤全零 IMU 帧避免误判就绪，内置看门狗在未激活时自动重发 `0x0C (0x37)` 使能指令，保障六轴体感稳定输出。
- **免 Root 全场景输出**
  - 依托 **Shizuku** 提供内核级 `/dev/uhid` 虚拟 Xbox 无线手柄（`045E:02FD`）与原生多点触屏注入（支持右摇杆无限视角回中与折叠屏内外屏预设）。
  - 内置标准 **DSU / Cemuhook UDP 服务器（`127.0.0.1:26760`）**，随时向模拟器直通六轴陀螺仪与全按键。
- **HD 震动 2 与精密摇杆校准**
  - 支持 GATT `0x0012` 3 子帧高频/低频独立调制测试及清脆 LRA 触觉点击；支持 2D 圆形径向死区、`phys_travel` 物理行程标定与 Gamma 响应曲线调节（含防回弹行程锁死保护）。
- **双设计语言 & 折叠屏自适应 UI**
  - 独立「**外观与皮肤**」分页，随时无缝切换 **Apple 液态玻璃**（WWDC25 / iOS 26 分层规范：悬浮玻璃导航 + 柔雾分组卡片，告别多层叠玻璃眩光）与 **Steam 经典**（客户端设置风格：停靠式直角侧栏与高对比锐利卡片）。
  - 完整支持 **浅色 / 深色 / 跟随系统** 以及 **通透 (Clear) / 柔和对比 (Tinted)** 材质档位，并同步系统状态栏明暗极性。
  - **折叠屏优化**（如 vivo X Fold 5）：外屏窄屏使用底部悬浮胶囊导航，展开宽屏（`>= 600dp`）自动切换为左侧悬浮侧栏（`>= 820dp` 展开完整侧栏标签）。
- **中英双语实时切换 & Android 13–16 每应用语言**
  - 顶栏集成一键语言切换按钮（`Translate` 图标），「外观与皮肤」页提供三档语言卡片（`跟随系统 | 简体中文 | English`），切换免重启且覆盖全部页面、通知、弹窗与日志。
  - 首次启动自动跟随系统语言，并接入 Android 13–16 `LocaleManager`「系统设置 → 应用语言」双向同步（声明 `locales_config.xml`）。
- **丝滑流畅的高频渲染架构**
  - 将 16ms 节流的高频摇杆 / 25 键 / 六轴 IMU 数据流拆分到独立 `StateFlow<LiveTelemetryState>`，仅在「输入与体感」叶子节点收集渲染，避免整页重组与掉帧。

---

## 🎮 输出模式对比

| 输出模式 | 需要 Shizuku | 原生按键 / 摇杆 | 六轴体感 (DSU) | HD 震动反馈 | 适用场景 |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Shizuku 虚拟原生手柄 (Xbox)** | ✅ | ✅ `/dev/uhid` (`045E:02FD`) | 可并行开启 | ✅ | Azahar 3DS、melonDS、Winlator、原生手柄游戏 |
| **Shizuku 触屏映射** | ✅ | ✅ 多点触控 + 无限视角 | 可并行开启 | ✅ | 原神、鸣潮、FPS、MOBA 等无手柄适配手游 |
| **仅 DSU 体感直通** | ❌ | ✅ UDP 直通 | ✅ `127.0.0.1:26760` | — | Dolphin、Citra、Switch 模拟器体感瞄准 |

> 所有输出模式支持**热切换**；Shizuku 模式下也能同时开启 DSU 体感服务器。

---

## 📱 界面预览

> 以下为项目 Jetpack Compose `@Preview` 实渲染截图（适配折叠屏外屏 / 展开内屏）。

<table>
  <tr>
    <td align="center" width="50%">
      <img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/preview_folded_dark.webp" alt="外屏 · Apple 液态玻璃 · 深色通透" width="260" /><br />
      <sub><b>外屏折叠态</b> · Apple 液态玻璃（深色 / 通透 Clear）</sub>
    </td>
    <td align="center" width="50%">
      <img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/preview_folded_light_skin.webp" alt="外屏 · 外观与皮肤 · 浅色通透" width="260" /><br />
      <sub><b>外观与皮肤页</b> · Apple 液态玻璃（浅色 / 通透 Clear）</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/preview_unfolded_glass.webp" alt="内屏展开态 · Apple 液态玻璃" width="400" /><br />
      <sub><b>折叠屏展开态</b> · 悬浮玻璃侧栏（深色 / 通透 Clear）</sub>
    </td>
    <td align="center" width="50%">
      <img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/preview_unfolded_steam.webp" alt="内屏展开态 · Steam 经典" width="400" /><br />
      <sub><b>折叠屏展开态</b> · Steam 经典风格（深色直角化停靠侧栏）</sub>
    </td>
  </tr>
</table>

---

## 🚀 快速上手

### 1. 环境要求
- **Android 12+**（API 31+），设备支持蓝牙 LE（BLE）
- （可选）[Shizuku](https://shizuku.rikka.app/)（无线调试免 Root 启动，用于虚拟 Xbox 手柄与触屏映射）

### 2. 安装与连接步骤
1. 从 GitHub Releases 下载并安装最新 APK（`TwinBridge-Android-v2.2.0-release.apk`），或按下方指引从源码编译。
2. 首次打开授予 **蓝牙扫描 / 连接 / 通知权限**（若使用悬浮窗键位编辑器，再授予「在其他应用上层显示」权限）。
3. **如使用虚拟原生手柄 / 触屏映射**：先打开 Shizuku 并完成无线调试启动，再回到本应用「概览」页点击 **「授权 Shizuku」**。
4. 点击 **「启动 BLE 扫描与手柄连接」**，轻按左右手柄任意键唤醒（首次可长按 SYNC 键进入广播态），等待数秒即可自动连接。

> **升级提示**：TwinBridge 保留了原有内部包名 `com.hyperion3.android`，从旧版直接覆盖安装即可无缝保留配置与 Shizuku 授权。

<details>
<summary><b>❓ 常见问题与排障（点击展开）</b></summary>

- **官方 Joy-Con 2 反复断开 / 卡在握手？**
  请检查手机 **系统蓝牙设置 → 已配对设备**，如存在该手柄的历史配对记录，请先选择**取消配对 / 忽略**。本应用通过 BLE 直接通信，无需在系统蓝牙中加密配对。
- **连接后体感 / 陀螺仪没有数值？**
  请切换到「测试」页查看数据源标签。`Report 0x05` 模式下看门狗会在检测到全零 IMU 帧时自动重发 `0x0C (0x37)` 使能指令；若仍无数据，请停止并重新启动一次 BLE 桥接服务。
- **vivo / OriginOS 通过 ADB 安装提示 `User rejected permissions`？**
  请在手机解锁亮屏状态下执行 `adb install -r`，并在弹出的系统安装确认框中及时点击「继续安装 / 允许」。
- **GL / GR 背键如何生效？**
  应用支持识别与高亮显示 `GL / GR` 键位状态；如需映射到特定游戏动作，可配合手柄板载编程或对应映射键位方案使用。
- **触屏映射如何针对折叠屏内外屏分别微调？**
  授予悬浮窗权限后，点击「打开悬浮窗键位编辑器」，应用会依据屏幕宽高比自动存取外屏与内屏两套独立布局。

</details>

---

## 🏗️ 系统架构

```mermaid
flowchart LR
    JC["BLE 分体手柄 (L / R)<br/>0x05 / 0x07·0x08"] --> BLE["SplitBleManager & Jc2Protocol<br/>ACK 重试 · 0x000E 电量 · 蓝牙状态自愈"]
    BLE --> REPO["BridgeRepository<br/>AppConfigStore · 校准 · HD 震动 2"]
    REPO -->|"低频状态"| UI["Jetpack Compose UI<br/>components / navigation / screens"]
    REPO -->|"16ms 生命周期感知流"| TEST["InputTestScreen<br/>示波器 · 25 键 · 6 轴 IMU"]
    REPO -->|"OutputRouter / Shizuku"| UHID["UhidXboxGamepad<br/>/dev/uhid (045E:02FD)"]
    REPO -->|"OutputRouter / Shizuku"| TOUCH["TouchMappingEngine<br/>多点触控与无限视角"]
    REPO -->|"OutputRouter / UDP :26760"| DSU["DsuUdpServer<br/>Cemuhook 六轴体感"]
```

### 📁 目录结构

```text
TwinBridge-Android/
├── .github/                          # GitHub Actions CI、Issue 与 PR 模板
├── app/
│   ├── proguard-rules.pro            # R8 / Shizuku AIDL 混淆保留规则
│   └── src/
│       ├── main/java/com/hyperion3/android/
│       │   ├── MainActivity.kt       # 权限申请与生命周期感知主题入口
│       │   ├── data/AppConfigStore.kt    # SharedPreferences 持久化与参数边界校验
│       │   ├── ble/SplitBleManager.kt    # BLE 扫描、双协议握手、电量采样、IMU 与蓝牙监听
│       │   ├── protocol/             # Jc2Protocol / HdRumble2 / StickCalibrator
│       │   ├── model/BridgeState.kt  # UiTheme / ColorMode / GlassVariant / Telemetry 状态
│       │   ├── output/               # OutputRouter / GamepadKeyEngine / TouchMapping / DSU
│       │   ├── overlay/              # 悬浮窗触屏键位编辑器
│       │   ├── service/              # BridgeRepository 与轻量前台 HyperionBridgeService
│       │   ├── shizuku/              # Shizuku Binder、InputInjectorService 与 UHID 手柄
│       │   └── ui/                   # theme / components / navigation / screens / MainScreen
│       ├── main/res/                 # 扁平化自适应图标（含 Android 13+ Monochrome）
│       └── test/                     # TwinBridgeCoreTest 单元测试（11 项）
├── docs/assets/                      # 图标与 Compose 预览图
├── CONTRIBUTING.md                   # 贡献指南与架构约定
├── CHANGELOG.md                      # 版本变更记录
├── LICENSE                           # GNU General Public License v3.0
├── README.md                         # 简体中文说明文档
├── README.en.md                      # English Documentation
└── THIRD_PARTY_NOTICES.md            # 第三方开源组件许可声明
```

---

## 🛠️ 从源码构建与测试

### 前置依赖
- **JDK 17**
- **Android SDK 35**（`minSdk = 31`，`targetSdk = 35`）
- 在根目录创建 `local.properties`（已被 `.gitignore` 忽略），写入本机 SDK 路径：
  ```properties
  sdk.dir=YOUR_ANDROID_SDK_PATH
  ```
  *(或设置 `ANDROID_HOME` 环境变量)*

### 常用命令（Windows PowerShell）

```powershell
# 运行单元测试并构建 Debug / R8 精简 Release APK
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease

# 国内网络可选启用阿里云镜像加速
.\gradlew.bat testDebugUnitTest assembleDebug -PuseCnMirror=true

# 输出 APK 位置
# app\build\outputs\apk\debug\app-debug.apk
# app\build\outputs\apk\release\app-release-unsigned.apk (未配置签名环境变量时)
```

---

<a id="sponsor"></a>
## ☕ 支持与赞赏

TwinBridge 基于 **GPL-3.0** 协议完全免费开源，由作者利用业余时间持续维护。如果它帮你解决了 Android 上免 Root 连接分体手柄的麻烦，欢迎给项目点一个 ⭐ **Star**，或通过以下渠道自愿赞赏支持后续开发：

- **海外 / 国际用户 · Ko-fi**：[https://ko-fi.com/kumariyuuki](https://ko-fi.com/kumariyuuki)

<details>
<summary><b>点击展开微信支付 / 支付宝赞赏码</b></summary>
<br/>
<div align="center">
<table>
  <tr>
    <td align="center">
      <img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/sponsor-wechat.png" width="200" alt="微信支付赞赏码" /><br/>
      <sub><b>微信支付</b></sub>
    </td>
    <td align="center">
      <img src="https://cdn.jsdelivr.net/gh/Kumari-Yuuki/TwinBridge-Android@main/docs/assets/sponsor-alipay.png" width="200" alt="支付宝赞赏码" /><br/>
      <sub><b>支付宝</b></sub>
    </td>
  </tr>
</table>
</div>
</details>

> 赞赏纯属自愿，不附带额外商业承诺或专有授权，TwinBridge 的全部功能始终按 GPL-3.0 免费开放。

---

## 📄 许可证与第三方致谢

- 本项目源代码采用 **[GNU General Public License v3.0 (GPL v3)](LICENSE)** 协议开源发布。
- 第三方依赖（AndroidX、Kotlin、Coroutines、Shizuku API、JUnit 4 及 SDL3 数学参考）的完整许可声明请参阅 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

---

## ⚖️ 免责声明与商标声明

1. **无关联声明**：**TwinBridge** 为**独立开发的社区开源互操作性工具**，与 **任天堂株式会社（Nintendo Co., Ltd.）**、**星磁（NYXI）**、**Valve Corporation（Steam）**、**Apple Inc.**、**Microsoft Corporation（Xbox）** 及 **vivo** 均**无任何隶属、合作、授权、赞助、背书或官方关联**。
2. **商标归属**：文档、界面及代码中出现的 `Nintendo`、`Switch`、`Joy-Con`、`NYXI`、`霓汐星磁`、`Hyperion`、`Steam`、`Xbox`、`Apple`、`Android`、`Shizuku` 等名称与商标均归其各自权利人所有，仅用于客观描述硬件/软件兼容性与互操作性识别。
3. **仅限合法个人互操作性研究**：本项目旨在帮助用户在其合法拥有的硬件设备上实现个人互操作性、无障碍访问及学习研究。仓库**不包含、不提取、不分发**任何厂商的专有固件、加密密钥、受版权保护的美术/音频资产或闭源二进制文件。
4. **按“原样”提供，风险自负**：依据 GNU GPL v3.0 第 15–16 条，本软件按 **“原样（AS IS）”** 提供，不作任何明示或暗示的担保（包括适销性、特定用途适用性及不侵权担保）。因使用本软件（包括但不限于 BLE 连接、Shizuku 特权调用、虚拟设备注册、第三方游戏或联机平台反作弊条款等）导致的任何硬件异常、数据损失、账号受限或其他直接/间接损害，作者与贡献者概不承担责任。请在遵守当地法律法规及目标软件服务条款的前提下使用。

> Need English documentation? Switch to **[English README](README.en.md)**.
