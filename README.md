# SennHyperApp

**English** | [Українська](README.uk.md)

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-12%E2%80%9317%20(API%2031%E2%80%9336%2B)-3DDC84.svg)](app/build.gradle.kts)
[![HyperOS](https://img.shields.io/badge/Xiaomi-HyperOS%202%20%2F%203%20%2F%204-007BE5.svg)](#requirements)
[![One UI](https://img.shields.io/badge/Samsung-One%20UI%208%20%2F%209-3E91FF.svg)](#requirements)
[![Live Updates](https://img.shields.io/badge/Android%2016%2B-Live%20Updates-6750A4.svg)](#requirements)

**SennHyperApp** is a native Android application built with Kotlin and Jetpack Compose that brings live battery status, active Bluetooth audio codec readout, noise-control (ANC) switching, and an adaptive system media player for **Sennheiser** headphones directly into **Xiaomi Hyper Island**, **Android 16/17 Live Updates**, and **Samsung One UI Now Bar**.

---

## Screenshots

| Xiaomi HyperOS | Samsung One UI | Material Expressive |
| :---: | :---: | :---: |
| ![HyperOS](docs/screenshots/hyperos-main.jpg) | ![One UI](docs/screenshots/oneui-main.jpg) | ![Material Expressive](docs/screenshots/expressive-main.jpg) |

| Hyper Island | Live Updates / Now Bar |
| :---: | :---: |
| ![Hyper Island](docs/screenshots/hyper-island.jpg) | ![Live Updates](docs/screenshots/live-updates.jpg) |

---

## Supported Headphones

- **Sennheiser ACCENTUM**
- **Sennheiser ACCENTUM Plus**
- **Sennheiser MOMENTUM 4**
- **Sennheiser MOMENTUM 5**

Automatic model detection by Bluetooth device name is built in, with a manual override option in **Settings**.

## Features

- **Multi-Platform Live Status Integration (Auto-Selected by System)**
  - **Xiaomi Hyper Island (HyperOS 2 / 3 / 4)**: Native Focus Notification / Super Island API (`miui.focus.param`, `miui.focus.param.custom`, `miui.focus.pics`, `miui.focus.rv`) with 5 mini-pill styles, 2 expanded card layouts, and 4 color themes.
  - **Android 16 / 17 Live Updates**: Native promoted ongoing notifications (`POST_PROMOTED_NOTIFICATIONS`, `setRequestPromotedOngoing(true)`, `setShortCriticalText`) on a dedicated silent `IMPORTANCE_DEFAULT` channel with **Compact** (1-line) and **Expanded** (`BigTextStyle`) layouts and ANC action buttons — works on Pixel, OxygenOS 16 / ColorOS 16 Live Alerts, and AOSP ROMs.
  - **Samsung One UI 8 / 9 Now Bar**: Built on Android 16/17 Live Updates with a direct in-app shortcut to Samsung's *Developer Options* for enabling third-party Live Notifications in Now Bar.
  - **Optional Overlay Capsule**: Fallback `WindowManager` pill for devices without a native island API.
- **4 Adaptive Design Systems (+ Auto Detection)**
  - **Auto**: Automatically picks the native theme for **HyperOS**, **One UI**, **Google Pixel**, **LineageOS**, **PixelOS**, **Evolution X**, **Pixel Experience**, and **Infinity X**.
  - **HyperOS**: Authentic Xiaomi switches, sliders, comet-glow media player, and optional **HyperOS 4** floating navigation bar with chunky solid icons and 1:1 sliding active capsule.
  - **Samsung One UI 8.5 / 9**: Floating glass navigation bar with active-pill drag sliding, authentic One UI switches & hollow-ring sliders, and full-bleed waveform media player.
  - **Material Expressive**: Dynamic wallpaper-tinted dark surfaces (`primaryContainer` tinting), segmented tile groups, monochrome accent icons, squiggly M3 media player, and optional smooth floating pill navigation bar.
  - **Smart Control Plus**: Pure OLED aesthetic with outlined controls and a 6-layer animated acoustic ribbon media player.
- **Battery, Active Codec & ANC Control**
  - Reads battery via Bluetooth HFP (`ACTION_BATTERY_LEVEL_CHANGED` / `getBatteryLevel()`) with delayed BLE GATT Battery Service (`0x180F` / `0x2A19`) fallback.
  - Detects the active Bluetooth audio codec (`SBC`, `AAC`, `aptX`, `aptX LL`, `aptX HD`, `aptX Adaptive`, `aptX Lossless`, `LDAC`, `LHDC / LHDC V5`, `LC3`, `Opus`) via Android A2DP + direct **Sennheiser GAIA v3 (`0x0800`)** RFCOMM query (no root or Shizuku required).
  - Switches **ANC / Transparency / Off** over Sennheiser **GAIA v3** RFCOMM (`a2129ff3-081b-4c45-8afe-469d9c4842ec`, vendor `0x0495`).
    > **Note:** Only one app can hold the GAIA RFCOMM socket at a time. Close the official Sennheiser Smart Control app in the background for reliable ANC toggling.
- **Adaptive System Media Player & System Haptics**
  - Controls active playback (`Play/Pause`, `Previous`, `Next`, horizontal drag scrubbing, and Android 14+ system audio output switcher via `MediaRouter2`) with live album artwork palette extraction.
  - System-synced linear-motor haptics (`PRIMITIVE_LOW_TICK` / `PRIMITIVE_TICK`) and reorderable home blocks.

## Verified Devices

Tested on real hardware across multiple vendors and OS versions:
- **Xiaomi 17T** — HyperOS 4.0.8
- **Redmi Note 14 Pro+ 5G** — HyperOS 3
- **Samsung Galaxy A26** — One UI 9 (Android 17)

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

## Disclaimer

SennHyperApp is an independent, unofficial open-source project and is not affiliated with, endorsed by, or sponsored by Sonova Consumer Hearing GmbH (Sennheiser), Xiaomi Inc., or Samsung Electronics. All product names, logos, and trademarks are the property of their respective owners.

## Authors & Contributors

- **Chijok** — Project Lead & Testing
- **Google Gemini 4 Neon** — Core Architecture & UI/UX Engineering
- **Collalaoo** — One UI 8.5/9 Theme & Android 16 Live Updates Contributions

## License

Licensed under the **Apache License, Version 2.0**. See the [LICENSE](LICENSE) file for the full license text.
