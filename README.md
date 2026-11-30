# SennHyperApp

**English** | [Українська](README.uk.md)

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-12%2B%20(API%2031%2B)-3DDC84.svg)](app/build.gradle.kts)
[![HyperOS](https://img.shields.io/badge/Xiaomi-HyperOS%202%20%2F%203-007BE5.svg)](#requirements)

**SennHyperApp** is a native Android application for Xiaomi smartphones running **HyperOS 2 / HyperOS 3** that displays live battery level, active Bluetooth audio codec, and noise-control (ANC) switches for **Sennheiser** headphones directly in **Hyper Island**.

---

## Supported Models

- **Sennheiser ACCENTUM**
- **Sennheiser ACCENTUM Plus**
- **Sennheiser MOMENTUM 4**
- **Sennheiser MOMENTUM 5**

Automatic model detection by Bluetooth device name is built in, with a manual override option in **Settings**.

## Features

- **Native Xiaomi Hyper Island Integration**
  - Uses Xiaomi's Focus Notification / Super Island API (`miui.focus.param`, `miui.focus.param.custom`, `miui.focus.pics`, and `miui.focus.rv` / Template #12).
  - Starts collapsed in the status bar pill and expands on tap with headphone artwork, battery level, active Bluetooth codec, ANC controls, and a quick-launch button for Sennheiser Smart Control.
  - Configurable auto-hide timer and optional `WindowManager` overlay capsule fallback.
- **Customizable Island Appearance**
  - **4 mini-pill styles**: Smart Control ring around headphone photo, standard circular battery, horizontal HyperOS battery bar, and compact text styles.
  - **2 expanded card layouts**: New custom compact `RemoteViews` card and Classic HyperOS template card.
  - **3 indicator color schemes**: Dynamic (battery-level color), Smart Control (`#009CDE`), and HyperOS monochrome.
- **App Themes (Jetpack Compose / Material 3)**
  - **HyperOS** (`#007BE5`)
  - **Smart Control** (`#009CDE`)
  - **Material You** (dynamic system wallpaper colors)
- **Battery, Codec & ANC Control**
  - Reads headphone battery via Android Bluetooth HFP (`ACTION_BATTERY_LEVEL_CHANGED` / `BluetoothDevice.getBatteryLevel()`) with BLE GATT Battery Service (`0x180F` / `0x2A19`) fallback.
  - Displays the active Bluetooth A2DP audio codec (e.g., aptX, aptX Adaptive, AAC, SBC).
  - Supports **ANC / Transparency / Off** switching over Sennheiser's **GAIA v3** Bluetooth Classic RFCOMM protocol (service UUID `a2129ff3-081b-4c45-8afe-469d9c4842ec`, vendor `0x0495`).
    > **Note:** Only one app can hold the GAIA RFCOMM socket at a time. For ANC toggling to work reliably, close the official Sennheiser Smart Control / Smart Control Plus app in the background.

## Requirements

- **OS:** Android 12 or newer (`minSdk = 31`, `compileSdk = 35`)
- **Device:** Xiaomi / Redmi / POCO smartphone running **HyperOS 2** or **HyperOS 3** for native Hyper Island support (the optional overlay mode works on standard Android devices).
- **Permissions:**
  - Nearby Devices / Bluetooth (`BLUETOOTH_CONNECT`)
  - Notifications & Xiaomi Focus Notifications (Live Updates)
  - Optional: Disable Battery Optimization for reliable background monitoring
  - Optional: Display over other apps (only if using the fallback overlay capsule)

## Building from Source

### GitHub Actions (Recommended)

This repository includes a ready-to-use GitHub Actions workflow at [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) using Temurin JDK 17 and Gradle 8.10.2. Every push to `main` (or manual workflow dispatch) builds a debug APK artifact (`AccentumIsland-debug-apk`).

### Local Build

```bash
git clone https://github.com/Chijok/SennHyperApp.git
cd SennHyperApp
gradle assembleDebug
```

The generated APK will be located at `app/build/outputs/apk/debug/app-debug.apk`.

## Technical References

- [Xiaomi HyperOS Focus Notification / Super Island Documentation](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2131)
- [D4vidDf/HyperIsland-ToolKit](https://github.com/D4vidDf/HyperIsland-ToolKit) — Hyper Island `ParamCustom` & `RemoteViews` reference
- [Picazsoo/android-momentum-4-widget](https://github.com/Picazsoo/android-momentum-4-widget) — Sennheiser GAIA v3 RFCOMM command documentation

## Disclaimer

SennHyperApp is an independent, unofficial open-source project and is not affiliated with, endorsed by, or sponsored by Sonova Consumer Hearing GmbH (Sennheiser) or Xiaomi Inc. All product names, logos, and trademarks are the property of their respective owners.

## Authors

- **Chijok**
- **Google Gemini 4 Neon**

## License

Licensed under the **Apache License, Version 2.0**. See the [LICENSE](LICENSE) file for the full license text.
