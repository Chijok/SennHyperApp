package com.sennheiser.hyperisland.island

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.HeadphoneState

/**
 * Wires ongoing headphone notifications into Android 16 Live Updates and Samsung One UI Now Bar
 * without ProgressStyle (no duplicate progress bar).
 *
 * Supports 2 styles:
 * - Compact (`useCompactStyle = true`): ultra-clean pill ("84%") and concise 1-line card.
 * - Expanded (`useCompactStyle = false`): battery-first title ("84% · ACCENTUM Plus") and 2-line BigTextStyle details.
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
                .getField("ACTION_MANAGE_APP_PROMOTED_NOTIFICATIONS")
                .get(null) as? String
        } catch (_: Throwable) {
            null
        }
        if (dedicatedAction != null) {
            val intent = Intent(
                dedicatedAction,
                Uri.fromParts("package", context.packageName, null)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
        val fallback = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    }

    fun formatCriticalText(mode: BatteryDisplayMode, state: HeadphoneState): String {
        if (!state.isConnected) return "✕"
        val batteryPart = if (state.batteryLevel in 0..100) "${state.batteryLevel}%" else state.ancMode.shortLabel
        return when (mode) {
            BatteryDisplayMode.LEFT_TEXT_CLEAN_RING -> {
                if (state.model.supportsAnc && state.batteryLevel in 0..100) {
                    "${state.batteryLevel}% ${state.ancMode.shortLabel}"
                } else {
                    batteryPart
                }
            }
            BatteryDisplayMode.INSIDE_RING_ONLY -> {
                if (state.model.supportsAnc) state.ancMode.shortLabel
                else if (state.batteryLevel in 0..100) "≈${state.estimatedHoursLeft}г"
                else batteryPart
            }
            else -> batteryPart
        }
    }

    fun apply(
        builder: Notification.Builder,
        state: HeadphoneState,
        enableLiveUpdates: Boolean,
        enableNowBar: Boolean,
        useCompactStyle: Boolean = true,
        displayMode: BatteryDisplayMode = BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT,
        smallIcon: Icon? = null,
        trackerIcon: Icon? = null,
        barColor: Int = 0xFF3E91FF.toInt()
    ): Notification.Builder {
        val shouldPromote = enableLiveUpdates || enableNowBar
        if (!shouldPromote) return builder

        // Mandatory for Android 16 Live Updates & One UI 8 Now Bar promotion (even in test mode)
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

        if (!state.isConnected) {
            builder.setContentTitle("Відключено")
            builder.setContentText("Навушники не підключено")
            applyPlatformPromotion(builder, state, "✕")
        } else {
            val batteryPart = if (state.batteryLevel in 0..100) "${state.batteryLevel}%" else state.ancMode.shortLabel

            if (useCompactStyle) {
                // Compact Live Update: truly 1-line body (no redundant ANC text since buttons already show active dot)
                builder.setContentTitle(batteryPart)
                val compactBody = buildString {
                    append(state.model.displayName)
                    if (state.codecName.isNotBlank()) append(" · ${state.codecName}")
                }
                builder.setContentText(compactBody)
            } else {
                // Expanded Live Update: battery + model in title, codec + estimated runtime in body (no redundant ANC text)
                builder.setContentTitle("$batteryPart · ${state.model.displayName}")
                val runtimeLine = if (state.batteryLevel in 0..100) "≈ ${state.estimatedHoursLeft} год роботи" else ""
                val singleLine = listOf(state.codecName, runtimeLine).filter { it.isNotBlank() }.joinToString(" · ")
                val twoLines = listOf(state.codecName, runtimeLine).filter { it.isNotBlank() }.joinToString("\n")
                builder.setContentText(singleLine)
                if (twoLines.contains("\n")) {
                    builder.setStyle(Notification.BigTextStyle().bigText(twoLines))
                }
            }

            applyPlatformPromotion(builder, state, formatCriticalText(displayMode, state))
        }
        runCatching {
            builder.addExtras(Bundle().apply {
                putBoolean("android.requestPromotedOngoing", true)
                putBoolean("android.liveUpdate", true)
            })
        }
        return builder
    }

    private fun applyPlatformPromotion(
        builder: Notification.Builder,
        state: HeadphoneState,
        criticalText: String
    ) {
        if (Build.VERSION.SDK_INT < 36) return
        try {
            runCatching {
                builder.javaClass
                    .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                    .invoke(builder, true)
            }
            // Direct API 36 call (with reflection fallback) so status-bar chip displays "84%" cleanly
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
