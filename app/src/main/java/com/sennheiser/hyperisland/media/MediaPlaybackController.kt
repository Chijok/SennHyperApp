package com.sennheiser.hyperisland.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.MediaRouter2
import android.os.Build
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MediaPlaybackState(
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val artwork: Bitmap? = null,
    val artworkColors: List<Int> = emptyList(),
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val lastUpdateElapsedMs: Long = 0L,
    val hasNotificationAccess: Boolean = false,
    val sourcePackage: String = ""
) {
    fun currentPositionMs(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
        if (durationMs <= 0L) return positionMs.coerceAtLeast(0L)
        val raw = if (isPlaying && lastUpdateElapsedMs > 0L) {
            positionMs + ((nowElapsedMs - lastUpdateElapsedMs) * playbackSpeed).toLong()
        } else {
            positionMs
        }
        return raw.coerceIn(0L, durationMs)
    }
}

object MediaPlaybackController {

    private val _state = MutableStateFlow(MediaPlaybackState())
    val state: StateFlow<MediaPlaybackState> = _state.asStateFlow()

    @Volatile
    private var activeController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            val ctrl = activeController ?: return
            publishFromController(ctrl)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            val ctrl = activeController ?: return
            publishFromController(ctrl)
        }
    }

    fun hasNotificationAccess(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return enabled.contains(context.packageName, ignoreCase = true)
    }

    fun openAudioOutputSwitcher(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val opened = runCatching {
                MediaRouter2.getInstance(context).showSystemOutputSwitcher()
            }.getOrDefault(false)
            if (opened) return
        }
        val volumePanel = Intent("com.android.settings.panel.action.VOLUME").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(volumePanel) }.isSuccess) return
        val btSettings = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(btSettings) }
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun refresh(context: Context) {
        val granted = hasNotificationAccess(context)
        if (!granted) {
            detachController()
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val playing = audio?.isMusicActive == true
            _state.value = MediaPlaybackState(
                isPlaying = playing,
                hasNotificationAccess = false
            )
            return
        }

        try {
            val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val component = ComponentName(context, MediaSessionListenerService::class.java)
            val controllers = manager.getActiveSessions(component)
            bindBestController(context, controllers)
        } catch (_: Throwable) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            _state.value = _state.value.copy(
                isPlaying = audio?.isMusicActive == true,
                hasNotificationAccess = granted
            )
        }
    }

    internal fun bindBestController(context: Context, controllers: List<MediaController>?) {
        val list = controllers.orEmpty()
        val chosen = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: list.firstOrNull { it.metadata != null }
            ?: list.firstOrNull()

        if (chosen == null) {
            detachController()
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            _state.value = MediaPlaybackState(
                isPlaying = audio?.isMusicActive == true,
                hasNotificationAccess = true
            )
            return
        }

        if (activeController?.sessionToken != chosen.sessionToken) {
            detachController()
            activeController = chosen
            runCatching { chosen.registerCallback(controllerCallback) }
        }
        publishFromController(chosen)
    }

    private fun detachController() {
        activeController?.let { ctrl ->
            runCatching { ctrl.unregisterCallback(controllerCallback) }
        }
        activeController = null
    }

    private fun publishFromController(ctrl: MediaController) {
        val meta = ctrl.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val pb = ctrl.playbackState
        val playing = pb?.state == PlaybackState.STATE_PLAYING
        val pos = pb?.position ?: 0L
        val speed = pb?.playbackSpeed?.takeIf { it > 0f } ?: 1f
        val lastUpd = pb?.lastPositionUpdateTime?.takeIf { it > 0L } ?: SystemClock.elapsedRealtime()
        val colors = if (art != null) extractVibrantColors(art) else emptyList()

        _state.value = MediaPlaybackState(
            isPlaying = playing,
            title = title,
            artist = artist,
            artwork = art,
            artworkColors = colors,
            positionMs = pos.coerceAtLeast(0L),
            durationMs = duration.coerceAtLeast(0L),
            playbackSpeed = speed,
            lastUpdateElapsedMs = lastUpd,
            hasNotificationAccess = true,
            sourcePackage = ctrl.packageName ?: ""
        )
    }

    private fun extractVibrantColors(bmp: Bitmap): List<Int> {
        return try {
            val scaled = Bitmap.createScaledBitmap(bmp, 24, 24, true)
            val hsv = FloatArray(3)
            val binWeight = FloatArray(24)
            val binHueSum = FloatArray(24)
            val binSatSum = FloatArray(24)
            val binValSum = FloatArray(24)
            val binCount = IntArray(24)

            for (y in 0 until 24) {
                for (x in 0 until 24) {
                    val px = scaled.getPixel(x, y)
                    Color.colorToHSV(px, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    // Include muted/dark saturated tones (e.g. dark emerald/teal covers) while skipping pure black/white/gray
                    if (sat > 0.07f && value > 0.08f && value < 0.96f) {
                        val bin = ((hsv[0] / 15f).toInt()).coerceIn(0, 23)
                        val weight = (sat * sat + 0.08f) * (0.35f + value)
                        binWeight[bin] += weight
                        binHueSum[bin] += hsv[0] * weight
                        binSatSum[bin] += sat * weight
                        binValSum[bin] += value * weight
                        binCount[bin]++
                    }
                }
            }
            if (scaled != bmp) scaled.recycle()

            val rankedBins = (0 until 24)
                .filter { binWeight[it] > 0f }
                .sortedByDescending { binWeight[it] }

            if (rankedBins.isEmpty()) return emptyList()

            val primaryBin = rankedBins.first()
            val primaryHue = (binHueSum[primaryBin] / binWeight[primaryBin]) % 360f
            val primarySat = (binSatSum[primaryBin] / binWeight[primaryBin]).coerceIn(0.45f, 0.88f)
            val primaryVal = (binValSum[primaryBin] / binWeight[primaryBin]).coerceIn(0.38f, 0.68f)
            val c1 = Color.HSVToColor(floatArrayOf(primaryHue, primarySat, primaryVal))

            val secondaryBin = rankedBins.drop(1).firstOrNull { b ->
                val h = (binHueSum[b] / binWeight[b]) % 360f
                val diff = kotlin.math.abs(h - primaryHue)
                minOf(diff, 360f - diff) in 20f..140f && binWeight[b] > binWeight[primaryBin] * 0.25f
            }
            val c2 = if (secondaryBin != null) {
                val h2 = (binHueSum[secondaryBin] / binWeight[secondaryBin]) % 360f
                val s2 = (binSatSum[secondaryBin] / binWeight[secondaryBin]).coerceIn(0.42f, 0.85f)
                val v2 = (binValSum[secondaryBin] / binWeight[secondaryBin]).coerceIn(0.32f, 0.60f)
                Color.HSVToColor(floatArrayOf(h2, s2, v2))
            } else {
                Color.HSVToColor(floatArrayOf((primaryHue + 18f) % 360f, (primarySat * 0.9f).coerceIn(0.40f, 0.82f), (primaryVal * 0.82f).coerceIn(0.28f, 0.54f)))
            }
            listOf(c1, c2)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun togglePlayPause(context: Context) {
        val ctrl = activeController
        if (ctrl != null) {
            val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
            if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
            return
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        _state.value = _state.value.copy(isPlaying = !_state.value.isPlaying)
    }

    fun skipNext(context: Context) {
        val ctrl = activeController
        if (ctrl != null) {
            ctrl.transportControls.skipToNext()
            return
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun skipPrevious(context: Context) {
        val ctrl = activeController
        if (ctrl != null) {
            ctrl.transportControls.skipToPrevious()
            return
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun seekTo(context: Context, positionMs: Long) {
        val ctrl = activeController ?: return
        val target = positionMs.coerceAtLeast(0L)
        runCatching { ctrl.transportControls.seekTo(target) }
        _state.value = _state.value.copy(
            positionMs = target,
            lastUpdateElapsedMs = SystemClock.elapsedRealtime()
        )
    }

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}

class MediaSessionListenerService : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        MediaPlaybackController.bindBestController(this, controllers)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            sessionManager = mgr
            val component = ComponentName(this, MediaSessionListenerService::class.java)
            mgr.addOnActiveSessionsChangedListener(sessionsListener, component)
            MediaPlaybackController.bindBestController(this, mgr.getActiveSessions(component))
        } catch (_: Throwable) {
        }
    }

    override fun onListenerDisconnected() {
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Throwable) {
        }
        super.onListenerDisconnected()
    }
}
