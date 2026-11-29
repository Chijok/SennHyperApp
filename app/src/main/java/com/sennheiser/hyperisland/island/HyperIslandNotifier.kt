package com.sennheiser.hyperisland.island

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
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
        val subtitleText = if (state.batteryLevel in 0..100) {
            "${state.ancMode.fullLabel} · ≈ ${state.estimatedHoursLeft} год"
        } else {
            "${state.ancMode.fullLabel} · Bluetooth"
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
            displayMode = displayMode,
            expandIsland = expandIsland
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

        val ancOnAction = buildAncAction(101, AncActionReceiver.ACTION_ANC_ON, AncMode.ANC.shortLabel, Icon.createWithBitmap(ancOnBmp))
        val ancTransAction = buildAncAction(102, AncActionReceiver.ACTION_ANC_TRANSPARENCY, AncMode.TRANSPARENCY.shortLabel, Icon.createWithBitmap(ancTransBmp))
        val ancOffAction = buildAncAction(103, AncActionReceiver.ACTION_ANC_OFF, AncMode.OFF.shortLabel, Icon.createWithBitmap(ancOffBmp))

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

    private fun buildAncAction(
        requestCode: Int,
        broadcastAction: String,
        title: String,
        icon: Icon
    ): Notification.Action {
        val intent = buildAncIntent(broadcastAction)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Action.Builder(icon, title, pendingIntent).build()
    }

    private fun buildHyperIslandJson(
        state: HeadphoneState,
        batteryText: String,
        subtitleText: String,
        displayMode: BatteryDisplayMode,
        expandIsland: Boolean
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
            put(
                buildFocusActionItem(
                    actionKey = ACTION_KEY_ANC_ON,
                    broadcastAction = AncActionReceiver.ACTION_ANC_ON,
                    picKey = PIC_ANC_ON,
                    title = AncMode.ANC.shortLabel,
                    isSelected = state.ancMode == AncMode.ANC
                )
            )
            put(
                buildFocusActionItem(
                    actionKey = ACTION_KEY_ANC_TRANSPARENCY,
                    broadcastAction = AncActionReceiver.ACTION_ANC_TRANSPARENCY,
                    picKey = PIC_ANC_TRANSPARENCY,
                    title = AncMode.TRANSPARENCY.shortLabel,
                    isSelected = state.ancMode == AncMode.TRANSPARENCY
                )
            )
            put(
                buildFocusActionItem(
                    actionKey = ACTION_KEY_ANC_OFF,
                    broadcastAction = AncActionReceiver.ACTION_ANC_OFF,
                    picKey = PIC_ANC_OFF,
                    title = AncMode.OFF.shortLabel,
                    isSelected = state.ancMode == AncMode.OFF
                )
            )
        }

        val paramV2 = JSONObject().apply {
            put("protocol", 1)
            put("business", "iot")
            put("islandFirstFloat", true)
            put("enableFloat", expandIsland)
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
            put("actionIntentType", 2) // 2 = BroadcastReceiver (exported=true in Manifest)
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
