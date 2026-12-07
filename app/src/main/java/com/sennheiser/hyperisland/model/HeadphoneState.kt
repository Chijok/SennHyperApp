package com.sennheiser.hyperisland.model

import androidx.annotation.DrawableRes
import com.sennheiser.hyperisland.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

enum class BatterySource(val label: String) {
    HFP("Bluetooth HFP"),
    BLE_GATT("BLE Battery Service"),
    SIMULATED("Тестовий режим"),
    UNKNOWN("Невідомо")
}

enum class AncMode(val shortLabel: String, val fullLabel: String) {
    ANC("ANC", "Шумопоглинання"),
    TRANSPARENCY("Проз.", "Режим прозорості"),
    OFF("Вимк", "ANC вимкнено")
}

/** Theme of the SennHyperApp interface itself. */
enum class AppUiTheme(val prefValue: String, val label: String, val subtitle: String) {
    AUTO("auto", "Авто", "HyperOS, One UI або Material Expressive"),
    HYPER_OS("hyper_os", "HyperOS", "Чорний фон · Синій Xiaomi"),
    ONE_UI("one_ui", "One UI 8.5/9", "Samsung Glass UI · Плаваючі панелі"),
    SMART_CONTROL("smart_control", "Smart Control", "OLED-чорний · Синій Sennheiser"),
    MATERIAL_YOU("material_you", "Material Expressive", "Динамічна палітра M3 Expressive");

    companion object {
        fun fromPref(value: String?): AppUiTheme {
            return entries.firstOrNull { it.prefValue == value } ?: AUTO
        }
    }
}

/** Color style for the battery indicator on Hyper Island. */
enum class BatteryColorTheme(val prefValue: String, val label: String) {
    DYNAMIC("dynamic", "Динамічний"),
    SENNHEISER_BLUE("sennheiser_blue", "Smart Control"),
    HYPER_OS("hyper_os", "HyperOS"),
    ONE_UI("one_ui", "One UI");

    companion object {
        fun fromPref(value: String?): BatteryColorTheme {
            return entries.firstOrNull { it.prefValue == value } ?: DYNAMIC
        }
    }
}

enum class BatteryDisplayMode(val prefValue: String, val shortTitle: String) {
    HYPER_OS_BATTERY("hyperos_battery", "HyperOS"),
    ONE_UI_BATTERY("oneui_battery", "One UI"),
    RING_AROUND_ICON_RIGHT_TEXT("smart_control", "Smart Control"),
    LEFT_TEXT_CLEAN_RING("left_text", "% зліва"),
    INSIDE_RING_ONLY("inside_ring", "% у кільці");

    companion object {
        fun fromPref(value: String?): BatteryDisplayMode {
            return entries.firstOrNull { it.prefValue == value } ?: RING_AROUND_ICON_RIGHT_TEXT
        }
    }
}

enum class HeadphoneBrand(
    val displayName: String,
    val groupTitle: String,
    val companionAppName: String,
    val companionPackages: List<String>
) {
    SENNHEISER(
        displayName = "Sennheiser",
        groupTitle = "Sennheiser",
        companionAppName = "Smart Control",
        companionPackages = listOf("com.sonova.chb.control", "com.sennheiser.control")
    ),
    SOUNDCORE(
        displayName = "soundcore",
        groupTitle = "soundcore Space",
        companionAppName = "soundcore",
        companionPackages = listOf("com.oceanwing.soundcore")
    ),
    SONY(
        displayName = "Sony",
        groupTitle = "Sony XM / CH",
        companionAppName = "Sound Connect",
        companionPackages = listOf("com.sony.songpal.mdr")
    )
}

enum class HeadphoneModel(
    val prefValue: String,
    val brand: HeadphoneBrand,
    val displayName: String,
    val ratedHours: Float,
    val defaultPreviewCodec: String,
    @DrawableRes val imageRes: Int,
    val supportsAnc: Boolean = true,
    val usesSonyMdrV1: Boolean = false
) {
    // Sennheiser
    ACCENTUM("accentum", HeadphoneBrand.SENNHEISER, "ACCENTUM", 50f, "aptX HD", R.drawable.img_model_accentum),
    ACCENTUM_PLUS("accentum_plus", HeadphoneBrand.SENNHEISER, "ACCENTUM Plus", 50f, "aptX Adaptive", R.drawable.img_model_accentum_plus),
    MOMENTUM_4("momentum_4", HeadphoneBrand.SENNHEISER, "MOMENTUM 4", 60f, "aptX Adaptive", R.drawable.img_model_momentum4),
    MOMENTUM_5("momentum_5", HeadphoneBrand.SENNHEISER, "MOMENTUM 5", 65f, "aptX Lossless", R.drawable.img_model_momentum5),

    // Anker soundcore Space series (temporary placeholder artwork until custom PNGs are added)
    SOUNDCORE_SPACE_ONE("space_one", HeadphoneBrand.SOUNDCORE, "Space One", 40f, "LDAC", R.drawable.img_model_accentum_plus),
    SOUNDCORE_SPACE_ONE_PRO("space_one_pro", HeadphoneBrand.SOUNDCORE, "Space One Pro", 40f, "LDAC", R.drawable.img_model_accentum_plus),
    SOUNDCORE_SPACE_2("space_2", HeadphoneBrand.SOUNDCORE, "Space 2", 50f, "LDAC", R.drawable.img_model_accentum_plus),
    SOUNDCORE_SPACE_Q45("space_q45", HeadphoneBrand.SOUNDCORE, "Space Q45", 50f, "LDAC", R.drawable.img_model_accentum_plus),
    SOUNDCORE_SPACE_A40("space_a40", HeadphoneBrand.SOUNDCORE, "Space A40", 10f, "LDAC", R.drawable.img_model_accentum_plus),

    // Sony 1000XM series
    SONY_WH_1000XM3("wh_1000xm3", HeadphoneBrand.SONY, "WH-1000XM3", 30f, "LDAC", R.drawable.img_model_momentum4, usesSonyMdrV1 = true),
    SONY_WH_1000XM4("wh_1000xm4", HeadphoneBrand.SONY, "WH-1000XM4", 30f, "LDAC", R.drawable.img_model_momentum4),
    SONY_WH_1000XM5("wh_1000xm5", HeadphoneBrand.SONY, "WH-1000XM5", 30f, "LDAC", R.drawable.img_model_momentum4),
    SONY_WH_1000XM6("wh_1000xm6", HeadphoneBrand.SONY, "WH-1000XM6", 30f, "LDAC", R.drawable.img_model_momentum4),
    SONY_WF_1000XM4("wf_1000xm4", HeadphoneBrand.SONY, "WF-1000XM4", 8f, "LDAC", R.drawable.img_model_momentum4),
    SONY_WF_1000XM5("wf_1000xm5", HeadphoneBrand.SONY, "WF-1000XM5", 8f, "LDAC", R.drawable.img_model_momentum4),

    // Sony CH series
    SONY_WH_CH730N("wh_ch730n", HeadphoneBrand.SONY, "WH-CH730N", 50f, "AAC", R.drawable.img_model_momentum4),
    SONY_WH_CH720N("wh_ch720n", HeadphoneBrand.SONY, "WH-CH720N", 35f, "AAC", R.drawable.img_model_momentum4),
    SONY_WH_CH710N("wh_ch710n", HeadphoneBrand.SONY, "WH-CH710N", 35f, "AAC", R.drawable.img_model_momentum4, usesSonyMdrV1 = true),
    SONY_WH_CH700N("wh_ch700n", HeadphoneBrand.SONY, "WH-CH700N", 35f, "aptX HD", R.drawable.img_model_momentum4, usesSonyMdrV1 = true),
    SONY_WH_CH530("wh_ch530", HeadphoneBrand.SONY, "WH-CH530", 55f, "AAC", R.drawable.img_model_momentum4, supportsAnc = false),
    SONY_WH_CH520("wh_ch520", HeadphoneBrand.SONY, "WH-CH520", 50f, "AAC", R.drawable.img_model_momentum4, supportsAnc = false);

    fun fullTitle(rawDeviceName: String? = null): String {
        val base = rawDeviceName?.takeIf { it.isNotBlank() } ?: displayName
        return if (base.contains(brand.displayName, ignoreCase = true)) {
            base
        } else {
            "${brand.displayName} $base"
        }
    }

    companion object {
        fun fromPref(value: String?): HeadphoneModel? {
            if (value.isNullOrBlank() || value == "auto") return null
            return entries.firstOrNull { it.prefValue == value }
        }

        fun detectFromName(name: String?): HeadphoneModel {
            val lower = name?.lowercase()?.trim() ?: return ACCENTUM_PLUS
            val compact = lower.replace(Regex("[\\s_-]+"), "")
            return when {
                // Soundcore Space series
                compact.contains("spaceonepro") || compact.contains("a3062") -> SOUNDCORE_SPACE_ONE_PRO
                compact.contains("spaceone") || compact.contains("a3035") -> SOUNDCORE_SPACE_ONE
                compact.contains("space2") || compact.contains("spacetwo") || compact.contains("d1402") -> SOUNDCORE_SPACE_2
                compact.contains("spaceq45") || compact.contains("q45") || compact.contains("a3040") -> SOUNDCORE_SPACE_Q45
                compact.contains("spacea40") || compact.contains("a40") || compact.contains("a3936") -> SOUNDCORE_SPACE_A40

                // Sony XM series
                compact.contains("wh1000xm6") || compact.contains("1000xm6") -> SONY_WH_1000XM6
                compact.contains("wh1000xm5") -> SONY_WH_1000XM5
                compact.contains("wh1000xm4") -> SONY_WH_1000XM4
                compact.contains("wh1000xm3") || compact.contains("1000xm3") -> SONY_WH_1000XM3
                compact.contains("wf1000xm5") -> SONY_WF_1000XM5
                compact.contains("wf1000xm4") -> SONY_WF_1000XM4
                compact.contains("1000xm5") -> SONY_WH_1000XM5
                compact.contains("1000xm4") -> SONY_WH_1000XM4

                // Sony CH series
                compact.contains("ch730n") || compact.contains("ch730") -> SONY_WH_CH730N
                compact.contains("ch720n") || compact.contains("ch720") -> SONY_WH_CH720N
                compact.contains("ch710n") || compact.contains("ch710") -> SONY_WH_CH710N
                compact.contains("ch700n") || compact.contains("ch700") -> SONY_WH_CH700N
                compact.contains("ch530") -> SONY_WH_CH530
                compact.contains("ch520") -> SONY_WH_CH520

                // Sennheiser
                lower.contains("momentum 5") || compact.contains("momentum5") -> MOMENTUM_5
                lower.contains("momentum 4") || compact.contains("momentum4") || lower.contains("momentum") -> MOMENTUM_4
                lower.contains("accentum plus") || lower.contains("accentum+") -> ACCENTUM_PLUS
                lower.contains("accentum") -> ACCENTUM
                else -> ACCENTUM_PLUS
            }
        }
    }
}

data class HeadphoneState(
    val isConnected: Boolean = false,
    val isTestMode: Boolean = false,
    val deviceName: String = "ACCENTUM Plus",
    val deviceAddress: String = "",
    val model: HeadphoneModel = HeadphoneModel.ACCENTUM_PLUS,
    val batteryLevel: Int = -1,
    val codecName: String = "",
    val codecStatusNote: String = "",
    val ancMode: AncMode = AncMode.ANC,
    val lastAncStatus: String = "",
    val source: BatterySource = BatterySource.UNKNOWN,
    val lastUpdatedMs: Long = 0L
) {
    val estimatedHoursLeft: Int
        get() = if (batteryLevel in 0..100) {
            ((batteryLevel / 100f) * model.ratedHours)
                .roundToInt()
                .coerceAtLeast(if (batteryLevel > 0) 1 else 0)
        } else {
            0
        }
}

object HeadphoneStateStore {
    private val _state = MutableStateFlow(HeadphoneState())
    val state: StateFlow<HeadphoneState> = _state.asStateFlow()

    fun update(newState: HeadphoneState) {
        _state.value = newState
    }

    fun updateCodec(codec: String, note: String = "") {
        val current = _state.value
        _state.value = current.copy(
            codecName = if (codec.isNotBlank()) codec else current.codecName,
            codecStatusNote = if (codec.isNotBlank()) "" else note.ifBlank { current.codecStatusNote }
        )
    }

    fun updateAncMode(mode: AncMode, statusText: String = "") {
        _state.value = _state.value.copy(
            ancMode = mode,
            lastAncStatus = statusText,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    fun updateAncStatus(statusText: String) {
        _state.value = _state.value.copy(lastAncStatus = statusText)
    }

    fun markDisconnected() {
        val current = _state.value
        _state.value = current.copy(
            isConnected = false,
            isTestMode = false,
            codecName = "",
            codecStatusNote = "",
            lastUpdatedMs = System.currentTimeMillis()
        )
    }
}
