package com.sennheiser.hyperisland.design

import android.content.Context
import android.os.Build
import androidx.annotation.DrawableRes
import com.sennheiser.hyperisland.R
import com.sennheiser.hyperisland.model.AppUiTheme

// One UI 9 palette and geometry are derived from Revilo-Dev/OneUI9-Toolkit (MIT).
// See THIRD_PARTY_NOTICES.md for the upstream copyright and license.
enum class SystemVendor(val label: String, val shortLabel: String) {
    HYPER_OS("Xiaomi HyperOS", "HyperOS"),
    ONE_UI("Samsung One UI", "One UI"),
    STOCK_ANDROID("Android", "Android")
}

data class SystemUiInfo(
    val vendor: SystemVendor,
    val osVersion: String,
    val manufacturer: String,
    val isXiaomi: Boolean,
    val isSamsung: Boolean
) {
    val isHyperOs: Boolean get() = vendor == SystemVendor.HYPER_OS
    val isOneUi: Boolean get() = vendor == SystemVendor.ONE_UI
    val displayName: String get() = "${vendor.label} · $osVersion"
}

object SystemUiDetector {

    fun detect(): SystemUiInfo {
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val hyperOsVersion = property("ro.mi.os.version.name")
            .ifBlank { property("ro.miui.ui.version.name") }
        val oneUiVersion = property("ro.build.version.oneui")
            .ifBlank { property("ro.build.version.sem") }

        val isXiaomi = manufacturer.equals("Xiaomi", ignoreCase = true) ||
            brand.equals("Xiaomi", ignoreCase = true) ||
            brand.equals("Redmi", ignoreCase = true) ||
            brand.equals("POCO", ignoreCase = true) ||
            hyperOsVersion.isNotBlank()
        val isSamsung = manufacturer.equals("samsung", ignoreCase = true) ||
            brand.equals("samsung", ignoreCase = true) ||
            oneUiVersion.isNotBlank()

        val vendor = when {
            isXiaomi -> SystemVendor.HYPER_OS
            isSamsung -> SystemVendor.ONE_UI
            else -> SystemVendor.STOCK_ANDROID
        }
        val version = when (vendor) {
            SystemVendor.HYPER_OS -> hyperOsVersion.ifBlank { Build.VERSION.RELEASE.orEmpty() }
            SystemVendor.ONE_UI -> oneUiVersion.ifBlank { Build.VERSION.RELEASE.orEmpty() }
            SystemVendor.STOCK_ANDROID -> Build.VERSION.RELEASE.orEmpty()
        }
        return SystemUiInfo(vendor, version, manufacturer, isXiaomi, isSamsung)
    }

    private fun property(key: String): String {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val get = clazz.getMethod("get", String::class.java, String::class.java)
            (get.invoke(null, key, "") as? String).orEmpty()
        } catch (_: Throwable) {
            ""
        }
    }
}

data class DesignTokens(
    val vendor: SystemVendor,
    val accent: Int,
    val onAccent: Int,
    val background: Int,
    val surface: Int,
    val surfaceVariant: Int,
    val glassSurface: Int = surface,
    val glassBorder: Int = 0x1FFFFFFF,
    val onBackground: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val success: Int,
    val warning: Int,
    val danger: Int,
    val islandBackground: Int,
    val islandStroke: Int,
    val islandCornerDp: Int,
    val cardCornerDp: Int,
    val controlCornerDp: Int,
    val fontFamily: String,
    val outline: Int = 0xFF777777.toInt(),
    val navSurface: Int = surfaceVariant,
    val navSelected: Int = 0xFF404042.toInt()
)

object DesignSystem {

    private val hyperOsTokens = DesignTokens(
        vendor = SystemVendor.HYPER_OS,
        accent = 0xFF007BE5.toInt(),
        onAccent = 0xFFFFFFFF.toInt(),
        background = 0xFF000000.toInt(),
        surface = 0xFF14171D.toInt(),
        surfaceVariant = 0xFF1E232C.toInt(),
        glassSurface = 0xD914171D.toInt(),
        glassBorder = 0x33FFFFFF,
        onBackground = 0xFFFFFFFF.toInt(),
        onSurface = 0xFFFFFFFF.toInt(),
        onSurfaceVariant = 0xFFA8B0BC.toInt(),
        success = 0xFF34C759.toInt(),
        warning = 0xFFFF9F0A.toInt(),
        danger = 0xFFFF3B30.toInt(),
        islandBackground = 0xF211171F.toInt(),
        islandStroke = 0x33FFFFFF,
        islandCornerDp = 32,
        cardCornerDp = 26,
        controlCornerDp = 16,
        fontFamily = "sans-serif",
        outline = 0xFF424244.toInt(),
        navSurface = 0xFF14171D.toInt(),
        navSelected = 0xFF262A33.toInt()
    )

    private val oneUiTokens = DesignTokens(
        vendor = SystemVendor.ONE_UI,
        accent = 0xFF3E91FF.toInt(),
        onAccent = 0xFFFFFFFF.toInt(),
        background = 0xFF000000.toInt(),
        surface = 0xFF171717.toInt(),
        surfaceVariant = 0xFF2E2E30.toInt(),
        glassSurface = 0xDC2E2E30.toInt(),
        glassBorder = 0x33FFFFFF,
        onBackground = 0xFFF9F7FA.toInt(),
        onSurface = 0xFFF9F7FA.toInt(),
        onSurfaceVariant = 0xFFD0C9D2.toInt(),
        success = 0xFF32D74B.toInt(),
        warning = 0xFFFF9F0A.toInt(),
        danger = 0xFFFF453A.toInt(),
        islandBackground = 0xF22E2E30.toInt(),
        islandStroke = 0x33FFFFFF,
        islandCornerDp = 28,
        cardCornerDp = 26,
        controlCornerDp = 18,
        fontFamily = "samsung-one-ui",
        outline = 0xFF777777.toInt(),
        navSurface = 0xFF2E2E30.toInt(),
        navSelected = 0xFF404042.toInt()
    )

    private val smartControlTokens = hyperOsTokens.copy(
        vendor = SystemVendor.STOCK_ANDROID,
        accent = 0xFF009CDE.toInt(),
        islandBackground = 0xF50B0D12.toInt(),
        islandCornerDp = 34,
        fontFamily = "sans-serif"
    )

    fun forVendor(vendor: SystemVendor): DesignTokens = when (vendor) {
        SystemVendor.HYPER_OS -> hyperOsTokens
        SystemVendor.ONE_UI -> oneUiTokens
        SystemVendor.STOCK_ANDROID -> hyperOsTokens
    }

    fun forTheme(
        theme: AppUiTheme,
        context: Context,
        detected: SystemUiInfo = SystemUiDetector.detect()
    ): DesignTokens {
        return when (theme) {
            AppUiTheme.AUTO -> forVendor(detected.vendor)
            AppUiTheme.HYPER_OS -> hyperOsTokens
            AppUiTheme.ONE_UI -> oneUiTokens
            AppUiTheme.SMART_CONTROL -> smartControlTokens
            AppUiTheme.MATERIAL_YOU -> forVendor(detected.vendor)
        }
    }

    fun resolveTheme(theme: AppUiTheme, detected: SystemUiInfo): AppUiTheme {
        return if (theme == AppUiTheme.AUTO) {
            when (detected.vendor) {
                SystemVendor.ONE_UI -> AppUiTheme.ONE_UI
                else -> AppUiTheme.HYPER_OS
            }
        } else {
            theme
        }
    }

    fun resolveVendor(theme: AppUiTheme, detected: SystemUiInfo): SystemVendor {
        return when (theme) {
            AppUiTheme.AUTO -> detected.vendor
            AppUiTheme.HYPER_OS -> SystemVendor.HYPER_OS
            AppUiTheme.ONE_UI -> SystemVendor.ONE_UI
            AppUiTheme.SMART_CONTROL, AppUiTheme.MATERIAL_YOU -> detected.vendor
        }
    }
}

object DesignAssets {

    data class Pack(
        val vendor: SystemVendor,
        @DrawableRes val notificationIcon: Int,
        @DrawableRes val liveUpdateIcon: Int,
        @DrawableRes val nowBarIcon: Int,
        @DrawableRes val batteryIcon: Int,
        @DrawableRes val ancOn: Int,
        @DrawableRes val ancTransparency: Int,
        @DrawableRes val ancOff: Int,
        @DrawableRes val islandBackground: Int,
        @DrawableRes val cardBackground: Int
    )

    private val hyperOsPack = Pack(
        vendor = SystemVendor.HYPER_OS,
        notificationIcon = R.drawable.ic_hyperos_live_update,
        liveUpdateIcon = R.drawable.ic_hyperos_live_update,
        nowBarIcon = R.drawable.ic_hyperos_now_bar,
        batteryIcon = R.drawable.ic_hyperos_battery,
        ancOn = R.drawable.ic_hyperos_anc_on,
        ancTransparency = R.drawable.ic_hyperos_anc_transparency,
        ancOff = R.drawable.ic_hyperos_anc_off,
        islandBackground = R.drawable.bg_hyperos_island,
        cardBackground = R.drawable.bg_hyperos_card
    )

    private val oneUiPack = Pack(
        vendor = SystemVendor.ONE_UI,
        notificationIcon = R.drawable.ic_oneui_live_update,
        liveUpdateIcon = R.drawable.ic_oneui_live_update,
        nowBarIcon = R.drawable.ic_oneui_now_bar,
        batteryIcon = R.drawable.ic_oneui_battery,
        ancOn = R.drawable.ic_oneui_anc_on,
        ancTransparency = R.drawable.ic_oneui_anc_transparency,
        ancOff = R.drawable.ic_oneui_anc_off,
        islandBackground = R.drawable.bg_oneui_island,
        cardBackground = R.drawable.bg_oneui_card
    )

    fun forVendor(vendor: SystemVendor): Pack = when (vendor) {
        SystemVendor.ONE_UI -> oneUiPack
        else -> hyperOsPack
    }
}
