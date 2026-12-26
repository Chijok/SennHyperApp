package com.sennheiser.hyperisland.island

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import com.sennheiser.hyperisland.R
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.model.TwsIslandLayoutMode

/**
 * Wires ongoing headphone notifications into Android 16/17 Live Updates and Samsung One UI 7/8/9 Now Bar
 * without ProgressStyle (no duplicate progress bar).
 *
 * Supports 2 styles:
 * - Compact (`useCompactStyle = true`): ultra-clean pill ("84%") and concise 1-line card.
 * - Expanded (`useCompactStyle = false`): battery-first title ("84% · ACCENTUM Plus") and 2-line BigTextStyle details.
 *
 * When `enableNowBar` is true, also attaches Samsung's native `android.ongoingActivityNoti.*` extras
 * alongside the standard Android 16/17 Live Updates API so One UI Now Bar & AOD pick up the chip,
 * colors, primary/secondary text, and action buttons.
 */
object LiveUpdatesCompat {

    fun isPlatformLiveUpdatesSupported(): Boolean = Build.VERSION.SDK_INT >= 36

    fun canPostPromotedNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        return try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.javaClass.getMethod("canPostPromotedNotifications").invoke(manager) as? Boolean ?: false
        } catch (_: Throwable) {
            false
        }
    }

    fun openPromotedNotificationSettings(context: Context) {
        val dedicatedAction = try {
            Settings::class.java
                .getField("ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS")
                .get(null) as? String
        } catch (_: Throwable) {
            "android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS"
        }
        if (!dedicatedAction.isNullOrBlank()) {
            val intent = Intent(dedicatedAction)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
        val fallback = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    }

    fun formatTwsBatteryLine(context: Context, state: HeadphoneState): String {
        return buildList {
            if (state.leftBattery in 0..100) add("L ${state.leftBattery}%${if (state.leftCharging) "⚡" else ""}")
            if (state.caseBattery in 0..100) add("${context.getString(R.string.tws_case_short)} ${state.caseBattery}%${if (state.caseCharging) "⚡" else ""}")
            if (state.rightBattery in 0..100) add("R ${state.rightBattery}%${if (state.rightCharging) "⚡" else ""}")
        }.joinToString(" · ")
    }

    fun formatCriticalText(
        context: Context,
        mode: BatteryDisplayMode,
        state: HeadphoneState,
        twsLayoutMode: TwsIslandLayoutMode = TwsIslandLayoutMode.SPLIT_BUDS
    ): String {
        if (!state.isConnected) return "✕"
        val isSplitTws = state.hasTwsSplitBattery && twsLayoutMode == TwsIslandLayoutMode.SPLIT_BUDS &&
            state.leftBattery in 0..100 && state.rightBattery in 0..100
        val effMin = state.effectiveMinBattery
        val batteryPart = when {
            isSplitTws -> "L${state.leftBattery} R${state.rightBattery}"
            effMin in 0..100 -> "${effMin}%"
            state.model.supportsAnc -> state.ancDisplayShortLabel(context)
            else -> "—"
        }
        return when (mode) {
            BatteryDisplayMode.LEFT_TEXT_CLEAN_RING -> {
                if (state.model.supportsAnc && isSplitTws) {
                    "${state.leftBattery}|${state.rightBattery} ${state.ancDisplayShortLabel(context)}"
                } else if (state.model.supportsAnc && effMin in 0..100) {
                    "${effMin}% ${state.ancDisplayShortLabel(context)}"
                } else {
                    batteryPart
                }
            }
            BatteryDisplayMode.INSIDE_RING_ONLY -> {
                if (state.model.supportsAnc) state.ancDisplayShortLabel(context)
                else if (isSplitTws) "L${state.leftBattery} R${state.rightBattery}"
                else if (effMin in 0..100) context.getString(R.string.hours_approx_short_fmt, state.estimatedHoursLeft)
                else batteryPart
            }
            else -> batteryPart
        }
    }

    fun apply(
        context: Context,
        builder: Notification.Builder,
        state: HeadphoneState,
        enableLiveUpdates: Boolean,
        enableNowBar: Boolean,
        enableLiveAlerts: Boolean = false,
        useCompactStyle: Boolean = true,
        displayMode: BatteryDisplayMode = BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT,
        twsLayoutMode: TwsIslandLayoutMode = TwsIslandLayoutMode.SPLIT_BUDS,
        smallIcon: Icon? = null,
        trackerIcon: Icon? = null,
        barColor: Int = 0xFF3E91FF.toInt()
    ): Notification.Builder {
        val shouldPromote = enableLiveUpdates || enableNowBar || enableLiveAlerts
        if (!shouldPromote) return builder

        // Mandatory for Android 16/17 Live Updates & One UI 8/9 Now Bar promotion (even in test mode)
        builder.setOngoing(true)
        builder.setOnlyAlertOnce(true)
        builder.setCategory(Notification.CATEGORY_STATUS)
        builder.setVisibility(Notification.VISIBILITY_PUBLIC)
        builder.setColor(barColor)
        builder.setWhen(System.currentTimeMillis())
        builder.setShowWhen(true)
        if (smallIcon != null) {
            builder.setSmallIcon(smallIcon)
        }

        val primaryTitle: String
        val secondarySubtitle: String
        val criticalText: String

        if (!state.isConnected) {
            primaryTitle = context.getString(R.string.status_disconnected)
            secondarySubtitle = context.getString(R.string.status_headphones_disconnected)
            criticalText = "✕"
            builder.setContentTitle(primaryTitle)
            builder.setContentText(secondarySubtitle)
            applyPlatformPromotion(builder, criticalText)
        } else {
            val effMin = state.effectiveMinBattery
            val batteryPart = if (effMin in 0..100) "${effMin}%" else if (state.model.supportsAnc) state.ancDisplayShortLabel(context) else "—"
            val twsLine = if (state.hasTwsSplitBattery) formatTwsBatteryLine(context, state) else ""
            criticalText = formatCriticalText(context, displayMode, state, twsLayoutMode)

            if (useCompactStyle) {
                // Compact Live Update: TWS shows L/Case/R in title, over-ear shows single %
                primaryTitle = twsLine.ifBlank { batteryPart }
                secondarySubtitle = buildString {
                    append(state.model.displayName)
                    if (state.effectiveCodecLabel.isNotBlank()) append(" · ${state.effectiveCodecLabel}")
                }
                builder.setContentTitle(primaryTitle)
                builder.setContentText(secondarySubtitle)
            } else if (twsLine.isNotBlank()) {
                // Expanded Live Update for TWS: Model title, Line 1 = L/Case/R, Line 2 = Codec · Runtime
                primaryTitle = state.model.displayName
                val runtimeLine = if (effMin in 0..100) context.getString(R.string.hours_runtime_fmt, state.estimatedHoursLeft) else ""
                val metaLine = listOf(state.effectiveCodecLabel, runtimeLine).filter { it.isNotBlank() }.joinToString(" · ")
                val twoLines = listOf(twsLine, metaLine).filter { it.isNotBlank() }.joinToString("\n")
                secondarySubtitle = twsLine
                builder.setContentTitle(primaryTitle)
                builder.setContentText(twsLine)
                if (twoLines.contains("\n")) {
                    builder.setStyle(Notification.BigTextStyle().bigText(twoLines))
                }
            } else {
                // Expanded Live Update for Over-Ear: battery + model in title, codec + estimated runtime in body
                primaryTitle = "$batteryPart · ${state.model.displayName}"
                val runtimeLine = if (effMin in 0..100) context.getString(R.string.hours_runtime_fmt, state.estimatedHoursLeft) else ""
                val singleLine = listOf(state.effectiveCodecLabel, runtimeLine).filter { it.isNotBlank() }.joinToString(" · ")
                val twoLines = listOf(state.effectiveCodecLabel, runtimeLine).filter { it.isNotBlank() }.joinToString("\n")
                secondarySubtitle = singleLine
                builder.setContentTitle(primaryTitle)
                builder.setContentText(singleLine)
                if (twoLines.contains("\n")) {
                    builder.setStyle(Notification.BigTextStyle().bigText(twoLines))
                }
            }

            applyPlatformPromotion(builder, criticalText)
        }

        runCatching {
            val extras = Bundle().apply {
                putBoolean("android.requestPromotedOngoing", true)
                putBoolean("android.liveUpdate", true)
                if (enableNowBar) {
                    // Samsung One UI 7/8/9 native Ongoing Activity / Now Bar extras
                    putInt("android.ongoingActivityNoti.style", 1)
                    putString("android.ongoingActivityNoti.primaryInfo", primaryTitle)
                    putString("android.ongoingActivityNoti.secondaryInfo", secondarySubtitle)
                    putString("android.ongoingActivityNoti.chipExpandedText", criticalText)
                    putInt("android.ongoingActivityNoti.chipBgColor", barColor)
                    if (smallIcon != null) {
                        putParcelable("android.ongoingActivityNoti.chipIcon", smallIcon)
                    }
                    putString("android.ongoingActivityNoti.nowbarPrimaryInfo", primaryTitle)
                    putString("android.ongoingActivityNoti.nowbarSecondaryInfo", secondarySubtitle)
                    putInt("android.ongoingActivityNoti.actionType", 1)
                    putInt("android.ongoingActivityNoti.actionPrimarySet", 0)
                }
            }
            builder.addExtras(extras)
        }
        return builder
    }

    private fun applyPlatformPromotion(
        builder: Notification.Builder,
        criticalText: String
    ) {
        if (Build.VERSION.SDK_INT < 36) return
        try {
            runCatching {
                builder.javaClass
                    .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                    .invoke(builder, true)
            }
            // Direct API 36+ call (with reflection fallback) so status-bar chip displays "84%" cleanly
            runCatching {
                builder.setShortCriticalText(criticalText)
            }.onFailure {
                runCatching {
                    builder.javaClass
                        .getMethod("setShortCriticalText", CharSequence::class.java)
                        .invoke(builder, criticalText)
                }
            }
        } catch (t: Throwable) {
            Log.d(TAG, "Platform live updates unavailable: ${t.message}")
        }
    }

    private const val TAG = "LiveUpdatesCompat"
}
