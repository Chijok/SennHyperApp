package com.sennheiser.hyperisland.model

enum class ReleaseKind(val badge: String) {
    FEATURE("ФІЧА"),
    FIX("ФІКС"),
    RELEASE("РЕЛІЗ")
}

data class ChangelogEntry(
    val version: String,
    val kind: ReleaseKind,
    val items: List<String>
)

object ChangelogRepository {
    val entries: List<ChangelogEntry> = listOf(
        ChangelogEntry(
            version = "v1.6.1",
            kind = ReleaseKind.FIX,
            items = listOf(
                "Виправлено помилку компіляції в MainActivity.kt (Color.WHITE → Color.White)"
            )
        ),
        ChangelogEntry(
            version = "v1.6.0",
            kind = ReleaseKind.FEATURE,
            items = listOf(
                "Додано колірну схему HyperOS (білий індикатор #FFFFFF із темними цифрами як у системній батареї Xiaomi)",
                "Оновлено фірмовий колір Smart Control у дизайні додатку та острівця на #009CDE",
                "Виправлено контраст тексту на кнопках (onPrimary / actionTitleColor) для світлих і білих акцентів"
            )
        ),
        ChangelogEntry(
            version = "v1.5.0",
            kind = ReleaseKind.FEATURE,
            items = listOf(
                "Додано точні налаштування кольору: Material You (системний акцент шпалер) та RGB-палітра з повзунками, HEX і пресетами",
                "Додано візуальний вибір дизайну розгорнутої картки (Новий vs Старий стиль) із живим міні-прев'ю",
                "Чітко розділено інтерфейс на 3 вкладки: Статистика, Налаштування та Оновлення"
            )
        ),
        ChangelogEntry(
            version = "v1.4.3",
            kind = ReleaseKind.FIX,
            items = listOf(
                "Виправлено схему miui.focus.param.custom за специфікацією HyperIsland-ToolKit (плоский JSON без param_v2, reopen=Boolean, miui.focus.ticker)",
                "Розділено кастомний і стандартний режими (двокрокова збірка miui.focus.param)"
            )
        ),
        ChangelogEntry(
            version = "v1.4.1",
            kind = ReleaseKind.FIX,
            items = listOf(
                "Перекомпоновано розгорнуту картку в компактний 2-рядковий формат (~142 dp) під ліміт висоти HyperOS"
            )
        ),
        ChangelogEntry(
            version = "v1.4.0",
            kind = ReleaseKind.FEATURE,
            items = listOf(
                "Додано 4-й стиль острівця «HyperOS» (кольорова горизонтальна батарейка справа)",
                "Додано новий дизайн розгорнутої картки (miui.focus.rv) з бейджем кодека та кнопкою Smart Control",
                "Додано зчитування активного Bluetooth A2DP кодека"
            )
        ),
        ChangelogEntry(
            version = "v1.3.2",
            kind = ReleaseKind.FIX,
            items = listOf(
                "Виправлено GAIA v3 SET-команди Sennheiser (0x1A04, 0x1A00, 0x1A02) з вимкненням Adaptive",
                "Виправлено таймер автоприховування на реальному підключенні та згорнутий старт острівця"
            )
        ),
        ChangelogEntry(
            version = "v1.3.1",
            kind = ReleaseKind.FIX,
            items = listOf(
                "Додано оригінальні очищені фото 4 моделей навушників без фону та водяних знаків",
                "Перейменовано додаток на SennHyperApp"
            )
        ),
        ChangelogEntry(
            version = "v1.3.0",
            kind = ReleaseKind.FEATURE,
            items = listOf(
                "Додано синю тему Smart Control та візуальні міні-капсули вибору стилю",
                "Переведено контролер ANC на Sennheiser GAIA v3 RFCOMM UUID"
            )
        ),
        ChangelogEntry(
            version = "v1.2.0",
            kind = ReleaseKind.FEATURE,
            items = listOf(
                "Додано стиль Smart Control (кільце навколо фото + % справа) та шаблон chatInfo + actions"
            )
        ),
        ChangelogEntry(
            version = "v1.1.0",
            kind = ReleaseKind.FEATURE,
            items = listOf(
                "Додано підтримку ACCENTUM, ACCENTUM Plus, MOMENTUM 4 і MOMENTUM 5 та кнопки ANC"
            )
        ),
        ChangelogEntry(
            version = "v1.0.0",
            kind = ReleaseKind.RELEASE,
            items = listOf(
                "Базовий моніторинг заряду Bluetooth HFP + BLE GATT та інтеграція з Xiaomi Hyper Island"
            )
        )
    )
}
