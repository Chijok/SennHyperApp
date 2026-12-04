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
 * Wires ongoing headphone notifications into Android 16 Live Updates and Samsung One UI Now Bar.
 *
 * Important Android 16 platform rule:
 * - Promoted Live Updates & One UI 8 Now Bar strictly REQUIRE:
 *   1) setOngoing(true) (even in test mode)
 *   2) setRequestPromotedOngoing(true) + POST_PROMOTED_NOTIFICATIONS permission
 *   3) An approved system style (ProgressStyle or Standard / BigTextStyle)
 *   4) NO setCustomContentView / RemoteViews (custom views permanently disqualify promotion!)
 * - Samsung One UI 8 Now Bar is built directly on top of Android 16 Live Updates promotion,
 *   so enabling Now Bar automatically activates Live Updates promotion under the hood.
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
        useRichProgressStyle: Boolean = true,
        trackerIcon: Icon? = null,
        barColor: Int = 0xFF3E91FF.toInt()
    ): Notification.Builder {
        // Now Bar on One UI 8 requires Android 16 Live Updates promotion to be active
        val shouldPromote = enableLiveUpdates || enableNowBar
        if (!shouldPromote) return builder

        // Mandatory for Android 16 Live Updates & Now Bar eligibility (even in test mode)
        builder.setOngoing(true)
        builder.setOnlyAlertOnce(true)
        builder.setCategory(if (useRichProgressStyle) Notification.CATEGORY_PROGRESS else Notification.CATEGORY_STATUS)

        if (state.batteryLevel in 0..100) {
            builder.setSubText("${state.batteryLevel}%${if (state.codecName.isNotBlank()) " · ${state.codecName}" else ""}")
        } else {
            builder.setSubText(state.ancMode.shortLabel)
        }

        if (enableNowBar && Build.VERSION.SDK_INT < 36 && state.batteryLevel in 0..100) {
            builder.setProgress(100, state.batteryLevel, false)
        }

        applyPlatformLiveUpdate(builder, state, useRichProgressStyle, trackerIcon, barColor)
        runCatching {
            builder.addExtras(Bundle().apply {
                putBoolean("android.requestPromotedOngoing", true)
                putBoolean("android.liveUpdate", true)
            })
        }
        return builder
    }

    private fun applyPlatformLiveUpdate(
        builder: Notification.Builder,
        state: HeadphoneState,
        useRichProgressStyle: Boolean,
        trackerIcon: Icon?,
        barColor: Int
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

            if (useRichProgressStyle) {
                // Design 1: Rich ProgressStyle (battery bar + headphone tracker + large photo + ANC actions)
                val style = Notification.ProgressStyle()
                    .setStyledByProgress(true)
                    .setProgress(state.batteryLevel.coerceIn(0, 100))
                style.setProgressSegments(
                    listOf(Notification.ProgressStyle.Segment(100).setColor(barColor))
                )
                if (trackerIcon != null) {
                    style.setProgressTrackerIcon(trackerIcon)
                }
                builder.setStyle(style)
            } else {
                // Design 2: Compact Standard / BigText Live Update (headphone photo + 2-line info + ANC actions, no progress bar)
                val details = buildString {
                    if (state.batteryLevel in 0..100) append("${state.batteryLevel}%")
                    if (state.codecName.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(state.codecName)
                    }
                    append("\n")
                    append(state.ancMode.fullLabel)
                    if (state.batteryLevel in 0..100) append(" · ≈ ${state.estimatedHoursLeft} год")
                }
                builder.setStyle(Notification.BigTextStyle().bigText(details))
            }
        } catch (t: Throwable) {
            Log.d(TAG, "Platform live updates unavailable: ${t.message}")
        }
    }

    private const val TAG = "LiveUpdatesCompat"
}
