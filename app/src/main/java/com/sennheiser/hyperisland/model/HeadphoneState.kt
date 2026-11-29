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
    ANC("ANC", "Шумозаглушення (ANC)"),
    TRANSPARENCY("Проз.", "Режим прозорості"),
    OFF("Вимк", "ANC вимкнено")
}

enum class BatteryColorTheme(val prefValue: String, val label: String) {
    DYNAMIC("dynamic", "Динамічний"),
    SENNHEISER_BLUE("sennheiser_blue", "Smart Control Синій");

    companion object {
        fun fromPref(value: String?): BatteryColorTheme {
            return entries.firstOrNull { it.prefValue == value } ?: DYNAMIC
        }
    }
}

enum class BatteryDisplayMode(val prefValue: String, val shortTitle: String) {
    RING_AROUND_ICON_RIGHT_TEXT("smart_control", "Smart Control"),
    LEFT_TEXT_CLEAN_RING("left_text", "% зліва"),
    INSIDE_RING_ONLY("inside_ring", "% у кільці");

    companion object {
        fun fromPref(value: String?): BatteryDisplayMode {
            return entries.firstOrNull { it.prefValue == value } ?: RING_AROUND_ICON_RIGHT_TEXT
        }
    }
}

enum class HeadphoneModel(
    val prefValue: String,
    val displayName: String,
    val ratedHours: Float,
    @DrawableRes val imageRes: Int
) {
    ACCENTUM("accentum", "ACCENTUM", 50f, R.drawable.img_model_accentum),
    ACCENTUM_PLUS("accentum_plus", "ACCENTUM Plus", 50f, R.drawable.img_model_accentum_plus),
    MOMENTUM_4("momentum_4", "MOMENTUM 4", 60f, R.drawable.img_model_momentum4),
    MOMENTUM_5("momentum_5", "MOMENTUM 5", 65f, R.drawable.img_model_momentum5);

    companion object {
        fun fromPref(value: String?): HeadphoneModel? {
            if (value.isNullOrBlank() || value == "auto") return null
            return entries.firstOrNull { it.prefValue == value }
        }

        fun detectFromName(name: String?): HeadphoneModel {
            val lower = name?.lowercase() ?: return ACCENTUM_PLUS
            return when {
                lower.contains("momentum 5") || lower.contains("momentum5") || lower.contains("m5") -> MOMENTUM_5
                lower.contains("momentum 4") || lower.contains("momentum4") || lower.contains("momentum") -> MOMENTUM_4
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

    fun resolveBatteryHexColor(theme: BatteryColorTheme): String {
        if (theme == BatteryColorTheme.SENNHEISER_BLUE) {
            return if (batteryLevel in 0..15) "#FF3B30" else "#1D8CFF"
        }
        return when {
            batteryLevel < 0 -> "#1D8CFF"
            batteryLevel <= 20 -> "#FF3B30"
            batteryLevel <= 45 -> "#FF9F0A"
            else -> "#34C759"
        }
    }
}

object HeadphoneStateStore {
    private val _state = MutableStateFlow(HeadphoneState())
    val state: StateFlow<HeadphoneState> = _state.asStateFlow()

    fun update(newState: HeadphoneState) {
        _state.value = newState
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
            lastUpdatedMs = System.currentTimeMillis()
        )
    }
}
