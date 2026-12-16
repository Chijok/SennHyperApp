package com.sennheiser.hyperisland.media

import android.app.ActivityOptions
import android.app.AppOpsManager
import android.app.Notification
import android.content.ComponentName
import android.content.Context
import com.sennheiser.hyperisland.R
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.MediaRoute2Info
import android.media.MediaRouter2
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class MediaCustomAction(
    val action: String,
    val label: String,
    val icon: Bitmap?,
    val extras: Bundle?
)

data class AudioOutputRoute(
    val id: String,
    val name: String,
    val isSelected: Boolean,
    val isBluetooth: Boolean,
    val isWired: Boolean = false,
    val volume: Int = 0,
    val maxVolume: Int = 15,
    val routeInfo: MediaRoute2Info? = null
)

data class MediaPlaybackState(
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artwork: Bitmap? = null,
    val artworkColors: List<Int> = emptyList(),
    val artworkBrightness: Float = 0.5f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val lastUpdateElapsedMs: Long = 0L,
    val hasNotificationAccess: Boolean = false,
    val sourcePackage: String = "",
    val sourceAppIcon: Bitmap? = null,
    val sourceAppMonochromeIcon: Bitmap? = null,
    val customActions: List<MediaCustomAction> = emptyList()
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

    @Volatile
    private var appContext: Context? = null

    private val appIconCache = ConcurrentHashMap<String, Bitmap>()
    private val monoAppIconCache = ConcurrentHashMap<String, Bitmap>()
    private val customIconCache = ConcurrentHashMap<String, Bitmap>()
    private val notificationArtCache = ConcurrentHashMap<String, Bitmap>()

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

    fun isMediaRoutingControlSupported(): Boolean = Build.VERSION.SDK_INT >= 35

    fun hasMediaRoutingControlPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 35) return false
        val direct = runCatching {
            ContextCompat.checkSelfPermission(context, "android.permission.MEDIA_ROUTING_CONTROL") ==
                PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (direct) return true
        return runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            val mode = appOps?.unsafeCheckOpNoThrow(
                "android:media_routing_control",
                Process.myUid(),
                context.packageName
            )
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }

    fun openMediaRoutingControlSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= 35) {
            val intent = Intent(
                "android.settings.REQUEST_MEDIA_ROUTING_CONTROL",
                Uri.fromParts("package", context.packageName, null)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }
        val fallback = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    }

    fun openBluetoothPairing(context: Context) {
        val btSettings = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(btSettings) }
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
        openBluetoothPairing(context)
    }

    fun getMediaVolume(context: Context): Pair<Int, Int> {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0 to 15
        val cur = runCatching { audio.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        val max = runCatching { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(15).coerceAtLeast(1)
        return cur to max
    }

    fun setMediaVolume(context: Context, volume: Int) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val max = runCatching { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(15).coerceAtLeast(1)
        runCatching {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume.coerceIn(0, max), 0)
        }
    }

    fun loadAudioOutputRoutes(context: Context): List<AudioOutputRoute> {
        val (curVol, maxVol) = getMediaVolume(context)

        // 1. Android 15+ privileged proxy MediaRouter2 when MEDIA_ROUTING_CONTROL is granted
        if (Build.VERSION.SDK_INT >= 35 && hasMediaRoutingControlPermission(context)) {
            val targetPkg = _state.value.sourcePackage.ifBlank { context.packageName }
            val proxyRoutes = runCatching {
                val router = MediaRouter2.getInstance(context, targetPkg, context.mainExecutor) {} ?: return@runCatching null
                val activeIds = router.systemController.selectedRoutes.map { it.id }.toSet()
                val rawRoutes = router.routes.filter { r ->
                    r.isSystemRoute || r.type == MediaRoute2Info.TYPE_BLUETOOTH_A2DP ||
                        r.type == MediaRoute2Info.TYPE_BLE_HEADSET ||
                        r.type == MediaRoute2Info.TYPE_BUILTIN_SPEAKER ||
                        r.type == MediaRoute2Info.TYPE_WIRED_HEADSET ||
                        r.type == MediaRoute2Info.TYPE_WIRED_HEADPHONES ||
                        r.type == MediaRoute2Info.TYPE_USB_HEADSET
                }
                rawRoutes.map { r ->
                    val isBt = r.type == MediaRoute2Info.TYPE_BLUETOOTH_A2DP ||
                        r.type == MediaRoute2Info.TYPE_BLE_HEADSET
                    val isWired = r.type == MediaRoute2Info.TYPE_WIRED_HEADSET ||
                        r.type == MediaRoute2Info.TYPE_WIRED_HEADPHONES ||
                        r.type == MediaRoute2Info.TYPE_USB_HEADSET
                    val isSpeaker = r.type == MediaRoute2Info.TYPE_BUILTIN_SPEAKER
                    val displayName = if (isSpeaker) context.getString(R.string.this_device) else r.name.toString().ifBlank { context.getString(R.string.audio_device) }
                    val rMax = r.volumeMax.takeIf { it > 0 } ?: maxVol
                    val rVol = if (r.volumeMax > 0) r.volume else curVol
                    AudioOutputRoute(
                        id = r.id,
                        name = displayName,
                        isSelected = r.id in activeIds,
                        isBluetooth = isBt,
                        isWired = isWired,
                        volume = rVol,
                        maxVolume = rMax,
                        routeInfo = r
                    )
                }.distinctBy { it.id }
            }.getOrNull()
            if (!proxyRoutes.isNullOrEmpty()) {
                return proxyRoutes.sortedByDescending { it.isSelected }
            }
        }

        // 2. Fallback: AudioManager output devices (works on all Android 12–17 devices)
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val devices = runCatching {
            audio?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.toList().orEmpty()
        }.getOrDefault(emptyList())

        val result = mutableListOf<AudioOutputRoute>()
        var hasExternalActive = false

        devices.forEach { dev ->
            when (dev.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER -> {
                    val label = dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: context.getString(R.string.bt_device)
                    if (result.none { it.name == label }) {
                        hasExternalActive = true
                        result.add(
                            AudioOutputRoute(
                                id = "bt_${dev.id}",
                                name = label,
                                isSelected = true,
                                isBluetooth = true,
                                volume = curVol,
                                maxVolume = maxVol
                            )
                        )
                    }
                }
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_USB_HEADSET -> {
                    val label = dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: context.getString(R.string.wired_headphones)
                    if (result.none { it.name == label }) {
                        hasExternalActive = true
                        result.add(
                            AudioOutputRoute(
                                id = "wired_${dev.id}",
                                name = label,
                                isSelected = true,
                                isBluetooth = false,
                                isWired = true,
                                volume = curVol,
                                maxVolume = maxVol
                            )
                        )
                    }
                }
            }
        }

        result.add(
            AudioOutputRoute(
                id = "builtin_speaker",
                name = context.getString(R.string.this_device),
                isSelected = !hasExternalActive,
                isBluetooth = false,
                volume = curVol,
                maxVolume = maxVol
            )
        )
        return result.sortedByDescending { it.isSelected }
    }

    fun selectAudioOutputRoute(context: Context, route: AudioOutputRoute): Boolean {
        if (Build.VERSION.SDK_INT >= 35 && route.routeInfo != null && hasMediaRoutingControlPermission(context)) {
            val targetPkg = _state.value.sourcePackage.ifBlank { context.packageName }
            val transferred = runCatching {
                val router = MediaRouter2.getInstance(context, targetPkg, context.mainExecutor) {} ?: return@runCatching false
                router.transferTo(route.routeInfo)
                true
            }.getOrDefault(false)
            if (transferred) return true
        }
        // Fallback to native system switcher if app doesn't hold privileged routing permission
        openAudioOutputSwitcher(context)
        return false
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun refresh(context: Context) {
        appContext = context.applicationContext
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
        appContext = context.applicationContext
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
        val ctx = appContext
        val pkg = ctrl.packageName ?: ""
        val meta = ctrl.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: resolveArtworkFromUri(ctx, meta)
            ?: resolveArtworkFromNotification(pkg)
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val pb = ctrl.playbackState
        val playing = pb?.state == PlaybackState.STATE_PLAYING
        val pos = pb?.position ?: 0L
        val speed = pb?.playbackSpeed?.takeIf { it > 0f } ?: 1f
        val lastUpd = pb?.lastPositionUpdateTime?.takeIf { it > 0L } ?: SystemClock.elapsedRealtime()
        val colors = if (art != null) extractVibrantColors(art) else emptyList()
        val brightness = if (art != null) computeArtworkBrightness(art) else 0.5f

        val appIcon = if (ctx != null && pkg.isNotBlank()) loadAppIconBitmap(ctx, pkg) else null
        val monoAppIcon = if (ctx != null && pkg.isNotBlank()) loadMonochromeAppIconBitmap(ctx, pkg) else null
        val customActions = if (ctx != null && pkg.isNotBlank()) {
            loadCustomActions(ctx, pkg, pb)
        } else {
            emptyList()
        }

        _state.value = MediaPlaybackState(
            isPlaying = playing,
            title = title,
            artist = artist,
            album = album,
            artwork = art,
            artworkColors = colors,
            artworkBrightness = brightness,
            positionMs = pos.coerceAtLeast(0L),
            durationMs = duration.coerceAtLeast(0L),
            playbackSpeed = speed,
            lastUpdateElapsedMs = lastUpd,
            hasNotificationAccess = true,
            sourcePackage = pkg,
            sourceAppIcon = appIcon,
            sourceAppMonochromeIcon = monoAppIcon,
            customActions = customActions
        )
    }

    private fun loadAppIconBitmap(context: Context, packageName: String): Bitmap? {
        appIconCache[packageName]?.let { return it }
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawableToBitmap(drawable, 72).also { bmp ->
                appIconCache[packageName] = bmp
            }
        }.getOrNull()
    }

    private fun loadMonochromeAppIconBitmap(context: Context, packageName: String): Bitmap? {
        // 1. Prefer the active media notification smallIcon (authentic monochrome glyph used by HyperOS/SystemUI)
        val fromNotif = MediaSessionListenerService.extractActiveNotificationSmallIcon(packageName)
        if (fromNotif != null) {
            monoAppIconCache[packageName] = fromNotif
            return fromNotif
        }
        monoAppIconCache[packageName]?.let { return it }
        // 2. Fallback: Android 13+ AdaptiveIconDrawable.monochrome
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val adaptive = runCatching {
                val d = context.packageManager.getApplicationIcon(packageName)
                (d as? AdaptiveIconDrawable)?.monochrome?.let { mono ->
                    trimTransparentBounds(drawableToBitmap(mono, 72))
                }
            }.getOrNull()
            if (adaptive != null) {
                monoAppIconCache[packageName] = adaptive
                return adaptive
            }
        }
        return null
    }

    private fun loadCustomActions(
        context: Context,
        packageName: String,
        pb: PlaybackState?
    ): List<MediaCustomAction> {
        val raw = pb?.customActions ?: return emptyList()
        if (raw.isEmpty()) return emptyList()
        val appRes = runCatching {
            context.packageManager.getResourcesForApplication(packageName)
        }.getOrNull() ?: return emptyList()

        // Only expose custom actions that the media app actually publishes with a valid drawable icon
        return raw.mapNotNull { ca ->
            val actionId = ca.action?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            if (ca.icon == 0) return@mapNotNull null
            val label = ca.name?.toString().orEmpty()
            val cacheKey = "$packageName:${ca.icon}"
            val iconBmp = customIconCache[cacheKey] ?: runCatching {
                val d = ResourcesCompat.getDrawable(appRes, ca.icon, null)
                    ?: appRes.getDrawable(ca.icon, null)
                d?.let { trimTransparentBounds(drawableToBitmap(it, 96)) }?.also { bmp ->
                    customIconCache[cacheKey] = bmp
                }
            }.getOrNull() ?: return@mapNotNull null
            MediaCustomAction(
                action = actionId,
                label = label,
                icon = iconBmp,
                extras = ca.extras
            )
        }.take(2)
    }

    private fun resolveArtworkFromUri(context: Context?, meta: MediaMetadata?): Bitmap? {
        if (context == null || meta == null) return null
        val uriStr = meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: meta.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
            ?: return null
        if (uriStr.isBlank()) return null
        val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "content" && scheme != "file" && scheme != "android.resource") return null
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }

    private fun resolveArtworkFromNotification(packageName: String): Bitmap? {
        if (packageName.isBlank()) return null
        val live = MediaSessionListenerService.extractActiveNotificationArtwork(packageName)
        if (live != null) {
            notificationArtCache[packageName] = live
            return live
        }
        return notificationArtCache[packageName]
    }

    internal fun onMediaNotificationUpdated(packageName: String, artwork: Bitmap?, smallIcon: Bitmap?) {
        if (artwork != null) notificationArtCache[packageName] = artwork
        if (smallIcon != null) monoAppIconCache[packageName] = smallIcon
        val cur = _state.value
        if (cur.sourcePackage == packageName) {
            val colors = if (artwork != null) extractVibrantColors(artwork) else emptyList()
            val brightness = if (artwork != null) computeArtworkBrightness(artwork) else cur.artworkBrightness
            _state.value = cur.copy(
                artwork = artwork ?: cur.artwork,
                artworkColors = if (colors.isNotEmpty()) colors else cur.artworkColors,
                artworkBrightness = brightness,
                sourceAppMonochromeIcon = smallIcon ?: cur.sourceAppMonochromeIcon
            )
        }
    }

    internal fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bmp
    }

    internal fun trimTransparentBounds(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if (((pixels[row + x] ushr 24) and 0xFF) > 12) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < minX || maxY < minY) return src
        val cropW = maxX - minX + 1
        val cropH = maxY - minY + 1
        val side = maxOf(cropW, cropH)
        val pad = (side * 0.08f).toInt().coerceAtLeast(2)
        val outSize = side + pad * 2
        val out = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val left = (outSize - cropW) / 2f
        val top = (outSize - cropH) / 2f
        val cropped = Bitmap.createBitmap(src, minX, minY, cropW, cropH)
        canvas.drawBitmap(cropped, left, top, null)
        if (cropped != src) cropped.recycle()
        return out
    }

    fun sendCustomAction(action: MediaCustomAction) {
        val ctrl = activeController ?: return
        runCatching {
            ctrl.transportControls.sendCustomAction(action.action, action.extras)
        }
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
            val primarySat = (binSatSum[primaryBin] / binWeight[primaryBin]).coerceIn(0.58f, 0.94f)
            val primaryVal = (binValSum[primaryBin] / binWeight[primaryBin]).coerceIn(0.45f, 0.92f)
            val c1 = Color.HSVToColor(floatArrayOf(primaryHue, primarySat, primaryVal))

            val secondaryBin = rankedBins.drop(1).firstOrNull { b ->
                val h = (binHueSum[b] / binWeight[b]) % 360f
                val diff = kotlin.math.abs(h - primaryHue)
                minOf(diff, 360f - diff) in 18f..150f && binWeight[b] > binWeight[primaryBin] * 0.18f
            }
            val c2 = if (secondaryBin != null) {
                val h2 = (binHueSum[secondaryBin] / binWeight[secondaryBin]) % 360f
                val s2 = (binSatSum[secondaryBin] / binWeight[secondaryBin]).coerceIn(0.54f, 0.92f)
                val v2 = (binValSum[secondaryBin] / binWeight[secondaryBin]).coerceIn(0.42f, 0.88f)
                Color.HSVToColor(floatArrayOf(h2, s2, v2))
            } else {
                Color.HSVToColor(floatArrayOf((primaryHue + 24f) % 360f, (primarySat * 0.92f).coerceIn(0.52f, 0.90f), (primaryVal * 0.88f).coerceIn(0.40f, 0.86f)))
            }
            listOf(c1, c2)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun computeArtworkBrightness(bmp: Bitmap): Float {
        return try {
            val scaled = Bitmap.createScaledBitmap(bmp, 16, 16, true)
            var sumLum = 0f
            val total = 16 * 16
            for (y in 0 until 16) {
                for (x in 0 until 16) {
                    val px = scaled.getPixel(x, y)
                    val r = Color.red(px) / 255f
                    val g = Color.green(px) / 255f
                    val b = Color.blue(px) / 255f
                    sumLum += 0.299f * r + 0.587f * g + 0.114f * b
                }
            }
            if (scaled != bmp) scaled.recycle()
            (sumLum / total).coerceIn(0f, 1f)
        } catch (_: Throwable) {
            0.5f
        }
    }

    fun openSourceApp(context: Context): Boolean {
        val ctrl = activeController
        val sessionPi = runCatching { ctrl?.sessionActivity }.getOrNull()
        if (sessionPi != null) {
            val sent = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val opts = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                        .toBundle()
                    sessionPi.send(context, 0, null, null, null, null, opts)
                } else {
                    sessionPi.send()
                }
            }.isSuccess
            if (sent) return true
        }
        val pkg = ctrl?.packageName?.takeIf { it.isNotBlank() }
            ?: _state.value.sourcePackage.takeIf { it.isNotBlank() }
            ?: return false
        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
            ?: Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(pkg)
            }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(launchIntent) }.isSuccess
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

    companion object {
        @Volatile
        private var activeInstance: MediaSessionListenerService? = null

        fun extractActiveNotificationArtwork(packageName: String): Bitmap? {
            val svc = activeInstance ?: return null
            val list = runCatching { svc.activeNotifications }.getOrNull() ?: return null
            val matching = list.filter { it.packageName == packageName }
            val mediaFirst = matching.firstOrNull { sbn ->
                sbn.notification.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
            } ?: matching.firstOrNull { it.notification.getLargeIcon() != null }
            return mediaFirst?.let { svc.loadLargeIconBitmap(it) }
        }

        fun extractActiveNotificationSmallIcon(packageName: String): Bitmap? {
            val svc = activeInstance ?: return null
            val list = runCatching { svc.activeNotifications }.getOrNull() ?: return null
            val matching = list.filter { it.packageName == packageName }
            val mediaFirst = matching.firstOrNull { sbn ->
                sbn.notification.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
            } ?: matching.firstOrNull { it.notification.smallIcon != null }
            return mediaFirst?.let { svc.loadSmallIconBitmap(it) }
        }
    }

    private var sessionManager: MediaSessionManager? = null
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        MediaPlaybackController.bindBestController(this, controllers)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstance = this
        try {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            sessionManager = mgr
            val component = ComponentName(this, MediaSessionListenerService::class.java)
            mgr.addOnActiveSessionsChangedListener(sessionsListener, component)
            MediaPlaybackController.bindBestController(this, mgr.getActiveSessions(component))
        } catch (_: Throwable) {
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notif = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        val isMediaNotif = notif.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true
        val curPkg = MediaPlaybackController.state.value.sourcePackage
        if (isMediaNotif || (curPkg.isNotBlank() && pkg == curPkg)) {
            val bmp = loadLargeIconBitmap(sbn)
            val small = loadSmallIconBitmap(sbn)
            if (bmp != null || small != null) {
                MediaPlaybackController.onMediaNotificationUpdated(pkg, bmp, small)
            }
        }
    }

    private fun loadSmallIconBitmap(sbn: StatusBarNotification): Bitmap? {
        val icon = sbn.notification.smallIcon ?: return null
        return runCatching {
            val drawable = icon.loadDrawable(this) ?: return null
            MediaPlaybackController.trimTransparentBounds(
                MediaPlaybackController.drawableToBitmap(drawable, 72)
            )
        }.getOrNull()
    }

    private fun loadLargeIconBitmap(sbn: StatusBarNotification): Bitmap? {
        val icon = sbn.notification.getLargeIcon() ?: return null
        return runCatching {
            val drawable = icon.loadDrawable(this) ?: return null
            val w = drawable.intrinsicWidth.takeIf { it in 48..512 } ?: 256
            val h = drawable.intrinsicHeight.takeIf { it in 48..512 } ?: 256
            MediaPlaybackController.drawableToBitmap(drawable, maxOf(w, h))
        }.getOrNull()
    }

    override fun onListenerDisconnected() {
        if (activeInstance === this) activeInstance = null
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Throwable) {
        }
        super.onListenerDisconnected()
    }
}
