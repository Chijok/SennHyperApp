# SennHyperApp

[English](README.md) | **Українська**

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-12%E2%80%9317%20(API%2031%E2%80%9336%2B)-3DDC84.svg)](app/build.gradle.kts)
[![HyperOS](https://img.shields.io/badge/Xiaomi-HyperOS%202%20%2F%203%20%2F%204-007BE5.svg)](#вимоги)
[![One UI](https://img.shields.io/badge/Samsung-One%20UI%208%20%2F%209-3E91FF.svg)](#вимоги)
[![Live Updates](https://img.shields.io/badge/Android%2016%2B-Live%20Updates-6750A4.svg)](#вимоги)

**SennHyperApp** — нативний Android-додаток на Kotlin та Jetpack Compose, який автоматично відображає рівень заряду, активний Bluetooth-кодек, керування шумозаглушенням (ANC) та адаптивний системний медіаплеєр для навушників **Sennheiser** безпосередньо в **Xiaomi Hyper Island**, **Android 16/17 Live Updates** та **Samsung One UI Now Bar**.

---

## Скріншоти

| Xiaomi HyperOS | Samsung One UI | Material Expressive |
| :---: | :---: | :---: |
| ![HyperOS](docs/screenshots/hyperos-main.jpg) | ![One UI](docs/screenshots/oneui-main.jpg) | ![Material Expressive](docs/screenshots/expressive-main.jpg) |

| Hyper Island | Live Updates / Now Bar |
| :---: | :---: |
| ![Hyper Island](docs/screenshots/hyper-island.jpg) | ![Live Updates](docs/screenshots/live-updates.jpg) |

---

## Підтримувані навушники

- **Sennheiser ACCENTUM**
- **Sennheiser ACCENTUM Plus**
- **Sennheiser MOMENTUM 4**
- **Sennheiser MOMENTUM 5**

Додаток автоматично визначає модель за назвою Bluetooth-пристрою, а також дозволяє обрати модель вручну в розділі **Налаштування**.

## Можливості

- **Нативна інтеграція під кожну систему (автовибір API)**
  - **Xiaomi Hyper Island (HyperOS 2 / 3 / 4)**: системне API Focus Notifications / Super Island (`miui.focus.param`, `miui.focus.param.custom`, `miui.focus.pics`, `miui.focus.rv`) із 5 стилями міні-капсули, 2 варіантами розгорнутої картки та 4 колірними темами.
  - **Android 16 / 17 Live Updates**: нативні промоутовані сповіщення (`POST_PROMOTED_NOTIFICATIONS`, `setRequestPromotedOngoing(true)`, `setShortCriticalText`) на окремому тихому каналі `IMPORTANCE_DEFAULT` із **Компактним** (1 рядок) та **Розширеним** (`BigTextStyle`) стилями і кнопками ANC — працює на Pixel, OxygenOS 16 / ColorOS 16 Live Alerts та AOSP-прошивках.
  - **Samsung One UI 8 / 9 Now Bar**: працює поверх Android 16/17 Live Updates і містить швидкий перехід у *Параметри розробника* прямо з блоку діагностики додатку.
  - **Резервний Overlay-острівець**: опціональна капсула поверх екрана (`WindowManager`) для пристроїв без нативного острівця.
- **4 адаптивні дизайн-системи (+ Автовизначення)**
  - **Авто**: автоматично підбирає стиль для **HyperOS**, **One UI**, **Google Pixel**, **LineageOS**, **PixelOS**, **Evolution X**, **Pixel Experience** та **Infinity X**.
  - **HyperOS**: автентичні перемикачі й повзунки Xiaomi, медіаплеєр із кометним світінням та опціональний плаваючий бар **HyperOS 4** із жирними суцільними іконками й перетягуванням активної капсули 1:1.
  - **Samsung One UI 8.5 / 9**: плаваючий скляний бар навігації зі слайдом по активній капсулі, нативні перемикачі й повзунки One UI та повноекранний хвилястий медіаплеєр.
  - **Material Expressive**: акцентне тонування фону та плиток (`primaryContainer`), сегментовані групи плиток, монохромні акцентні іконки, хвилястий M3-плеєр та опціональний плавний плаваючий бар.
  - **Smart Control Plus**: чистий OLED-інтерфейс із контурними елементами та 6-шаровою анімованою акустичною хвилею плеєра.
- **Батарея, активний кодек і керування ANC**
  - Зчитує заряд через Bluetooth HFP (`ACTION_BATTERY_LEVEL_CHANGED` / `getBatteryLevel()`) із резервним читанням BLE GATT Battery Service (`0x180F` / `0x2A19`).
  - Визначає активний Bluetooth-кодек (`SBC`, `AAC`, `aptX`, `aptX LL`, `aptX HD`, `aptX Adaptive`, `aptX Lossless`, `LDAC`, `LHDC / LHDC V5`, `LC3`, `Opus`) через Android A2DP та прямий запит **Sennheiser GAIA v3 (`0x0800`)** поверх RFCOMM (без root і Shizuku).
  - Перемикає **ANC / Прозорість / Вимк.** через протокол **Sennheiser GAIA v3** RFCOMM (`a2129ff3-081b-4c45-8afe-469d9c4842ec`, vendor `0x0495`).
    > **Примітка:** Одночасно тримати RFCOMM-з'єднання GAIA може лише один додаток. Для стабільної роботи кнопок ANC закрийте офіційний Sennheiser Smart Control у фоні.
- **Адаптивний медіаплеєр і системна вібровіддача**
  - Керування відтворенням (`Play/Pause`, `Попередній`, `Наступний`, перемотування перетягуванням по таймлайну, перемикач аудіовиходу Android 14+ через `MediaRouter2`) із динамічним аналізом палітри обкладинки.
  - Вібровідгук лінійного мотора (`PRIMITIVE_LOW_TICK` / `PRIMITIVE_TICK`), синхронізований із системними налаштуваннями, та зміна порядку блоків на головному екрані.

## Перевірені пристрої

Протестовано на реальних смартфонах різних виробників:
- **Xiaomi 17T** — HyperOS 4.0.8
- **Redmi Note 14 Pro+ 5G** — HyperOS 3
- **Samsung Galaxy A26** — One UI 9 (Android 17)

## Вимоги

- **ОС:** Android 12 або новіше (`minSdk = 31`, `compileSdk = 36`, `targetSdk = 36`)
- **Дозволи:**
  - Пристрої поблизу / Bluetooth (`BLUETOOTH_CONNECT`)
  - Сповіщення (`POST_NOTIFICATIONS`) та Live Updates (`POST_PROMOTED_NOTIFICATIONS` на Android 16+)
  - Опціонально: Доступ до сповіщень (`NotificationListenerService`) для відображення назви треку, виконавця й обкладинки в плеєрі (при встановленні з APK спершу дозвольте *Обмежені налаштування* у відомостях про додаток)
  - Опціонально: вимкнення обмежень батареї для стабільної фонової роботи
  - Опціонально: показ поверх інших вікон (лише якщо використовуєте резервний overlay-острівець)
  - **Примітка для Samsung One UI 8 / 9 (Now Bar):** Samsung обмежує стандартний список *Now Bar → Актуальні сповіщення* лише схваленими партнерами. Щоб SennHyperApp з'являвся в пілюлі статус-бару та Now Bar, увімкніть **Налаштування → Параметри розробника → Додаткові налаштування → Програми → Живі сповіщення для всіх програм** (швидкий перехід є прямо в блоці **«Дозволи та діагностика»** на пристроях One UI).

## Збірка з вихідного коду

### GitHub Actions (рекомендовано)

Workflow [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) використовує Temurin JDK 17 та Gradle 8.11.1:
- Гілка `main` автоматично збирає підписаний **Release** (`SennHyperApp-release-apk`) і **Debug** (`AccentumIsland-debug-apk`) APK.
- Гілка `canary` збирає окремий **Canary** APK (`SennHyperApp-canary-apk`, суфікс пакета `.canary`), який можна встановлювати паралельно зі стабільною версією.

### Локальна збірка

```bash
git clone https://github.com/Chijok/SennHyperApp.git
cd SennHyperApp
gradle assembleDebug
```

Зібраний APK з'явиться за шляхом `app/build/outputs/apk/debug/app-debug.apk`.

## Технічні джерела

- [Документація Xiaomi HyperOS Focus Notification / Super Island](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=2131)
- [Документація Android 16 / 17 Live Updates](https://developer.android.com/develop/ui/compose/notifications/live-update)
- [D4vidDf/HyperIsland-ToolKit](https://github.com/D4vidDf/HyperIsland-ToolKit) — довідник схем `ParamCustom` та `RemoteViews` для Hyper Island
- [Picazsoo/android-momentum-4-widget](https://github.com/Picazsoo/android-momentum-4-widget) — документація команд ANC для Sennheiser GAIA v3 RFCOMM
- [agrmohit/momentum-menu](https://agrmohit.com/projects/momentum-menu/) — довідник команди `0x0800` для читання активного кодека Sennheiser GAIA v3

## Відмова від відповідальності

SennHyperApp є незалежним неофіційним open-source проєктом і не пов'язаний із компаніями Sonova Consumer Hearing GmbH (Sennheiser), Xiaomi Inc. або Samsung Electronics. Усі торговельні марки та назви продуктів належать їхнім правовласникам.

## Автори та контриб'ютори

- **Chijok** — ідея, тестування та розвиток проєкту
- **Google Gemini 4 Neon** — архітектура, протоколи та UI/UX
- **Collalaoo** — тема One UI 8.5/9 та інтеграція Android 16 Live Updates

## Ліцензія

Проєкт поширюється за ліцензією **Apache License, Version 2.0**. Повний текст ліцензії наведено у файлі [LICENSE](LICENSE).
