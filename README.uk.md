# SennHyperApp

[English](README.md) | **Українська**

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-12%E2%80%9317%20(API%2031%E2%80%9336%2B)-3DDC84.svg)](app/build.gradle.kts)
[![HyperOS](https://img.shields.io/badge/Xiaomi-HyperOS%202%20%2F%203%20%2F%204-007BE5.svg)](#вимоги)
[![One UI](https://img.shields.io/badge/Samsung-One%20UI%208%20%2F%209-3E91FF.svg)](#вимоги)
[![Live Updates](https://img.shields.io/badge/Android%2016%2B-Live%20Updates-6750A4.svg)](#вимоги)

**SennHyperApp** — нативний Android-додаток на Kotlin та Jetpack Compose, який автоматично відображає рівень заряду, активний Bluetooth-кодек, керування шумозаглушенням (ANC) та адаптивний системний медіаплеєр для повнорозмірних навушників **Sennheiser**, **soundcore Space**, **Sony XM / CH**, **JBL** та **Hoco** безпосередньо в **Xiaomi Hyper Island**, **Android 16/17 Live Updates**, **ColorOS / OxygenOS Live Alerts** та **Samsung One UI Now Bar**.

---

## Скріншоти

| Xiaomi HyperOS | Samsung One UI | Material Expressive | Smart Control Plus |
| :---: | :---: | :---: | :---: |
| ![HyperOS](docs/screenshots/hyperos-main.jpg) | ![One UI](docs/screenshots/oneui-main.jpg) | ![Material Expressive](docs/screenshots/expressive-main.jpg) | ![Smart Control Plus](docs/screenshots/smartcontrol-main.jpg) |

| Hyper Island | Live Updates / Now Bar |
| :---: | :---: |
| ![Hyper Island](docs/screenshots/hyper-island.jpg) | ![Live Updates](docs/screenshots/live-updates.jpg) |

---

## Підтримувані навушники

- **Sennheiser:** ACCENTUM, ACCENTUM Plus, MOMENTUM 4, MOMENTUM 5
- **soundcore Space:** Space One, Space One Pro, Space 2, Space 2 Pro, Space Q45
- **Sony XM / CH:** WH-1000XM3, WH-1000XM4, WH-1000XM5, WH-1000XM6, WH-CH730N, WH-CH720N, WH-CH710N, WH-CH700N, WH-CH530, WH-CH520
- **JBL Tour / Live / Tune:** Tour One M3, Tour One M2, Live 770NC, Live 670NC, Tune 780NC, Tune 770NC, Tune 730BT, Tune 720BT
- **Hoco Over-Ear:** W35 Max, W35 Air, W35, W45, W55 Plus, W55, W65

Додаток автоматично визначає модель за назвою Bluetooth-пристрою, підтримує ручний вибір із групуванням за брендами в розділі **Налаштування** та містить легкі прозорі `256×256` WebP-зображення для кожної моделі.

## Можливості

- **Нативна інтеграція під кожну систему (автовибір API)**
  - **Xiaomi Hyper Island (HyperOS 2 / 3 / 4)**: системне API Focus Notifications / Super Island (`miui.focus.param`, `miui.focus.param.custom`, `miui.focus.pics`, `miui.focus.rv`) із 5 стилями міні-капсули, 2 варіантами розгорнутої картки та 4 колірними темами.
  - **Android 16 / 17 Live Updates та Live Alerts**: нативні промоутовані сповіщення (`POST_PROMOTED_NOTIFICATIONS`, `setRequestPromotedOngoing(true)`, `setShortCriticalText`) із **5 стилями капсули** (включно з повнокольоровим 3D-фото навушників у живому кільці заряду), **Компактним** / **Розширеним** стилями та кнопками ANC + `App ↗` — працює на Pixel, **ColorOS 16 / OxygenOS 16 Live Alerts** та AOSP-прошивках.
  - **Samsung One UI 8 / 9 Now Bar**: поєднує Android 16/17 Live Updates і нативні параметри Samsung `android.ongoingActivityNoti.*`, виводячи повнокольорову іконку навушників у кільці заряду прямо в пілюлю Now Bar та статус-бар, із швидким переходом у *Параметри розробника* з блоку **«Дозволи та діагностика»**.
  - **Резервний Overlay-острівець**: опціональна капсула поверх екрана (`WindowManager`) для пристроїв без нативного острівця.
- **4 адаптивні дизайн-системи (+ Автовизначення)**
  - **Авто**: автоматично підбирає стиль для **HyperOS**, **One UI**, **Google Pixel**, **LineageOS**, **PixelOS**, **Evolution X**, **Pixel Experience** та **Infinity X**.
  - **HyperOS**: автентичні перемикачі й повзунки Xiaomi, медіаплеєр із кометним світінням та опціональний плаваючий бар **HyperOS 4** із жирними суцільними іконками й перетягуванням активної капсули 1:1.
  - **Samsung One UI 8.5 / 9**: плаваючий скляний бар навігації зі слайдом по активній капсулі, нативні перемикачі й повзунки One UI та повноекранний хвилястий медіаплеєр.
  - **Material Expressive**: акцентне тонування фону та плиток (`primaryContainer`), сегментовані групи плиток, монохромні акцентні іконки, хвилястий M3-плеєр та опціональний плавний плаваючий бар.
  - **Smart Control Plus**: чистий OLED-інтерфейс із контурними елементами та 6-шаровою анімованою акустичною хвилею плеєра.
- **Батарея, активний кодек і керування ANC**
  - Зчитує заряд через Bluetooth HFP (`ACTION_BATTERY_LEVEL_CHANGED` / `getBatteryLevel()`) із рознесеним у часі резервним читанням BLE GATT Battery Service (`0x180F` / `0x2A19`) та налаштовуваними **попередженнями про низький заряд** (крок 5% / 10% і власні пороги).
  - Визначає активний Bluetooth-кодек (`SBC`, `AAC`, `aptX`, `aptX LL`, `aptX HD`, `aptX Adaptive`, `aptX Lossless`, `LDAC`, `LHDC / LHDC V5`, `LC3`, `Opus`) через Android A2DP (`BluetoothCodecReader`) + прямий RFCOMM-запит для **Sennheiser (GAIA v3 `0x0800`)** та **Sony (MDR V1/V2 `COMMON_GET_STATUS 0x12 0x02`)** без root і Shizuku.
  - Перемикає **ANC / Прозорість / Вимк.** через нативні RFCOMM-протоколи для **Sennheiser** (GAIA v3), **soundcore** (`0x06 0x81`) та **Sony** (MDR V1/V2 `0x68 NCASM_SET_PARAM`), а також динамічно відкриває фірмовий додаток бренду (**Smart Control**, **soundcore**, **Sound Connect**, **JBL Headphones**).
    > **Примітка:** Одночасно тримати RFCOMM-з'єднання може лише один додаток. Для стабільної роботи кнопок ANC та читання кодеку закрийте офіційний фірмовий додаток навушників у фоні.
- **Адаптивний медіаплеєр і системна вібровіддача**
  - Керування відтворенням (`Play/Pause`, `Попередній`, `Наступний`, кастомні кнопки плеєра з автообрізкою іконок Spotify, обкладинки й підсвітка SoundCloud без дозволу `INTERNET`, перемотування по таймлайну та опціональне **Тематичне меню виводу аудіо** у всіх 4 стилях із реальним апаратним розмиттям фону Android 12+).
  - Вібровідгук лінійного мотора (`PRIMITIVE_LOW_TICK` / `PRIMITIVE_TICK`), синхронізований із системними налаштуваннями, перетягування блоків на головному екрані в стилі віджетів (Drag & Drop), згортувані списки в налаштуваннях та окремий перемикач **Тестового режиму** (автоматично вимикається при підключенні реальних навушників).

## Перевірені пристрої та навушники

Протестовано на реальних смартфонах різних виробників:

**Смартфони:**
- **Xiaomi 17T** — HyperOS 4.0.8
- **Redmi Note 15 Pro** — HyperOS 4.0.11
- **Xiaomi 15T** — HyperOS 3.0.304
- **Redmi Note 14 Pro+ 5G** — HyperOS 3.0.307
- **Xiaomi 15** — порт ColorOS 16
- **Samsung Galaxy A26** — One UI 9 (Android 17)

**Навушники:**
- **Sennheiser ACCENTUM Plus**
- **soundcore Space One Pro**
- **Sony WH-CH520**
- **Hoco W35 Max**

## Звіти про баги та тестування спільнотою

Підтримка решти моделей (**soundcore Space**, **Sony XM / CH**, **JBL**, **Hoco**) та робота **Live Updates / Live Alerts / Now Bar** на різних прошивках Android 16/17 реалізовані за специфікаціями протоколів, оскільки у нас немає фізичного доступу до кожного смартфона та кожної моделі навушників.

Якщо ви виявили будь-яку проблему з конкретними навушниками (заряд, кодек, перемикання ANC) або з роботою Live Updates / острівця — будь ласка, створіть звернення у [GitHub Issues](https://github.com/Chijok/SennHyperApp/issues), вказавши **модель смартфона та версію ОС**, **модель навушників** і короткий опис або скріншот.

## Вимоги

- **ОС:** Android 12 або новіше (`minSdk = 31`, `compileSdk = 36`, `targetSdk = 36`)
- **Дозволи:**
  - Пристрої поблизу / Bluetooth (`BLUETOOTH_CONNECT`)
  - Сповіщення (`POST_NOTIFICATIONS`) та Live Updates (`POST_PROMOTED_NOTIFICATIONS` на Android 16+)
  - Опціонально: Доступ до сповіщень (`NotificationListenerService`) для відображення назви треку, виконавця й обкладинки в плеєрі (при встановленні з APK спершу дозвольте *Обмежені налаштування* у відомостях про додаток)
  - Опціонально: вимкнення обмежень батареї для стабільної фонової роботи
  - Опціонально: показ поверх інших вікон (лише якщо використовуєте резервний overlay-острівець)
  - Опціонально: Зміна пристроїв виводу медіа (`MEDIA_ROUTING_CONTROL` на Android 15+) для перемикання аудіовиходу прямо у вбудованому тематичному меню (див. мінігайд нижче)

> [!IMPORTANT]
> **Важливо для Samsung One UI 8 / 9 (Now Bar):** За замовчуванням Samsung пропускає в Now Bar лише партнерські додатки, навіть якщо сповіщення вже просувається як Live Update. Щоб SennHyperApp відображався в пілюлі статус-бару та Now Bar, увімкніть **Налаштування → Параметри розробника → «Живі сповіщення для всіх програм»** (швидка кнопка переходу в Параметри розробника є прямо в **Налаштування → Дозволи та діагностика → Now Bar (Параметри розробника)**).

### Мінігайд: дозвіл перемикання аудіопристроїв (`MEDIA_ROUTING_CONTROL`) через Shizuku Next + Termux

В Android 15+ дозвіл `MEDIA_ROUTING_CONTROL` має рівень `signature|appop`, тому системний перемикач у «Відомостях про програму» заблокований (сірий). Без нього вбудоване меню все одно керує гучністю та показує пристрої, а після видачі дозволу перемикає вивід звуку напряму:

1. Встановіть і запустіть **Shizuku Next** (через *Бездротове налагодження* в Параметрах розробника).
2. У **Shizuku Next** відкрийте **Використання в термінальних додатках → Експортувати файли** (експортує `rish` і `rish_shizuku.dex`), скопіюйте їх у домашню папку Termux (`~`) та зробіть `rish` виконуваним:
   ```bash
   cp /sdcard/Download/rish /sdcard/Download/rish_shizuku.dex ~/
   chmod +x ~/rish
   ```
3. Видайте дозвіл у Termux:
   ```bash
   ./rish -c "appops set com.sennheiser.hyperisland MEDIA_ROUTING_CONTROL allow"
   ```
   *(Для **Canary**-версії вкажіть `com.sennheiser.hyperisland.canary`. Ту саму команду `appops set ...` можна виконати і з ПК через `adb shell`.)*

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
- [Oppzippy/OpenSCQ30](https://github.com/Oppzippy/OpenSCQ30) та [QuickBuds](https://github.com/spizganed/QuickBuds/blob/main/docs/SOUNDCORE-PROTOCOL.md) — довідник RFCOMM-протоколу soundcore
- [marconvcm/sony-device-center](https://github.com/marconvcm/sony-device-center) та [PairFree](https://github.com/Omega-Destroyer/PairFree) — довідник протоколу Sony MDR V1/V2

## Відмова від відповідальності

SennHyperApp є незалежним неофіційним open-source проєктом і не пов'язаний із компаніями Sonova Consumer Hearing GmbH (Sennheiser), Anker Innovations (soundcore), Sony Corporation, Harman International (JBL), Hoco Technology, Xiaomi Inc. або Samsung Electronics. Усі торговельні марки та назви продуктів належать їхнім правовласникам.

## Автори та контриб'ютори

- **Chijok** — ідея, тестування та розвиток проєкту
- **Google Gemini 4 Neon** — архітектура, протоколи та UI/UX
- **Collalaoo** — тема One UI 8.5/9 та інтеграція Android 16 Live Updates

## Ліцензія

Проєкт поширюється за ліцензією **Apache License, Version 2.0**. Повний текст ліцензії наведено у файлі [LICENSE](LICENSE).
