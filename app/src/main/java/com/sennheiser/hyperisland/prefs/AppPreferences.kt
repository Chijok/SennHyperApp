package com.sennheiser.hyperisland.prefs

import org.json.JSONArray
import org.json.JSONObject


import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.SharedPreferences
import com.sennheiser.hyperisland.design.SystemUiDetector
import com.sennheiser.hyperisland.model.AppUiTheme
import com.sennheiser.hyperisland.model.BatteryColorTheme
import com.sennheiser.hyperisland.model.AodDisplayStyle
import com.sennheiser.hyperisland.model.LiveCardStyle
import com.sennheiser.hyperisland.model.TwsIslandLayoutMode
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.HeadphoneModel

data class CustomEqPreset(val name: String, val bands: List<Int>)

enum class FloatingBarPosition(val key: String) {
    BOTTOM("bottom"),
    LEFT("left"),
    RIGHT("right");

    companion object {
        fun fromKey(key: String?): FloatingBarPosition =
            entries.firstOrNull { it.key == key } ?: BOTTOM
    }
}

class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var targetDeviceMac: String
        get() = prefs.getString(KEY_TARGET_MAC, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TARGET_MAC, value).apply()

    var targetNameFilter: String
        get() {
            val saved = prefs.getString(KEY_NAME_FILTER, null)
            return if (saved.isNullOrBlank() || saved in LEGACY_DEFAULT_FILTERS) {
                DEFAULT_NAME_FILTER
            } else {
                saved
            }
        }
        set(value) = prefs.edit().putString(KEY_NAME_FILTER, value).apply()

    private val defaultSystemInfo by lazy { SystemUiDetector.detect() }

    init {
        normalizeExclusiveApiModes()
    }

    private fun normalizeExclusiveApiModes() {
        val hasAnySaved = prefs.contains(KEY_NATIVE_ISLAND) ||
            prefs.contains(KEY_LIVE_UPDATES) ||
            prefs.contains(KEY_NOW_BAR) ||
            prefs.contains(KEY_LIVE_ALERTS)
        if (!hasAnySaved) {
            applyRecommendedApiForSystem()
            return
        }
        val hyperOn = prefs.getBoolean(KEY_NATIVE_ISLAND, false)
        val liveOn = prefs.getBoolean(KEY_LIVE_UPDATES, false)
        val nowBarOn = prefs.getBoolean(KEY_NOW_BAR, false)
        val alertsOn = prefs.getBoolean(KEY_LIVE_ALERTS, false)
        val activeCount = listOf(hyperOn, liveOn, nowBarOn, alertsOn).count { it }
        if (activeCount > 1) {
            applyRecommendedApiForSystem()
        }
    }

    private fun applyRecommendedApiForSystem() {
        val useHyper = defaultSystemInfo.isHyperOs
        val useNowBar = !useHyper && defaultSystemInfo.isOneUi
        val useLiveAlerts = !useHyper && !useNowBar && defaultSystemInfo.isColorOsOrOxygenOs
        val useLive = !useHyper && !useNowBar && !useLiveAlerts
        prefs.edit()
            .putBoolean(KEY_NATIVE_ISLAND, useHyper)
            .putBoolean(KEY_LIVE_UPDATES, useLive)
            .putBoolean(KEY_NOW_BAR, useNowBar)
            .putBoolean(KEY_LIVE_ALERTS, useLiveAlerts)
            .apply()
    }

    var enableNativeHyperIsland: Boolean
        get() = prefs.getBoolean(KEY_NATIVE_ISLAND, defaultSystemInfo.isHyperOs)
        set(value) {
            val ed = prefs.edit().putBoolean(KEY_NATIVE_ISLAND, value)
            if (value) {
                ed.putBoolean(KEY_LIVE_UPDATES, false)
                ed.putBoolean(KEY_NOW_BAR, false)
                ed.putBoolean(KEY_LIVE_ALERTS, false)
            }
            ed.apply()
        }

    var enableCustomExpandedCard: Boolean
        get() = prefs.getBoolean(KEY_CUSTOM_EXPANDED_CARD, true)
        set(value) = prefs.edit().putBoolean(KEY_CUSTOM_EXPANDED_CARD, value).apply()

    var liveCardStyle: LiveCardStyle
        get() = LiveCardStyle.fromPref(
            prefs.getString(KEY_LIVE_CARD_STYLE, null),
            fallbackExpanded = enableCustomExpandedCard
        )
        set(value) {
            val ed = prefs.edit().putString(KEY_LIVE_CARD_STYLE, value.prefValue)
            if (value == LiveCardStyle.EXPANDED || value == LiveCardStyle.COMPACT) {
                ed.putBoolean(KEY_CUSTOM_EXPANDED_CARD, value == LiveCardStyle.EXPANDED)
            }
            ed.apply()
        }

    var enableExpressiveFloatingBar: Boolean
        get() = prefs.getBoolean(KEY_EXPRESSIVE_FLOATING_BAR, true)
        set(value) = prefs.edit().putBoolean(KEY_EXPRESSIVE_FLOATING_BAR, value).apply()

    var enableHyperOsFloatingBar: Boolean
        get() = prefs.getBoolean(KEY_HYPEROS_FLOATING_BAR, defaultSystemInfo.isHyperOs4OrNewer)
        set(value) = prefs.edit().putBoolean(KEY_HYPEROS_FLOATING_BAR, value).apply()

    var enableOneUiFloatingBar: Boolean
        get() = prefs.getBoolean(KEY_ONEUI_FLOATING_BAR, true)
        set(value) = prefs.edit().putBoolean(KEY_ONEUI_FLOATING_BAR, value).apply()

    var floatingBarPosition: FloatingBarPosition
        get() = FloatingBarPosition.fromKey(prefs.getString(KEY_FLOATING_BAR_POSITION, FloatingBarPosition.BOTTOM.key))
        set(value) = prefs.edit().putString(KEY_FLOATING_BAR_POSITION, value.key).apply()

    var enableOverlayFallback: Boolean
        get() = prefs.getBoolean(KEY_OVERLAY_FALLBACK, false)
        set(value) = prefs.edit().putBoolean(KEY_OVERLAY_FALLBACK, value).apply()

    var enableTestMode: Boolean
        get() = prefs.getBoolean(KEY_TEST_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_TEST_MODE, value).apply()

    var testModeModelPref: String
        get() = prefs.getString(KEY_TEST_MODE_MODEL, HeadphoneModel.ACCENTUM_PLUS.prefValue)
            ?: HeadphoneModel.ACCENTUM_PLUS.prefValue
        set(value) = prefs.edit().putString(KEY_TEST_MODE_MODEL, value).apply()

    var enableCustomOutputMenu: Boolean
        get() = prefs.getBoolean(KEY_CUSTOM_OUTPUT_MENU, false)
        set(value) = prefs.edit().putBoolean(KEY_CUSTOM_OUTPUT_MENU, value).apply()

    var enableLowBatteryAlerts: Boolean
        get() = prefs.getBoolean(KEY_LOW_BATTERY_ALERTS, true)
        set(value) = prefs.edit().putBoolean(KEY_LOW_BATTERY_ALERTS, value).apply()

    /** "auto", "5", or "10" */
    var lowBatteryStepMode: String
        get() = prefs.getString(KEY_LOW_BATTERY_STEP_MODE, STEP_MODE_AUTO)
            ?.takeIf { it == STEP_MODE_AUTO || it == STEP_MODE_5 || it == STEP_MODE_10 }
            ?: STEP_MODE_AUTO
        set(value) {
            val clean = if (value == STEP_MODE_5 || value == STEP_MODE_10) value else STEP_MODE_AUTO
            prefs.edit().putString(KEY_LOW_BATTERY_STEP_MODE, clean).apply()
        }

    var lowBatteryThresholds5: List<Int>
        get() = parseThresholds(prefs.getString(KEY_LOW_BATTERY_THRESHOLDS_5, null), DEFAULT_THRESHOLDS_5, ALLOWED_THRESHOLDS_5)
        set(value) {
            val clean = value.filter { it in ALLOWED_THRESHOLDS_5 }.distinct().sortedDescending()
            val finalList = clean.ifEmpty { DEFAULT_THRESHOLDS_5 }
            prefs.edit().putString(KEY_LOW_BATTERY_THRESHOLDS_5, finalList.joinToString(",")).apply()
        }

    var lowBatteryThresholds10: List<Int>
        get() = parseThresholds(prefs.getString(KEY_LOW_BATTERY_THRESHOLDS_10, null), DEFAULT_THRESHOLDS_10, ALLOWED_THRESHOLDS_10)
        set(value) {
            val clean = value.filter { it in ALLOWED_THRESHOLDS_10 }.distinct().sortedDescending()
            val finalList = clean.ifEmpty { DEFAULT_THRESHOLDS_10 }
            prefs.edit().putString(KEY_LOW_BATTERY_THRESHOLDS_10, finalList.joinToString(",")).apply()
        }

    fun resolveLowBatteryStep(model: HeadphoneModel): Int = when (lowBatteryStepMode) {
        STEP_MODE_5 -> 5
        STEP_MODE_10 -> 10
        else -> if (model.lowBatteryStep10Default) 10 else 5
    }

    fun resolveLowBatteryThresholds(model: HeadphoneModel): List<Int> {
        return if (resolveLowBatteryStep(model) == 10) lowBatteryThresholds10 else lowBatteryThresholds5
    }

    private fun parseThresholds(raw: String?, fallback: List<Int>, allowed: List<Int>): List<Int> {
        if (raw.isNullOrBlank()) return fallback
        val parsed = raw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in allowed }
            .distinct()
            .sortedDescending()
        return parsed.ifEmpty { fallback }
    }

    var enableLiveUpdates: Boolean
        get() = prefs.getBoolean(
            KEY_LIVE_UPDATES,
            !defaultSystemInfo.isHyperOs && !defaultSystemInfo.isOneUi && !defaultSystemInfo.isColorOsOrOxygenOs
        )
        set(value) {
            val ed = prefs.edit().putBoolean(KEY_LIVE_UPDATES, value)
            if (value) {
                ed.putBoolean(KEY_NATIVE_ISLAND, false)
                ed.putBoolean(KEY_NOW_BAR, false)
                ed.putBoolean(KEY_LIVE_ALERTS, false)
            }
            ed.apply()
        }

    var enableNowBar: Boolean
        get() = prefs.getBoolean(KEY_NOW_BAR, defaultSystemInfo.isOneUi)
        set(value) {
            val ed = prefs.edit().putBoolean(KEY_NOW_BAR, value)
            if (value) {
                ed.putBoolean(KEY_NATIVE_ISLAND, false)
                ed.putBoolean(KEY_LIVE_UPDATES, false)
                ed.putBoolean(KEY_LIVE_ALERTS, false)
            }
            ed.apply()
        }

    var enableLiveAlerts: Boolean
        get() = prefs.getBoolean(KEY_LIVE_ALERTS, defaultSystemInfo.isColorOsOrOxygenOs)
        set(value) {
            val ed = prefs.edit().putBoolean(KEY_LIVE_ALERTS, value)
            if (value) {
                ed.putBoolean(KEY_NATIVE_ISLAND, false)
                ed.putBoolean(KEY_LIVE_UPDATES, false)
                ed.putBoolean(KEY_NOW_BAR, false)
            }
            ed.apply()
        }

    val hasAnyNativeIslandMode: Boolean
        get() = enableNativeHyperIsland || enableLiveUpdates || enableNowBar || enableLiveAlerts

    var islandAutoHideSeconds: Int
        get() = prefs.getInt(KEY_ISLAND_DURATION, 6)
        set(value) = prefs.edit().putInt(KEY_ISLAND_DURATION, value.coerceIn(3, 20)).apply()

    var appUiTheme: AppUiTheme
        get() = AppUiTheme.fromPref(prefs.getString(KEY_APP_UI_THEME, null))
        set(value) = prefs.edit().putString(KEY_APP_UI_THEME, value.prefValue).apply()

    var batteryDisplayMode: BatteryDisplayMode
        get() = BatteryDisplayMode.fromPref(prefs.getString(KEY_BATTERY_DISPLAY_MODE, null))
        set(value) = prefs.edit().putString(KEY_BATTERY_DISPLAY_MODE, value.prefValue).apply()

    var batteryColorTheme: BatteryColorTheme
        get() = BatteryColorTheme.fromPref(prefs.getString(KEY_BATTERY_COLOR_THEME, null))
        set(value) = prefs.edit().putString(KEY_BATTERY_COLOR_THEME, value.prefValue).apply()

    var aodDisplayStyle: AodDisplayStyle
        get() = AodDisplayStyle.fromPref(prefs.getString(KEY_AOD_DISPLAY_STYLE, null))
        set(value) = prefs.edit().putString(KEY_AOD_DISPLAY_STYLE, value.prefValue).apply()

    var twsIslandLayoutMode: TwsIslandLayoutMode
        get() = TwsIslandLayoutMode.fromPref(prefs.getString(KEY_TWS_ISLAND_LAYOUT, null))
        set(value) = prefs.edit().putString(KEY_TWS_ISLAND_LAYOUT, value.prefValue).apply()

    var enableGenericHeadphones: Boolean
        get() = prefs.getBoolean(KEY_ENABLE_GENERIC_HEADPHONES, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLE_GENERIC_HEADPHONES, value).apply()

    var bluetoothDenylist: Set<String>
        get() = (prefs.getStringSet(KEY_BLUETOOTH_DENYLIST, emptySet()) ?: emptySet())
            .map { it.uppercase() }
            .toSet()
        set(value) = prefs.edit().putStringSet(KEY_BLUETOOTH_DENYLIST, value.map { it.uppercase() }.toSet()).apply()

    fun isDeviceDenied(mac: String?): Boolean {
        if (mac.isNullOrBlank()) return false
        return mac.uppercase() in bluetoothDenylist
    }

    fun toggleDeviceDenied(mac: String): Boolean {
        val norm = mac.uppercase()
        val current = bluetoothDenylist.toMutableSet()
        val nowDenied = if (norm in current) {
            current.remove(norm)
            false
        } else {
            current.add(norm)
            true
        }
        bluetoothDenylist = current
        return nowDenied
    }

    var manualModelPref: String
        get() = prefs.getString(KEY_MANUAL_MODEL, "auto") ?: "auto"
        set(value) = prefs.edit().putString(KEY_MANUAL_MODEL, value).apply()

    var statsBlockOrder: List<String>
        get() {
            val raw = prefs.getString(KEY_STATS_BLOCK_ORDER, null)
            if (raw.isNullOrBlank() || raw == LEGACY_STATS_BLOCK_ORDER) {
                return DEFAULT_STATS_BLOCKS
            }
            val saved = raw.split(",")
                .map { it.trim() }
                .filter { it in DEFAULT_STATS_BLOCKS }
                .distinct()
            val missing = DEFAULT_STATS_BLOCKS.filter { it !in saved }
            return saved + missing
        }
        set(value) {
            val cleaned = value.filter { it in DEFAULT_STATS_BLOCKS }.distinct()
            val finalOrder = cleaned + DEFAULT_STATS_BLOCKS.filter { it !in cleaned }
            prefs.edit().putString(KEY_STATS_BLOCK_ORDER, finalOrder.joinToString(",")).apply()
        }

    var lastConnectedDeviceName: String
        get() = prefs.getString(KEY_LAST_CONNECTED_DEVICE_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_CONNECTED_DEVICE_NAME, value).apply()

    var lastConnectedModelPref: String
        get() = prefs.getString(KEY_LAST_CONNECTED_MODEL_PREF, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_CONNECTED_MODEL_PREF, value).apply()

    fun rememberLastConnectedDevice(deviceName: String, model: HeadphoneModel) {
        prefs.edit()
            .putString(KEY_LAST_CONNECTED_DEVICE_NAME, deviceName)
            .putString(KEY_LAST_CONNECTED_MODEL_PREF, model.prefValue)
            .apply()
    }

    fun resolveLastConnectedModel(): HeadphoneModel {
        HeadphoneModel.fromPref(lastConnectedModelPref)?.let { return it }
        if (lastConnectedDeviceName.isNotBlank()) {
            return HeadphoneModel.detectFromName(lastConnectedDeviceName)
        }
        return resolveModel("ACCENTUM Plus")
    }

    fun resolveModel(deviceName: String?): HeadphoneModel {
        return HeadphoneModel.fromPref(manualModelPref) ?: HeadphoneModel.detectFromName(deviceName)
    }

    fun resolveTestModel(): HeadphoneModel {
        return HeadphoneModel.fromPref(testModeModelPref) ?: HeadphoneModel.ACCENTUM_PLUS
    }

    fun matchesDevice(name: String?, address: String?): Boolean {
        if (isDeviceDenied(address)) return false
        val pinnedMac = targetDeviceMac.trim()
        if (pinnedMac.isNotEmpty() && address != null) {
            return pinnedMac.equals(address, ignoreCase = true)
        }
        val deviceName = name?.lowercase() ?: return false
        val keywords = targetNameFilter
            .split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }

        if (keywords.isEmpty()) return true
        return keywords.any { keyword -> deviceName.contains(keyword) }
    }

    @SuppressLint("MissingPermission")
    fun matchesBluetoothDevice(device: BluetoothDevice): Boolean {
        val mac = device.address
        val name = runCatching { device.name }.getOrNull()
        if (isDeviceDenied(mac)) return false
        val pinnedMac = targetDeviceMac.trim()
        if (pinnedMac.isNotEmpty() && mac != null) {
            return pinnedMac.equals(mac, ignoreCase = true)
        }
        if (matchesDevice(name, mac)) return true
        if (!enableGenericHeadphones) return false

        val lower = name?.lowercase()?.trim().orEmpty()
        if (lower.isBlank()) return false
        if (NON_HEADPHONE_NAME_PATTERNS.any { lower.contains(it) }) return false

        val btClass = runCatching { device.bluetoothClass }.getOrNull()
        val devClass = btClass?.deviceClass ?: -1
        val majorClass = btClass?.majorDeviceClass ?: -1
        if (majorClass != BluetoothClass.Device.Major.AUDIO_VIDEO) return false

        return when (devClass) {
            BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES,
            BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
            BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO -> true
            BluetoothClass.Device.AUDIO_VIDEO_UNCATEGORIZED -> {
                GENERIC_HEADPHONE_HINTS.any { lower.contains(it) }
            }
            else -> false
        }
    }

    fun getCustomEqPresets(): List<CustomEqPreset> {
        val raw = prefs.getString(KEY_CUSTOM_EQ_PRESETS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    val bArr = obj.optJSONArray("bands") ?: continue
                    if (name.isBlank() || bArr.length() != 5) continue
                    val bands = (0 until 5).map { bArr.optInt(it, 0).coerceIn(-60, 60) }
                    add(CustomEqPreset(name, bands))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomEqPreset(name: String, bands: List<Int>): List<CustomEqPreset> {
        val cleanName = name.trim().take(28)
        if (cleanName.isBlank() || bands.size != 5) return getCustomEqPresets()
        val clamped = bands.map { it.coerceIn(-60, 60) }
        val current = getCustomEqPresets().toMutableList()
        val idx = current.indexOfFirst { it.name.equals(cleanName, ignoreCase = true) }
        if (idx >= 0) {
            current[idx] = CustomEqPreset(cleanName, clamped)
        } else {
            current.add(CustomEqPreset(cleanName, clamped))
        }
        persistCustomEqPresets(current)
        return current
    }

    fun deleteCustomEqPreset(name: String): List<CustomEqPreset> {
        val updated = getCustomEqPresets().filterNot { it.name.equals(name, ignoreCase = true) }
        persistCustomEqPresets(updated)
        return updated
    }

    private fun persistCustomEqPresets(list: List<CustomEqPreset>) {
        val arr = JSONArray()
        list.forEach { preset ->
            val obj = JSONObject()
            obj.put("name", preset.name)
            val bArr = JSONArray()
            preset.bands.forEach { bArr.put(it) }
            obj.put("bands", bArr)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_CUSTOM_EQ_PRESETS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "sennheiser_hyper_island_prefs"
        private const val KEY_TARGET_MAC = "target_device_mac"
        private const val KEY_LAST_CONNECTED_DEVICE_NAME = "last_connected_device_name"
        private const val KEY_LAST_CONNECTED_MODEL_PREF = "last_connected_model_pref"
        private const val KEY_NAME_FILTER = "target_name_filter"
        private const val KEY_NATIVE_ISLAND = "enable_native_hyper_island"
        private const val KEY_CUSTOM_EXPANDED_CARD = "enable_custom_expanded_card"
        private const val KEY_OVERLAY_FALLBACK = "enable_overlay_fallback"
        private const val KEY_TEST_MODE = "enable_test_mode"
        private const val KEY_TEST_MODE_MODEL = "test_mode_model"
        private const val KEY_CUSTOM_OUTPUT_MENU = "enable_custom_output_menu"
        private const val KEY_LOW_BATTERY_ALERTS = "enable_low_battery_alerts"
        private const val KEY_LOW_BATTERY_STEP_MODE = "low_battery_step_mode"
        private const val KEY_LOW_BATTERY_THRESHOLDS_5 = "low_battery_thresholds_5"
        private const val KEY_LOW_BATTERY_THRESHOLDS_10 = "low_battery_thresholds_10"
        const val STEP_MODE_AUTO = "auto"
        const val STEP_MODE_5 = "5"
        const val STEP_MODE_10 = "10"
        val ALLOWED_THRESHOLDS_5 = listOf(25, 20, 15, 10, 5)
        val ALLOWED_THRESHOLDS_10 = listOf(30, 20, 10)
        val DEFAULT_THRESHOLDS_5 = listOf(15, 10, 5)
        val DEFAULT_THRESHOLDS_10 = listOf(20, 10)
        private const val KEY_HYPEROS_FLOATING_BAR = "enable_hyperos_floating_bar"
        private const val KEY_ONEUI_FLOATING_BAR = "enable_oneui_floating_bar"
        private const val KEY_FLOATING_BAR_POSITION = "floating_bar_position"
        private const val KEY_EXPRESSIVE_FLOATING_BAR = "enable_expressive_floating_bar"
        private const val KEY_LIVE_UPDATES = "enable_live_updates"
        private const val KEY_NOW_BAR = "enable_now_bar"
        private const val KEY_LIVE_ALERTS = "enable_live_alerts"
        private const val KEY_LIVE_CARD_STYLE = "live_card_style"
        private const val KEY_ISLAND_DURATION = "island_auto_hide_seconds"
        private const val KEY_APP_UI_THEME = "app_ui_theme"
        private const val KEY_BATTERY_DISPLAY_MODE = "battery_display_mode"
        private const val KEY_BATTERY_COLOR_THEME = "battery_color_theme"
        private const val KEY_AOD_DISPLAY_STYLE = "aod_display_style"
        private const val KEY_TWS_ISLAND_LAYOUT = "tws_island_layout_mode"
        private const val KEY_ENABLE_GENERIC_HEADPHONES = "enable_generic_headphones"
        private const val KEY_BLUETOOTH_DENYLIST = "bluetooth_denylist"
        private const val KEY_MANUAL_MODEL = "manual_headphone_model"
        private const val KEY_STATS_BLOCK_ORDER = "stats_block_order"
        private const val KEY_CUSTOM_EQ_PRESETS = "sennheiser_custom_eq_presets"
        private const val LEGACY_STATS_BLOCK_ORDER = "STATUS,SMART_CONTROL,ANC,MEDIA"
        val DEFAULT_STATS_BLOCKS = listOf("MEDIA", "ANC", "STATUS", "SMART_CONTROL")
        private val LEGACY_DEFAULT_FILTERS = setOf(
            "ACCENTUM Plus,ACCENTUM,MOMENTUM 4,MOMENTUM 5,MOMENTUM,Sennheiser",
            "ACCENTUM Plus,ACCENTUM,MOMENTUM 4,MOMENTUM 5,MOMENTUM,Sennheiser,Space One,Space One Pro,Space 2,Space Q45,Space A40,soundcore,WH-1000XM,WF-1000XM,WH-CH730N,WH-CH720N,WH-CH710N,WH-CH700N,WH-CH530,WH-CH520,WH-CH",
            "ACCENTUM Plus,ACCENTUM,MOMENTUM 4,MOMENTUM 5,MOMENTUM,Sennheiser,Space One,Space One Pro,Space 2,Space 2 Pro,Space Q45,soundcore,WH-1000XM,WH-CH730N,WH-CH720N,WH-CH710N,WH-CH700N,WH-CH530,WH-CH520,WH-CH",
            "ACCENTUM Plus,ACCENTUM,MOMENTUM 4,MOMENTUM 5,MOMENTUM,Sennheiser,Space One,Space One Pro,Space 2,Space 2 Pro,Space Q45,soundcore,WH-1000XM,WH-CH730N,WH-CH720N,WH-CH710N,WH-CH700N,WH-CH530,WH-CH520,WH-CH,JBL Tour One,JBL Live 770,JBL Live 670,JBL Tune 780,JBL Tune 770,JBL Tune 730,JBL Tune 720",
            "ACCENTUM Plus,ACCENTUM,MOMENTUM 4,MOMENTUM 5,MOMENTUM,Sennheiser,Space One,Space One Pro,Space 2,Space 2 Pro,Space Q45,soundcore,WH-1000XM,WH-CH730N,WH-CH720N,WH-CH710N,WH-CH700N,WH-CH530,WH-CH520,WH-CH,JBL Tour One,JBL Live 770,JBL Live 670,JBL Tune 780,JBL Tune 770,JBL Tune 730,JBL Tune 720,HOCO W35,HOCO W45,HOCO W55,HOCO W65,Hoco,Redmi Buds,Xiaomi Buds,WF-1000XM,LinkBuds,MOMENTUM TW,MOMENTUM True Wireless,ACCENTUM TW,ACCENTUM True Wireless"
        )
        private val NON_HEADPHONE_NAME_PATTERNS = listOf(
            "bt-car", "car kit", "carkit", "car audio", "fm-", "fm ", "aux",
            "adapter", "dongle", "receiver", "transmitter", "speaker", "soundbar",
            "jbl flip", "jbl charge", "jbl go", "jbl clip", "jbl boombox",
            "jbl pulse", "jbl xtreme", "jbl partybox", "mi tv", "smart tv",
            "watch", "mi band", "smart band", "gamepad", "controller",
            "keyboard", "mouse", "eb01", "bt-music", "handsfree", "obd"
        )
        private val GENERIC_HEADPHONE_HINTS = listOf(
            "buds", "pods", "tws", "earbuds", "headphone", "headset", "earphone",
            "freebuds", "enco", "airpods", "galaxy buds", "pixel buds", "nothing ear",
            "cmf", "qcy", "haylou", "soundpeats", "jabra", "bose", "beats",
            "marshall major", "marshall minor", "marshall motif", "anker", "ugreen",
            "baseus", "edifier", "moondrop", "1more", "shokz", "sennheiser", "sony", "jbl"
        )
        const val DEFAULT_NAME_FILTER = "ACCENTUM Plus,ACCENTUM,MOMENTUM 4,MOMENTUM 5,MOMENTUM,Sennheiser,Space One,Space One Pro,Space 2,Space 2 Pro,Space Q45,soundcore,WH-1000XM,WH-CH730N,WH-CH720N,WH-CH710N,WH-CH700N,WH-CH530,WH-CH520,WH-CH,JBL Tour One,JBL Live 770,JBL Live 670,JBL Tune 780,JBL Tune 770,JBL Tune 730,JBL Tune 720,HOCO W35,HOCO W45,HOCO W55,HOCO W65,Hoco,Redmi Buds,Xiaomi Buds,WF-1000XM,LinkBuds,MOMENTUM TW,MOMENTUM True Wireless,ACCENTUM TW,ACCENTUM True Wireless,Liberty 4 NC,Liberty 4,Space A40,P40i,WF-C710N,WF-C700N,WF-C510,JBL Tour Pro,JBL Live Beam,JBL Tune Beam"
    }
}
