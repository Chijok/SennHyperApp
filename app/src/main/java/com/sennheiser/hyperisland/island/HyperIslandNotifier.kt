package com.sennheiser.hyperisland.island

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.sennheiser.hyperisland.MainActivity
import com.sennheiser.hyperisland.R
import com.sennheiser.hyperisland.bluetooth.AncActionReceiver
import com.sennheiser.hyperisland.design.DesignAssets
import com.sennheiser.hyperisland.design.DesignSystem
import com.sennheiser.hyperisland.design.SystemUiDetector
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.BatteryColorTheme
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.HeadphoneModel
import com.sennheiser.hyperisland.model.HeadphoneBrand
import com.sennheiser.hyperisland.model.SennheiserNoiseMode
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.model.LiveCardStyle
import com.sennheiser.hyperisland.model.TwsIslandLayoutMode
import com.sennheiser.hyperisland.prefs.AppPreferences
import org.json.JSONArray
import org.json.JSONObject

class HyperIslandNotifier(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val prefs = AppPreferences(context)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingCancelRunnable: Runnable? = null
    private var pendingRepostRunnable: Runnable? = null

    init {
        ensureChannel()
    }

    private fun ensureChannel() {
        val islandChannel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_island_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_island_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        notificationManager.createNotificationChannel(islandChannel)

        // IMPORTANCE_DEFAULT prevents heads-up expanded popup banners on Live Updates / Now Bar
        // while remaining fully eligible for Android 16/17 status-bar pill & Now Bar promotion.
        val liveUpdatesChannel = NotificationChannel(
            CHANNEL_ID_LIVE_UPDATES,
            "Live Updates / Now Bar",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_island_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        notificationManager.createNotificationChannel(liveUpdatesChannel)
    }

    fun showOrUpdate(
        state: HeadphoneState,
        expandIsland: Boolean,
        ancPickerExpanded: Boolean = false,
        omitActionsForRelayout: Boolean = false
    ) {
        cancelPendingDismiss()
        cancelPendingRepost()
        val displayMode = prefs.batteryDisplayMode
        val colorTheme = prefs.batteryColorTheme
        val activeAccent = HeadphoneIconRenderer.resolveAppAccentColor(context, prefs.appUiTheme)
        val activeAccentHex = HeadphoneIconRenderer.toHexColor(activeAccent)
        val systemInfo = SystemUiDetector.detect()
        val vendor = DesignSystem.resolveVendor(prefs.appUiTheme, systemInfo)
        val assets = DesignAssets.forVendor(vendor)

        val batteryText = if (state.batteryLevel in 0..100) "${state.batteryLevel}%" else "—"
        val subtitleText = listOfNotNull(
            state.ancDisplayFullLabel(context).takeIf { state.model.supportsAnc },
            state.effectiveCodecLabel.takeIf { it.isNotBlank() },
            if (state.batteryLevel in 0..100) context.getString(R.string.hours_approx_fmt, state.estimatedHoursLeft) else null
        ).joinToString(" · ")

        val islandJson = buildHyperIslandJson(
            state = state,
            batteryText = batteryText,
            subtitleText = subtitleText,
            displayMode = displayMode,
            activeAccentHex = activeAccentHex,
            ancPickerExpanded = ancPickerExpanded,
            omitActionsForRelayout = omitActionsForRelayout
        )

        val isSplitTwsPill = state.isConnected &&
            state.isTws &&
            prefs.twsIslandLayoutMode == TwsIslandLayoutMode.SPLIT_BUDS
        val effectiveSplitMode = if (displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING) {
            BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT
        } else {
            displayMode
        }
        val effectivePillBattery = if (state.isTws) state.effectiveMinBattery else state.batteryLevel
        val leftBudBattery = if (state.leftBattery in 0..100) state.leftBattery else effectivePillBattery
        val rightBudBattery = if (state.rightBattery in 0..100) state.rightBattery else effectivePillBattery

        val pillLeftBitmap = when {
            !state.isConnected -> HeadphoneIconRenderer.createDisconnectedHeadphoneBadgeBitmap(context, sizePx = 144)
            isSplitTwsPill -> when (effectiveSplitMode) {
                BatteryDisplayMode.HYPER_OS_BATTERY ->
                    HeadphoneIconRenderer.createHyperOsBatteryBitmap(leftBudBattery, colorTheme)
                BatteryDisplayMode.ONE_UI_BATTERY ->
                    HeadphoneIconRenderer.createOneUiBatteryBitmap(leftBudBattery, colorTheme)
                BatteryDisplayMode.INSIDE_RING_ONLY ->
                    HeadphoneIconRenderer.createBatteryRingBitmap(leftBudBattery, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
                else ->
                    HeadphoneIconRenderer.createSingleBudBadgeBitmap(
                        context = context,
                        budResId = state.model.effectiveLeftBudRes,
                        batteryPercentForRing = leftBudBattery,
                        colorTheme = colorTheme,
                        sizePx = 144
                    )
            }
            else -> HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
                context = context,
                model = state.model,
                batteryPercentForRing = if (displayMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) {
                    effectivePillBattery
                } else {
                    null
                },
                colorTheme = colorTheme,
                sizePx = 144
            )
        }
        val expandedPhotoBitmap = if (!state.isConnected) {
            pillLeftBitmap
        } else {
            HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
                context = context,
                model = state.model,
                batteryPercentForRing = effectivePillBattery,
                colorTheme = colorTheme,
                sizePx = 144,
                leftBattery = state.leftBattery,
                rightBattery = state.rightBattery,
                isTwsSplit = state.hasTwsSplitBattery
            )
        }

        val pillRightBitmap = when {
            !state.isConnected -> HeadphoneIconRenderer.createDisconnectedCrossBadgeBitmap(sizePx = 128)
            isSplitTwsPill -> when (effectiveSplitMode) {
                BatteryDisplayMode.HYPER_OS_BATTERY ->
                    HeadphoneIconRenderer.createHyperOsBatteryBitmap(rightBudBattery, colorTheme)
                BatteryDisplayMode.ONE_UI_BATTERY ->
                    HeadphoneIconRenderer.createOneUiBatteryBitmap(rightBudBattery, colorTheme)
                BatteryDisplayMode.INSIDE_RING_ONLY ->
                    HeadphoneIconRenderer.createBatteryRingBitmap(rightBudBattery, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
                else ->
                    HeadphoneIconRenderer.createSingleBudBadgeBitmap(
                        context = context,
                        budResId = state.model.effectiveRightBudRes,
                        batteryPercentForRing = rightBudBattery,
                        colorTheme = colorTheme,
                        sizePx = 144
                    )
            }
            else -> when (displayMode) {
                BatteryDisplayMode.HYPER_OS_BATTERY ->
                    HeadphoneIconRenderer.createHyperOsBatteryBitmap(effectivePillBattery, colorTheme)
                BatteryDisplayMode.ONE_UI_BATTERY ->
                    HeadphoneIconRenderer.createOneUiBatteryBitmap(effectivePillBattery, colorTheme)
                BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT ->
                    HeadphoneIconRenderer.createPercentTextBitmap(effectivePillBattery, colorTheme, 128)
                BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                    HeadphoneIconRenderer.createBatteryRingBitmap(effectivePillBattery, showTextInside = false, colorTheme = colorTheme, sizePx = 128)
                BatteryDisplayMode.INSIDE_RING_ONLY ->
                    HeadphoneIconRenderer.createBatteryRingBitmap(effectivePillBattery, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
            }
        }

        val ancOnBmp = HeadphoneIconRenderer.createAncButtonBitmap(AncMode.ANC, state.ancMode == AncMode.ANC, activeAccent)
        val ancTransBmp = HeadphoneIconRenderer.createAncButtonBitmap(AncMode.TRANSPARENCY, state.ancMode == AncMode.TRANSPARENCY, activeAccent)
        val ancOffBmp = HeadphoneIconRenderer.createAncButtonBitmap(AncMode.OFF, state.ancMode == AncMode.OFF, activeAccent)

        val picsBundle = Bundle().apply {
            putParcelable(PIC_HEADPHONE_PILL, Icon.createWithBitmap(pillLeftBitmap))
            putParcelable(PIC_HEADPHONE_CARD, Icon.createWithBitmap(expandedPhotoBitmap))
            putParcelable(PIC_RIGHT_BADGE, Icon.createWithBitmap(pillRightBitmap))
            putParcelable(PIC_ANC_ON, Icon.createWithBitmap(ancOnBmp))
            putParcelable(PIC_ANC_TRANSPARENCY, Icon.createWithBitmap(ancTransBmp))
            putParcelable(PIC_ANC_OFF, Icon.createWithBitmap(ancOffBmp))
            val currentAncBmp = when (state.ancMode) {
                AncMode.ANC -> ancOnBmp
                AncMode.TRANSPARENCY -> ancTransBmp
                AncMode.OFF -> ancOffBmp
            }
            putParcelable(PIC_ANC_CURRENT, Icon.createWithBitmap(currentAncBmp))
        }

        val ancOnPending = buildAncPendingIntent(101, AncActionReceiver.ACTION_ANC_ON)
        val ancTransPending = buildAncPendingIntent(102, AncActionReceiver.ACTION_ANC_TRANSPARENCY)
        val ancOffPending = buildAncPendingIntent(103, AncActionReceiver.ACTION_ANC_OFF)

        val isLiveCompactStyle = !prefs.enableCustomExpandedCard
        val showActiveDot = !prefs.enableLiveAlerts && !systemInfo.isColorOsOrOxygenOs
        val ancOnLabel = if (showActiveDot && state.ancMode == AncMode.ANC) "● ${AncMode.ANC.shortLabel(context)}" else AncMode.ANC.shortLabel(context)
        val ancTransLabel = if (showActiveDot && state.ancMode == AncMode.TRANSPARENCY) "● ${AncMode.TRANSPARENCY.shortLabel(context)}" else AncMode.TRANSPARENCY.shortLabel(context)
        val ancOffLabel = if (showActiveDot && state.ancMode == AncMode.OFF) "● ${AncMode.OFF.shortLabel(context)}" else AncMode.OFF.shortLabel(context)
        val ancOnAction = Notification.Action.Builder(Icon.createWithBitmap(ancOnBmp), ancOnLabel, ancOnPending).build()
        val ancTransAction = Notification.Action.Builder(Icon.createWithBitmap(ancTransBmp), ancTransLabel, ancTransPending).build()
        val ancOffAction = Notification.Action.Builder(Icon.createWithBitmap(ancOffBmp), ancOffLabel, ancOffPending).build()

        val ancTogglePending = buildAncPendingIntent(104, AncActionReceiver.ACTION_ANC_EXPAND_TOGGLE)
        val currentAncBmpForAction = when (state.ancMode) {
            AncMode.ANC -> ancOnBmp
            AncMode.TRANSPARENCY -> ancTransBmp
            AncMode.OFF -> ancOffBmp
        }
        val ancToggleAction = Notification.Action.Builder(
            Icon.createWithBitmap(currentAncBmpForAction),
            state.ancMode.shortLabel(context),
            ancTogglePending
        ).build()

        val focusActionsBundle = Bundle().apply {
            putParcelable(ACTION_KEY_ANC_ON, ancOnAction)
            putParcelable(ACTION_KEY_ANC_TRANSPARENCY, ancTransAction)
            putParcelable(ACTION_KEY_ANC_OFF, ancOffAction)
            putParcelable(ACTION_KEY_ANC_TOGGLE, ancToggleAction)
        }

        val fullModelTitle = if (!state.isConnected) context.getString(R.string.status_disconnected) else state.model.fullTitle(state.deviceName)

        // One line in the same order as the card: battery · codec · ANC state · runtime
        val richText = if (!state.isConnected) {
            context.getString(R.string.status_headphones_disconnected)
        } else {
            buildString {
                if (state.batteryLevel in 0..100) append(batteryText)
                if (state.effectiveCodecLabel.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(state.effectiveCodecLabel)
                }
                if (state.model.supportsAnc) {
                    if (isNotEmpty()) append(" · ")
                    append(state.ancDisplayFullLabel(context))
                }
                if (state.batteryLevel in 0..100) append(" · " + context.getString(R.string.hours_approx_fmt, state.estimatedHoursLeft))
            }
        }

        val tickerText = if (!state.isConnected) context.getString(R.string.status_disconnected) else "${state.deviceName} $batteryText"

        val useHyperIsland = prefs.enableNativeHyperIsland
        val useLiveUpdates = !useHyperIsland && prefs.enableLiveUpdates
        val useNowBar = !useHyperIsland && !useLiveUpdates && prefs.enableNowBar
        val useLiveAlerts = !useHyperIsland && !useLiveUpdates && !useNowBar && prefs.enableLiveAlerts
        val useAnyPromotedLive = useLiveUpdates || useNowBar || useLiveAlerts
        val activeChannelId = if (useAnyPromotedLive) CHANNEL_ID_LIVE_UPDATES else CHANNEL_ID

        val builder = Notification.Builder(context, activeChannelId)
            .setSmallIcon(if (state.model.isTws) R.drawable.ic_tws_earbuds else R.drawable.ic_accentum_plus)
            .setContentTitle(fullModelTitle)
            .setContentText(richText)
            .setLargeIcon(Icon.createWithBitmap(expandedPhotoBitmap))
            .setOngoing(!state.isTestMode)
            .setOnlyAlertOnce(if (useAnyPromotedLive) true else !expandIsland)
            .setCategory(Notification.CATEGORY_STATUS)
            .apply {
                if (!useHyperIsland) {
                    setContentIntent(
                        PendingIntent.getActivity(
                            context,
                            0,
                            Intent(context, MainActivity::class.java),
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                    )
                }
            }

        val adaptiveBarColor = when {
            !state.isConnected -> 0xFF6E7582.toInt()
            useNowBar -> 0xFF3E91FF.toInt()
            useLiveAlerts -> HeadphoneIconRenderer.batteryColor(state.effectiveMinBattery, colorTheme)
            useLiveUpdates -> HeadphoneIconRenderer.getMaterialYouAccent(context)
            else -> HeadphoneIconRenderer.batteryColor(state.batteryLevel, colorTheme)
        }

        if (useAnyPromotedLive) {
            val isLiveTwsSplit = state.hasTwsSplitBattery && prefs.twsIslandLayoutMode == TwsIslandLayoutMode.SPLIT_BUDS
            val liveSmallBmp = HeadphoneIconRenderer.createLiveUpdateSmallIconBitmap(
                context = context,
                model = state.model,
                mode = displayMode,
                batteryPercent = state.effectiveMinBattery,
                isConnected = state.isConnected,
                colorTheme = colorTheme,
                sizePx = 128,
                leftBattery = state.leftBattery,
                rightBattery = state.rightBattery,
                isTwsSplit = isLiveTwsSplit,
                monochromeForM3e = useLiveUpdates
            )
            val liveCardStyle = prefs.liveCardStyle
            LiveUpdatesCompat.apply(
                context = context,
                builder = builder,
                state = state,
                enableLiveUpdates = useLiveUpdates,
                enableNowBar = useNowBar,
                enableLiveAlerts = useLiveAlerts,
                useCompactStyle = liveCardStyle == LiveCardStyle.COMPACT,
                liveCardStyle = liveCardStyle,
                displayMode = displayMode,
                twsLayoutMode = prefs.twsIslandLayoutMode,
                smallIcon = Icon.createWithBitmap(liveSmallBmp),
                trackerIcon = Icon.createWithBitmap(
                    HeadphoneIconRenderer.createProgressTrackerBitmap(
                        isCharging = state.leftCharging || state.rightCharging || state.caseCharging,
                        barColor = adaptiveBarColor
                    )
                ),
                barColor = adaptiveBarColor
            )

            val companionPending = PendingIntent.getActivity(
                context,
                201,
                buildCompanionAppLaunchIntent(state.model),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val addedAncActions = state.isConnected && state.model.supportsAnc
            if (addedAncActions) {
                builder
                    .addAction(ancOnAction)
                    .addAction(ancTransAction)
                    .addAction(ancOffAction)
            }
            // MetricStyle officially supports up to 3 action buttons
            if (!(liveCardStyle == LiveCardStyle.METRICS && addedAncActions)) {
                builder.addAction(
                    Notification.Action.Builder(
                        Icon.createWithResource(context, assets.notificationIcon),
                        "App ↗",
                        companionPending
                    ).build()
                )
            }
        }

        val islandCardStyle = prefs.liveCardStyle
        val useHyperMetricsCard = useHyperIsland && islandCardStyle == LiveCardStyle.METRICS
        val useHyperCustomRv = useHyperIsland && (islandCardStyle != LiveCardStyle.COMPACT)
        val customRv = if (useHyperMetricsCard) {
            buildMetricsRemoteViews(
                state = state,
                batteryText = batteryText,
                colorTheme = colorTheme,
                disconnectedHeroBmp = if (!state.isConnected) pillLeftBitmap else null,
                ancOnBmp = ancOnBmp,
                ancTransBmp = ancTransBmp,
                ancOffBmp = ancOffBmp,
                ancOnPending = ancOnPending,
                ancTransPending = ancTransPending,
                ancOffPending = ancOffPending
            )
        } else {
            buildExpandedRemoteViews(
                state = state,
                batteryText = batteryText,
                colorTheme = colorTheme,
                disconnectedHeroBmp = if (!state.isConnected) pillLeftBitmap else null,
                ancOnBmp = ancOnBmp,
                ancTransBmp = ancTransBmp,
                ancOffBmp = ancOffBmp,
                ancOnPending = ancOnPending,
                ancTransPending = ancTransPending,
                ancOffPending = ancOffPending
            )
        }

        // Adapt card styling to active system mode while keeping identical element layout
        when {
            useNowBar -> {
                customRv.setInt(R.id.island_root, "setBackgroundResource", R.drawable.bg_island_card_oneui)
                customRv.setInt(R.id.btn_open_smart_control, "setBackgroundResource", R.drawable.bg_island_btn_oneui)
            }
            useLiveUpdates -> {
                customRv.setInt(R.id.island_root, "setBackgroundResource", R.drawable.bg_island_card_material)
                customRv.setInt(R.id.btn_open_smart_control, "setBackgroundResource", R.drawable.bg_island_btn_material)
            }
            else -> {
                customRv.setInt(R.id.island_root, "setBackgroundResource", R.drawable.bg_island_card_hyperos)
            }
        }

        val notification = when {
            useHyperCustomRv -> {
                val customExtras = Bundle().apply {
                    putString("miui.focus.param.custom", buildCustomIslandJson(state, batteryText, tickerText, displayMode))
                    putBundle("miui.focus.pics", picsBundle)
                    putString("miui.focus.ticker", tickerText)
                    putParcelable("miui.focus.rv", customRv)
                    putParcelable("miui.focus.rvNight", customRv)
                }
                builder.addExtras(customExtras).build()
            }
            useHyperIsland -> {
                val resourceBundle = Bundle().apply {
                    putBundle("miui.focus.pics", picsBundle)
                    putBundle("miui.focus.actions", focusActionsBundle)
                }
                val built = builder.addExtras(resourceBundle).build()
                built.extras.putString("miui.focus.param", islandJson)
                built
            }
            else -> {
                // Android 16 Live Updates & One UI 8 Now Bar strictly forbid setCustomContentView/RemoteViews.
                // Both Design 1 (ProgressStyle) and Design 2 (BigTextStyle) are applied via LiveUpdatesCompat.apply() above.
                builder.build()
            }
        }

        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildExpandedRemoteViews(
        state: HeadphoneState,
        batteryText: String,
        colorTheme: BatteryColorTheme,
        disconnectedHeroBmp: Bitmap?,
        ancOnBmp: Bitmap,
        ancTransBmp: Bitmap,
        ancOffBmp: Bitmap,
        ancOnPending: PendingIntent,
        ancTransPending: PendingIntent,
        ancOffPending: PendingIntent
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.hyper_island_expanded)
        if (!state.isConnected) {
            rv.setTextViewText(R.id.tv_island_title, context.getString(R.string.status_disconnected))
            if (disconnectedHeroBmp != null) {
                rv.setImageViewBitmap(R.id.iv_island_hero, disconnectedHeroBmp)
            } else {
                rv.setImageViewResource(R.id.iv_island_hero, R.drawable.ic_hyperos_nav_stats)
            }
            rv.setViewVisibility(R.id.tv_island_battery, View.GONE)
            rv.setViewVisibility(R.id.tv_island_codec, View.GONE)
            rv.setViewVisibility(R.id.tv_island_codec_inline, View.GONE)
            rv.setTextViewText(R.id.tv_island_anc_label, context.getString(R.string.status_headphones_disconnected))
            rv.setViewVisibility(R.id.btn_island_anc_on, View.GONE)
            rv.setViewVisibility(R.id.btn_island_anc_trans, View.GONE)
            rv.setViewVisibility(R.id.btn_island_anc_off, View.GONE)
        } else {
            val rvTitle = state.model.fullTitle(state.deviceName)
            rv.setTextViewText(R.id.tv_island_title, rvTitle)
            rv.setImageViewResource(R.id.iv_island_hero, state.model.imageRes)

            rv.setViewVisibility(R.id.tv_island_battery, View.VISIBLE)
            val displayBatteryLine = if (state.hasTwsSplitBattery) {
                buildList {
                    if (state.leftBattery in 0..100) add("L ${state.leftBattery}%${if (state.leftCharging) "⚡" else ""}")
                    if (state.caseBattery in 0..100) add("${context.getString(R.string.tws_case_short)} ${state.caseBattery}%${if (state.caseCharging) "⚡" else ""}")
                    if (state.rightBattery in 0..100) add("R ${state.rightBattery}%${if (state.rightCharging) "⚡" else ""}")
                }.joinToString(" · ")
            } else {
                batteryText
            }
            rv.setTextViewText(R.id.tv_island_battery, displayBatteryLine)
            rv.setTextViewTextSize(
                R.id.tv_island_battery,
                TypedValue.COMPLEX_UNIT_SP,
                if (state.hasTwsSplitBattery) 14f else 17f
            )
            rv.setTextColor(R.id.tv_island_battery, HeadphoneIconRenderer.batteryColor(state.effectiveMinBattery, colorTheme))

            if (state.effectiveCodecLabel.isNotBlank()) {
                if (state.isTws) {
                    rv.setViewVisibility(R.id.tv_island_codec, View.VISIBLE)
                    rv.setTextViewText(R.id.tv_island_codec, state.effectiveCodecLabel)
                    rv.setViewVisibility(R.id.tv_island_codec_inline, View.GONE)
                } else {
                    rv.setViewVisibility(R.id.tv_island_codec, View.GONE)
                    rv.setViewVisibility(R.id.tv_island_codec_inline, View.VISIBLE)
                    rv.setTextViewText(R.id.tv_island_codec_inline, state.effectiveCodecWithRateLabel)
                }
            } else {
                rv.setViewVisibility(R.id.tv_island_codec, View.GONE)
                rv.setViewVisibility(R.id.tv_island_codec_inline, View.GONE)
            }

            val ancSubtitle = listOfNotNull(
                state.ancDisplayFullLabel(context).takeIf { state.model.supportsAnc },
                if (state.batteryLevel in 0..100) context.getString(R.string.hours_approx_fmt, state.estimatedHoursLeft) else null
            ).joinToString(" · ")
            rv.setTextViewText(R.id.tv_island_anc_label, ancSubtitle)

            if (state.model.supportsAnc) {
                rv.setViewVisibility(R.id.btn_island_anc_on, View.VISIBLE)
                rv.setViewVisibility(R.id.btn_island_anc_trans, View.VISIBLE)
                rv.setViewVisibility(R.id.btn_island_anc_off, View.VISIBLE)
                rv.setImageViewBitmap(R.id.btn_island_anc_on, ancOnBmp)
                rv.setImageViewBitmap(R.id.btn_island_anc_trans, ancTransBmp)
                rv.setImageViewBitmap(R.id.btn_island_anc_off, ancOffBmp)

                rv.setOnClickPendingIntent(R.id.btn_island_anc_on, ancOnPending)
                rv.setOnClickPendingIntent(R.id.btn_island_anc_trans, ancTransPending)
                rv.setOnClickPendingIntent(R.id.btn_island_anc_off, ancOffPending)
            } else {
                rv.setViewVisibility(R.id.btn_island_anc_on, View.GONE)
                rv.setViewVisibility(R.id.btn_island_anc_trans, View.GONE)
                rv.setViewVisibility(R.id.btn_island_anc_off, View.GONE)
            }
        }

        if (state.model.brand.companionPackages.isNotEmpty() && state.model.brand.companionAppName.isNotBlank()) {
            val companionIntent = buildCompanionAppLaunchIntent(state.model)
            val companionPending = PendingIntent.getActivity(
                context,
                201,
                companionIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            rv.setViewVisibility(R.id.btn_open_smart_control, android.view.View.VISIBLE)
            rv.setTextViewText(R.id.btn_open_smart_control, "${state.model.brand.companionAppName} ↗")
            rv.setOnClickPendingIntent(R.id.btn_open_smart_control, companionPending)
        } else {
            rv.setViewVisibility(R.id.btn_open_smart_control, android.view.View.GONE)
        }

        return rv
    }


    private fun buildMetricsRemoteViews(
        state: HeadphoneState,
        batteryText: String,
        colorTheme: BatteryColorTheme,
        disconnectedHeroBmp: Bitmap?,
        ancOnBmp: Bitmap,
        ancTransBmp: Bitmap,
        ancOffBmp: Bitmap,
        ancOnPending: PendingIntent,
        ancTransPending: PendingIntent,
        ancOffPending: PendingIntent
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.hyper_island_metrics)

        if (!state.isConnected) {
            rv.setTextViewText(R.id.tv_island_title, context.getString(R.string.status_disconnected))
            if (disconnectedHeroBmp != null) {
                rv.setImageViewBitmap(R.id.iv_island_hero, disconnectedHeroBmp)
            } else {
                rv.setImageViewResource(R.id.iv_island_hero, R.drawable.ic_hyperos_nav_stats)
            }
            rv.setViewVisibility(R.id.tv_island_codec_top, View.GONE)
            rv.setViewVisibility(R.id.row_island_metrics, View.GONE)
            rv.setViewVisibility(R.id.btn_island_anc_on, View.GONE)
            rv.setViewVisibility(R.id.btn_island_anc_trans, View.GONE)
            rv.setViewVisibility(R.id.btn_island_anc_off, View.GONE)
        } else {
            val rvTitle = state.model.fullTitle(state.deviceName)
            rv.setTextViewText(R.id.tv_island_title, rvTitle)
            rv.setImageViewResource(R.id.iv_island_hero, state.model.imageRes)
            rv.setViewVisibility(R.id.row_island_metrics, View.VISIBLE)

            if (state.isTws) {
                // TWS: top codec capsule + 3 cards [L | Case | R]
                val topCodec = state.effectiveCodecLabel
                if (topCodec.isNotBlank()) {
                    rv.setViewVisibility(R.id.tv_island_codec_top, View.VISIBLE)
                    rv.setTextViewText(R.id.tv_island_codec_top, topCodec)
                } else {
                    rv.setViewVisibility(R.id.tv_island_codec_top, View.GONE)
                }

                val leftPct = if (state.leftBattery in 0..100) state.leftBattery else state.batteryLevel
                val rightPct = if (state.rightBattery in 0..100) state.rightBattery else state.batteryLevel
                val casePct = state.caseBattery

                // Card 1: L
                rv.setTextViewText(R.id.tv_metric_battery_label, "L")
                rv.setTextViewText(
                    R.id.tv_island_battery,
                    if (leftPct in 0..100) "${leftPct}%${if (state.leftCharging) "⚡" else ""}" else "—"
                )
                rv.setTextViewTextSize(R.id.tv_island_battery, TypedValue.COMPLEX_UNIT_SP, 15f)
                rv.setTextColor(
                    R.id.tv_island_battery,
                    if (leftPct in 0..100) HeadphoneIconRenderer.batteryColor(leftPct, colorTheme) else 0xFF94A3B8.toInt()
                )
                rv.setViewVisibility(R.id.tv_metric_time_val, View.GONE)

                // Card 2: Case
                rv.setTextViewText(R.id.tv_metric_codec_label, context.getString(R.string.tws_case_short))
                rv.setTextViewText(
                    R.id.tv_island_codec,
                    if (casePct in 0..100) "${casePct}%${if (state.caseCharging) "⚡" else ""}" else "—"
                )
                rv.setTextViewTextSize(R.id.tv_island_codec, TypedValue.COMPLEX_UNIT_SP, 15f)
                rv.setTextColor(
                    R.id.tv_island_codec,
                    if (casePct in 0..100) HeadphoneIconRenderer.batteryColor(casePct, colorTheme) else 0xFF94A3B8.toInt()
                )
                rv.setViewVisibility(R.id.tv_metric_sample_rate, View.GONE)

                // Card 3: R
                rv.setTextViewText(R.id.tv_metric_anc_label, "R")
                rv.setTextViewText(
                    R.id.tv_island_anc_label,
                    if (rightPct in 0..100) "${rightPct}%${if (state.rightCharging) "⚡" else ""}" else "—"
                )
                rv.setTextViewTextSize(R.id.tv_island_anc_label, TypedValue.COMPLEX_UNIT_SP, 15f)
                rv.setTextColor(
                    R.id.tv_island_anc_label,
                    if (rightPct in 0..100) HeadphoneIconRenderer.batteryColor(rightPct, colorTheme) else 0xFF94A3B8.toInt()
                )
                rv.setViewVisibility(R.id.tv_metric_anc_sub, View.GONE)
            } else {
                // Non-TWS: clean full title on top + 3 cards [Battery+Time | Codec+kHz | ANC]
                rv.setViewVisibility(R.id.tv_island_codec_top, View.GONE)
                rv.setTextViewText(R.id.tv_metric_battery_label, context.getString(R.string.metric_battery_short))
                rv.setTextViewText(R.id.tv_metric_codec_label, context.getString(R.string.metric_codec_short))
                rv.setTextViewText(R.id.tv_metric_anc_label, "ANC")

                // Card 1: Battery + Runtime
                rv.setTextViewText(R.id.tv_island_battery, batteryText)
                rv.setTextViewTextSize(R.id.tv_island_battery, TypedValue.COMPLEX_UNIT_SP, 15f)
                rv.setTextColor(R.id.tv_island_battery, HeadphoneIconRenderer.batteryColor(state.effectiveMinBattery, colorTheme))
                if (state.batteryLevel in 0..100) {
                    rv.setViewVisibility(R.id.tv_metric_time_val, View.VISIBLE)
                    rv.setTextViewText(R.id.tv_metric_time_val, context.getString(R.string.hours_approx_fmt, state.estimatedHoursLeft))
                } else {
                    rv.setViewVisibility(R.id.tv_metric_time_val, View.GONE)
                }

                // Card 2: Codec + Sample Rate
                val codecVal = state.effectiveCodecLabel.ifBlank { "BT" }
                rv.setTextViewText(R.id.tv_island_codec, codecVal)
                rv.setTextViewTextSize(R.id.tv_island_codec, TypedValue.COMPLEX_UNIT_SP, 12f)
                rv.setTextColor(R.id.tv_island_codec, 0xFFF1F5F9.toInt())
                val rateLabel = state.sampleRateLabel
                if (rateLabel.isNotBlank()) {
                    rv.setViewVisibility(R.id.tv_metric_sample_rate, View.VISIBLE)
                    rv.setTextViewText(R.id.tv_metric_sample_rate, rateLabel)
                } else {
                    rv.setViewVisibility(R.id.tv_metric_sample_rate, View.GONE)
                }

                // Card 3: ANC Mode + sub-detail
                rv.setTextViewTextSize(R.id.tv_island_anc_label, TypedValue.COMPLEX_UNIT_SP, 12.5f)
                rv.setTextColor(R.id.tv_island_anc_label, 0xFFF1F5F9.toInt())
                if (!state.model.supportsAnc) {
                    rv.setTextViewText(R.id.tv_island_anc_label, "—")
                    rv.setViewVisibility(R.id.tv_metric_anc_sub, View.GONE)
                } else if (state.model.brand == HeadphoneBrand.SENNHEISER) {
                    val lvl = state.sennheiserTransparencyLevel.coerceIn(0, 100)
                    val ancPct = (50 - lvl).coerceAtLeast(0) * 2
                    val trPct = (lvl - 50).coerceAtLeast(0) * 2
                    val (ancMain, ancSub) = when (state.sennheiserNoiseMode) {
                        SennheiserNoiseMode.OFF -> context.getString(R.string.off_short) to ""
                        SennheiserNoiseMode.ADAPTIVE -> {
                            val sub = when {
                                trPct > 0 -> "${context.getString(R.string.trans_short)} $trPct%"
                                ancPct > 0 -> "ANC $ancPct%"
                                else -> ""
                            }
                            context.getString(R.string.senn_adaptive_short) to sub
                        }
                        SennheiserNoiseMode.CUSTOM -> when {
                            trPct > 0 -> context.getString(R.string.trans_short) to "$trPct%"
                            ancPct > 0 -> "ANC" to "$ancPct%"
                            else -> "ANC" to "0%"
                        }
                    }
                    rv.setTextViewText(R.id.tv_island_anc_label, ancMain)
                    if (ancSub.isNotBlank()) {
                        rv.setViewVisibility(R.id.tv_metric_anc_sub, View.VISIBLE)
                        rv.setTextViewText(R.id.tv_metric_anc_sub, ancSub)
                    } else {
                        rv.setViewVisibility(R.id.tv_metric_anc_sub, View.GONE)
                    }
                } else {
                    rv.setTextViewText(R.id.tv_island_anc_label, state.ancMode.shortLabel(context))
                    rv.setViewVisibility(R.id.tv_metric_anc_sub, View.GONE)
                }
            }

            if (state.model.supportsAnc) {
                rv.setViewVisibility(R.id.btn_island_anc_on, View.VISIBLE)
                rv.setViewVisibility(R.id.btn_island_anc_trans, View.VISIBLE)
                rv.setViewVisibility(R.id.btn_island_anc_off, View.VISIBLE)
                rv.setImageViewBitmap(R.id.btn_island_anc_on, ancOnBmp)
                rv.setImageViewBitmap(R.id.btn_island_anc_trans, ancTransBmp)
                rv.setImageViewBitmap(R.id.btn_island_anc_off, ancOffBmp)
                rv.setOnClickPendingIntent(R.id.btn_island_anc_on, ancOnPending)
                rv.setOnClickPendingIntent(R.id.btn_island_anc_trans, ancTransPending)
                rv.setOnClickPendingIntent(R.id.btn_island_anc_off, ancOffPending)
            } else {
                rv.setViewVisibility(R.id.btn_island_anc_on, View.GONE)
                rv.setViewVisibility(R.id.btn_island_anc_trans, View.GONE)
                rv.setViewVisibility(R.id.btn_island_anc_off, View.GONE)
            }
        }

        if (state.model.brand.companionPackages.isNotEmpty() && state.model.brand.companionAppName.isNotBlank()) {
            val companionIntent = buildCompanionAppLaunchIntent(state.model)
            val companionPending = PendingIntent.getActivity(
                context,
                201,
                companionIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            rv.setViewVisibility(R.id.btn_open_smart_control, View.VISIBLE)
            rv.setTextViewText(R.id.btn_open_smart_control, "${state.model.brand.companionAppName} ↗")
            rv.setOnClickPendingIntent(R.id.btn_open_smart_control, companionPending)
        } else {
            rv.setViewVisibility(R.id.btn_open_smart_control, View.GONE)
        }

        return rv
    }

    private fun buildCompanionAppLaunchIntent(model: HeadphoneModel): Intent {
        val pm = context.packageManager
        for (pkg in model.brand.companionPackages) {
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return launch
            }
        }
        return Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
    }

    private fun cancelPendingDismiss() {
        pendingCancelRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingCancelRunnable = null
    }

    private fun cancelPendingRepost() {
        pendingRepostRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingRepostRunnable = null
    }

    /**
     * Cleanly cancels the existing notification slot and posts a fresh Super Island notification
     * after a short delay so HyperOS Focus Manager re-promotes our capsule if a system/factory
     * Bluetooth banner preempted it right after connect.
     */
    fun repost(
        state: HeadphoneState,
        expandIsland: Boolean = true,
        ancPickerExpanded: Boolean = false
    ) {
        cancelPendingDismiss()
        cancelPendingRepost()
        notificationManager.cancel(NOTIFICATION_ID)
        val task = Runnable {
            pendingRepostRunnable = null
            showOrUpdate(
                state = state,
                expandIsland = expandIsland,
                ancPickerExpanded = ancPickerExpanded
            )
        }
        pendingRepostRunnable = task
        mainHandler.postDelayed(task, 140L)
    }

    fun dismiss() {
        cancelPendingDismiss()
        cancelPendingRepost()
        try {
            val cancelJson = JSONObject().apply {
                put("param_v2", JSONObject().apply {
                    put("protocol", 1)
                    put("business", "iot")
                    put("cancel", true)
                })
            }.toString()

            val extras = Bundle().apply {
                putString("miui.focus.param", cancelJson)
            }
            val cancelNotification = Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_accentum_plus)
                .setContentTitle("")
                .setContentText("")
                .setOngoing(false)
                .addExtras(extras)
                .build()

            notificationManager.notify(NOTIFICATION_ID, cancelNotification)
        } catch (_: Throwable) {
        }
        notificationManager.cancel(NOTIFICATION_ID)
        val task = Runnable {
            pendingCancelRunnable = null
            notificationManager.cancel(NOTIFICATION_ID)
        }
        pendingCancelRunnable = task
        mainHandler.postDelayed(task, 180L)
    }

    private fun buildAncIntent(broadcastAction: String): Intent {
        return Intent(context, AncActionReceiver::class.java).apply {
            action = broadcastAction
        }
    }

    private fun buildAncPendingIntent(requestCode: Int, broadcastAction: String): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            buildAncIntent(broadcastAction),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildHyperIslandJson(
        state: HeadphoneState,
        batteryText: String,
        subtitleText: String,
        displayMode: BatteryDisplayMode,
        activeAccentHex: String,
        ancPickerExpanded: Boolean,
        omitActionsForRelayout: Boolean = false
    ): String {
        val picLeftInfo = JSONObject().apply {
            put("type", 1)
            put("pic", PIC_HEADPHONE_PILL)
        }

        val picRightInfo = JSONObject().apply {
            put("type", 1)
            put("pic", PIC_RIGHT_BADGE)
        }

        val isSplitTws = state.isConnected && state.isTws && prefs.twsIslandLayoutMode == TwsIslandLayoutMode.SPLIT_BUDS
        val effectiveSplitMode = if (displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING) {
            BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT
        } else {
            displayMode
        }
        val leftPct = if (state.leftBattery in 0..100) state.leftBattery else state.effectiveMinBattery
        val rightPct = if (state.rightBattery in 0..100) state.rightBattery else state.effectiveMinBattery
        val leftSplitText = if (effectiveSplitMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) {
            if (leftPct in 0..100) "$leftPct%" else "—"
        } else {
            "L"
        }
        val rightSplitText = if (effectiveSplitMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) {
            if (rightPct in 0..100) "$rightPct%" else "—"
        } else {
            "R"
        }

        val imageTextInfoLeft = JSONObject().apply {
            put("type", 1)
            put("picInfo", picLeftInfo)
            when {
                isSplitTws -> {
                    put("textInfo", JSONObject().apply {
                        put("title", leftSplitText)
                        put("showHighlightColor", leftPct in 0..20)
                    })
                }
                state.isConnected && displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING -> {
                    put("textInfo", JSONObject().apply {
                        put("title", batteryText)
                        put("showHighlightColor", state.batteryLevel in 0..20)
                    })
                }
                else -> {
                    put("textInfo", JSONObject().apply {
                        put("title", "")
                    })
                }
            }
        }

        val bigIslandArea = JSONObject().apply {
            put("imageTextInfoLeft", imageTextInfoLeft)
            if (isSplitTws) {
                put("imageTextInfoRight", JSONObject().apply {
                    put("type", 2)
                    put("picInfo", picRightInfo)
                    put("textInfo", JSONObject().apply {
                        put("title", rightSplitText)
                        put("showHighlightColor", rightPct in 0..20)
                    })
                })
            } else {
                put("picInfo", picRightInfo)
            }
        }

        val smallIslandArea = JSONObject().apply {
            put("picInfo", picLeftInfo)
        }

        val paramIsland = JSONObject().apply {
            put("islandProperty", 1)
            put("bigIslandArea", bigIslandArea)
            put("smallIslandArea", smallIslandArea)
        }

        val showExpandedAncPicker = state.isConnected && state.model.supportsAnc && ancPickerExpanded
        val cardTitle = when {
            !state.isConnected -> context.getString(R.string.status_disconnected)
            showExpandedAncPicker -> context.getString(R.string.hours_compact_fmt, batteryText, state.estimatedHoursLeft)
            else -> "${state.deviceName} · $batteryText"
        }
        val cardContent = when {
            !state.isConnected -> context.getString(R.string.status_headphones_disconnected)
            showExpandedAncPicker -> state.effectiveCodecLabel.ifBlank { state.ancDisplayShortLabel(context) }
            state.model.supportsAnc -> buildString {
                if (state.batteryLevel in 0..100) append(context.getString(R.string.hours_approx_fmt, state.estimatedHoursLeft))
                if (state.effectiveCodecLabel.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(state.effectiveCodecLabel)
                } else {
                    if (isNotEmpty()) append(" · ")
                    append(state.ancDisplayShortLabel(context))
                }
            }
            else -> subtitleText
        }

        // iconTextInfo places the big headphone + battery ring cleanly on the LEFT without the small app icon badge
        val iconTextInfo = JSONObject().apply {
            put("animIconInfo", JSONObject().apply {
                put("type", 0)
                put("src", PIC_HEADPHONE_CARD)
            })
            put("title", cardTitle)
            put("content", cardContent)
        }

        val actionsArray = JSONArray().apply {
            if (state.isConnected && state.model.supportsAnc && !omitActionsForRelayout) {
                if (showExpandedAncPicker) {
                    put(buildFocusActionItem(ACTION_KEY_ANC_ON, AncActionReceiver.ACTION_ANC_ON, PIC_ANC_ON, AncMode.ANC.shortLabel(context), state.ancMode == AncMode.ANC, activeAccentHex))
                    put(buildFocusActionItem(ACTION_KEY_ANC_TRANSPARENCY, AncActionReceiver.ACTION_ANC_TRANSPARENCY, PIC_ANC_TRANSPARENCY, AncMode.TRANSPARENCY.shortLabel(context), state.ancMode == AncMode.TRANSPARENCY, activeAccentHex))
                    put(buildFocusActionItem(ACTION_KEY_ANC_OFF, AncActionReceiver.ACTION_ANC_OFF, PIC_ANC_OFF, AncMode.OFF.shortLabel(context), state.ancMode == AncMode.OFF, activeAccentHex))
                } else {
                    put(
                        buildFocusActionItem(
                            actionKey = ACTION_KEY_ANC_TOGGLE,
                            broadcastAction = AncActionReceiver.ACTION_ANC_EXPAND_TOGGLE,
                            picKey = PIC_ANC_CURRENT,
                            title = state.ancMode.shortLabel(context),
                            isSelected = state.ancMode != AncMode.OFF,
                            activeAccentHex = activeAccentHex
                        )
                    )
                }
            }
        }

        val paramV2 = JSONObject().apply {
            put("protocol", 1)
            put("business", "iot")
            put("islandFirstFloat", false)
            put("enableFloat", false)
            put("updatable", true)
            put("reopen", "reopen")
            put("timeout", if (state.isTestMode) 1 else 720)
            put("filterWhenNoPermission", false)
            put("ticker", if (!state.isConnected) context.getString(R.string.status_disconnected) else "${state.deviceName} $batteryText")
            put("tickerPic", PIC_HEADPHONE_PILL)
            put("aodTitle", prefs.aodDisplayStyle.formatTitle(context, state, batteryText))
            put("aodPic", PIC_HEADPHONE_PILL)
            put("param_island", paramIsland)
            put("iconTextInfo", iconTextInfo)
            if (actionsArray.length() > 0) {
                put("actions", actionsArray)
            }
        }

        return JSONObject().apply {
            put("param_v2", paramV2)
        }.toString()
    }

    private fun buildCustomIslandJson(
        state: HeadphoneState,
        batteryText: String,
        tickerText: String,
        displayMode: BatteryDisplayMode
    ): String {
        val picLeftInfo = JSONObject().apply {
            put("type", 1)
            put("pic", PIC_HEADPHONE_PILL)
        }
        val picRightInfo = JSONObject().apply {
            put("type", 1)
            put("pic", PIC_RIGHT_BADGE)
        }
        val isSplitTws = state.isConnected && state.isTws && prefs.twsIslandLayoutMode == TwsIslandLayoutMode.SPLIT_BUDS
        val effectiveSplitMode = if (displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING) {
            BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT
        } else {
            displayMode
        }
        val leftPct = if (state.leftBattery in 0..100) state.leftBattery else state.effectiveMinBattery
        val rightPct = if (state.rightBattery in 0..100) state.rightBattery else state.effectiveMinBattery
        val leftSplitText = if (effectiveSplitMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) {
            if (leftPct in 0..100) "$leftPct%" else "—"
        } else {
            "L"
        }
        val rightSplitText = if (effectiveSplitMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) {
            if (rightPct in 0..100) "$rightPct%" else "—"
        } else {
            "R"
        }

        val imageTextInfoLeft = JSONObject().apply {
            put("type", 1)
            put("picInfo", picLeftInfo)
            when {
                isSplitTws -> {
                    put("textInfo", JSONObject().apply {
                        put("title", leftSplitText)
                        put("showHighlightColor", leftPct in 0..20)
                    })
                }
                state.isConnected && displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING -> {
                    put("textInfo", JSONObject().apply {
                        put("title", batteryText)
                        put("showHighlightColor", state.batteryLevel in 0..20)
                    })
                }
                else -> {
                    put("textInfo", JSONObject().apply {
                        put("title", "")
                    })
                }
            }
        }
        val paramIsland = JSONObject().apply {
            put("islandProperty", 1)
            put("bigIslandArea", JSONObject().apply {
                put("imageTextInfoLeft", imageTextInfoLeft)
                if (isSplitTws) {
                    put("imageTextInfoRight", JSONObject().apply {
                        put("type", 2)
                        put("picInfo", picRightInfo)
                        put("textInfo", JSONObject().apply {
                            put("title", rightSplitText)
                            put("showHighlightColor", rightPct in 0..20)
                        })
                    })
                } else {
                    put("picInfo", picRightInfo)
                }
            })
            put("smallIslandArea", JSONObject().apply {
                put("picInfo", picLeftInfo)
            })
        }
        return JSONObject().apply {
            put("ticker", tickerText)
            put("tickerPic", PIC_HEADPHONE_PILL)
            put("enableFloat", false)
            put("updatable", true)
            put("isShowNotification", true)
            put("islandFirstFloat", false)
            put("timeout", maxOf(prefs.islandAutoHideSeconds * 1000L + 60_000L, 120_000L))
            put("reopen", true)
            put("aodTitle", prefs.aodDisplayStyle.formatTitle(context, state, batteryText))
            put("aodPic", PIC_HEADPHONE_PILL)
            put("param_island", paramIsland)
        }.toString()
    }

    private fun buildFocusActionItem(
        actionKey: String,
        broadcastAction: String,
        picKey: String,
        title: String,
        isSelected: Boolean,
        activeAccentHex: String
    ): JSONObject {
        val intentUri = buildAncIntent(broadcastAction).toUri(Intent.URI_INTENT_SCHEME)
        val brightAccent = try {
            HeadphoneIconRenderer.isColorBright(android.graphics.Color.parseColor(activeAccentHex))
        } catch (_: Throwable) {
            false
        }
        return JSONObject().apply {
            put("type", 0)
            put("action", actionKey)
            put("actionIcon", picKey)
            put("actionTitle", title)
            put("actionBgColor", if (isSelected) activeAccentHex else "#2A2F3B")
            put("actionTitleColor", if (isSelected && brightAccent) "#0B0D12" else "#FFFFFF")
            put("actionIntentType", 2)
            put("actionIntent", intentUri)
        }
    }

    companion object {
        fun openCompanionApp(context: Context, model: HeadphoneModel = HeadphoneModel.ACCENTUM_PLUS) {
            val primaryPkg = model.brand.companionPackages.firstOrNull() ?: return
            val pm = context.packageManager
            val intent = model.brand.companionPackages.firstNotNullOfOrNull { pkg ->
                pm.getLaunchIntentForPackage(pkg)
            } ?: Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$primaryPkg")
            )
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }

        fun openSmartControl(context: Context) = openCompanionApp(context, HeadphoneModel.ACCENTUM_PLUS)

        const val CHANNEL_ID = "sennheiser_hyper_island_channel"
        const val CHANNEL_ID_LIVE_UPDATES = "sennheiser_live_updates_channel"
        const val NOTIFICATION_ID = 4201
        private const val PIC_HEADPHONE_PILL = "miui.focus.pic_headphone_pill"
        private const val PIC_HEADPHONE_CARD = "miui.focus.pic_headphone_card"
        private const val PIC_RIGHT_BADGE = "miui.focus.pic_right_badge"
        private const val PIC_ANC_ON = "miui.focus.pic_anc_on"
        private const val PIC_ANC_TRANSPARENCY = "miui.focus.pic_anc_transparency"
        private const val PIC_ANC_OFF = "miui.focus.pic_anc_off"
        private const val PIC_ANC_CURRENT = "miui.focus.pic_anc_current"

        private const val ACTION_KEY_ANC_ON = "miui.focus.action_anc_on"
        private const val ACTION_KEY_ANC_TRANSPARENCY = "miui.focus.action_anc_transparency"
        private const val ACTION_KEY_ANC_OFF = "miui.focus.action_anc_off"
        private const val ACTION_KEY_ANC_TOGGLE = "miui.focus.action_anc_toggle"

        fun getHyperOsVersion(): String? {
            return try {
                val clazz = Class.forName("android.os.SystemProperties")
                val get = clazz.getMethod("get", String::class.java, String::class.java)
                val version = get.invoke(null, "ro.mi.os.version.name", "") as? String
                version?.takeIf { it.isNotBlank() }
            } catch (_: Throwable) {
                null
            }
        }

        fun hasFocusNotificationPermission(context: Context): Boolean {
            return try {
                val uri = Uri.parse("content://miui.statusbar.notification.public")
                val extras = Bundle().apply {
                    putString("package", context.packageName)
                }
                val result = context.contentResolver.call(uri, "canShowFocus", null, extras)
                result?.getBoolean("canShowFocus", false) ?: false
            } catch (t: Throwable) {
                Log.d("HyperIslandNotifier", "Focus permission check unavailable: ${t.message}")
                false
            }
        }
    }
}
