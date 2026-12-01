package com.sennheiser.hyperisland.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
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
    val hasNotificationAccess: Boolean = false,
    val sourcePackage: String = ""
)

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
                title = "",
                artist = "",
                artwork = null,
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
        val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING

        _state.value = MediaPlaybackState(
            isPlaying = playing,
            title = title,
            artist = artist,
            artwork = art,
            hasNotificationAccess = true,
            sourcePackage = ctrl.packageName ?: ""
        )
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
