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
import android.util.Log
import com.sennheiser.hyperisland.MainActivity
import com.sennheiser.hyperisland.R
import com.sennheiser.hyperisland.bluetooth.AncActionReceiver
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.prefs.AppPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Posts native Xiaomi HyperOS 3 Hyper Island / HyperOS 2 Focus Notifications
 * with model-specific icons, configurable battery percentage placement (left vs inside ring),
 * and interactive ANC toggle buttons (ANC / Transparency / Off) in the expanded card.
 */
class HyperIslandNotifier(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val prefs = AppPreferences(context)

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
        val showPercentInRing = displayMode == BatteryDisplayMode.INSIDE_RING_ONLY
        val showPercentOnLeft = displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING

        val batteryText = if (state.batteryLevel in 0..100) "${state.batteryLevel}%" else "Підключено"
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
            showPercentOnLeft = showPercentOnLeft,
            expandIsland = expandIsland
        )

        // Render model-specific headphone badge, battery ring, and ANC action icons
        val headphoneBitmap = HeadphoneIconRenderer.createHeadphoneBadgeBitmap(state.model, 128)
        val batteryRingBitmap = HeadphoneIconRenderer.createBatteryRingBitmap(
            batteryPercent = state.batteryLevel,
            showTextInside = showPercentInRing,
            sizePx = 128
        )
        val ancOnBmp = HeadphoneIconRenderer.createAncButtonBitmap(AncMode.ANC, state.ancMode == AncMode.ANC)
        val ancTransBmp = HeadphoneIconRenderer.createAncButtonBitmap(AncMode.TRANSPARENCY, state.ancMode == AncMode.TRANSPARENCY)
        val ancOffBmp = HeadphoneIconRenderer.createAncButtonBitmap(AncMode.OFF, state.ancMode == AncMode.OFF)

        val picsBundle = Bundle().apply {
            putParcelable(PIC_HEADPHONE, Icon.createWithBitmap(headphoneBitmap))
            putParcelable(PIC_BATTERY_RING, Icon.createWithBitmap(batteryRingBitmap))
            putParcelable(PIC_ANC_ON, Icon.createWithBitmap(ancOnBmp))
            putParcelable(PIC_ANC_TRANSPARENCY, Icon.createWithBitmap(ancTransBmp))
            putParcelable(PIC_ANC_OFF, Icon.createWithBitmap(ancOffBmp))
        }

        // Build Notification.Actions for Xiaomi miui.focus.actions (ANC / Transparency / Off)
        val ancOnAction = buildAncAction(
            requestCode = 101,
            broadcastAction = AncActionReceiver.ACTION_ANC_ON,
            title = AncMode.ANC.shortLabel,
            icon = Icon.createWithBitmap(ancOnBmp)
        )
        val ancTransAction = buildAncAction(
            requestCode = 102,
            broadcastAction = AncActionReceiver.ACTION_ANC_TRANSPARENCY,
            title = AncMode.TRANSPARENCY.shortLabel,
            icon = Icon.createWithBitmap(ancTransBmp)
        )
        val ancOffAction = buildAncAction(
            requestCode = 103,
            broadcastAction = AncActionReceiver.ACTION_ANC_OFF,
            title = AncMode.OFF.shortLabel,
            icon = Icon.createWithBitmap(ancOffBmp)
        )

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
            // Allow swiping away in test mode; keep persistent during real connection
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
        notificationManager.cancel(NOTIFICATION_ID)
    }

    private fun buildAncAction(
        requestCode: Int,
        broadcastAction: String,
        title: String,
        icon: Icon
    ): Notification.Action {
        val intent = Intent(context, AncActionReceiver::class.java).apply {
            action = broadcastAction
        }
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
        showPercentOnLeft: Boolean,
        expandIsland: Boolean
    ): String {
        val picHeadphoneInfo = JSONObject().apply {
            put("type", 1)
            put("pic", PIC_HEADPHONE)
        }

        val picRingInfo = JSONObject().apply {
            put("type", 1)
            put("pic", PIC_BATTERY_RING)
        }

        val imageTextInfoLeft = JSONObject().apply {
            put("type", 1)
            put("picInfo", picHeadphoneInfo)
            if (showPercentOnLeft) {
                put("textInfo", JSONObject().apply {
                    put("title", batteryText)
                    put("showHighlightColor", state.batteryLevel in 0..20)
                })
            } else {
                // Keep left side clean (headphone icon only) when % is shown inside the ring
                put("textInfo", JSONObject().apply {
                    put("title", "")
                })
            }
        }

        val bigIslandArea = JSONObject().apply {
            put("imageTextInfoLeft", imageTextInfoLeft)
            put("picInfo", picRingInfo)
        }

        val smallIslandArea = JSONObject().apply {
            put("picInfo", picRingInfo)
        }

        val paramIsland = JSONObject().apply {
            put("islandProperty", 1)
            put("bigIslandArea", bigIslandArea)
            put("smallIslandArea", smallIslandArea)
        }

        val baseInfo = JSONObject().apply {
            put("type", 2)
            put("title", "${state.deviceName} — $batteryText")
            put("content", subtitleText)
            put("colorTitle", state.batteryHexColor)
        }

        // Expanded card interactive ANC buttons (Template 3.10: actions, up to 3 circular buttons)
        val actionsArray = JSONArray().apply {
            put(buildFocusActionItem(ACTION_KEY_ANC_ON, PIC_ANC_ON, AncMode.ANC.shortLabel, state.ancMode == AncMode.ANC))
            put(buildFocusActionItem(ACTION_KEY_ANC_TRANSPARENCY, PIC_ANC_TRANSPARENCY, AncMode.TRANSPARENCY.shortLabel, state.ancMode == AncMode.TRANSPARENCY))
            put(buildFocusActionItem(ACTION_KEY_ANC_OFF, PIC_ANC_OFF, AncMode.OFF.shortLabel, state.ancMode == AncMode.OFF))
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
            put("tickerPic", PIC_HEADPHONE)
            put("aodTitle", "${state.deviceName} · $batteryText")
            put("aodPic", PIC_HEADPHONE)
            put("param_island", paramIsland)
            put("baseInfo", baseInfo)
            put("actions", actionsArray)
            if (state.batteryLevel in 0..100) {
                put("progressInfo", JSONObject().apply {
                    put("progress", state.batteryLevel)
                    put("colorProgress", state.batteryHexColor)
                })
            }
        }

        return JSONObject().apply {
            put("param_v2", paramV2)
        }.toString()
    }

    private fun buildFocusActionItem(
        actionKey: String,
        picKey: String,
        title: String,
        isSelected: Boolean
    ): JSONObject {
        return JSONObject().apply {
            put("type", 0)
            put("action", actionKey)
            put("actionIcon", picKey)
            put("actionTitle", title)
            put("actionBgColor", if (isSelected) "#3B82F6" else "#2A2F3B")
            put("actionTitleColor", "#FFFFFF")
        }
    }

    companion object {
        const val CHANNEL_ID = "sennheiser_hyper_island_channel"
        const val NOTIFICATION_ID = 4201
        private const val PIC_HEADPHONE = "miui.focus.pic_headphone"
        private const val PIC_BATTERY_RING = "miui.focus.pic_battery_ring"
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
