package com.sennheiser.hyperisland.qs

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.HearingDisabled
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoiseControlOff
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.sennheiser.hyperisland.MainActivity
import com.sennheiser.hyperisland.bluetooth.HeadphoneMonitorService
import com.sennheiser.hyperisland.design.SystemUiDetector
import com.sennheiser.hyperisland.island.HyperIslandNotifier
import com.sennheiser.hyperisland.media.MediaPlaybackController
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.AppUiTheme
import com.sennheiser.hyperisland.model.BatterySource
import com.sennheiser.hyperisland.model.HeadphoneBrand
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.model.HeadphoneStateStore
import com.sennheiser.hyperisland.model.SennheiserNoiseMode
import com.sennheiser.hyperisland.prefs.AppPreferences
import kotlin.math.roundToInt

class QuickControlPanelActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.apply {
                    blurBehindRadius = 78
                    dimAmount = 0.36f
                }
            }
        }

        val prefs = AppPreferences(this)
        val systemInfo = SystemUiDetector.detect()
        val effectiveTheme = when (prefs.appUiTheme) {
            AppUiTheme.AUTO -> when {
                systemInfo.isHyperOs -> AppUiTheme.HYPER_OS
                systemInfo.isOneUi -> AppUiTheme.ONE_UI
                else -> AppUiTheme.MATERIAL_YOU
            }
            else -> prefs.appUiTheme
        }

        val colorScheme = if (effectiveTheme == AppUiTheme.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            dynamicDarkColorScheme(this)
        } else {
            darkColorScheme()
        }

        setContent {
            MaterialTheme(colorScheme = colorScheme) {
                QuickControlPanelScreen(
                    uiTheme = effectiveTheme,
                    onOpenCompanionOrApp = { state ->
                        if (state.model.brand.companionPackages.isNotEmpty()) {
                            HyperIslandNotifier.openCompanionApp(this, state.model)
                        } else {
                            startActivity(
                                Intent(this, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                }
                            )
                        }
                        finish()
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            == PackageManager.PERMISSION_GRANTED
        ) {
            HeadphoneMonitorService.setAppForeground(this, true)
            HeadphoneMonitorService.syncConnectedState(this)
        }
    }

    override fun onPause() {
        super.onPause()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            == PackageManager.PERMISSION_GRANTED
        ) {
            HeadphoneMonitorService.setAppForeground(this, false)
        }
    }
}

private data class QuickPanelStyle(
    val uiTheme: AppUiTheme,
    val accent: Color,
    val onAccent: Color,
    val panelBg: Color,
    val panelBorder: Color,
    val subCardBg: Color,
    val subCardBorder: Color,
    val panelCornerDp: Int,
    val subCardCornerDp: Int,
    val buttonBg: Color,
    val buttonText: Color,
    val buttonCornerDp: Int,
    val volTrackBg: Color,
    val volFillBg: Color,
    val volIconTint: Color
)

@Composable
private fun rememberQuickPanelStyle(uiTheme: AppUiTheme): QuickPanelStyle {
    val cs = MaterialTheme.colorScheme
    return when (uiTheme) {
        AppUiTheme.ONE_UI -> QuickPanelStyle(
            uiTheme = uiTheme,
            accent = Color(0xFF3E91FF),
            onAccent = Color.White,
            panelBg = Color(0xDC171920),
            panelBorder = Color(0x28FFFFFF),
            subCardBg = Color(0x1EFFFFFF),
            subCardBorder = Color(0x16FFFFFF),
            panelCornerDp = 30,
            subCardCornerDp = 22,
            buttonBg = Color(0x26FFFFFF),
            buttonText = Color.White,
            buttonCornerDp = 24,
            volTrackBg = Color(0x2AFFFFFF),
            volFillBg = Color(0xFF3E91FF),
            volIconTint = Color.White
        )
        AppUiTheme.SMART_CONTROL -> QuickPanelStyle(
            uiTheme = uiTheme,
            accent = Color(0xFF009CDE),
            onAccent = Color.White,
            panelBg = Color(0xF20B0D11),
            panelBorder = Color(0xFF242A33),
            subCardBg = Color(0xFF14181F),
            subCardBorder = Color(0xFF202630),
            panelCornerDp = 20,
            subCardCornerDp = 14,
            buttonBg = Color(0xFF1A212B),
            buttonText = Color.White,
            buttonCornerDp = 12,
            volTrackBg = Color(0xFF222833),
            volFillBg = Color(0xFF009CDE),
            volIconTint = Color.White
        )
        AppUiTheme.MATERIAL_YOU -> {
            val tintedPanel = lerp(cs.surface, cs.primaryContainer, 0.24f).copy(alpha = 0.94f)
            val tintedCard = lerp(cs.surfaceVariant, cs.primaryContainer, 0.28f).copy(alpha = 0.72f)
            QuickPanelStyle(
                uiTheme = uiTheme,
                accent = cs.primary,
                onAccent = cs.onPrimary,
                panelBg = tintedPanel,
                panelBorder = cs.outlineVariant.copy(alpha = 0.35f),
                subCardBg = tintedCard,
                subCardBorder = Color.Transparent,
                panelCornerDp = 32,
                subCardCornerDp = 24,
                buttonBg = cs.primaryContainer,
                buttonText = cs.onPrimaryContainer,
                buttonCornerDp = 24,
                volTrackBg = cs.surfaceVariant.copy(alpha = 0.85f),
                volFillBg = cs.primary,
                volIconTint = cs.onPrimary
            )
        }
        else -> QuickPanelStyle(
            uiTheme = AppUiTheme.HYPER_OS,
            accent = Color(0xFF2B7BFF),
            onAccent = Color.White,
            panelBg = Color(0xE61C1D22),
            panelBorder = Color(0x1EFFFFFF),
            subCardBg = Color(0xFF282A31),
            subCardBorder = Color.Transparent,
            panelCornerDp = 34,
            subCardCornerDp = 20,
            buttonBg = Color(0xFF35373E),
            buttonText = Color.White,
            buttonCornerDp = 22,
            volTrackBg = Color(0xFF3E4048),
            volFillBg = Color(0xFFF2F3F7),
            volIconTint = Color(0xFF2A2B30)
        )
    }
}

@Composable
private fun QuickControlPanelScreen(
    uiTheme: AppUiTheme,
    onOpenCompanionOrApp: (HeadphoneState) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val prefs = remember { AppPreferences(context) }
    val rawState by HeadphoneStateStore.state.collectAsState()
    val style = rememberQuickPanelStyle(uiTheme)

    val resolvedModel = remember(rawState.deviceName, prefs.manualModelPref) {
        prefs.resolveModel(rawState.deviceName.ifBlank { "ACCENTUM Plus" })
    }
    val state = when {
        rawState.isConnected && !rawState.isTestMode -> rawState.copy(model = resolvedModel)
        prefs.enableTestMode -> HeadphoneState(
            isConnected = true,
            isTestMode = true,
            deviceName = resolvedModel.displayName,
            deviceAddress = "00:1B:66:XX:XX:XX",
            model = resolvedModel,
            batteryLevel = 80,
            codecName = resolvedModel.defaultPreviewCodec,
            ancMode = rawState.ancMode,
            sennheiserNoiseMode = rawState.sennheiserNoiseMode,
            sennheiserTransparencyLevel = rawState.sennheiserTransparencyLevel,
            source = BatterySource.SIMULATED
        )
        else -> rawState.copy(model = resolvedModel)
    }

    val initialVol = remember { MediaPlaybackController.getMediaVolume(context) }
    var volumeLevel by remember { mutableIntStateOf(initialVol.first) }
    val maxVolume = remember { initialVol.second.coerceAtLeast(1) }
    val volumeFraction = (volumeLevel.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
    val volumePct = (volumeFraction * 100f).roundToInt()

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.92f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "qsPanelScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(180),
        label = "qsPanelAlpha"
    )

    val panelShape = RoundedCornerShape(style.panelCornerDp.dp)
    val subCardShape = RoundedCornerShape(style.subCardCornerDp.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 342.dp)
                .scale(scale)
                .alpha(alpha)
                .clip(panelShape)
                .background(style.panelBg)
                .border(1.dp, style.panelBorder, panelShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Hero Header: Large Headphone Photo + Model Title + Connection Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(84.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        style.accent.copy(alpha = if (state.isConnected) 0.26f else 0.08f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Image(
                        painter = painterResource(state.model.imageRes),
                        contentDescription = state.model.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(82.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (state.isConnected) state.deviceName.ifBlank { state.model.displayName } else state.model.displayName,
                        color = Color.White,
                        fontSize = 18.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val dotColor = when {
                            state.isConnected && !state.isTestMode -> Color(0xFF34D399)
                            state.isTestMode -> style.accent
                            else -> Color(0xFF71717A)
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = when {
                                state.isConnected && !state.isTestMode -> "Підключено"
                                state.isTestMode -> "Тестовий режим"
                                else -> "Відключено"
                            },
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // 2. 3-Column Info Card: Battery (% + inline glyph) | Hours Left | Codec
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(subCardShape)
                    .background(style.subCardBg)
                    .then(
                        if (style.subCardBorder != Color.Transparent) {
                            Modifier.border(0.8.dp, style.subCardBorder, subCardShape)
                        } else Modifier
                    )
                    .padding(horizontal = 13.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Column 1: Battery % + inline battery icon on the same row
                Column(
                    modifier = Modifier.weight(1.02f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Заряд",
                        color = Color.White.copy(alpha = 0.58f),
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (state.batteryLevel in 0..100) "${state.batteryLevel}%" else "—",
                            color = Color.White,
                            fontSize = 14.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        if (state.batteryLevel in 0..100) {
                            MiniBatteryGlyph(level = state.batteryLevel)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .width(1.dp)
                        .height(30.dp)
                        .background(Color(0x1EFFFFFF))
                )

                // Column 2: Estimated hours left
                Column(
                    modifier = Modifier.weight(0.92f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Залишок",
                        color = Color.White.copy(alpha = 0.58f),
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp
                    )
                    Text(
                        text = if (state.batteryLevel in 0..100) "≈ ${state.estimatedHoursLeft} год" else "—",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .width(1.dp)
                        .height(30.dp)
                        .background(Color(0x1EFFFFFF))
                )

                // Column 3: Active Codec (slightly wider so aptX Adaptive fits cleanly)
                Column(
                    modifier = Modifier.weight(1.16f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Кодек",
                        color = Color.White.copy(alpha = 0.58f),
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp
                    )
                    Text(
                        text = state.codecName.ifBlank { "—" },
                        color = Color.White,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 3. Noise Control Section (Theme-adaptive buttons + Sennheiser bipolar slider)
            if (state.model.supportsAnc && state.isConnected) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Керування шумом",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(start = 4.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(subCardShape)
                            .background(style.subCardBg)
                            .then(
                                if (style.subCardBorder != Color.Transparent) {
                                    Modifier.border(0.8.dp, style.subCardBorder, subCardShape)
                                } else Modifier
                            )
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.model.brand == HeadphoneBrand.SENNHEISER) {
                            QuickSennheiserNoiseSection(
                                state = state,
                                style = style,
                                onApply = { mode, level ->
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    HeadphoneMonitorService.notifySennheiserNoiseControlChanged(
                                        context,
                                        mode,
                                        level
                                    )
                                }
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ControlCenterModeButton(
                                    label = "Прозорість",
                                    icon = Icons.Rounded.SurroundSound,
                                    selected = state.ancMode == AncMode.TRANSPARENCY,
                                    style = style,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        HeadphoneMonitorService.notifyAncModeChanged(context, AncMode.TRANSPARENCY)
                                    }
                                )
                                ControlCenterModeButton(
                                    label = "Шумопо-\nглинання",
                                    icon = Icons.Rounded.Hearing,
                                    selected = state.ancMode == AncMode.ANC,
                                    style = style,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        HeadphoneMonitorService.notifyAncModeChanged(context, AncMode.ANC)
                                    }
                                )
                                ControlCenterModeButton(
                                    label = "Вимк.",
                                    icon = Icons.Rounded.NoiseControlOff,
                                    selected = state.ancMode == AncMode.OFF,
                                    style = style,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        HeadphoneMonitorService.notifyAncModeChanged(context, AncMode.OFF)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Volume Card (Theme-adaptive pill bar with music note)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(subCardShape)
                    .background(style.subCardBg)
                    .then(
                        if (style.subCardBorder != Color.Transparent) {
                            Modifier.border(0.8.dp, style.subCardBorder, subCardShape)
                        } else Modifier
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Гучність",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "·",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 13.5.sp
                    )
                    Text(
                        text = "$volumePct%",
                        color = Color.White.copy(alpha = 0.64f),
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp
                    )
                }

                var barWidthPx by remember { mutableFloatStateOf(1f) }
                val applyVolFrac: (Float) -> Unit = { frac ->
                    val newVol = (frac.coerceIn(0f, 1f) * maxVolume).roundToInt().coerceIn(0, maxVolume)
                    if (newVol != volumeLevel) {
                        volumeLevel = newVol
                        MediaPlaybackController.setMediaVolume(context, newVol)
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
                val barRadius = if (style.uiTheme == AppUiTheme.SMART_CONTROL) 8.dp else 15.dp

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clip(RoundedCornerShape(barRadius))
                        .background(style.volTrackBg)
                        .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                        .pointerInput(maxVolume) {
                            detectTapGestures { offset ->
                                applyVolFrac(offset.x / barWidthPx)
                            }
                        }
                        .pointerInput(maxVolume) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                applyVolFrac(change.position.x / barWidthPx)
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(volumeFraction.coerceAtLeast(0.11f))
                            .clip(RoundedCornerShape(barRadius))
                            .background(style.volFillBg)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(start = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = style.volIconTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 5. Bottom Pill Button: "Додаткові налаштування" -> Official Companion App (or SennHyperApp)
            val btnShape = RoundedCornerShape(style.buttonCornerDp.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(btnShape)
                    .background(style.buttonBg)
                    .then(
                        if (style.uiTheme == AppUiTheme.SMART_CONTROL) {
                            Modifier.border(1.dp, style.accent.copy(alpha = 0.45f), btnShape)
                        } else Modifier
                    )
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        onOpenCompanionOrApp(state)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Додаткові налаштування",
                    color = style.buttonText,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun QuickSennheiserNoiseSection(
    state: HeadphoneState,
    style: QuickPanelStyle,
    onApply: (SennheiserNoiseMode, Int) -> Unit
) {
    var sliderFloat by remember { mutableFloatStateOf(state.sennheiserTransparencyLevel.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var sliderWidthPx by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(state.sennheiserTransparencyLevel, isDragging) {
        if (!isDragging) {
            sliderFloat = state.sennheiserTransparencyLevel.toFloat()
        }
    }

    val displayedMode = if (isDragging) SennheiserNoiseMode.CUSTOM else state.sennheiserNoiseMode
    val displayedLevel = sliderFloat.roundToInt().coerceIn(0, 100)
    val ancPct = if (displayedMode == SennheiserNoiseMode.OFF) 0 else ((50 - displayedLevel).coerceAtLeast(0) * 2)
    val trPct = if (displayedMode == SennheiserNoiseMode.OFF) 0 else ((displayedLevel - 50).coerceAtLeast(0) * 2)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ControlCenterModeButton(
            label = "Адапт.",
            icon = Icons.Rounded.AutoAwesome,
            selected = displayedMode == SennheiserNoiseMode.ADAPTIVE,
            style = style,
            modifier = Modifier.weight(1f),
            onClick = { onApply(SennheiserNoiseMode.ADAPTIVE, displayedLevel) }
        )
        ControlCenterModeButton(
            label = "Власний",
            icon = Icons.Rounded.Tune,
            selected = displayedMode == SennheiserNoiseMode.CUSTOM,
            style = style,
            modifier = Modifier.weight(1f),
            onClick = { onApply(SennheiserNoiseMode.CUSTOM, displayedLevel) }
        )
        ControlCenterModeButton(
            label = "Вимк.",
            icon = Icons.Rounded.HearingDisabled,
            selected = displayedMode == SennheiserNoiseMode.OFF,
            style = style,
            modifier = Modifier.weight(1f),
            onClick = { onApply(SennheiserNoiseMode.OFF, displayedLevel) }
        )
    }

    // Theme-adapted Bipolar ANC <-> Transparency Slider
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ANC $ancPct%",
                color = if (ancPct > 0) style.accent else Color.White.copy(alpha = 0.54f),
                fontSize = 11.5.sp,
                fontWeight = if (ancPct > 0) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                text = "$trPct% Прозорість",
                color = if (trPct > 0) style.accent else Color.White.copy(alpha = 0.54f),
                fontSize = 11.5.sp,
                fontWeight = if (trPct > 0) FontWeight.SemiBold else FontWeight.Normal
            )
        }

        val frac = (sliderFloat / 100f).coerceIn(0f, 1f)
        val isM3E = style.uiTheme == AppUiTheme.MATERIAL_YOU
        val isScp = style.uiTheme == AppUiTheme.SMART_CONTROL
        val isOneUi = style.uiTheme == AppUiTheme.ONE_UI

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .onSizeChanged { sliderWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val lvl = ((offset.x / sliderWidthPx).coerceIn(0f, 1f) * 100f).roundToInt()
                        sliderFloat = lvl.toFloat()
                        onApply(SennheiserNoiseMode.CUSTOM, lvl)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = {
                            isDragging = false
                            onApply(SennheiserNoiseMode.CUSTOM, sliderFloat.roundToInt().coerceIn(0, 100))
                        },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            sliderFloat = ((change.position.x / sliderWidthPx).coerceIn(0f, 1f) * 100f)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackH = if (isM3E) 6.dp.toPx() else 5.dp.toPx()
                val cy = size.height / 2f
                val padX = 9.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val centerX = padX + usableW * 0.5f
                val thumbX = padX + usableW * frac

                drawRoundRect(
                    color = Color(0xFF42454E),
                    topLeft = Offset(padX, cy - trackH / 2f),
                    size = Size(usableW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
                val activeLeft = minOf(centerX, thumbX)
                val activeW = kotlin.math.abs(thumbX - centerX)
                if (activeW > 1f && displayedMode != SennheiserNoiseMode.OFF) {
                    drawRoundRect(
                        color = style.accent,
                        topLeft = Offset(activeLeft, cy - trackH / 2f),
                        size = Size(activeW, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                }
                drawCircle(color = Color(0x88FFFFFF), radius = 3.dp.toPx(), center = Offset(centerX, cy))

                val thumbTint = if (displayedMode == SennheiserNoiseMode.OFF) Color(0xFF6B7280) else style.accent
                when {
                    isM3E -> {
                        val pillW = 5.dp.toPx()
                        val pillH = 20.dp.toPx()
                        drawRoundRect(
                            color = thumbTint,
                            topLeft = Offset(thumbX - pillW / 2f, cy - pillH / 2f),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(pillW / 2f, pillW / 2f)
                        )
                    }
                    isScp -> {
                        drawCircle(color = thumbTint, radius = 8.dp.toPx(), center = Offset(thumbX, cy))
                    }
                    isOneUi -> {
                        drawCircle(color = thumbTint.copy(alpha = 0.25f), radius = 11.dp.toPx(), center = Offset(thumbX, cy))
                        drawCircle(color = Color.White, radius = 7.5.dp.toPx(), center = Offset(thumbX, cy))
                    }
                    else -> {
                        drawCircle(color = Color.White, radius = 8.dp.toPx(), center = Offset(thumbX, cy))
                        drawCircle(
                            color = thumbTint,
                            radius = 8.dp.toPx(),
                            center = Offset(thumbX, cy),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlCenterModeButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    style: QuickPanelStyle,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    when (style.uiTheme) {
        AppUiTheme.SMART_CONTROL -> {
            val tileShape = RoundedCornerShape(10.dp)
            Column(
                modifier = modifier
                    .clip(tileShape)
                    .background(if (selected) style.accent else Color(0xFF1C212A))
                    .clickable(onClick = onClick)
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        AppUiTheme.MATERIAL_YOU -> {
            val corner by animateDpAsState(
                targetValue = if (selected) 22.dp else 12.dp,
                animationSpec = tween(180),
                label = "m3eQsCorner"
            )
            val shape = RoundedCornerShape(corner)
            Column(
                modifier = modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onClick)
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(shape)
                        .background(if (selected) style.accent else Color.White.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) style.onAccent else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = label,
                    color = if (selected) style.accent else Color.White.copy(alpha = 0.84f),
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        AppUiTheme.ONE_UI -> {
            Column(
                modifier = modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onClick)
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (selected) style.accent else Color(0x26FFFFFF))
                        .then(
                            if (selected) Modifier.border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = label,
                    color = if (selected) style.accent else Color.White.copy(alpha = 0.86f),
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        else -> {
            // HyperOS Control Center double-ring circular button
            Column(
                modifier = modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onClick)
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .then(
                            if (selected) {
                                Modifier
                                    .clip(CircleShape)
                                    .border(2.dp, style.accent, CircleShape)
                                    .padding(4.dp)
                            } else {
                                Modifier.padding(4.dp)
                            }
                        )
                        .clip(CircleShape)
                        .background(if (selected) style.accent else Color(0xFF3E4048)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = label,
                    color = if (selected) style.accent else Color.White.copy(alpha = 0.86f),
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MiniBatteryGlyph(level: Int) {
    val fillColor = when {
        level <= 15 -> Color(0xFFEF4444)
        level <= 30 -> Color(0xFFF59E0B)
        else -> Color(0xFFE5E7EB)
    }
    Canvas(modifier = Modifier.width(22.dp).height(10.dp)) {
        val bodyW = size.width - 3.dp.toPx()
        val bodyH = size.height
        val strokeW = 1.2.dp.toPx()
        drawRoundRect(
            color = Color(0x99FFFFFF),
            topLeft = Offset(strokeW / 2f, strokeW / 2f),
            size = Size(bodyW - strokeW, bodyH - strokeW),
            cornerRadius = CornerRadius(2.2.dp.toPx(), 2.2.dp.toPx()),
            style = Stroke(width = strokeW)
        )
        drawRoundRect(
            color = Color(0x99FFFFFF),
            topLeft = Offset(bodyW + 0.8.dp.toPx(), bodyH * 0.28f),
            size = Size(2.dp.toPx(), bodyH * 0.44f),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
        val innerPad = 1.8.dp.toPx()
        val maxFillW = (bodyW - innerPad * 2f).coerceAtLeast(1f)
        val fillW = (maxFillW * (level.coerceIn(0, 100) / 100f)).coerceAtLeast(2.dp.toPx())
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(innerPad, innerPad),
            size = Size(fillW, (bodyH - innerPad * 2f).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )
    }
}
