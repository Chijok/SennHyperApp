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
import android.view.View
import android.widget.RemoteViews
import com.sennheiser.hyperisland.MainActivity
import com.sennheiser.hyperisland.R
import com.sennheiser.hyperisland.bluetooth.AncActionReceiver
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.BatteryColorTheme
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.prefs.AppPreferences
import org.json.JSONArray
import org.json.JSONObject

class HyperIslandNotifier(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val prefs = AppPreferences(context)
    private val mainHandler = Handler(Looper.getMainLooper())

    init {
        ensureChannel()
    }

    private fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_island_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_island_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        notificationManager.createNotificationChannel(channel)
    }

    fun showOrUpdate(state: HeadphoneState, expandIsland: Boolean) {
        val displayMode = prefs.batteryDisplayMode
        val colorTheme = prefs.batteryColorTheme
        val batteryText = if (state.batteryLevel in 0..100) "${state.batteryLevel}%" else "—"
        val codecSuffix = if (state.codecName.isNotBlank()) " · ${state.codecName}" else ""
        val subtitleText = if (state.batteryLevel in 0..100) {
            "${state.ancMode.fullLabel}$codecSuffix · ≈ ${state.estimatedHoursLeft} год"
        } else {
            "${state.ancMode.fullLabel}$codecSuffix"
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val islandJson = buildHyperIslandJson(
            state = state,
            batteryText = batteryText,
            subtitleText = subtitleText,
            displayMode = displayMode
        )

        val pillLeftBitmap = HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
            context = context,
            model = state.model,
            batteryPercentForRing = if (displayMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) {
                state.batteryLevel
            } else {
                null
            },
            colorTheme = colorTheme,
            sizePx = 144
        )
        val expandedPhotoBitmap = HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
            context = context,
            model = state.model,
            batteryPercentForRing = state.batteryLevel,
            colorTheme = colorTheme,
            sizePx = 144
        )

        val pillRightBitmap = when (displayMode) {
            BatteryDisplayMode.HYPER_OS_BATTERY ->
                HeadphoneIconRenderer.createHyperOsBatteryBitmap(state.batteryLevel, colorTheme)
            BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT ->
                HeadphoneIconRenderer.createPercentTextBitmap(state.batteryLevel, colorTheme, 128)
            BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                HeadphoneIconRenderer.createBatteryRingBitmap(state.batteryLevel, showTextInside = false, colorTheme = colorTheme, sizePx = 128)
            BatteryDisplayMode.INSIDE_RING_ONLY ->
                HeadphoneIconRenderer.createBatteryRingBitmap(state.batteryLevel, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
        }

        val ancOnBmp = HeadphoneIconRenderer.createAncButtonBitmap(AncMode.ANC, state.ancMode == AncMode.ANC)
        val ancTransBmp = HeadphoneIconRenderer.createAncButtonBitmap(AncMode.TRANSPARENCY, state.ancMode == AncMode.TRANSPARENCY)
        val ancOffBmp = HeadphoneIconRenderer.createAncButtonBitmap(AncMode.OFF, state.ancMode == AncMode.OFF)

        val picsBundle = Bundle().apply {
            putParcelable(PIC_HEADPHONE_PILL, Icon.createWithBitmap(pillLeftBitmap))
            putParcelable(PIC_HEADPHONE_CARD, Icon.createWithBitmap(expandedPhotoBitmap))
            putParcelable(PIC_RIGHT_BADGE, Icon.createWithBitmap(pillRightBitmap))
            putParcelable(PIC_ANC_ON, Icon.createWithBitmap(ancOnBmp))
            putParcelable(PIC_ANC_TRANSPARENCY, Icon.createWithBitmap(ancTransBmp))
            putParcelable(PIC_ANC_OFF, Icon.createWithBitmap(ancOffBmp))
        }

        val ancOnPending = buildAncPendingIntent(101, AncActionReceiver.ACTION_ANC_ON)
        val ancTransPending = buildAncPendingIntent(102, AncActionReceiver.ACTION_ANC_TRANSPARENCY)
        val ancOffPending = buildAncPendingIntent(103, AncActionReceiver.ACTION_ANC_OFF)

        val ancOnAction = Notification.Action.Builder(Icon.createWithBitmap(ancOnBmp), AncMode.ANC.shortLabel, ancOnPending).build()
        val ancTransAction = Notification.Action.Builder(Icon.createWithBitmap(ancTransBmp), AncMode.TRANSPARENCY.shortLabel, ancTransPending).build()
        val ancOffAction = Notification.Action.Builder(Icon.createWithBitmap(ancOffBmp), AncMode.OFF.shortLabel, ancOffPending).build()

        val focusActionsBundle = Bundle().apply {
            putParcelable(ACTION_KEY_ANC_ON, ancOnAction)
            putParcelable(ACTION_KEY_ANC_TRANSPARENCY, ancTransAction)
            putParcelable(ACTION_KEY_ANC_OFF, ancOffAction)
        }

        val extrasBundle = Bundle().apply {
            putString("miui.focus.param", islandJson)
            putBundle("miui.focus.pics", picsBundle)
            putBundle("miui.focus.actions", focusActionsBundle)
            putBoolean("android.requestPromotedOngoing", true)

            // Attach the custom redesigned expanded card (miui.focus.rv / rvNight)
            // IMPORTANT: HyperOS 3 requires `miui.focus.param.custom` alongside `miui.focus.rv`
            // so the collapsed summary pill (`param_island`) renders instead of smallIcon fallback.
            if (prefs.enableCustomExpandedCard) {
                val customRv = buildExpandedRemoteViews(
                    state = state,
                    batteryText = batteryText,
                    colorTheme = colorTheme,
                    ancOnBmp = ancOnBmp,
                    ancTransBmp = ancTransBmp,
                    ancOffBmp = ancOffBmp,
                    ancOnPending = ancOnPending,
                    ancTransPending = ancTransPending,
                    ancOffPending = ancOffPending
                )
                putString("miui.focus.param.custom", buildCustomIslandJson(state, batteryText, displayMode))
                putParcelable("miui.focus.rv", customRv)
                putParcelable("miui.focus.rvNight", customRv)
            }
        }

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_accentum_plus)
            .setContentTitle("${state.deviceName} · $batteryText")
            .setContentText(subtitleText)
            .setContentIntent(openAppIntent)
            .setOngoing(!state.isTestMode)
            .setOnlyAlertOnce(!expandIsland)
            .setCategory(Notification.CATEGORY_STATUS)
            .addAction(ancOnAction)
            .addAction(ancTransAction)
            .addAction(ancOffAction)
            .addExtras(extrasBundle)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildExpandedRemoteViews(
        state: HeadphoneState,
        batteryText: String,
        colorTheme: BatteryColorTheme,
        ancOnBmp: Bitmap,
        ancTransBmp: Bitmap,
        ancOffBmp: Bitmap,
        ancOnPending: PendingIntent,
        ancTransPending: PendingIntent,
        ancOffPending: PendingIntent
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.hyper_island_expanded)
        val fullModelTitle = if (state.deviceName.contains("Sennheiser", ignoreCase = true)) {
            state.deviceName
        } else {
            "Sennheiser ${state.deviceName}"
        }
        rv.setTextViewText(R.id.tv_island_title, fullModelTitle)
        rv.setImageViewResource(R.id.iv_island_hero, state.model.imageRes)

        rv.setTextViewText(R.id.tv_island_battery, batteryText)
        rv.setTextColor(R.id.tv_island_battery, HeadphoneIconRenderer.batteryColor(state.batteryLevel, colorTheme))

        if (state.codecName.isNotBlank()) {
            rv.setViewVisibility(R.id.tv_island_codec, View.VISIBLE)
            rv.setTextViewText(R.id.tv_island_codec, state.codecName)
        } else {
            rv.setViewVisibility(R.id.tv_island_codec, View.GONE)
        }

        val ancSubtitle = if (state.batteryLevel in 0..100) {
            "${state.ancMode.fullLabel} · ≈ ${state.estimatedHoursLeft} год"
        } else {
            state.ancMode.fullLabel
        }
        rv.setTextViewText(R.id.tv_island_anc_label, ancSubtitle)

        rv.setImageViewBitmap(R.id.btn_island_anc_on, ancOnBmp)
        rv.setImageViewBitmap(R.id.btn_island_anc_trans, ancTransBmp)
        rv.setImageViewBitmap(R.id.btn_island_anc_off, ancOffBmp)

        rv.setOnClickPendingIntent(R.id.btn_island_anc_on, ancOnPending)
        rv.setOnClickPendingIntent(R.id.btn_island_anc_trans, ancTransPending)
        rv.setOnClickPendingIntent(R.id.btn_island_anc_off, ancOffPending)

        // Open Sennheiser Smart Control Plus (or legacy Smart Control, or fallback to SennHyperApp)
        val smartControlIntent = buildSmartControlLaunchIntent()
        val smartControlPending = PendingIntent.getActivity(
            context,
            201,
            smartControlIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        rv.setOnClickPendingIntent(R.id.btn_open_smart_control, smartControlPending)

        return rv
    }

    private fun buildSmartControlLaunchIntent(): Intent {
        val pm = context.packageManager
        val plusIntent = pm.getLaunchIntentForPackage("com.sonova.chb.control")
        if (plusIntent != null) {
            plusIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return plusIntent
        }
        val legacyIntent = pm.getLaunchIntentForPackage("com.sennheiser.control")
        if (legacyIntent != null) {
            legacyIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return legacyIntent
        }
        return Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
    }

    fun dismiss() {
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
        mainHandler.postDelayed({ notificationManager.cancel(NOTIFICATION_ID) }, 180L)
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

        val imageTextInfoLeft = JSONObject().apply {
            put("type", 1)
            put("picInfo", picLeftInfo)
            if (displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING) {
                put("textInfo", JSONObject().apply {
                    put("title", batteryText)
                    put("showHighlightColor", state.batteryLevel in 0..20)
                })
            } else {
                put("textInfo", JSONObject().apply {
                    put("title", "")
                })
            }
        }

        val bigIslandArea = JSONObject().apply {
            put("imageTextInfoLeft", imageTextInfoLeft)
            put("picInfo", picRightInfo)
        }

        val smallIslandArea = JSONObject().apply {
            put("picInfo", picLeftInfo)
        }

        val paramIsland = JSONObject().apply {
            put("islandProperty", 1)
            put("bigIslandArea", bigIslandArea)
            put("smallIslandArea", smallIslandArea)
        }

        val chatInfo = JSONObject().apply {
            put("picProfile", PIC_HEADPHONE_CARD)
            put("title", "${state.deviceName} · $batteryText")
            put("content", subtitleText)
        }

        val actionsArray = JSONArray().apply {
            put(buildFocusActionItem(ACTION_KEY_ANC_ON, AncActionReceiver.ACTION_ANC_ON, PIC_ANC_ON, AncMode.ANC.shortLabel, state.ancMode == AncMode.ANC))
            put(buildFocusActionItem(ACTION_KEY_ANC_TRANSPARENCY, AncActionReceiver.ACTION_ANC_TRANSPARENCY, PIC_ANC_TRANSPARENCY, AncMode.TRANSPARENCY.shortLabel, state.ancMode == AncMode.TRANSPARENCY))
            put(buildFocusActionItem(ACTION_KEY_ANC_OFF, AncActionReceiver.ACTION_ANC_OFF, PIC_ANC_OFF, AncMode.OFF.shortLabel, state.ancMode == AncMode.OFF))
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
            put("ticker", "${state.deviceName} $batteryText")
            put("tickerPic", PIC_HEADPHONE_PILL)
            put("aodTitle", "${state.deviceName} · $batteryText")
            put("aodPic", PIC_HEADPHONE_PILL)
            put("param_island", paramIsland)
            put("chatInfo", chatInfo)
            put("actions", actionsArray)
        }

        return JSONObject().apply {
            put("param_v2", paramV2)
        }.toString()
    }

    /**
     * Builds the `miui.focus.param.custom` JSON payload used by HyperOS 3 when `miui.focus.rv`
     * is present, keeping `param_island` + `ticker` + `aodTitle` without conflicting template nodes.
     */
    private fun buildCustomIslandJson(
        state: HeadphoneState,
        batteryText: String,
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
        val imageTextInfoLeft = JSONObject().apply {
            put("type", 1)
            put("picInfo", picLeftInfo)
            if (displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING) {
                put("textInfo", JSONObject().apply {
                    put("title", batteryText)
                    put("showHighlightColor", state.batteryLevel in 0..20)
                })
            } else {
                put("textInfo", JSONObject().apply {
                    put("title", "")
                })
            }
        }
        val paramIsland = JSONObject().apply {
            put("islandProperty", 1)
            put("bigIslandArea", JSONObject().apply {
                put("imageTextInfoLeft", imageTextInfoLeft)
                put("picInfo", picRightInfo)
            })
            put("smallIslandArea", JSONObject().apply {
                put("picInfo", picLeftInfo)
            })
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
            put("ticker", "${state.deviceName} $batteryText")
            put("tickerPic", PIC_HEADPHONE_PILL)
            put("aodTitle", "${state.deviceName} · $batteryText")
            put("aodPic", PIC_HEADPHONE_PILL)
            put("param_island", paramIsland)
        }
        return JSONObject().apply {
            put("param_v2", paramV2)
        }.toString()
    }

    private fun buildFocusActionItem(
        actionKey: String,
        broadcastAction: String,
        picKey: String,
        title: String,
        isSelected: Boolean
    ): JSONObject {
        val intentUri = buildAncIntent(broadcastAction).toUri(Intent.URI_INTENT_SCHEME)
        return JSONObject().apply {
            put("type", 0)
            put("action", actionKey)
            put("actionIcon", picKey)
            put("actionTitle", title)
            put("actionBgColor", if (isSelected) "#1D8CFF" else "#2A2F3B")
            put("actionTitleColor", "#FFFFFF")
            put("actionIntentType", 2)
            put("actionIntent", intentUri)
        }
    }

    companion object {
        const val CHANNEL_ID = "sennheiser_hyper_island_channel"
        const val NOTIFICATION_ID = 4201
        private const val PIC_HEADPHONE_PILL = "miui.focus.pic_headphone_pill"
        private const val PIC_HEADPHONE_CARD = "miui.focus.pic_headphone_card"
        private const val PIC_RIGHT_BADGE = "miui.focus.pic_right_badge"
        private const val PIC_ANC_ON = "miui.focus.pic_anc_on"
        private const val PIC_ANC_TRANSPARENCY = "miui.focus.pic_anc_transparency"
        private const val PIC_ANC_OFF = "miui.focus.pic_anc_off"

        private const val ACTION_KEY_ANC_ON = "miui.focus.action_anc_on"
        private const val ACTION_KEY_ANC_TRANSPARENCY = "miui.focus.action_anc_transparency"
        private const val ACTION_KEY_ANC_OFF = "miui.focus.action_anc_off"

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
