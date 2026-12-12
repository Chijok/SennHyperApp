# SennHyperApp

**English** | [Українська](README.uk.md)

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-12%E2%80%9317%20(API%2031%E2%80%9336%2B)-3DDC84.svg)](app/build.gradle.kts)
[![HyperOS](https://img.shields.io/badge/Xiaomi-HyperOS%202%20%2F%203%20%2F%204-007BE5.svg)](#requirements)
[![One UI](https://img.shields.io/badge/Samsung-One%20UI%208%20%2F%209-3E91FF.svg)](#requirements)
[![Live Updates](https://img.shields.io/badge/Android%2016%2B-Live%20Updates-6750A4.svg)](#requirements)

**SennHyperApp** is a native Android application built with Kotlin and Jetpack Compose that brings live battery status, active Bluetooth audio codec readout, noise-control (ANC) switching, and an adaptive system media player for **Sennheiser**, **soundcore Space**, **Sony XM / CH**, and **JBL** over-ear headphones directly into **Xiaomi Hyper Island**, **Android 16/17 Live Updates**, **ColorOS / OxygenOS Live Alerts**, and **Samsung One UI Now Bar**.

---

## Screenshots

| Xiaomi HyperOS | Samsung One UI | Material Expressive | Smart Control Plus |
| :---: | :---: | :---: | :---: |
| ![HyperOS](docs/screenshots/hyperos-main.jpg) | ![One UI](docs/screenshots/oneui-main.jpg) | ![Material Expressive](docs/screenshots/expressive-main.jpg) | ![Smart Control Plus](docs/screenshots/smartcontrol-main.jpg) |

| Hyper Island | Live Updates / Now Bar |
| :---: | :---: |
| ![Hyper Island](docs/screenshots/hyper-island.jpg) | ![Live Updates](docs/screenshots/live-updates.jpg) |

---

## Supported Headphones

- **Sennheiser:** ACCENTUM, ACCENTUM Plus, MOMENTUM 4, MOMENTUM 5
- **soundcore Space:** Space One, Space One Pro, Space 2, Space 2 Pro, Space Q45
- **Sony XM / CH:** WH-1000XM3, WH-1000XM4, WH-1000XM5, WH-1000XM6, WH-CH730N, WH-CH720N, WH-CH710N, WH-CH700N, WH-CH530, WH-CH520
- **JBL Tour / Live / Tune:** Tour One M3, Tour One M2, Live 770NC, Live 670NC, Tune 780NC, Tune 770NC, Tune 730BT, Tune 720BT

Automatic model detection by Bluetooth device name is built in (with manual override grouped by brand in **Settings**) and transparent `256×256` WebP artwork for every supported model.

## Features

- **Multi-Platform Live Status Integration (Auto-Selected by System)**
  - **Xiaomi Hyper Island (HyperOS 2 / 3 / 4)**: Native Focus Notification / Super Island API (`miui.focus.param`, `miui.focus.param.custom`, `miui.focus.pics`, `miui.focus.rv`) with 5 mini-pill styles, 2 expanded card layouts, and 4 color themes.
  - **Android 16 / 17 Live Updates & Live Alerts**: Native promoted ongoing notifications (`POST_PROMOTED_NOTIFICATIONS`, `setRequestPromotedOngoing(true)`, `setShortCriticalText`) on a dedicated silent `IMPORTANCE_DEFAULT` channel with **Compact** (1-line) and **Expanded** (`BigTextStyle`) layouts and ANC action buttons — works on Pixel, **ColorOS 16 / OxygenOS 16 Live Alerts**, and AOSP ROMs.
  - **Samsung One UI 8 / 9 Now Bar**: Built on Android 16/17 Live Updates with a direct in-app shortcut to Samsung's *Developer Options* for enabling third-party Live Notifications in Now Bar.
  - **Optional Overlay Capsule**: Fallback `WindowManager` pill for devices without a native island API.
- **4 Adaptive Design Systems (+ Auto Detection)**
  - **Auto**: Automatically picks the native theme for **HyperOS**, **One UI**, **Google Pixel**, **LineageOS**, **PixelOS**, **Evolution X**, **Pixel Experience**, and **Infinity X**.
  - **HyperOS**: Authentic Xiaomi switches, sliders, comet-glow media player, and optional **HyperOS 4** floating navigation bar with chunky solid icons and 1:1 sliding active capsule.
  - **Samsung One UI 8.5 / 9**: Floating glass navigation bar with active-pill drag sliding, authentic One UI switches & hollow-ring sliders, and full-bleed waveform media player.
  - **Material Expressive**: Dynamic wallpaper-tinted dark surfaces (`primaryContainer` tinting), segmented tile groups, monochrome accent icons, squiggly M3 media player, and optional smooth floating pill navigation bar.
  - **Smart Control Plus**: Pure OLED aesthetic with outlined controls and a 6-layer animated acoustic ribbon media player.
- **Battery, Active Codec & ANC Control**
  - Reads battery via Bluetooth HFP (`ACTION_BATTERY_LEVEL_CHANGED` / `getBatteryLevel()`) with staggered BLE GATT Battery Service (`0x180F` / `0x2A19`) fallback.
  - Detects the active Bluetooth audio codec (`SBC`, `AAC`, `aptX`, `aptX LL`, `aptX HD`, `aptX Adaptive`, `aptX Lossless`, `LDAC`, `LHDC / LHDC V5`, `LC3`, `Opus`) via Android A2DP (`BluetoothCodecReader`), plus direct RFCOMM codec queries for **Sennheiser (GAIA v3 `0x0800`)** and **Sony (MDR V1/V2 `COMMON_GET_STATUS 0x12 0x02`)** — no root or Shizuku required.
  - Switches **ANC / Transparency / Off** over native RFCOMM protocols for **Sennheiser** (GAIA v3), **soundcore** (`0x06 0x81`), and **Sony** (MDR V1/V2 `0x68 NCASM_SET_PARAM`), plus a dynamic button to launch each brand's official companion app (**Smart Control**, **soundcore**, **Sound Connect**, **JBL Headphones**).
    > **Note:** Only one app can hold a Bluetooth RFCOMM channel at a time. Close the official brand companion app in the background for reliable ANC toggling and protocol codec readout.
- **Adaptive System Media Player & System Haptics**
  - Controls active playback (`Play/Pause`, `Previous`, `Next`, horizontal drag scrubbing, and Android 14+ system audio output switcher via `MediaRouter2`) with live album artwork palette extraction.
  - System-synced linear-motor haptics (`PRIMITIVE_LOW_TICK` / `PRIMITIVE_TICK`), launcher-widget-style long-press Drag & Drop for home blocks, collapsible accordion Settings, and a dedicated **Test Mode** toggle (auto-disabled when real headphones are connected).

## Verified Devices & Headphones

Tested on real hardware across multiple vendors and OS versions:

**Smartphones:**
- **Xiaomi 17T** — HyperOS 4.0.8
- **Redmi Note 15 Pro** — HyperOS
- **Redmi Note 14 Pro+ 5G** — HyperOS 3.0.307
- **Xiaomi 15** — ColorOS 16 port
- **Samsung Galaxy A26** — One UI 9 (Android 17)

**Headphones:**
- **Sennheiser ACCENTUM Plus**
- **soundcore Space One Pro**
- **Sony WH-CH520**

## Bug Reports & Community Testing

Other supported models (**soundcore Space**, **Sony XM / CH**, **JBL**) and **Live Updates / Live Alerts / Now Bar** behaviors across different Android 16/17 ROMs are implemented based on protocol specifications, as we do not have physical access to every device and headphone model.

If you encounter any issues (battery reading, codec detection, ANC switching, or Live Updates / island rendering), please open an issue on [GitHub Issues](https://github.com/Chijok/SennHyperApp/issues) with your **phone model + OS version**, **headphone model**, and a screenshot or short description.

## Requirements

- **OS:** Android 12 or newer (`minSdk = 31`, `compileSdk = 36`, `targetSdk = 36`)
- **Permissions:**
  - Nearby Devices / Bluetooth (`BLUETOOTH_CONNECT`)
  - Notifications (`POST_NOTIFICATIONS`) and Live Updates (`POST_PROMOTED_NOTIFICATIONS` on Android 16+)
  - Optional: Notification Access (`NotificationListenerService`) for track title, artist, and album artwork in the built-in media player (enable *Restricted settings* in App Info first if sideloaded)
  - Optional: Disable Battery Optimization for uninterrupted background monitoring
  - Optional: Display over other apps (only if using the fallback overlay capsule)
  - **Samsung One UI 8 / 9 Now Bar Note:** Samsung restricts the default *Now Bar → Live notifications* list to partner-approved apps. To show SennHyperApp in the status bar pill & Now Bar, open **Settings → Developer Options → More Settings → Apps → Live Notifications for all Apps** (accessible directly from the in-app **Permissions & Diagnostics** card on One UI).

## Building from Source

### GitHub Actions (Recommended)

The workflow at [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) uses Temurin JDK 17 and Gradle 8.11.1:
- `main` builds signed **Release** (`SennHyperApp-release-apk`) and **Debug** (`AccentumIsland-debug-apk`) APKs.
- `canary` builds side-by-side installable **Canary** (`SennHyperApp-canary-apk`, `.canary` package suffix) APKs.

### Local Build

```bash
git clone https://github.com/Chijok/SennHyperApp.git
cd SennHyperApp
gradle assembleDebug
```

The generated APK will be located at `app/build/outputs/apk/debug/app-debug.apk`.

## Technical References

- [Xiaomi HyperOS Focus Notification / Super Island Documentation](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2131)
- [Android 16 / 17 Live Updates Documentation](https://developer.android.com/develop/ui/compose/notifications/live-update)
- [D4vidDf/HyperIsland-ToolKit](https://github.com/D4vidDf/HyperIsland-ToolKit) — Hyper Island `ParamCustom` & `RemoteViews` reference
- [Picazsoo/android-momentum-4-widget](https://github.com/Picazsoo/android-momentum-4-widget) — Sennheiser GAIA v3 RFCOMM ANC command reference
- [agrmohit/momentum-menu](https://agrmohit.com/projects/momentum-menu/) — Sennheiser GAIA v3 `0x0800` active codec query reference
- [Oppzippy/OpenSCQ30](https://github.com/Oppzippy/OpenSCQ30) & [QuickBuds](https://github.com/spizganed/QuickBuds/blob/main/docs/SOUNDCORE-PROTOCOL.md) — soundcore RFCOMM protocol reference
- [marconvcm/sony-device-center](https://github.com/marconvcm/sony-device-center) & [PairFree](https://github.com/Omega-Destroyer/PairFree) — Sony MDR V1/V2 RFCOMM reference

## Disclaimer

SennHyperApp is an independent, unofficial open-source project and is not affiliated with, endorsed by, or sponsored by Sonova Consumer Hearing GmbH (Sennheiser), Anker Innovations (soundcore), Sony Corporation, Harman International (JBL), Xiaomi Inc., or Samsung Electronics. All product names, logos, and trademarks are the property of their respective owners.

## Authors & Contributors

- **Chijok** — Project Lead & Testing
- **Google Gemini 4 Neon** — Core Architecture & UI/UX Engineering
- **Collalaoo** — One UI 8.5/9 Theme & Android 16 Live Updates Contributions

## License

Licensed under the **Apache License, Version 2.0**. See the [LICENSE](LICENSE) file for the full license text.
