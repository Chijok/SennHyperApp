package com.sennheiser.hyperisland.island

import android.app.Notification
import android.app.NotificationManager
import android.graphics.drawable.Icon
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import com.sennheiser.hyperisland.model.HeadphoneState

/**
 * Wires the same ongoing notification into Android 16 Live Updates and the
 * Samsung One UI Now Bar without raising compileSdk. Everything platform
 * specific is reflection guarded; unsupported builds keep the HyperOS focus
 * extras and a normal ongoing progress notification.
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
        trackerIcon: Icon? = null,
        barColor: Int = 0xFF3E91FF.toInt()
    ): Notification.Builder {
        if (enableNowBar) {
            runCatching {
                builder.setOngoing(true)
                builder.setOnlyAlertOnce(true)
                builder.setCategory(Notification.CATEGORY_PROGRESS)
                if (state.batteryLevel in 0..100) {
                    builder.setProgress(100, state.batteryLevel, false)
                }
                builder.setSubText(
                    if (state.batteryLevel in 0..100) "${state.batteryLevel}%"
                    else state.ancMode.shortLabel
                )
            }
        }

        if (enableLiveUpdates) {
            applyPlatformLiveUpdate(builder, state, trackerIcon, barColor)
            runCatching {
                builder.addExtras(Bundle().apply {
                    putBoolean("android.requestPromotedOngoing", true)
                    putBoolean("android.liveUpdate", true)
                })
            }
        }
        return builder
    }

    private fun applyPlatformLiveUpdate(
        builder: Notification.Builder,
        state: HeadphoneState,
        trackerIcon: Icon?,
        barColor: Int
    ) {
        if (Build.VERSION.SDK_INT < 36) return
        try {
            // Not part of the public SDK surface — reflection, as before.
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

            // compileSdk 36: ProgressStyle is available directly. The promoted template
            // renders title/subtext/progress/actions — no custom RemoteViews.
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
        } catch (t: Throwable) {
            Log.d(TAG, "Platform live updates unavailable: ${t.message}")
        }
    }

    private const val TAG = "LiveUpdatesCompat"

}
