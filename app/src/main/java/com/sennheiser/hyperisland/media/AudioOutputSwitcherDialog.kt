package com.sennheiser.hyperisland.media

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.sennheiser.hyperisland.model.AppUiTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import com.sennheiser.hyperisland.R

@Composable
fun AudioOutputSwitcherDialog(
    context: Context,
    uiTheme: AppUiTheme,
    media: MediaPlaybackState,
    onDismiss: () -> Unit,
    onHaptic: (stronger: Boolean) -> Unit
) {
    var routes by remember { mutableStateOf(MediaPlaybackController.loadAudioOutputRoutes(context)) }
    val initialVol = remember { MediaPlaybackController.getMediaVolume(context) }
    var volumeLevel by remember { mutableIntStateOf(initialVol.first) }
    val maxVolume = remember { initialVol.second.coerceAtLeast(1) }
    val hasRoutingPerm = remember { MediaPlaybackController.hasMediaRoutingControlPermission(context) }

    var tick by remember { mutableStateOf(0L) }
    LaunchedEffect(media.isPlaying, media.positionMs, media.durationMs) {
        while (media.isPlaying) {
            tick = android.os.SystemClock.elapsedRealtime()
            delay(500L)
        }
    }
    val currentPosMs = remember(media, tick) { media.currentPositionMs() }
    val durationMs = media.durationMs
    val progress = if (durationMs > 0L) (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val updateVolume: (Float) -> Unit = { fraction ->
        val clamped = fraction.coerceIn(0f, 1f)
        val newVol = (clamped * maxVolume).roundToInt().coerceIn(0, maxVolume)
        if (newVol != volumeLevel) {
            volumeLevel = newVol
            MediaPlaybackController.setMediaVolume(context, newVol)
        }
    }

    val selectRoute: (AudioOutputRoute) -> Unit = { route ->
        onHaptic(false)
        val switchedInApp = MediaPlaybackController.selectAudioOutputRoute(context, route)
        if (switchedInApp) {
            routes = MediaPlaybackController.loadAudioOutputRoutes(context)
        } else {
            onDismiss()
        }
    }

    val volumeFraction = (volumeLevel.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // Real hardware-accelerated Android 12+ background blur behind the dialog
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    window.attributes = window.attributes.apply {
                        blurBehindRadius = 72
                        dimAmount = 0.34f
                    }
                }
            }
        }

        val isHyperSheet = uiTheme == AppUiTheme.HYPER_OS || uiTheme == AppUiTheme.AUTO
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isHyperSheet) 36.dp else 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = if (isHyperSheet) {
                    Modifier.widthIn(max = 360.dp).fillMaxWidth()
                } else {
                    Modifier.widthIn(max = 400.dp).fillMaxWidth()
                }
            ) {
            when (uiTheme) {
                AppUiTheme.HYPER_OS, AppUiTheme.AUTO -> HyperOsOutputSheet(
                    context = context,
                    media = media,
                    routes = routes,
                    volumeFraction = volumeFraction,
                    currentPosMs = currentPosMs,
                    durationMs = durationMs,
                    progress = progress,
                    hasRoutingPerm = hasRoutingPerm,
                    onVolumeFractionChange = updateVolume,
                    onSelectRoute = selectRoute,
                    onOpenSystemSwitcher = {
                        onHaptic(false)
                        MediaPlaybackController.openAudioOutputSwitcher(context)
                        onDismiss()
                    },
                    onHaptic = onHaptic
                )

                AppUiTheme.ONE_UI -> OneUiOutputSheet(
                    context = context,
                    media = media,
                    routes = routes,
                    volumeFraction = volumeFraction,
                    hasRoutingPerm = hasRoutingPerm,
                    onVolumeFractionChange = updateVolume,
                    onSelectRoute = selectRoute,
                    onOpenSystemSwitcher = {
                        onHaptic(false)
                        MediaPlaybackController.openAudioOutputSwitcher(context)
                        onDismiss()
                    },
                    onOpenSettings = {
                        onHaptic(false)
                        if (MediaPlaybackController.isMediaRoutingControlSupported() && !hasRoutingPerm) {
                            MediaPlaybackController.openMediaRoutingControlSettings(context)
                        } else {
                            MediaPlaybackController.openBluetoothPairing(context)
                        }
                        onDismiss()
                    },
                    onDismiss = onDismiss,
                    onHaptic = onHaptic
                )

                AppUiTheme.MATERIAL_YOU -> MaterialExpressiveOutputSheet(
                    routes = routes,
                    volumeFraction = volumeFraction,
                    hasRoutingPerm = hasRoutingPerm,
                    onVolumeFractionChange = updateVolume,
                    onSelectRoute = selectRoute,
                    onPairNew = {
                        onHaptic(false)
                        MediaPlaybackController.openBluetoothPairing(context)
                        onDismiss()
                    },
                    onOpenSystemSwitcher = {
                        onHaptic(false)
                        MediaPlaybackController.openAudioOutputSwitcher(context)
                        onDismiss()
                    },
                    onDismiss = onDismiss
                )

                AppUiTheme.SMART_CONTROL -> SmartControlOutputSheet(
                    routes = routes,
                    volumeFraction = volumeFraction,
                    hasRoutingPerm = hasRoutingPerm,
                    onVolumeFractionChange = updateVolume,
                    onSelectRoute = selectRoute,
                    onPairNew = {
                        onHaptic(false)
                        MediaPlaybackController.openBluetoothPairing(context)
                        onDismiss()
                    },
                    onOpenSystemSwitcher = {
                        onHaptic(false)
                        MediaPlaybackController.openAudioOutputSwitcher(context)
                        onDismiss()
                    },
                    onDismiss = onDismiss
                )
            }
            }
        }
    }
}

private fun routeIcon(route: AudioOutputRoute, preferBluetoothAudio: Boolean = false): ImageVector = when {
    route.isBluetooth -> if (preferBluetoothAudio) Icons.Rounded.BluetoothAudio else Icons.Rounded.Headphones
    route.isWired -> Icons.Rounded.Headset
    else -> Icons.Rounded.Smartphone
}

private fun formatDialogTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}

@Composable
private fun InteractiveVolumePill(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    height: Dp,
    cornerRadius: Dp,
    trackColor: Color,
    fillColor: Color,
    modifier: Modifier = Modifier,
    minFillFraction: Float = 0.08f,
    straightRightEdge: Boolean = false,
    content: @Composable () -> Unit = {}
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val shape = RoundedCornerShape(cornerRadius)
    val visualFrac = fraction.coerceIn(minFillFraction, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(trackColor)
            .onSizeChanged { if (it.width > 0) widthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onFractionChange((offset.x / widthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onFractionChange((change.position.x / widthPx).coerceIn(0f, 1f))
                }
            }
    ) {
        val fillMod = if (straightRightEdge) {
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(visualFrac)
                .background(fillColor)
        } else {
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(visualFrac)
                .clip(shape)
                .background(fillColor)
        }
        Box(modifier = fillMod)
        content()
    }
}

/**
 * Material Expressive / AOSP Audio Output Switcher matching the Android 15/16 pill dialog.
 */
@Composable
private fun MaterialExpressiveOutputSheet(
    routes: List<AudioOutputRoute>,
    volumeFraction: Float,
    hasRoutingPerm: Boolean,
    onVolumeFractionChange: (Float) -> Unit,
    onSelectRoute: (AudioOutputRoute) -> Unit,
    onPairNew: () -> Unit,
    onOpenSystemSwitcher: () -> Unit,
    onDismiss: () -> Unit
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val trackDark = Color(0xFF2B2C30)
    val activeFill = accent.copy(alpha = 0.42f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(surfaceColor)
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Headphones,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.output_media),
            color = Color.White,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(18.dp))

        routes.forEach { route ->
            val displayName = if (!route.isBluetooth && !route.isWired) stringResource(R.string.this_phone) else route.name
            if (route.isSelected) {
                InteractiveVolumePill(
                    fraction = volumeFraction,
                    onFractionChange = onVolumeFractionChange,
                    height = 58.dp,
                    cornerRadius = 29.dp,
                    trackColor = trackDark,
                    fillColor = activeFill,
                    minFillFraction = 0.16f
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = displayName,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.85f))
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(trackDark)
                        .clickable { onSelectRoute(route) }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = routeIcon(route),
                        contentDescription = null,
                        tint = Color(0xFFD5D8E0),
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = displayName,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // "+ Під'єднати пристрій" pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(trackDark)
                .clickable(onClick = onPairNew)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = stringResource(R.string.output_pair_device),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (!hasRoutingPerm) Arrangement.SpaceBetween else Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!hasRoutingPerm) {
                Text(
                    text = stringResource(R.string.output_system_menu),
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenSystemSwitcher)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.btn_done),
                    color = onAccent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * Xiaomi HyperOS Media & Output Switcher card matching HyperOS Control Center.
 */
@Composable
private fun HyperOsOutputSheet(
    context: Context,
    media: MediaPlaybackState,
    routes: List<AudioOutputRoute>,
    volumeFraction: Float,
    currentPosMs: Long,
    durationMs: Long,
    progress: Float,
    hasRoutingPerm: Boolean,
    onVolumeFractionChange: (Float) -> Unit,
    onSelectRoute: (AudioOutputRoute) -> Unit,
    onOpenSystemSwitcher: () -> Unit,
    onHaptic: (stronger: Boolean) -> Unit
) {
    val cardShape = RoundedCornerShape(32.dp)
    val titleText = media.title.ifBlank { if (media.isPlaying) stringResource(R.string.media_playing_audio) else stringResource(R.string.media_not_playing) }
    val subtitleText = remember(media.artist, media.album) {
        when {
            media.artist.isNotBlank() && media.album.isNotBlank() -> "${media.artist} - ${media.album}"
            media.artist.isNotBlank() -> media.artist
            else -> ""
        }
    }
    // HyperOS lists "Цей пристрій" first, followed by external Bluetooth/wired devices
    val orderedRoutes = remember(routes) {
        routes.sortedBy { if (!it.isBluetooth && !it.isWired) 0 else 1 }
    }

    var seekWidthPx by remember { mutableFloatStateOf(1f) }
    var dragFrac by remember { mutableStateOf<Float?>(null) }
    val shownProgress = dragFrac ?: progress
    val shownPosMs = if (dragFrac != null && durationMs > 0L) (durationMs * dragFrac!!).toLong() else currentPosMs

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Color(0xE81E1F23))
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        // Top mini-player: 92dp Artwork (with circular app badge) + Left-aligned Title/Artist + Large Prev/Pause/Next
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF3A3B40)),
                contentAlignment = Alignment.Center
            ) {
                if (media.artwork != null) {
                    Image(
                        bitmap = media.artwork.asImageBitmap(),
                        contentDescription = titleText,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color(0xFF757882),
                        modifier = Modifier.size(38.dp)
                    )
                }

                if (media.sourceAppIcon != null) {
                    Image(
                        bitmap = media.sourceAppIcon.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                    )
                }
            }

            Spacer(Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = titleText,
                    color = Color.White,
                    fontSize = 18.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitleText.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitleText,
                        color = Color(0xFF8F939D),
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onHaptic(false); MediaPlaybackController.skipPrevious(context) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_prev_track),
                            tint = Color.White,
                            modifier = Modifier.size(31.dp)
                        )
                    }
                    IconButton(
                        onClick = { onHaptic(false); MediaPlaybackController.togglePlayPause(context) },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (media.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                            tint = Color.White,
                            modifier = Modifier.size(37.dp)
                        )
                    }
                    IconButton(
                        onClick = { onHaptic(false); MediaPlaybackController.skipNext(context) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next_track),
                            tint = Color.White,
                            modifier = Modifier.size(31.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Crisp HyperOS interactive progress bar (6dp) + timestamps
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .onSizeChanged { if (it.width > 0) seekWidthPx = it.width.toFloat() }
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        if (durationMs > 0L) {
                            val f = (offset.x / seekWidthPx).coerceIn(0f, 1f)
                            onHaptic(false)
                            MediaPlaybackController.seekTo(context, (durationMs * f).toLong())
                        }
                    }
                }
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (durationMs > 0L) dragFrac = (offset.x / seekWidthPx).coerceIn(0f, 1f)
                        },
                        onHorizontalDrag = { change, _ ->
                            if (durationMs > 0L) {
                                change.consume()
                                dragFrac = (change.position.x / seekWidthPx).coerceIn(0f, 1f)
                            }
                        },
                        onDragEnd = {
                            val finalF = dragFrac
                            dragFrac = null
                            if (finalF != null && durationMs > 0L) {
                                onHaptic(false)
                                MediaPlaybackController.seekTo(context, (durationMs * finalF).toLong())
                            }
                        },
                        onDragCancel = { dragFrac = null }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF47494F))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(shownProgress.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(Color(0xFFF3F4F7))
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (durationMs > 0L) formatDialogTime(shownPosMs) else "00:00",
                color = Color(0xFF8C909B),
                fontSize = 11.sp
            )
            Text(
                text = if (durationMs > 0L) formatDialogTime(durationMs) else "00:00",
                color = Color(0xFF8C909B),
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(12.dp))

        // HyperOS volume slider: rounded left capsule, crisp straight vertical cut on the right
        InteractiveVolumePill(
            fraction = volumeFraction,
            onFractionChange = onVolumeFractionChange,
            height = 36.dp,
            cornerRadius = 18.dp,
            trackColor = Color(0xFF393A40),
            fillColor = Color(0xFFF3F4F7),
            minFillFraction = 0.14f,
            straightRightEdge = true
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(start = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = stringResource(R.string.cd_volume),
                    tint = Color(0xFF666973),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Device cards: dark rounded card for inactive route, bright white card with blue icon for active route
        orderedRoutes.forEachIndexed { idx, route ->
            val bg = if (route.isSelected) Color(0xFFF3F4F7) else Color(0xFF34353B)
            val fg = if (route.isSelected) Color(0xFF141518) else Color.White
            val iconTint = if (route.isSelected) Color(0xFF2E7CF6) else Color.White

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(bg)
                    .clickable { onSelectRoute(route) }
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = routeIcon(route, preferBluetoothAudio = true),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(23.dp)
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    text = route.name,
                    color = fg,
                    fontSize = 15.sp,
                    fontWeight = if (route.isSelected) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (idx < orderedRoutes.lastIndex) {
                Spacer(Modifier.height(10.dp))
            }
        }

        if (!hasRoutingPerm) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.output_system_switcher_arrow),
                    color = Color(0xFF8AB4FF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenSystemSwitcher)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Samsung One UI Media Output card matching One UI 8/9 dark glass sheet.
 */
@Composable
private fun OneUiOutputSheet(
    context: Context,
    media: MediaPlaybackState,
    routes: List<AudioOutputRoute>,
    volumeFraction: Float,
    hasRoutingPerm: Boolean,
    onVolumeFractionChange: (Float) -> Unit,
    onSelectRoute: (AudioOutputRoute) -> Unit,
    onOpenSystemSwitcher: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    onHaptic: (stronger: Boolean) -> Unit
) {
    val cardShape = RoundedCornerShape(28.dp)
    val titleText = media.title.ifBlank { if (media.isPlaying) stringResource(R.string.media_playing_audio) else stringResource(R.string.media_to_resume) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Floating top-right settings gear (One UI Media Output header)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 6.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_output_settings),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(Color(0xEB12151A))
                .border(0.8.dp, Color(0xFF232832), cardShape)
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            // Top mini-player: Artwork + App icon + Title + circular Play button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF242830)),
                    contentAlignment = Alignment.Center
                ) {
                    if (media.artwork != null) {
                        Image(
                            bitmap = media.artwork.asImageBitmap(),
                            contentDescription = titleText,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color(0xFF7B8392),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                if (media.sourceAppIcon != null) {
                    Image(
                        bitmap = media.sourceAppIcon.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                }

                Text(
                    text = titleText,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF242830))
                        .clickable {
                            onHaptic(false)
                            MediaPlaybackController.togglePlayPause(context)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (media.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Device cards with embedded white pill slider inside active card
            routes.forEach { route ->
                val displayName = if (!route.isBluetooth && !route.isWired) stringResource(R.string.this_phone) else route.name
                val itemBg = if (route.isSelected) Color(0xFF1E222A) else Color(0xFF171B22)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(itemBg)
                        .clickable { onSelectRoute(route) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = routeIcon(route),
                        contentDescription = null,
                        tint = if (route.isSelected) Color.White else Color(0xFF9AA3B2),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (route.isSelected) {
                            Spacer(Modifier.height(10.dp))
                            InteractiveVolumePill(
                                fraction = volumeFraction,
                                onFractionChange = onVolumeFractionChange,
                                height = 18.dp,
                                cornerRadius = 9.dp,
                                trackColor = Color(0xFF424752),
                                fillColor = Color(0xFFF2F4F8),
                                minFillFraction = 0.12f
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (!hasRoutingPerm) Arrangement.SpaceBetween else Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!hasRoutingPerm) {
                    Text(
                        text = stringResource(R.string.output_system_menu_arrow),
                        color = Color(0xFF3E91FF),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenSystemSwitcher)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.btn_done),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Sennheiser Smart Control Plus OLED Audio Output Switcher.
 */
@Composable
private fun SmartControlOutputSheet(
    routes: List<AudioOutputRoute>,
    volumeFraction: Float,
    hasRoutingPerm: Boolean,
    onVolumeFractionChange: (Float) -> Unit,
    onSelectRoute: (AudioOutputRoute) -> Unit,
    onPairNew: () -> Unit,
    onOpenSystemSwitcher: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = Color(0xFF009CDE)
    val cardShape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Color(0xF00E1014))
            .border(1.dp, Color(0xFF232830), cardShape)
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.output_audio_title),
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = stringResource(R.string.btn_done),
                color = accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        routes.forEach { route ->
            val shape = RoundedCornerShape(14.dp)
            val borderCol = if (route.isSelected) accent else Color(0xFF232830)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Color(0xFF151920))
                    .border(1.dp, borderCol, shape)
                    .clickable { onSelectRoute(route) }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = routeIcon(route),
                        contentDescription = null,
                        tint = if (route.isSelected) accent else Color(0xFF8F97A5),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = route.name,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = if (route.isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (route.isSelected) {
                    Spacer(Modifier.height(10.dp))
                    InteractiveVolumePill(
                        fraction = volumeFraction,
                        onFractionChange = onVolumeFractionChange,
                        height = 14.dp,
                        cornerRadius = 7.dp,
                        trackColor = Color(0xFF282E38),
                        fillColor = accent,
                        minFillFraction = 0.08f
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF171B22))
                    .border(1.dp, Color(0xFF262D37), RoundedCornerShape(12.dp))
                    .clickable(onClick = onPairNew)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.output_pair_device),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (!hasRoutingPerm) {
                Box(
                    modifier = Modifier
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF171B22))
                        .border(1.dp, Color(0xFF262D37), RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenSystemSwitcher)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.output_system_short),
                        color = accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
