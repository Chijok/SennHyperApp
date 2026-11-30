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
            version = "v1.7.0",
            kind = ReleaseKind.FEATURE,
            items = listOf(
                "Додано теми оформлення додатку: HyperOS (#007BE5), Smart Control (#009CDE) та Material You",
                "Прибрано ручний RGB-підбір — залишено 3 чисті колірні схеми острівця (Динамічний, Smart Control, HyperOS)",
                "Перероблено структуру меню на 3 вкладки: Статистика, Оформлення та Налаштування (із дозволами, Bluetooth і посиланням на GitHub)"
            )
        ),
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
                "Додано колірну схему HyperOS для індикатора батареї та оновлено акцент Smart Control на #009CDE"
            )
        ),
        ChangelogEntry(
            version = "v1.5.0",
            kind = ReleaseKind.FEATURE,
            items = listOf(
                "Додано візуальний вибір дизайну розгорнутої картки (Новий vs Старий стиль) та вкладкову навігацію"
            )
        ),
        ChangelogEntry(
            version = "v1.4.3",
            kind = ReleaseKind.FIX,
            items = listOf(
                "Виправлено схему miui.focus.param.custom за специфікацією HyperIsland-ToolKit"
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
                "Додано 4-й стиль острівця «HyperOS», новий дизайн розгорнутої картки (miui.focus.rv) та зчитування кодека A2DP"
            )
        ),
        ChangelogEntry(
            version = "v1.3.2",
            kind = ReleaseKind.FIX,
            items = listOf(
                "Виправлено GAIA v3 SET-команди Sennheiser (0x1A04, 0x1A00, 0x1A02), таймер реального підключення та згорнутий старт"
            )
        ),
        ChangelogEntry(
            version = "v1.3.1",
            kind = ReleaseKind.FIX,
            items = listOf(
                "Додано оригінальні очищені фото 4 моделей; перейменовано додаток на SennHyperApp"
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
