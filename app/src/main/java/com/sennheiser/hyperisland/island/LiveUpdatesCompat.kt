package com.sennheiser.hyperisland.island

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import com.sennheiser.hyperisland.R
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.model.LiveCardStyle
import com.sennheiser.hyperisland.model.TwsIslandLayoutMode

/**
 * Wires ongoing headphone notifications into Android 16/17 Live Updates,
 * Samsung One UI 7/8/9 Now Bar, and ColorOS/OxygenOS/Realme UI Live Alerts.
 *
 * Supports 4 card styles via [LiveCardStyle]:
 * - EXPANDED: battery-first title and 2-line BigTextStyle details.
 * - COMPACT: concise 1-line card.
 * - PROGRESS: Android 16+ Notification.ProgressStyle colored battery bar + minimal tracker thumb.
 * - METRICS: Android 17+ Notification.MetricStyle (3 native metrics on card & AOD, BigText fallback on API 36).
 */
object LiveUpdatesCompat {

    private sealed class MetricSpec(val label: String) {
        class IntMetric(label: String, val value: Int, val unit: String? = null) : MetricSpec(label)
        class TextMetric(label: String, val text: String) : MetricSpec(label)
    }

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

    private fun compactCodecForMetric(codec: String): String {
        val c = codec.trim()
        return when {
            c.equals("aptX Adaptive", ignoreCase = true) -> "aptX-A"
            c.equals("aptX Lossless", ignoreCase = true) -> "aptX-L"
            c.equals("LHDC 5.0", ignoreCase = true) -> "LHDC 5"
            c.length > 7 -> c.take(7)
            else -> c
        }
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
        liveCardStyle: LiveCardStyle = if (useCompactStyle) LiveCardStyle.COMPACT else LiveCardStyle.EXPANDED,
        displayMode: BatteryDisplayMode = BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT,
        twsLayoutMode: TwsIslandLayoutMode = TwsIslandLayoutMode.SPLIT_BUDS,
        smallIcon: Icon? = null,
        trackerIcon: Icon? = null,
        barColor: Int = 0xFF3E91FF.toInt()
    ): Notification.Builder {
        val shouldPromote = enableLiveUpdates || enableNowBar || enableLiveAlerts
        if (!shouldPromote) return builder

        // Mandatory for Android 16/17 Live Updates, One UI 8/9 Now Bar & ColorOS/OxygenOS 16 Live Alerts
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
        var appliedNativeModernStyle = false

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

            // Set concise subText on all promoted modes (except MetricStyle) so Android 16/17 / HyperOS 4
            // displays ANC status in the header instead of falling back to the app name ("SennHyperApp Canary"),
            // and never duplicates the codec name already shown in the card body.
            if (liveCardStyle != LiveCardStyle.METRICS) {
                val headerSub = when {
                    state.model.supportsAnc -> state.ancDisplayShortLabel(context)
                    else -> ""
                }
                if (headerSub.isNotBlank()) {
                    builder.setSubText(headerSub)
                }
            }

            val runtimeLine = if (effMin in 0..100) context.getString(R.string.hours_runtime_fmt, state.estimatedHoursLeft) else ""
            val metaLine = listOf(state.effectiveCodecLabel, runtimeLine).filter { it.isNotBlank() }.joinToString(" · ")

            when (liveCardStyle) {
                LiveCardStyle.COMPACT -> {
                    primaryTitle = twsLine.ifBlank { batteryPart }
                    secondarySubtitle = buildString {
                        append(state.model.displayName)
                        if (state.effectiveCodecLabel.isNotBlank()) append(" · ${state.effectiveCodecLabel}")
                    }
                    builder.setContentTitle(primaryTitle)
                    builder.setContentText(secondarySubtitle)
                }
                LiveCardStyle.PROGRESS -> {
                    primaryTitle = if (twsLine.isNotBlank()) {
                        state.model.displayName
                    } else {
                        "$batteryPart · ${state.model.displayName}"
                    }
                    secondarySubtitle = if (twsLine.isNotBlank()) {
                        listOf(twsLine, state.effectiveCodecLabel).filter { it.isNotBlank() }.joinToString(" · ")
                    } else {
                        metaLine.ifBlank { state.model.displayName }
                    }
                    builder.setContentTitle(primaryTitle)
                    builder.setContentText(secondarySubtitle)
                    val appliedProgress = if (effMin in 0..100) {
                        applyProgressStyle(builder, effMin, barColor, trackerIcon)
                    } else {
                        false
                    }
                    appliedNativeModernStyle = appliedProgress
                    if (!appliedProgress && twsLine.isNotBlank() && metaLine.isNotBlank()) {
                        builder.setStyle(Notification.BigTextStyle().bigText("$twsLine\n$metaLine"))
                    }
                }
                LiveCardStyle.METRICS -> {
                    primaryTitle = state.model.displayName
                    secondarySubtitle = if (twsLine.isNotBlank()) twsLine else metaLine.ifBlank { batteryPart }
                    builder.setContentTitle(primaryTitle)
                    val metrics = buildList<MetricSpec> {
                        if (state.hasTwsSplitBattery) {
                            if (state.leftBattery in 0..100) add(MetricSpec.TextMetric("L", "${state.leftBattery}%"))
                            if (state.caseBattery in 0..100) add(MetricSpec.TextMetric(context.getString(R.string.tws_case_short), "${state.caseBattery}%"))
                            if (state.rightBattery in 0..100) add(MetricSpec.TextMetric("R", "${state.rightBattery}%"))
                        } else {
                            if (effMin in 0..100) add(MetricSpec.TextMetric(context.getString(R.string.metric_battery_short), "${effMin}%"))
                            if (state.effectiveCodecLabel.isNotBlank()) add(MetricSpec.TextMetric(context.getString(R.string.metric_codec_short), compactCodecForMetric(state.effectiveCodecLabel)))
                            if (effMin in 0..100) add(MetricSpec.TextMetric(context.getString(R.string.metric_time_short), context.getString(R.string.hours_approx_short_fmt, state.estimatedHoursLeft)))
                        }
                    }.take(3)
                    val appliedMetrics = if (metrics.isNotEmpty()) {
                        applyMetricStyle(builder, metrics)
                    } else {
                        false
                    }
                    appliedNativeModernStyle = appliedMetrics
                    if (!appliedMetrics) {
                        builder.setContentText(secondarySubtitle)
                        val fallbackLines = if (twsLine.isNotBlank()) {
                            listOf(twsLine, metaLine).filter { it.isNotBlank() }.joinToString("\n")
                        } else {
                            listOf(state.effectiveCodecLabel, runtimeLine).filter { it.isNotBlank() }.joinToString("\n")
                        }
                        if (fallbackLines.contains("\n")) {
                            builder.setStyle(Notification.BigTextStyle().bigText(fallbackLines))
                        }
                    }
                }
                LiveCardStyle.EXPANDED -> {
                    if (twsLine.isNotBlank()) {
                        primaryTitle = state.model.displayName
                        val twoLines = listOf(twsLine, metaLine).filter { it.isNotBlank() }.joinToString("\n")
                        secondarySubtitle = twsLine
                        builder.setContentTitle(primaryTitle)
                        builder.setContentText(twsLine)
                        if (twoLines.contains("\n")) {
                            builder.setStyle(Notification.BigTextStyle().bigText(twoLines))
                        }
                    } else {
                        primaryTitle = "$batteryPart · ${state.model.displayName}"
                        val twoLines = listOf(state.effectiveCodecLabel, runtimeLine).filter { it.isNotBlank() }.joinToString("\n")
                        secondarySubtitle = metaLine
                        builder.setContentTitle(primaryTitle)
                        builder.setContentText(metaLine)
                        if (twoLines.contains("\n")) {
                            builder.setStyle(Notification.BigTextStyle().bigText(twoLines))
                        }
                    }
                }
            }

            applyPlatformPromotion(builder, criticalText)
        }

        runCatching {
            val extras = Bundle().apply {
                putBoolean("android.requestPromotedOngoing", true)
                putBoolean("android.liveUpdate", true)
                if (enableNowBar) {
                    // Android 17 / One UI 9.0: keep high-contrast smallIcon instead of forcing app launcher icon in Now Bar
                    putBoolean("android.app.preferSmallIcon", true)
                    // Avoid attaching legacy One UI 7 style=1 extras when native ProgressStyle / MetricStyle is active,
                    // so One UI 8/9 SystemUI routes through pure AOSP RON (mIsRon=true) instead of overriding the card template.
                    if (!appliedNativeModernStyle) {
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
            }
            builder.addExtras(extras)
        }
        return builder
    }

    private fun applyProgressStyle(
        builder: Notification.Builder,
        batteryPercent: Int,
        barColor: Int,
        trackerIcon: Icon?
    ): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        return runCatching {
            val styleCls = Class.forName("android.app.Notification\$ProgressStyle")
            val segmentCls = Class.forName("android.app.Notification\$ProgressStyle\$Segment")
            val style = styleCls.getDeclaredConstructor().newInstance()
            val segment = segmentCls.getDeclaredConstructor(Int::class.javaPrimitiveType).newInstance(100)
            segmentCls.getMethod("setColor", Int::class.javaPrimitiveType).invoke(segment, barColor)
            styleCls.getMethod("addProgressSegment", segmentCls).invoke(style, segment)
            styleCls.getMethod("setProgress", Int::class.javaPrimitiveType).invoke(style, batteryPercent.coerceIn(0, 100))
            runCatching {
                styleCls.getMethod("setStyledByProgress", Boolean::class.javaPrimitiveType).invoke(style, true)
            }
            if (trackerIcon != null) {
                runCatching {
                    styleCls.getMethod("setProgressTrackerIcon", Icon::class.java).invoke(style, trackerIcon)
                }
            }
            builder.setStyle(style as Notification.Style)
            true
        }.getOrElse {
            Log.w(TAG, "ProgressStyle unavailable: ${it.javaClass.simpleName}: ${it.message}")
            false
        }
    }

    private fun instantiateFixedInt(fixedIntCls: Class<*>, value: Int, unit: String?): Any? {
        if (!unit.isNullOrBlank()) {
            val twoArg = fixedIntCls.constructors.firstOrNull { c ->
                val p = c.parameterTypes
                p.size == 2 &&
                    (p[0] == Int::class.javaPrimitiveType || p[0] == Integer::class.java) &&
                    CharSequence::class.java.isAssignableFrom(p[1])
            }
            if (twoArg != null) return twoArg.newInstance(value, unit)
        }
        val oneArg = fixedIntCls.constructors.firstOrNull { c ->
            val p = c.parameterTypes
            p.size == 1 && (p[0] == Int::class.javaPrimitiveType || p[0] == Integer::class.java)
        }
        return oneArg?.newInstance(value)
    }

    private fun instantiateFixedText(fixedTextCls: Class<*>, text: String): Any? {
        val oneArg = fixedTextCls.constructors.firstOrNull { c ->
            val p = c.parameterTypes
            p.size == 1 && CharSequence::class.java.isAssignableFrom(p[0])
        }
        if (oneArg != null) return oneArg.newInstance(text)
        val twoArg = fixedTextCls.constructors.firstOrNull { c ->
            val p = c.parameterTypes
            p.size == 2 && CharSequence::class.java.isAssignableFrom(p[0])
        }
        return twoArg?.newInstance(text, null)
    }

    private fun instantiateMetric(metricCls: Class<*>, valueObj: Any, label: String): Any? {
        val shortLabel = label.take(10)
        // Prefer 2-arg Metric(MetricValue, CharSequence/String)
        val twoArg = metricCls.constructors.firstOrNull { c ->
            val p = c.parameterTypes
            p.size == 2 && p[0].isInstance(valueObj) && CharSequence::class.java.isAssignableFrom(p[1])
        }
        if (twoArg != null) return twoArg.newInstance(valueObj, shortLabel)
        // Fallback to 3-arg Metric(MetricValue, CharSequence/String, Int semanticStyle)
        val threeArg = metricCls.constructors.firstOrNull { c ->
            val p = c.parameterTypes
            p.size == 3 && p[0].isInstance(valueObj) &&
                CharSequence::class.java.isAssignableFrom(p[1]) &&
                (p[2] == Int::class.javaPrimitiveType || p[2] == Integer::class.java)
        }
        return threeArg?.newInstance(valueObj, shortLabel, 0)
    }

    private fun applyMetricStyle(
        builder: Notification.Builder,
        metrics: List<MetricSpec>
    ): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        return runCatching {
            val styleCls = Class.forName("android.app.Notification\$MetricStyle")
            val metricCls = Class.forName("android.app.Notification\$Metric")
            val fixedIntCls = Class.forName("android.app.Notification\$Metric\$FixedInt")
            val fixedTextCls = Class.forName("android.app.Notification\$Metric\$FixedText")
            val style = styleCls.getDeclaredConstructor().newInstance()
            val addMetricMethod = styleCls.methods.first { m ->
                m.name == "addMetric" && m.parameterTypes.size == 1 && m.parameterTypes[0] == metricCls
            }
            var addedCount = 0
            metrics.take(3).forEach { spec ->
                val valueObj = when (spec) {
                    is MetricSpec.IntMetric -> instantiateFixedInt(fixedIntCls, spec.value, spec.unit)
                        ?: instantiateFixedText(fixedTextCls, "${spec.value}${spec.unit.orEmpty()}")
                    is MetricSpec.TextMetric -> instantiateFixedText(fixedTextCls, spec.text)
                }
                if (valueObj != null) {
                    val metricObj = instantiateMetric(metricCls, valueObj, spec.label)
                    if (metricObj != null) {
                        addMetricMethod.invoke(style, metricObj)
                        addedCount++
                    }
                }
            }
            if (addedCount == 0) return false
            runCatching {
                styleCls.getMethod("setCriticalMetric", Int::class.javaPrimitiveType).invoke(style, 0)
            }
            builder.setStyle(style as Notification.Style)
            Log.i(TAG, "MetricStyle applied cleanly ($addedCount metrics)")
            true
        }.getOrElse {
            Log.w(TAG, "MetricStyle unavailable: ${it.javaClass.simpleName}: ${it.message}")
            false
        }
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
