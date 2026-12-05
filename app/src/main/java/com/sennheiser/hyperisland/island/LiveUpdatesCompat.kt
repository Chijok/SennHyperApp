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

    fun apply(
        builder: Notification.Builder,
        state: HeadphoneState,
        enableLiveUpdates: Boolean,
        enableNowBar: Boolean,
        useCompactStyle: Boolean = true,
        trackerIcon: Icon? = null,
        barColor: Int = 0xFF3E91FF.toInt()
    ): Notification.Builder {
        val shouldPromote = enableLiveUpdates || enableNowBar
        if (!shouldPromote) return builder

        // Mandatory for Android 16 Live Updates & One UI 8 Now Bar promotion (even in test mode)
        builder.setOngoing(true)
        builder.setOnlyAlertOnce(true)
        builder.setCategory(Notification.CATEGORY_STATUS)

        val batteryPart = if (state.batteryLevel in 0..100) "${state.batteryLevel}%" else state.ancMode.shortLabel

        if (useCompactStyle) {
            // Compact Live Update: battery % in title so collapsed chip ALWAYS shows "84%", concise 1-line body
            builder.setContentTitle(batteryPart)
            val compactBody = buildString {
                append(state.model.displayName)
                if (state.codecName.isNotBlank()) append(" · ${state.codecName}")
                append(" · ${state.ancMode.shortLabel}")
            }
            builder.setContentText(compactBody)
        } else {
            // Expanded Live Update: battery-first title + 2-line BigTextStyle details
            builder.setContentTitle("$batteryPart · ${state.model.displayName}")
            val singleLine = buildString {
                if (state.codecName.isNotBlank()) append("${state.codecName} · ")
                append(state.ancMode.fullLabel)
                if (state.batteryLevel in 0..100) append(" · ≈ ${state.estimatedHoursLeft} год")
            }
            val twoLines = buildString {
                if (state.codecName.isNotBlank()) {
                    append(state.codecName)
                    if (state.batteryLevel in 0..100) append(" · ≈ ${state.estimatedHoursLeft} год")
                    append("\n")
                }
                append(state.ancMode.fullLabel)
            }
            builder.setContentText(singleLine)
            builder.setStyle(Notification.BigTextStyle().bigText(twoLines))
        }

        applyPlatformPromotion(builder, state, batteryPart)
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
