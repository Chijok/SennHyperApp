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
 * WITHOUT ProgressStyle (avoiding the cluttered duplicate progress bar).
 * Uses officially promoted-eligible Standard / BigTextStyle templates with setRequestPromotedOngoing(true).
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

        // Clean concise title & body without subText header clutter (prevents overlapping largeIcon)
        val batteryPart = if (state.batteryLevel in 0..100) "${state.batteryLevel}%" else ""
        val cleanTitle = if (batteryPart.isNotBlank()) "${state.model.displayName} · $batteryPart" else state.model.displayName
        val singleLineBody = buildString {
            if (state.codecName.isNotBlank()) append(state.codecName)
            if (isNotEmpty()) append(" · ")
            append(state.ancMode.fullLabel)
            if (state.batteryLevel in 0..100) append(" · ≈ ${state.estimatedHoursLeft} год")
        }
        builder.setContentTitle(cleanTitle)
        builder.setContentText(singleLineBody)

        if (!useCompactStyle) {
            // Design 2: 2-line expanded BigTextStyle (no progress bar)
            val twoLineBody = buildString {
                if (state.codecName.isNotBlank()) {
                    append(state.codecName)
                    if (state.batteryLevel in 0..100) append(" · ≈ ${state.estimatedHoursLeft} год")
                    append("\n")
                }
                append(state.ancMode.fullLabel)
            }
            builder.setStyle(Notification.BigTextStyle().bigText(twoLineBody))
        }

        applyPlatformPromotion(builder, state)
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
        state: HeadphoneState
    ) {
        if (Build.VERSION.SDK_INT < 36) return
        try {
            runCatching {
                builder.javaClass
                    .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                    .invoke(builder, true)
            }

            val critical = if (state.batteryLevel in 0..100) {
                "${state.batteryLevel}% · ${state.ancMode.shortLabel}"
            } else {
                state.ancMode.shortLabel
            }
            runCatching {
                builder.javaClass
                    .getMethod("setShortCriticalText", CharSequence::class.java)
                    .invoke(builder, critical)
            }
        } catch (t: Throwable) {
            Log.d(TAG, "Platform live updates unavailable: ${t.message}")
        }
    }

    private const val TAG = "LiveUpdatesCompat"
}
