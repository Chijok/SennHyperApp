package com.sennheiser.hyperisland.model

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.sennheiser.hyperisland.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

enum class BatterySource(val label: String, @StringRes val labelRes: Int? = null) {
    HFP("Bluetooth HFP"),
    BLE_GATT("BLE Battery Service"),
    FAST_PAIR("Google Fast Pair"),
    XIAOMI_BLE("Xiaomi BLE"),
    SYSTEM_METADATA("Android Metadata"),
    SONY_MDR("Sony MDR"),
    SENNHEISER_GAIA("Sennheiser GAIA"),
    SIMULATED("Test mode", R.string.status_test_mode),
    UNKNOWN("Unknown", R.string.status_unknown);

    fun label(context: Context): String = labelRes?.let { context.getString(it) } ?: label
}

enum class AncMode(
    val shortLabel: String,
    val fullLabel: String,
    @StringRes val shortLabelRes: Int,
    @StringRes val fullLabelRes: Int
) {
    ANC("ANC", "Noise Cancellation", R.string.anc_short, R.string.anc_full),
    TRANSPARENCY("Transp.", "Transparency Mode", R.string.trans_short, R.string.trans_full),
    OFF("Off", "ANC Off", R.string.off_short, R.string.off_full);

    fun shortLabel(context: Context): String = context.getString(shortLabelRes)
    fun fullLabel(context: Context): String = context.getString(fullLabelRes)
}

enum class SennheiserNoiseMode(val label: String, @StringRes val labelRes: Int) {
    ADAPTIVE("Adapt.", R.string.senn_adaptive_short),
    CUSTOM("Custom", R.string.senn_custom_short),
    OFF("Off", R.string.off_word);

    fun label(context: Context): String = context.getString(labelRes)
}

/** Theme of the SennHyperApp interface itself. */
enum class AppUiTheme(
    val prefValue: String,
    val label: String,
    val subtitle: String,
    @StringRes val labelRes: Int? = null,
    @StringRes val subtitleRes: Int
) {
    AUTO("auto", "Auto", "HyperOS, One UI or Material Expressive", R.string.theme_auto_label, R.string.theme_auto_desc),
    HYPER_OS("hyper_os", "HyperOS", "Pure black · Xiaomi Blue", null, R.string.theme_hyperos_desc),
    ONE_UI("one_ui", "One UI 8.5/9", "Samsung Glass UI · Floating panels", null, R.string.theme_oneui_desc),
    SMART_CONTROL("smart_control", "Smart Control", "OLED black · Sennheiser Blue", null, R.string.theme_scp_desc),
    MATERIAL_YOU("material_you", "Material Expressive", "Dynamic M3 Expressive palette", null, R.string.theme_m3e_desc);

    fun label(context: Context): String = labelRes?.let { context.getString(it) } ?: label
    fun subtitle(context: Context): String = context.getString(subtitleRes)

    companion object {
        fun fromPref(value: String?): AppUiTheme {
            return entries.firstOrNull { it.prefValue == value } ?: AUTO
        }
    }
}

/** Color style for the battery indicator on Hyper Island. */
enum class BatteryColorTheme(
    val prefValue: String,
    val label: String,
    @StringRes val labelRes: Int? = null
) {
    DYNAMIC("dynamic", "Dynamic", R.string.color_dynamic),
    SENNHEISER_BLUE("sennheiser_blue", "Smart Control"),
    HYPER_OS("hyper_os", "HyperOS"),
    ONE_UI("one_ui", "One UI");

    fun label(context: Context): String = labelRes?.let { context.getString(it) } ?: label

    companion object {
        fun fromPref(value: String?): BatteryColorTheme {
            return entries.firstOrNull { it.prefValue == value } ?: DYNAMIC
        }
    }
}

enum class BatteryDisplayMode(
    val prefValue: String,
    val shortTitle: String,
    @StringRes val shortTitleRes: Int? = null
) {
    HYPER_OS_BATTERY("hyperos_battery", "HyperOS"),
    ONE_UI_BATTERY("oneui_battery", "One UI"),
    RING_AROUND_ICON_RIGHT_TEXT("smart_control", "Smart Control"),
    LEFT_TEXT_CLEAN_RING("left_text", "% on left", R.string.display_left_text),
    INSIDE_RING_ONLY("inside_ring", "% in ring", R.string.display_inside_ring);

    fun shortTitle(context: Context): String = shortTitleRes?.let { context.getString(it) } ?: shortTitle

    companion object {
        fun fromPref(value: String?): BatteryDisplayMode {
            return entries.firstOrNull { it.prefValue == value } ?: RING_AROUND_ICON_RIGHT_TEXT
        }
    }
}

enum class AodDisplayStyle(
    val prefValue: String,
    @StringRes val labelRes: Int
) {
    BATTERY_ONLY("battery_only", R.string.aod_style_battery_only),
    BATTERY_AND_ANC("battery_anc", R.string.aod_style_battery_anc),
    BATTERY_AND_TIME("battery_time", R.string.aod_style_battery_time),
    BATTERY_AND_CODEC("battery_codec", R.string.aod_style_battery_codec),
    MODEL_AND_BATTERY("model_battery", R.string.aod_style_model_battery);

    fun label(context: Context): String = context.getString(labelRes)

    fun formatTitle(context: Context, state: HeadphoneState, batteryText: String): String {
        if (!state.isConnected) return context.getString(R.string.status_disconnected)
        val effectiveBatteryText = if (state.hasTwsSplitBattery) {
            buildList {
                if (state.leftBattery in 0..100) {
                    add("L ${state.leftBattery}%${if (state.leftCharging) "⚡" else ""}")
                }
                if (state.rightBattery in 0..100) {
                    add("R ${state.rightBattery}%${if (state.rightCharging) "⚡" else ""}")
                }
            }.takeIf { it.isNotEmpty() }?.joinToString(" · ") ?: batteryText
        } else {
            batteryText
        }
        return when (this) {
            BATTERY_ONLY -> effectiveBatteryText
            BATTERY_AND_ANC -> if (state.model.supportsAnc) {
                "$effectiveBatteryText · ${state.ancDisplayShortLabel(context)}"
            } else {
                effectiveBatteryText
            }
            BATTERY_AND_TIME -> if (state.batteryLevel in 0..100) {
                "$effectiveBatteryText · ${context.getString(R.string.hours_approx_short_fmt, state.estimatedHoursLeft)}"
            } else {
                effectiveBatteryText
            }
            BATTERY_AND_CODEC -> if (state.effectiveCodecLabel.isNotBlank()) {
                "$effectiveBatteryText · ${state.effectiveCodecLabel}"
            } else {
                effectiveBatteryText
            }
            MODEL_AND_BATTERY -> "${state.deviceName} · $effectiveBatteryText"
        }
    }

    fun formatPreview(
        context: Context,
        model: HeadphoneModel,
        batteryLevel: Int,
        ancMode: AncMode,
        codecName: String
    ): String {
        val batteryText = if (model.isTws) {
            val leftPct = (batteryLevel + 4).coerceIn(1, 100)
            val rightPct = (batteryLevel - 2).coerceIn(1, 100)
            "L $leftPct% · R $rightPct%"
        } else {
            "$batteryLevel%"
        }
        val estHours = ((batteryLevel / 100f) * model.ratedHours).roundToInt().coerceAtLeast(1)
        val ancShort = ancMode.shortLabel(context)
        return when (this) {
            BATTERY_ONLY -> batteryText
            BATTERY_AND_ANC -> if (model.supportsAnc) "$batteryText · $ancShort" else batteryText
            BATTERY_AND_TIME -> "$batteryText · ${context.getString(R.string.hours_approx_short_fmt, estHours)}"
            BATTERY_AND_CODEC -> if (codecName.isNotBlank()) "$batteryText · $codecName" else batteryText
            MODEL_AND_BATTERY -> "${model.displayName} · $batteryText"
        }
    }

    companion object {
        fun fromPref(value: String?): AodDisplayStyle {
            return entries.firstOrNull { it.prefValue == value } ?: BATTERY_AND_ANC
        }
    }
}

enum class HeadphoneFormFactor {
    OVER_EAR,
    TWS
}

enum class LiveCardStyle(val prefValue: String) {
    EXPANDED("expanded"),
    COMPACT("compact"),
    PROGRESS("progress"),
    METRICS("metrics");

    companion object {
        fun fromPref(value: String?, fallbackExpanded: Boolean = true): LiveCardStyle {
            return entries.firstOrNull { it.prefValue == value }
                ?: if (fallbackExpanded) EXPANDED else COMPACT
        }
    }
}

enum class TwsIslandLayoutMode(
    val prefValue: String,
    @StringRes val labelRes: Int
) {
    SPLIT_BUDS("split_buds", R.string.tws_layout_split),
    COMPACT_SINGLE("compact_single", R.string.tws_layout_compact);

    fun label(context: Context): String = context.getString(labelRes)

    companion object {
        fun fromPref(value: String?): TwsIslandLayoutMode {
            return entries.firstOrNull { it.prefValue == value } ?: SPLIT_BUDS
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
        groupTitle = "soundcore Space / Liberty",
        companionAppName = "soundcore",
        companionPackages = listOf("com.oceanwing.soundcore")
    ),
    SONY(
        displayName = "Sony",
        groupTitle = "Sony XM / CH",
        companionAppName = "Sound Connect",
        companionPackages = listOf("com.sony.songpal.mdr")
    ),
    JBL(
        displayName = "JBL",
        groupTitle = "JBL Tour / Live / Tune",
        companionAppName = "JBL Headphones",
        companionPackages = listOf("jbl.stc.com")
    ),
    HOCO(
        displayName = "Hoco",
        groupTitle = "Hoco Over-Ear",
        companionAppName = "",
        companionPackages = emptyList()
    ),
    XIAOMI(
        displayName = "Xiaomi",
        groupTitle = "Xiaomi / Redmi Buds",
        companionAppName = "Xiaomi Earbuds",
        companionPackages = listOf("com.mi.earphone")
    ),
    GENERIC(
        displayName = "",
        groupTitle = "Universal",
        companionAppName = "",
        companionPackages = emptyList()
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
    val usesSonyMdrV1: Boolean = false,
    val lowBatteryStep10Default: Boolean = false,
    val formFactor: HeadphoneFormFactor = HeadphoneFormFactor.OVER_EAR,
    @DrawableRes val leftBudImageRes: Int = 0,
    @DrawableRes val rightBudImageRes: Int = 0,
    @DrawableRes val caseImageRes: Int = 0
) {
    // Sennheiser
    ACCENTUM("accentum", HeadphoneBrand.SENNHEISER, "ACCENTUM", 50f, "aptX HD", R.drawable.img_model_accentum),
    ACCENTUM_PLUS("accentum_plus", HeadphoneBrand.SENNHEISER, "ACCENTUM Plus", 50f, "aptX Adaptive", R.drawable.img_model_accentum_plus, lowBatteryStep10Default = true),
    MOMENTUM_4("momentum_4", HeadphoneBrand.SENNHEISER, "MOMENTUM 4", 60f, "aptX Adaptive", R.drawable.img_model_momentum4),
    MOMENTUM_5("momentum_5", HeadphoneBrand.SENNHEISER, "MOMENTUM 5", 65f, "aptX Lossless", R.drawable.img_model_momentum5),

    // Anker soundcore Space series (over-ear)
    SOUNDCORE_SPACE_ONE("space_one", HeadphoneBrand.SOUNDCORE, "Space One", 40f, "LDAC", R.drawable.img_model_space_one),
    SOUNDCORE_SPACE_ONE_PRO("space_one_pro", HeadphoneBrand.SOUNDCORE, "Space One Pro", 40f, "LDAC", R.drawable.img_model_space_one_pro),
    SOUNDCORE_SPACE_2("space_2", HeadphoneBrand.SOUNDCORE, "Space 2", 50f, "LDAC", R.drawable.img_model_space_2),
    SOUNDCORE_SPACE_2_PRO("space_2_pro", HeadphoneBrand.SOUNDCORE, "Space 2 Pro", 50f, "LDAC", R.drawable.img_model_space_2_pro),
    SOUNDCORE_SPACE_Q45("space_q45", HeadphoneBrand.SOUNDCORE, "Space Q45", 50f, "LDAC", R.drawable.img_model_space_q45),
    SOUNDCORE_LIBERTY_4_NC("liberty_4_nc", HeadphoneBrand.SOUNDCORE, "Liberty 4 NC", 10f, "LDAC", R.drawable.img_model_liberty_4_nc, formFactor = HeadphoneFormFactor.TWS),
    SOUNDCORE_LIBERTY_4_PRO("liberty_4_pro", HeadphoneBrand.SOUNDCORE, "Liberty 4 Pro", 10f, "LDAC", R.drawable.img_model_liberty_4_pro, formFactor = HeadphoneFormFactor.TWS),
    SOUNDCORE_LIBERTY_4("liberty_4", HeadphoneBrand.SOUNDCORE, "Liberty 4", 9f, "LDAC", R.drawable.img_model_liberty_4, formFactor = HeadphoneFormFactor.TWS),
    SOUNDCORE_SPACE_A40("space_a40", HeadphoneBrand.SOUNDCORE, "Space A40", 10f, "LDAC", R.drawable.img_model_space_a40, formFactor = HeadphoneFormFactor.TWS, leftBudImageRes = R.drawable.img_bud_left_space_a40, rightBudImageRes = R.drawable.img_bud_right_space_a40, caseImageRes = R.drawable.img_case_space_a40),
    SOUNDCORE_P40I("soundcore_p40i", HeadphoneBrand.SOUNDCORE, "P40i", 12f, "AAC", R.drawable.img_model_soundcore_p40i, formFactor = HeadphoneFormFactor.TWS, leftBudImageRes = R.drawable.img_bud_left_soundcore_p40i, rightBudImageRes = R.drawable.img_bud_right_soundcore_p40i, caseImageRes = R.drawable.img_case_soundcore_p40i),

    // Sony 1000XM series (over-ear)
    SONY_WH_1000XM3("wh_1000xm3", HeadphoneBrand.SONY, "WH-1000XM3", 30f, "LDAC", R.drawable.img_model_wh_1000xm3, usesSonyMdrV1 = true),
    SONY_WH_1000XM4("wh_1000xm4", HeadphoneBrand.SONY, "WH-1000XM4", 30f, "LDAC", R.drawable.img_model_wh_1000xm4),
    SONY_WH_1000XM5("wh_1000xm5", HeadphoneBrand.SONY, "WH-1000XM5", 30f, "LDAC", R.drawable.img_model_wh_1000xm5),
    SONY_WH_1000XM6("wh_1000xm6", HeadphoneBrand.SONY, "WH-1000XM6", 30f, "LDAC", R.drawable.img_model_wh_1000xm6),

    // Sony CH series (over-ear / on-ear)
    SONY_WH_CH730N("wh_ch730n", HeadphoneBrand.SONY, "WH-CH730N", 50f, "AAC", R.drawable.img_model_wh_ch730n),
    SONY_WH_CH720N("wh_ch720n", HeadphoneBrand.SONY, "WH-CH720N", 35f, "AAC", R.drawable.img_model_wh_ch720n),
    SONY_WH_CH710N("wh_ch710n", HeadphoneBrand.SONY, "WH-CH710N", 35f, "AAC", R.drawable.img_model_wh_ch710n, usesSonyMdrV1 = true),
    SONY_WH_CH700N("wh_ch700n", HeadphoneBrand.SONY, "WH-CH700N", 35f, "aptX HD", R.drawable.img_model_wh_ch700n, usesSonyMdrV1 = true),
    SONY_WH_CH530("wh_ch530", HeadphoneBrand.SONY, "WH-CH530", 55f, "AAC", R.drawable.img_model_wh_ch530, supportsAnc = false),
    SONY_WH_CH520("wh_ch520", HeadphoneBrand.SONY, "WH-CH520", 50f, "AAC", R.drawable.img_model_wh_ch520, supportsAnc = false),

    // JBL popular over-ear / on-ear models
    JBL_TOUR_ONE_M3("jbl_tour_one_m3", HeadphoneBrand.JBL, "Tour One M3", 40f, "LDAC", R.drawable.img_model_jbl_tour_one_m3),
    JBL_TOUR_ONE_M2("jbl_tour_one_m2", HeadphoneBrand.JBL, "Tour One M2", 30f, "AAC", R.drawable.img_model_jbl_tour_one_m2),
    JBL_LIVE_770NC("jbl_live_770nc", HeadphoneBrand.JBL, "Live 770NC", 50f, "AAC", R.drawable.img_model_jbl_live_770nc),
    JBL_LIVE_670NC("jbl_live_670nc", HeadphoneBrand.JBL, "Live 670NC", 50f, "AAC", R.drawable.img_model_jbl_live_670nc),
    JBL_TUNE_780NC("jbl_tune_780nc", HeadphoneBrand.JBL, "Tune 780NC", 50f, "AAC", R.drawable.img_model_jbl_tune_770nc),
    JBL_TUNE_770NC("jbl_tune_770nc", HeadphoneBrand.JBL, "Tune 770NC", 44f, "AAC", R.drawable.img_model_jbl_tune_770nc),
    JBL_TUNE_730BT("jbl_tune_730bt", HeadphoneBrand.JBL, "Tune 730BT", 76f, "AAC", R.drawable.img_model_jbl_tune_720bt, supportsAnc = false),
    JBL_TUNE_720BT("jbl_tune_720bt", HeadphoneBrand.JBL, "Tune 720BT", 76f, "AAC", R.drawable.img_model_jbl_tune_720bt, supportsAnc = false),

    // Hoco over-ear models (HFP 10%-step battery, hardware-only ANC)
    HOCO_W35_MAX("hoco_w35_max", HeadphoneBrand.HOCO, "W35 Max", 90f, "AAC", R.drawable.img_model_hoco_w35_max, supportsAnc = false, lowBatteryStep10Default = true),
    HOCO_W35_AIR("hoco_w35_air", HeadphoneBrand.HOCO, "W35 Air", 45f, "AAC", R.drawable.img_model_hoco_w35_air, supportsAnc = false, lowBatteryStep10Default = true),
    HOCO_W35("hoco_w35", HeadphoneBrand.HOCO, "W35", 40f, "AAC", R.drawable.img_model_hoco_w35, supportsAnc = false, lowBatteryStep10Default = true),
    HOCO_W45("hoco_w45", HeadphoneBrand.HOCO, "W45", 46f, "AAC", R.drawable.img_model_hoco_w45, supportsAnc = false, lowBatteryStep10Default = true),
    HOCO_W55_PLUS("hoco_w55_plus", HeadphoneBrand.HOCO, "W55 Plus", 90f, "AAC", R.drawable.img_model_hoco_w55_plus, supportsAnc = false, lowBatteryStep10Default = true),
    HOCO_W55("hoco_w55", HeadphoneBrand.HOCO, "W55", 90f, "AAC", R.drawable.img_model_hoco_w55, supportsAnc = false, lowBatteryStep10Default = true),
    HOCO_W65("hoco_w65", HeadphoneBrand.HOCO, "W65", 45f, "AAC", R.drawable.img_model_hoco_w65, supportsAnc = false, lowBatteryStep10Default = true),

    // Xiaomi / Redmi Buds (TWS)
    REDMI_BUDS_5(
        "redmi_buds_5", HeadphoneBrand.XIAOMI, "Redmi Buds 5", 10f, "AAC",
        R.drawable.img_model_redmi_buds_5, supportsAnc = true, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS,
        leftBudImageRes = R.drawable.img_bud_left_redmi_buds_5,
        rightBudImageRes = R.drawable.img_bud_right_redmi_buds_5,
        caseImageRes = R.drawable.img_case_redmi_buds_5
    ),
    REDMI_BUDS_5_PRO(
        "redmi_buds_5_pro", HeadphoneBrand.XIAOMI, "Redmi Buds 5 Pro", 10f, "LDAC",
        R.drawable.img_model_redmi_buds_5_pro, supportsAnc = true, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS,
        leftBudImageRes = R.drawable.img_bud_left_redmi_buds_5_pro,
        rightBudImageRes = R.drawable.img_bud_right_redmi_buds_5_pro,
        caseImageRes = R.drawable.img_case_redmi_buds_5_pro
    ),
    REDMI_BUDS_6_PLAY(
        "redmi_buds_6_play", HeadphoneBrand.XIAOMI, "Redmi Buds 6 Play", 7.5f, "AAC",
        R.drawable.img_model_redmi_buds_6_play, supportsAnc = false, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS,
        leftBudImageRes = R.drawable.img_bud_left_redmi_buds_6_play,
        rightBudImageRes = R.drawable.img_bud_right_redmi_buds_6_play,
        caseImageRes = R.drawable.img_case_redmi_buds_6_play
    ),
    REDMI_BUDS_6_LITE(
        "redmi_buds_6_lite", HeadphoneBrand.XIAOMI, "Redmi Buds 6 Lite", 7f, "AAC",
        R.drawable.img_model_redmi_buds_6_lite, supportsAnc = true, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS
    ),
    REDMI_BUDS_4(
        "redmi_buds_4", HeadphoneBrand.XIAOMI, "Redmi Buds 4", 6f, "AAC",
        R.drawable.img_model_redmi_buds_4, supportsAnc = true, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS
    ),
    REDMI_BUDS_3_PRO(
        "redmi_buds_3_pro", HeadphoneBrand.XIAOMI, "Redmi Buds 3 Pro", 6f, "AAC",
        R.drawable.img_model_redmi_buds_3_pro, supportsAnc = true, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS
    ),
    XIAOMI_BUDS_4_PRO(
        "xiaomi_buds_4_pro", HeadphoneBrand.XIAOMI, "Xiaomi Buds 4 Pro", 9f, "LDAC",
        R.drawable.img_model_xiaomi_buds_4_pro, supportsAnc = true, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS
    ),
    XIAOMI_BUDS_5_PRO(
        "xiaomi_buds_5_pro", HeadphoneBrand.XIAOMI, "Xiaomi Buds 5 Pro", 8f, "aptX Lossless",
        R.drawable.img_model_xiaomi_buds_5_pro, supportsAnc = true, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS
    ),
    XIAOMI_BUDS_5(
        "xiaomi_buds_5", HeadphoneBrand.XIAOMI, "Xiaomi Buds 5", 6.5f, "aptX Lossless",
        R.drawable.img_model_xiaomi_buds_5, supportsAnc = true, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS
    ),
    XIAOMI_BUDS_4(
        "xiaomi_buds_4", HeadphoneBrand.XIAOMI, "Xiaomi Buds 4", 6f, "LHDC",
        R.drawable.img_model_xiaomi_buds_4, supportsAnc = true, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS
    ),
    REDMI_BUDS_6_PRO(
        "redmi_buds_6_pro", HeadphoneBrand.XIAOMI, "Redmi Buds 6 Pro", 9.5f, "LDAC",
        R.drawable.img_model_redmi_buds_6_pro, supportsAnc = true, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS,
        leftBudImageRes = R.drawable.img_bud_left_redmi_buds_6_pro,
        rightBudImageRes = R.drawable.img_bud_right_redmi_buds_6_pro,
        caseImageRes = R.drawable.img_case_redmi_buds_6_pro
    ),
    REDMI_BUDS_6(
        "redmi_buds_6", HeadphoneBrand.XIAOMI, "Redmi Buds 6", 10f, "AAC",
        R.drawable.img_model_redmi_buds_6, supportsAnc = true, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS
    ),
    REDMI_BUDS_6_ACTIVE(
        "redmi_buds_6_active", HeadphoneBrand.XIAOMI, "Redmi Buds 6 Active", 6f, "AAC",
        R.drawable.img_model_redmi_buds_6_active, supportsAnc = false, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS,
        caseImageRes = R.drawable.img_case_redmi_buds_6_active
    ),
    REDMI_BUDS_4_PRO(
        "redmi_buds_4_pro", HeadphoneBrand.XIAOMI, "Redmi Buds 4 Pro", 9f, "LDAC",
        R.drawable.img_model_redmi_buds_4_pro, supportsAnc = true, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS
    ),
    REDMI_BUDS_4_ACTIVE(
        "redmi_buds_4_active", HeadphoneBrand.XIAOMI, "Redmi Buds 4 Active", 5f, "SBC",
        R.drawable.img_model_redmi_buds_4_active, supportsAnc = false, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS
    ),

    // Sennheiser TWS (GAIA v3)
    MOMENTUM_TW_4(
        "momentum_tw_4", HeadphoneBrand.SENNHEISER, "MOMENTUM TW 4", 7.5f, "aptX Lossless",
        R.drawable.img_model_momentum_tw_4, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS,
        caseImageRes = R.drawable.img_case_momentum_tw_4
    ),
    MOMENTUM_TW_3(
        "momentum_tw_3", HeadphoneBrand.SENNHEISER, "MOMENTUM TW 3", 7f, "aptX Adaptive",
        R.drawable.img_model_momentum_tw_3, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS,
        caseImageRes = R.drawable.img_case_momentum_tw_3
    ),
    ACCENTUM_TW(
        "accentum_tw", HeadphoneBrand.SENNHEISER, "ACCENTUM TW", 8f, "aptX",
        R.drawable.img_model_accentum_tw, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS
    ),

    // Sony TWS (MDR V2)
    SONY_WF_1000XM5(
        "wf_1000xm5", HeadphoneBrand.SONY, "WF-1000XM5", 8f, "LDAC",
        R.drawable.img_model_wf_1000xm5, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS,
        caseImageRes = R.drawable.img_case_wf_1000xm5
    ),
    SONY_WF_1000XM4(
        "wf_1000xm4", HeadphoneBrand.SONY, "WF-1000XM4", 8f, "LDAC",
        R.drawable.img_model_wf_1000xm4, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS,
        caseImageRes = R.drawable.img_case_wf_1000xm4
    ),
    SONY_WF_1000XM3(
        "wf_1000xm3", HeadphoneBrand.SONY, "WF-1000XM3", 6f, "AAC",
        R.drawable.img_model_wf_1000xm3, supportsAnc = true, usesSonyMdrV1 = true,
        formFactor = HeadphoneFormFactor.TWS,
        caseImageRes = R.drawable.img_case_wf_1000xm3
    ),
    SONY_LINKBUDS_S(
        "linkbuds_s", HeadphoneBrand.SONY, "LinkBuds S", 6f, "LDAC",
        R.drawable.img_model_linkbuds_s, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS
    ),
    SONY_WF_1000XM6(
        "wf_1000xm6", HeadphoneBrand.SONY, "WF-1000XM6", 8f, "LDAC",
        R.drawable.img_model_generic_tws, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS
    ),
    SONY_LINKBUDS_FIT(
        "linkbuds_fit", HeadphoneBrand.SONY, "LinkBuds Fit", 5.5f, "LDAC",
        R.drawable.img_model_linkbuds_fit, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS,
        leftBudImageRes = R.drawable.img_bud_left_linkbuds_fit,
        rightBudImageRes = R.drawable.img_bud_right_linkbuds_fit,
        caseImageRes = R.drawable.img_case_linkbuds_fit
    ),
    SONY_WF_C710N(
        "wf_c710n", HeadphoneBrand.SONY, "WF-C710N", 8.5f, "AAC",
        R.drawable.img_model_wf_c710n, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS,
        caseImageRes = R.drawable.img_case_wf_c710n
    ),
    SONY_WF_C700N(
        "wf_c700n", HeadphoneBrand.SONY, "WF-C700N", 7.5f, "AAC",
        R.drawable.img_model_wf_c700n, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS,
        caseImageRes = R.drawable.img_case_wf_c700n
    ),
    SONY_WF_C510(
        "wf_c510", HeadphoneBrand.SONY, "WF-C510", 11f, "AAC",
        R.drawable.img_model_wf_c510, supportsAnc = false,
        formFactor = HeadphoneFormFactor.TWS,
        leftBudImageRes = R.drawable.img_bud_left_wf_c510,
        rightBudImageRes = R.drawable.img_bud_right_wf_c510,
        caseImageRes = R.drawable.img_case_wf_c510
    ),

    // JBL TWS
    JBL_TOUR_PRO_3(
        "jbl_tour_pro_3", HeadphoneBrand.JBL, "Tour Pro 3", 11f, "LDAC",
        R.drawable.img_model_jbl_tour_pro_3, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS,
        leftBudImageRes = R.drawable.img_bud_left_jbl_tour_pro_3,
        rightBudImageRes = R.drawable.img_bud_right_jbl_tour_pro_3,
        caseImageRes = R.drawable.img_case_jbl_tour_pro_3
    ),
    JBL_TOUR_PRO_2(
        "jbl_tour_pro_2", HeadphoneBrand.JBL, "Tour Pro 2", 10f, "AAC",
        R.drawable.img_model_jbl_tour_pro_2, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS,
        leftBudImageRes = R.drawable.img_bud_left_jbl_tour_pro_2,
        rightBudImageRes = R.drawable.img_bud_right_jbl_tour_pro_2,
        caseImageRes = R.drawable.img_case_jbl_tour_pro_2
    ),
    JBL_LIVE_BEAM_3(
        "jbl_live_beam_3", HeadphoneBrand.JBL, "Live Beam 3", 12f, "LDAC",
        R.drawable.img_model_jbl_live_beam_3, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS,
        leftBudImageRes = R.drawable.img_bud_left_jbl_live_beam_3,
        rightBudImageRes = R.drawable.img_bud_right_jbl_live_beam_3,
        caseImageRes = R.drawable.img_case_jbl_live_beam_3
    ),
    JBL_TUNE_BEAM_2(
        "jbl_tune_beam_2", HeadphoneBrand.JBL, "Tune Beam 2", 12f, "AAC",
        R.drawable.img_model_jbl_tune_beam_2, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS,
        leftBudImageRes = R.drawable.img_bud_left_jbl_tune_beam_2,
        rightBudImageRes = R.drawable.img_bud_right_jbl_tune_beam_2,
        caseImageRes = R.drawable.img_case_jbl_tune_beam_2
    ),
    JBL_TUNE_BEAM(
        "jbl_tune_beam", HeadphoneBrand.JBL, "Tune Beam", 12f, "AAC",
        R.drawable.img_model_jbl_tune_beam, supportsAnc = true,
        formFactor = HeadphoneFormFactor.TWS,
        caseImageRes = R.drawable.img_case_jbl_tune_beam
    ),

    // Universal fallback profiles (any unsupported Over-Ear or TWS)
    GENERIC_OVER_EAR(
        "generic_over_ear", HeadphoneBrand.GENERIC, "Headphones", 30f, "AAC",
        R.drawable.img_model_generic_over_ear, supportsAnc = false, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.OVER_EAR
    ),
    GENERIC_TWS(
        "generic_tws", HeadphoneBrand.GENERIC, "TWS Earbuds", 6f, "AAC",
        R.drawable.img_model_generic_tws, supportsAnc = false, lowBatteryStep10Default = true,
        formFactor = HeadphoneFormFactor.TWS
    );

    val isTws: Boolean get() = formFactor == HeadphoneFormFactor.TWS

    val effectiveLeftBudRes: Int
        get() = if (leftBudImageRes != 0) leftBudImageRes else R.drawable.img_bud_left_generic_tws

    val effectiveRightBudRes: Int
        get() = if (rightBudImageRes != 0) rightBudImageRes else R.drawable.img_bud_right_generic_tws

    val effectiveCaseRes: Int
        get() = if (caseImageRes != 0) caseImageRes else R.drawable.img_case_generic_tws

    fun fullTitle(rawDeviceName: String? = null): String {
        val base = rawDeviceName?.takeIf { it.isNotBlank() } ?: displayName
        if (brand.displayName.isBlank()) return base
        if (brand == HeadphoneBrand.XIAOMI && (base.contains("redmi", ignoreCase = true) || base.contains("xiaomi", ignoreCase = true))) {
            return base
        }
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
                // Soundcore Space series (over-ear)
                compact.contains("space2pro") || compact.contains("spacetwopro") -> SOUNDCORE_SPACE_2_PRO
                compact.contains("spaceonepro") || compact.contains("a3062") -> SOUNDCORE_SPACE_ONE_PRO
                compact.contains("spaceone") || compact.contains("a3035") -> SOUNDCORE_SPACE_ONE
                compact.contains("space2") || compact.contains("spacetwo") || compact.contains("d1402") -> SOUNDCORE_SPACE_2
                compact.contains("spaceq45") || compact.contains("q45") || compact.contains("a3040") -> SOUNDCORE_SPACE_Q45
                compact.contains("liberty4pro") || compact.contains("a3954") -> SOUNDCORE_LIBERTY_4_PRO
                compact.contains("liberty4nc") || compact.contains("a3947") -> SOUNDCORE_LIBERTY_4_NC
                compact.contains("liberty4") || compact.contains("a3953") -> SOUNDCORE_LIBERTY_4
                compact.contains("spacea40") || compact.contains("a3936") -> SOUNDCORE_SPACE_A40
                compact.contains("p40i") || compact.contains("a3955") -> SOUNDCORE_P40I

                // Sony XM series (over-ear)
                compact.contains("wh1000xm6") || compact.contains("1000xm6") -> SONY_WH_1000XM6
                compact.contains("wh1000xm5") || compact.contains("1000xm5") -> SONY_WH_1000XM5
                compact.contains("wh1000xm4") || compact.contains("1000xm4") -> SONY_WH_1000XM4
                compact.contains("wh1000xm3") || compact.contains("1000xm3") -> SONY_WH_1000XM3

                // Sony CH series
                compact.contains("ch730n") || compact.contains("ch730") -> SONY_WH_CH730N
                compact.contains("ch720n") || compact.contains("ch720") -> SONY_WH_CH720N
                compact.contains("ch710n") || compact.contains("ch710") -> SONY_WH_CH710N
                compact.contains("ch700n") || compact.contains("ch700") -> SONY_WH_CH700N
                compact.contains("ch530") -> SONY_WH_CH530
                compact.contains("ch520") -> SONY_WH_CH520

                // JBL Tour / Live / Tune
                compact.contains("touronem3") -> JBL_TOUR_ONE_M3
                compact.contains("touronem2") || compact.contains("tourone") -> JBL_TOUR_ONE_M2
                compact.contains("live770nc") || compact.contains("live770") -> JBL_LIVE_770NC
                compact.contains("live670nc") || compact.contains("live670") -> JBL_LIVE_670NC
                compact.contains("tune780nc") || compact.contains("tune780") -> JBL_TUNE_780NC
                compact.contains("tune770nc") || compact.contains("tune770") -> JBL_TUNE_770NC
                compact.contains("tune730bt") || compact.contains("tune730") -> JBL_TUNE_730BT
                compact.contains("tune720bt") || compact.contains("tune720") -> JBL_TUNE_720BT
                compact.contains("tourpro3") -> JBL_TOUR_PRO_3
                compact.contains("tourpro2") -> JBL_TOUR_PRO_2
                compact.contains("livebeam3") -> JBL_LIVE_BEAM_3
                compact.contains("tunebeam2") -> JBL_TUNE_BEAM_2
                compact.contains("tunebeam") -> JBL_TUNE_BEAM

                // Hoco over-ear
                compact.contains("w35max") -> HOCO_W35_MAX
                compact.contains("w35air") -> HOCO_W35_AIR
                (compact.contains("w35") && compact.contains("hoco")) || compact == "w35" -> HOCO_W35
                (compact.contains("w45") && compact.contains("hoco")) || compact == "w45" -> HOCO_W45
                compact.contains("w55plus") -> HOCO_W55_PLUS
                (compact.contains("w55") && compact.contains("hoco")) || compact == "w55" -> HOCO_W55
                (compact.contains("w65") && compact.contains("hoco")) || compact == "w65" -> HOCO_W65
                compact.contains("hoco") -> HOCO_W35_MAX

                // Xiaomi / Redmi Buds (check Xiaomi Buds before generic buds* patterns)
                compact.contains("xiaomibuds5pro") -> XIAOMI_BUDS_5_PRO
                compact.contains("xiaomibuds5") -> XIAOMI_BUDS_5
                compact.contains("xiaomibuds4pro") -> XIAOMI_BUDS_4_PRO
                compact.contains("xiaomibuds4") || compact.contains("xiaomibuds") -> XIAOMI_BUDS_4
                compact.contains("redmibuds6pro") -> REDMI_BUDS_6_PRO
                compact.contains("redmibuds6play") || compact.contains("buds6play") -> REDMI_BUDS_6_PLAY
                compact.contains("redmibuds6lite") || compact.contains("buds6lite") -> REDMI_BUDS_6_LITE
                compact.contains("redmibuds6active") || compact.contains("buds6active") -> REDMI_BUDS_6_ACTIVE
                compact.contains("redmibuds6") -> REDMI_BUDS_6
                compact.contains("redmibuds5pro") || compact.contains("buds5pro") -> REDMI_BUDS_5_PRO
                compact.contains("redmibuds5") -> REDMI_BUDS_5
                compact.contains("redmibuds4pro") -> REDMI_BUDS_4_PRO
                compact.contains("redmibuds4active") || compact.contains("buds4active") -> REDMI_BUDS_4_ACTIVE
                compact.contains("redmibuds4") -> REDMI_BUDS_4
                compact.contains("redmibuds3pro") || compact.contains("buds3pro") -> REDMI_BUDS_3_PRO

                // Sony TWS
                compact.contains("wf1000xm6") -> SONY_WF_1000XM6
                compact.contains("wf1000xm5") -> SONY_WF_1000XM5
                compact.contains("wf1000xm4") -> SONY_WF_1000XM4
                compact.contains("wf1000xm3") -> SONY_WF_1000XM3
                compact.contains("linkbudsfit") -> SONY_LINKBUDS_FIT
                compact.contains("linkbudss") || compact.contains("linkbuds") -> SONY_LINKBUDS_S
                compact.contains("wfc710n") || compact.contains("c710n") -> SONY_WF_C710N
                compact.contains("wfc700n") || compact.contains("c700n") -> SONY_WF_C700N
                compact.contains("wfc510") || compact.contains("c510") -> SONY_WF_C510

                // Sennheiser TWS
                (compact.contains("momentum") && (compact.contains("tw4") || compact.contains("truewireless4"))) || compact.contains("mtw4") -> MOMENTUM_TW_4
                (compact.contains("momentum") && (compact.contains("tw3") || compact.contains("truewireless3"))) || compact.contains("mtw3") -> MOMENTUM_TW_3
                compact.contains("accentumtw") || compact.contains("accentumtruewireless") -> ACCENTUM_TW

                // Sennheiser Over-Ear
                lower.contains("momentum 5") || compact.contains("momentum5") -> MOMENTUM_5
                lower.contains("momentum 4") || compact.contains("momentum4") || lower.contains("momentum") -> MOMENTUM_4
                lower.contains("accentum plus") || lower.contains("accentum+") -> ACCENTUM_PLUS
                lower.contains("accentum") -> ACCENTUM
                else -> detectGenericFromName(name)
            }
        }

        fun detectKnownFromName(name: String?): HeadphoneModel? {
            if (name.isNullOrBlank()) return null
            val detected = detectFromName(name)
            return if (detected == GENERIC_OVER_EAR || detected == GENERIC_TWS) null else detected
        }

        fun detectGenericFromName(name: String?): HeadphoneModel {
            val lower = name?.lowercase()?.trim().orEmpty()
            val twsKeywords = listOf(
                "buds", "pods", "tws", "earbuds", "true wireless", "airpods",
                "freebuds", "enco", "liberty", "wf-", "mtw", "dots", "airdots",
                "ear (", "nothing ear", "cmf buds", "qcy", "haylou", "tozo",
                "earfun", "jabra elite", "soundpeats", "moondrop", "oppo enco",
                "oneplus buds", "realme buds", "huawei freebuds", "galaxy buds", "pixel buds"
            )
            return if (twsKeywords.any { lower.contains(it) }) GENERIC_TWS else GENERIC_OVER_EAR
        }
    }
}

enum class SennheiserSoundMode(val gaiaByte: Int) {
    EQUALIZER(1),
    PODCAST(2),
    SOUND_PERSONALIZATION(3);

    companion object {
        fun fromGaiaByte(b: Int): SennheiserSoundMode? = entries.firstOrNull { it.gaiaByte == b }
    }
}

enum class SennheiserAntiWindMode(val gaiaByte: Int) {
    OFF(0),
    AUTO(1),
    MAX(2);

    companion object {
        fun fromGaiaByte(b: Int): SennheiserAntiWindMode? = entries.firstOrNull { it.gaiaByte == b }
    }
}

enum class SennheiserAudioPromptMode(val gaiaByte: Int) {
    OFF(0),
    TONES(1),
    TONES_AND_VOICE(2);

    companion object {
        fun fromGaiaByte(b: Int): SennheiserAudioPromptMode? = entries.firstOrNull { it.gaiaByte == b }
    }
}

data class HeadphoneState(
    val isConnected: Boolean = false,
    val isTestMode: Boolean = false,
    val deviceName: String = "ACCENTUM Plus",
    val deviceAddress: String = "",
    val model: HeadphoneModel = HeadphoneModel.ACCENTUM_PLUS,
    val batteryLevel: Int = -1,
    val leftBattery: Int = -1,
    val rightBattery: Int = -1,
    val caseBattery: Int = -1,
    val leftCharging: Boolean = false,
    val rightCharging: Boolean = false,
    val caseCharging: Boolean = false,
    val codecName: String = "",
    val sampleRateHz: Int = 0,
    val isUsbAudio: Boolean = false,
    val codecStatusNote: String = "",
    val ancMode: AncMode = AncMode.ANC,
    val sennheiserNoiseMode: SennheiserNoiseMode = SennheiserNoiseMode.CUSTOM,
    val sennheiserTransparencyLevel: Int = 0,
    val sennheiserSoundMode: SennheiserSoundMode = SennheiserSoundMode.EQUALIZER,
    val sennheiserBassBoost: Boolean = false,
    val sennheiserEqBands: List<Int> = listOf(0, 0, 0, 0, 0),
    val sennheiserAntiWind: SennheiserAntiWindMode = SennheiserAntiWindMode.OFF,
    val sennheiserAutoPowerOffSec: Int = 0,
    val sennheiserSidetoneLevel: Int = 0,
    val sennheiserTransparencyAutoPause: Boolean = false,
    val sennheiserOnHeadDetection: Boolean = true,
    val sennheiserSmartPause: Boolean = true,
    val sennheiserAutoAnswer: Boolean = false,
    val sennheiserComfortCalls: Boolean = false,
    val sennheiserAudioPromptMode: SennheiserAudioPromptMode = SennheiserAudioPromptMode.TONES_AND_VOICE,
    val sennheiserTouchLock: Boolean = false,
    // Xiaomi / Redmi Buds RFCOMM settings
    val xiaomiAncDepth: Int = 0, // 0=Balanced, 1=Light, 2=Deep, 4=Anti-Wind
    val xiaomiTransparencySubMode: Int = 0, // 0=Regular, 1=Enhance Voice, 2=Enhance Ambient
    val xiaomiEqPreset: Int = 0, // 0=Balanced, 1=Voice, 5=Bass, 6=Treble, 16=Standard
    val xiaomiInEarDetection: Boolean = true,
    val xiaomiLowLatency: Boolean = false,
    val xiaomiDualDevice: Boolean = false,
    // Sony MDR v1/v2 RFCOMM settings
    val sonyAmbientLevel: Int = 20, // 0..20
    val sonyVoicePassthrough: Boolean = false,
    val sonySpeakToChat: Boolean = false,
    val sonyDsee: Boolean = false,
    val sonyWearPause: Boolean = true,
    val sonyEqPreset: Int = 0x00, // 0x00=Off, 0x10..0x17
    // Soundcore RFCOMM settings
    val soundcoreAncScene: Int = 0, // 0=Transport, 1=Outdoor, 2=Indoor, 3=Custom
    val soundcoreTransparencyMode: Int = 0, // 0=Fully Transparent, 1=Vocal
    val soundcoreGameMode: Boolean = false,
    val soundcoreBassUp: Boolean = false,
    val soundcoreWearDetection: Boolean = true,
    val soundcoreLdac: Boolean = false,
    val soundcoreMultipoint: Boolean = false,
    val soundcoreEqPresetId: Int = 0,
    val soundcoreEqBands: List<Int> = listOf(0, 0, 0, 0, 0, 0, 0, 0),
    val lastAncStatus: String = "",
    val rfcommStatus: String = "",
    val source: BatterySource = BatterySource.UNKNOWN,
    val lastUpdatedMs: Long = 0L
) {
    val isTws: Boolean
        get() = model.isTws

    val hasTwsSplitBattery: Boolean
        get() = isTws && (leftBattery in 0..100 || rightBattery in 0..100)

    val effectiveMinBattery: Int
        get() {
            val validBuds = listOf(leftBattery, rightBattery).filter { it in 0..100 }
            return validBuds.minOrNull() ?: batteryLevel
        }

    val effectiveCodecLabel: String
        get() = if (isUsbAudio) "USB-C" else codecName

    val sampleRateLabel: String
        get() = when {
            sampleRateHz <= 0 -> ""
            sampleRateHz % 1000 == 0 -> "${sampleRateHz / 1000} kHz"
            else -> String.format(java.util.Locale.US, "%.1f kHz", sampleRateHz / 1000f)
        }

    val effectiveCodecWithRateLabel: String
        get() {
            val base = effectiveCodecLabel
            val rate = sampleRateLabel
            return when {
                base.isNotBlank() && rate.isNotBlank() -> "$base · $rate"
                else -> base
            }
        }

    val estimatedHoursLeft: Int
        get() = if (batteryLevel in 0..100) {
            ((batteryLevel / 100f) * model.ratedHours)
                .roundToInt()
                .coerceAtLeast(if (batteryLevel > 0) 1 else 0)
        } else {
            0
        }

    val ancDisplayFullLabel: String
        get() = ancDisplayFullLabel(null)

    val ancDisplayShortLabel: String
        get() = ancDisplayShortLabel(null)

    fun ancDisplayFullLabel(context: Context?): String {
        if (!model.supportsAnc) return ""
        if (!isConnected || model.brand != HeadphoneBrand.SENNHEISER) {
            return context?.let { ancMode.fullLabel(it) } ?: ancMode.fullLabel
        }
        val lvl = sennheiserTransparencyLevel.coerceIn(0, 100)
        val ancPct = (50 - lvl).coerceAtLeast(0) * 2
        val trPct = (lvl - 50).coerceAtLeast(0) * 2
        return when (sennheiserNoiseMode) {
            SennheiserNoiseMode.OFF -> context?.getString(R.string.off_full) ?: "ANC Off"
            SennheiserNoiseMode.ADAPTIVE -> when {
                trPct > 0 -> context?.getString(R.string.senn_adaptive_trans_fmt, trPct) ?: "Adapt. · Transp. $trPct%"
                ancPct > 0 -> context?.getString(R.string.senn_adaptive_anc_fmt, ancPct) ?: "Adapt. · ANC $ancPct%"
                else -> context?.getString(R.string.senn_adaptive_full) ?: "Adaptive ANC"
            }
            SennheiserNoiseMode.CUSTOM -> when {
                trPct > 0 -> context?.getString(R.string.trans_pct_fmt, trPct) ?: "Transparency $trPct%"
                ancPct > 0 -> "ANC $ancPct%"
                else -> context?.getString(R.string.senn_zero_both) ?: "ANC 0% · Transp. 0%"
            }
        }
    }

    fun ancDisplayShortLabel(context: Context?): String {
        if (!model.supportsAnc) return ""
        if (!isConnected || model.brand != HeadphoneBrand.SENNHEISER) {
            return context?.let { ancMode.shortLabel(it) } ?: ancMode.shortLabel
        }
        val lvl = sennheiserTransparencyLevel.coerceIn(0, 100)
        val ancPct = (50 - lvl).coerceAtLeast(0) * 2
        val trPct = (lvl - 50).coerceAtLeast(0) * 2
        return when (sennheiserNoiseMode) {
            SennheiserNoiseMode.OFF -> context?.getString(R.string.off_short) ?: "Off"
            SennheiserNoiseMode.ADAPTIVE -> when {
                trPct > 0 -> context?.getString(R.string.senn_adaptive_trans_short) ?: "Adapt. · Transp."
                else -> context?.getString(R.string.senn_adaptive_short) ?: "Adapt."
            }
            SennheiserNoiseMode.CUSTOM -> when {
                trPct > 0 -> "${context?.getString(R.string.trans_short) ?: "Transp."} $trPct%"
                ancPct > 0 -> "ANC $ancPct%"
                else -> "ANC 0%"
            }
        }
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

    fun updateSampleRate(hz: Int) {
        val current = _state.value
        val safeHz = if (hz in 8000..384000) hz else 0
        if (current.sampleRateHz != safeHz) {
            _state.value = current.copy(
                sampleRateHz = safeHz,
                lastUpdatedMs = System.currentTimeMillis()
            )
        }
    }

    fun updateSennheiserAudioState(
        soundMode: SennheiserSoundMode? = null,
        bassBoost: Boolean? = null,
        eqBands: List<Int>? = null,
        bandIndex: Int? = null,
        bandGainTenthsDb: Int? = null
    ) {
        val current = _state.value
        val nextBands = when {
            eqBands != null && eqBands.size == 5 -> eqBands.map { it.coerceIn(-60, 60) }
            bandIndex != null && bandGainTenthsDb != null && bandIndex in 0..4 -> {
                current.sennheiserEqBands.toMutableList().apply {
                    while (size < 5) add(0)
                    this[bandIndex] = bandGainTenthsDb.coerceIn(-60, 60)
                }
            }
            else -> current.sennheiserEqBands
        }
        _state.value = current.copy(
            sennheiserSoundMode = soundMode ?: current.sennheiserSoundMode,
            sennheiserBassBoost = bassBoost ?: current.sennheiserBassBoost,
            sennheiserEqBands = nextBands,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    fun updateSennheiserDeviceSettings(
        antiWind: SennheiserAntiWindMode? = null,
        autoPowerOffSec: Int? = null,
        sidetoneLevel: Int? = null,
        transparencyAutoPause: Boolean? = null,
        onHeadDetection: Boolean? = null,
        smartPause: Boolean? = null,
        autoAnswer: Boolean? = null,
        comfortCalls: Boolean? = null,
        audioPromptMode: SennheiserAudioPromptMode? = null,
        touchLock: Boolean? = null
    ) {
        val cur = _state.value
        _state.value = cur.copy(
            sennheiserAntiWind = antiWind ?: cur.sennheiserAntiWind,
            sennheiserAutoPowerOffSec = autoPowerOffSec?.coerceAtLeast(0) ?: cur.sennheiserAutoPowerOffSec,
            sennheiserSidetoneLevel = sidetoneLevel?.coerceIn(0, 4) ?: cur.sennheiserSidetoneLevel,
            sennheiserTransparencyAutoPause = transparencyAutoPause ?: cur.sennheiserTransparencyAutoPause,
            sennheiserOnHeadDetection = onHeadDetection ?: cur.sennheiserOnHeadDetection,
            sennheiserSmartPause = smartPause ?: cur.sennheiserSmartPause,
            sennheiserAutoAnswer = autoAnswer ?: cur.sennheiserAutoAnswer,
            sennheiserComfortCalls = comfortCalls ?: cur.sennheiserComfortCalls,
            sennheiserAudioPromptMode = audioPromptMode ?: cur.sennheiserAudioPromptMode,
            sennheiserTouchLock = touchLock ?: cur.sennheiserTouchLock
        )
    }

    fun updateXiaomiSettings(
        ancDepth: Int? = null,
        transparencySubMode: Int? = null,
        eqPreset: Int? = null,
        inEarDetection: Boolean? = null,
        lowLatency: Boolean? = null,
        dualDevice: Boolean? = null
    ) {
        val cur = _state.value
        _state.value = cur.copy(
            xiaomiAncDepth = ancDepth ?: cur.xiaomiAncDepth,
            xiaomiTransparencySubMode = transparencySubMode ?: cur.xiaomiTransparencySubMode,
            xiaomiEqPreset = eqPreset ?: cur.xiaomiEqPreset,
            xiaomiInEarDetection = inEarDetection ?: cur.xiaomiInEarDetection,
            xiaomiLowLatency = lowLatency ?: cur.xiaomiLowLatency,
            xiaomiDualDevice = dualDevice ?: cur.xiaomiDualDevice
        )
    }

    fun updateSonySettings(
        ambientLevel: Int? = null,
        voicePassthrough: Boolean? = null,
        speakToChat: Boolean? = null,
        dsee: Boolean? = null,
        wearPause: Boolean? = null,
        eqPreset: Int? = null
    ) {
        val cur = _state.value
        _state.value = cur.copy(
            sonyAmbientLevel = ambientLevel?.coerceIn(0, 20) ?: cur.sonyAmbientLevel,
            sonyVoicePassthrough = voicePassthrough ?: cur.sonyVoicePassthrough,
            sonySpeakToChat = speakToChat ?: cur.sonySpeakToChat,
            sonyDsee = dsee ?: cur.sonyDsee,
            sonyWearPause = wearPause ?: cur.sonyWearPause,
            sonyEqPreset = eqPreset ?: cur.sonyEqPreset
        )
    }

    fun updateSoundcoreSettings(
        ancScene: Int? = null,
        transparencyMode: Int? = null,
        gameMode: Boolean? = null,
        bassUp: Boolean? = null,
        wearDetection: Boolean? = null,
        ldac: Boolean? = null,
        multipoint: Boolean? = null,
        eqPresetId: Int? = null,
        eqBands: List<Int>? = null
    ) {
        val cur = _state.value
        _state.value = cur.copy(
            soundcoreAncScene = ancScene?.coerceIn(0, 3) ?: cur.soundcoreAncScene,
            soundcoreTransparencyMode = transparencyMode?.coerceIn(0, 1) ?: cur.soundcoreTransparencyMode,
            soundcoreGameMode = gameMode ?: cur.soundcoreGameMode,
            soundcoreBassUp = bassUp ?: cur.soundcoreBassUp,
            soundcoreWearDetection = wearDetection ?: cur.soundcoreWearDetection,
            soundcoreLdac = ldac ?: cur.soundcoreLdac,
            soundcoreMultipoint = multipoint ?: cur.soundcoreMultipoint,
            soundcoreEqPresetId = eqPresetId ?: cur.soundcoreEqPresetId,
            soundcoreEqBands = if (eqBands != null && eqBands.size == 8) eqBands.map { it.coerceIn(-60, 60) } else cur.soundcoreEqBands
        )
    }

    fun updateUsbAudio(isUsb: Boolean) {
        val current = _state.value
        if (current.isUsbAudio != isUsb) {
            _state.value = current.copy(
                isUsbAudio = isUsb,
                lastUpdatedMs = System.currentTimeMillis()
            )
        }
    }

    fun updateAncMode(mode: AncMode, statusText: String = "") {
        val current = _state.value
        val nextNoiseMode = when (mode) {
            AncMode.OFF -> SennheiserNoiseMode.OFF
            AncMode.ANC -> SennheiserNoiseMode.CUSTOM
            AncMode.TRANSPARENCY -> SennheiserNoiseMode.CUSTOM
        }
        val nextTransparency = when (mode) {
            AncMode.ANC -> 0
            AncMode.TRANSPARENCY -> 100
            AncMode.OFF -> current.sennheiserTransparencyLevel
        }
        _state.value = current.copy(
            ancMode = mode,
            sennheiserNoiseMode = nextNoiseMode,
            sennheiserTransparencyLevel = nextTransparency,
            lastAncStatus = statusText,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    fun updateSennheiserNoiseControl(
        noiseMode: SennheiserNoiseMode,
        transparencyLevel: Int,
        statusText: String = ""
    ) {
        val clampedLevel = transparencyLevel.coerceIn(0, 100)
        val mappedAncMode = when (noiseMode) {
            SennheiserNoiseMode.OFF -> AncMode.OFF
            SennheiserNoiseMode.ADAPTIVE -> if (clampedLevel > 50) AncMode.TRANSPARENCY else AncMode.ANC
            SennheiserNoiseMode.CUSTOM -> when {
                clampedLevel > 50 -> AncMode.TRANSPARENCY
                clampedLevel < 50 -> AncMode.ANC
                else -> AncMode.OFF
            }
        }
        _state.value = _state.value.copy(
            ancMode = mappedAncMode,
            sennheiserNoiseMode = noiseMode,
            sennheiserTransparencyLevel = clampedLevel,
            lastAncStatus = statusText,
            lastUpdatedMs = System.currentTimeMillis()
        )
    }

    fun updateAncStatus(statusText: String) {
        _state.value = _state.value.copy(lastAncStatus = statusText)
    }

    fun updateRfcommStatus(statusText: String) {
        _state.value = _state.value.copy(rfcommStatus = statusText)
    }

    fun markDisconnected() {
        val current = _state.value
        _state.value = current.copy(
            isConnected = false,
            isTestMode = false,
            codecName = "",
            sampleRateHz = 0,
            isUsbAudio = false,
            codecStatusNote = "",
            rfcommStatus = "",
            lastUpdatedMs = System.currentTimeMillis()
        )
    }
}
