package com.sennheiser.hyperisland.island

import android.app.Notification
import android.os.Build
import android.os.Bundle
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

    fun apply(
        builder: Notification.Builder,
        state: HeadphoneState,
        enableLiveUpdates: Boolean,
        enableNowBar: Boolean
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
            applyPlatformLiveUpdate(builder, state)
            runCatching {
                builder.addExtras(Bundle().apply {
                    putBoolean("android.requestPromotedOngoing", true)
                    putBoolean("android.liveUpdate", true)
                })
            }
        }
        return builder
    }

    private fun applyPlatformLiveUpdate(builder: Notification.Builder, state: HeadphoneState) {
        if (Build.VERSION.SDK_INT < 36) return
        try {
            val builderClass = builder.javaClass
            builderClass
                .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                .invoke(builder, true)

            val critical = if (state.batteryLevel in 0..100) {
                "${state.batteryLevel}% · ${state.ancMode.shortLabel}"
            } else {
                state.ancMode.shortLabel
            }
            runCatching {
                builderClass
                    .getMethod("setShortCriticalText", CharSequence::class.java)
                    .invoke(builder, critical)
            }

            val progressStyleClass = Class.forName("android.app.Notification\$ProgressStyle")
            val style = progressStyleClass.getDeclaredConstructor().newInstance()
            progressStyleClass
                .getMethod("setProgress", Int::class.javaPrimitiveType)
                .invoke(style, state.batteryLevel.coerceIn(0, 100))
            progressStyleClass
                .getMethod("setStyledByProgress", Boolean::class.javaPrimitiveType)
                .invoke(style, true)

            val pointClass = Class.forName("android.app.Notification\$ProgressStyle\$Point")
            val pointCtor = pointClass.getConstructor(Int::class.javaPrimitiveType)
            val points = listOf(
                pointCtor.newInstance(20),
                pointCtor.newInstance(60),
                pointCtor.newInstance(100)
            )
            progressStyleClass
                .getMethod("setProgressPoints", List::class.java)
                .invoke(style, points)

            builderClass
                .getMethod("setStyle", Notification.Style::class.java)
                .invoke(builder, style)
        } catch (t: Throwable) {
            Log.d("LiveUpdatesCompat", "Platform live updates unavailable: ${t.message}")
        }
    }
}
