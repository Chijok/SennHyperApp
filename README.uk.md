# SennHyperApp

[English](README.md) | **Українська**

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-12%2B%20(API%2031%2B)-3DDC84.svg)](app/build.gradle.kts)
[![HyperOS](https://img.shields.io/badge/Xiaomi-HyperOS%202%20%2F%203-007BE5.svg)](#вимоги)

**SennHyperApp** — нативний Android-додаток для смартфонів Xiaomi з **HyperOS 2 / HyperOS 3**, який автоматично показує рівень заряду, активний Bluetooth-кодек та перемикачі шумозаглушення (ANC) навушників **Sennheiser** безпосередньо в **Hyper Island**.

---

## Підтримувані моделі

- **Sennheiser ACCENTUM**
- **Sennheiser ACCENTUM Plus**
- **Sennheiser MOMENTUM 4**
- **Sennheiser MOMENTUM 5**

Додаток автоматично визначає модель за назвою Bluetooth-пристрою, а також дозволяє обрати модель вручну в розділі **Налаштування**.

## Можливості

- **Нативна інтеграція з Xiaomi Hyper Island**
  - Використовує системне API Focus Notifications / Super Island (`miui.focus.param`, `miui.focus.param.custom`, `miui.focus.pics`, `miui.focus.rv` / Шаблон №12).
  - Запускається у згорнутому вигляді (міні-капсула в рядку стану) і розгортається натисканням, показуючи фото моделі, заряд батареї, активний Bluetooth-кодек, кнопки керування ANC і швидкий перехід у Sennheiser Smart Control.
  - Налаштовуваний таймер автоприховування та опціональний резервний `WindowManager` overlay-острівець.
- **Гнучке оформлення острівця**
  - **4 стилі міні-капсули**: кільце Smart Control навколо фото навушників, класичний круглий індикатор, горизонтальна батарея в стилі HyperOS та компактні текстові варіанти.
  - **2 стилі розгорнутої картки**: нова компактна кастомна `RemoteViews`-картка та класична системна картка HyperOS.
  - **3 колірні схеми індикатора**: Динамічний (колір залежно від заряду), Smart Control (`#009CDE`) та монохромний HyperOS.
- **Теми інтерфейсу додатку (Jetpack Compose / Material 3)**
  - **HyperOS** (`#007BE5`)
  - **Smart Control** (`#009CDE`)
  - **Material You** (динамічна палітра системи)
- **Батарея, кодек і керування ANC**
  - Зчитує заряд через Android Bluetooth HFP (`ACTION_BATTERY_LEVEL_CHANGED` / `BluetoothDevice.getBatteryLevel()`) із резервним читанням BLE GATT Battery Service (`0x180F` / `0x2A19`).
  - Відображає активний Bluetooth A2DP аудіокодек (aptX, aptX Adaptive, AAC, SBC тощо).
  - Підтримує перемикання **ANC / Прозорість / Вимк.** через протокол **Sennheiser GAIA v3** поверх Bluetooth Classic RFCOMM (UUID `a2129ff3-081b-4c45-8afe-469d9c4842ec`, vendor `0x0495`).
    > **Примітка:** Одночасно тримати RFCOMM-з'єднання GAIA може лише один додаток. Для стабільної роботи кнопок ANC закрийте офіційний Sennheiser Smart Control / Smart Control Plus у фоні.

## Вимоги

- **ОС:** Android 12 або новіше (`minSdk = 31`, `compileSdk = 35`)
- **Пристрій:** смартфон Xiaomi / Redmi / POCO з **HyperOS 2** або **HyperOS 3** для нативного Hyper Island (резервний overlay-режим працює і на звичайному Android).
- **Дозволи:**
  - Пристрої поблизу / Bluetooth (`BLUETOOTH_CONNECT`)
  - Сповіщення та системний дозвіл Focus Notifications (Live Updates) у HyperOS
  - Опціонально: вимкнення обмежень енергозбереження для стабільної фонової роботи
  - Опціонально: відображення поверх інших додатків (лише для резервного overlay-острівця)

## Збірка з вихідного коду

### GitHub Actions (рекомендовано)

Репозиторій містить готовий workflow [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) на базі Temurin JDK 17 та Gradle 8.10.2. Кожен push у гілку `main` (або ручний запуск workflow) автоматично збирає debug APK (`AccentumIsland-debug-apk`).

### Локальна збірка

```bash
git clone https://github.com/Chijok/SennHyperApp.git
cd SennHyperApp
gradle assembleDebug
```

Зібраний APK з'явиться за шляхом `app/build/outputs/apk/debug/app-debug.apk`.

## Технічні джерела

- [Документація Xiaomi HyperOS Focus Notification / Super Island](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2131)
- [D4vidDf/HyperIsland-ToolKit](https://github.com/D4vidDf/HyperIsland-ToolKit) — довідник схем `ParamCustom` та `RemoteViews` для Hyper Island
- [Picazsoo/android-momentum-4-widget](https://github.com/Picazsoo/android-momentum-4-widget) — документація команд Sennheiser GAIA v3 RFCOMM

## Відмова від відповідальності

SennHyperApp є незалежним неофіційним open-source проєктом і не пов'язаний із компаніями Sonova Consumer Hearing GmbH (Sennheiser) або Xiaomi Inc. Усі торговельні марки та назви продуктів належать їхнім правовласникам.

## Автори

- **Chijok**
- **Google Gemini 4 Neon**

## Ліцензія

Проєкт поширюється за ліцензією **Apache License, Version 2.0**. Повний текст ліцензії наведено у файлі [LICENSE](LICENSE).
