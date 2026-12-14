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
import androidx.compose.material.icons.rounded.HearingDisabled
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.ui.graphics.StrokeCap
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class QuickControlPanelActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.apply {
                    blurBehindRadius = if (effectiveTheme == AppUiTheme.ONE_UI) 92 else 78
                    dimAmount = if (effectiveTheme == AppUiTheme.ONE_UI) 0.30f else 0.36f
                }
            }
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
    val floatingCardsLayout: Boolean,
    val accent: Color,
    val onAccent: Color,
    val panelBg: Color,
    val panelBorder: Color,
    val subCardBg: Color,
    val subCardBorder: Color,
    val panelCornerDp: Int,
    val subCardCornerDp: Int,
    val buttonBg: Color,
    val buttonBorder: Color,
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
        // Samsung One UI floating frosted glass cards (inspired by One UI Buds overlay)
        AppUiTheme.ONE_UI -> QuickPanelStyle(
            uiTheme = uiTheme,
            floatingCardsLayout = true,
            accent = Color.White,
            onAccent = Color(0xFF1A1C1E),
            panelBg = Color.Transparent,
            panelBorder = Color.Transparent,
            subCardBg = Color(0x73242529),
            subCardBorder = Color(0x26FFFFFF),
            panelCornerDp = 0,
            subCardCornerDp = 28,
            buttonBg = Color(0x73242529),
            buttonBorder = Color(0x26FFFFFF),
            buttonText = Color.White,
            buttonCornerDp = 26,
            volTrackBg = Color(0x38FFFFFF),
            volFillBg = Color(0xFFF0F2F6),
            volIconTint = Color(0xFF1C1E22)
        )
        AppUiTheme.SMART_CONTROL -> QuickPanelStyle(
            uiTheme = uiTheme,
            floatingCardsLayout = false,
            accent = Color(0xFF009CDE),
            onAccent = Color.White,
            panelBg = Color(0xF20B0D11),
            panelBorder = Color(0xFF242A33),
            subCardBg = Color(0xFF14181F),
            subCardBorder = Color(0xFF202630),
            panelCornerDp = 20,
            subCardCornerDp = 14,
            buttonBg = Color(0xFF1A212B),
            buttonBorder = Color(0x73009CDE),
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
                floatingCardsLayout = false,
                accent = cs.primary,
                onAccent = cs.onPrimary,
                panelBg = tintedPanel,
                panelBorder = cs.outlineVariant.copy(alpha = 0.35f),
                subCardBg = tintedCard,
                subCardBorder = Color.Transparent,
                panelCornerDp = 32,
                subCardCornerDp = 24,
                buttonBg = cs.primaryContainer,
                buttonBorder = Color.Transparent,
                buttonText = cs.onPrimaryContainer,
                buttonCornerDp = 24,
                volTrackBg = cs.surfaceVariant.copy(alpha = 0.85f),
                volFillBg = cs.primary,
                volIconTint = cs.onPrimary
            )
        }
        else -> QuickPanelStyle(
            uiTheme = AppUiTheme.HYPER_OS,
            floatingCardsLayout = false,
            accent = Color(0xFF2B7BFF),
            onAccent = Color.White,
            panelBg = Color(0xE61C1D22),
            panelBorder = Color(0x1EFFFFFF),
            subCardBg = Color(0xFF282A31),
            subCardBorder = Color.Transparent,
            panelCornerDp = 34,
            subCardCornerDp = 20,
            buttonBg = Color(0xFF35373E),
            buttonBorder = Color.Transparent,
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
    val isOneUi = style.uiTheme == AppUiTheme.ONE_UI

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = if (style.floatingCardsLayout) 18.dp else 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (style.floatingCardsLayout) 360.dp else 342.dp)
                .scale(scale)
                .alpha(alpha)
                .then(
                    if (style.floatingCardsLayout) {
                        Modifier
                    } else {
                        Modifier
                            .clip(panelShape)
                            .background(style.panelBg)
                            .border(1.dp, style.panelBorder, panelShape)
                            .padding(horizontal = 18.dp, vertical = 20.dp)
                    }
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            verticalArrangement = Arrangement.spacedBy(if (style.floatingCardsLayout) 13.dp else 14.dp)
        ) {
            // 1. Hero Header: Large Headphone Photo + Model Title + Connection Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (style.floatingCardsLayout) 6.dp else 0.dp),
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
                                        (if (isOneUi) Color.White else style.accent).copy(
                                            alpha = if (state.isConnected) 0.22f else 0.08f
                                        ),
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
                        fontSize = if (isOneUi) 19.sp else 18.sp,
                        lineHeight = 24.sp,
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
                            state.isTestMode -> if (isOneUi) Color(0xFF60A5FA) else style.accent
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
                            color = Color.White.copy(alpha = 0.74f),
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
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Column 1: Battery % + inline battery icon on the same row
                Column(
                    modifier = Modifier.weight(1.02f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Заряд",
                        color = Color.White.copy(alpha = 0.62f),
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
                        .background(Color(0x22FFFFFF))
                )

                // Column 2: Estimated hours left
                Column(
                    modifier = Modifier.weight(0.92f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Залишок",
                        color = Color.White.copy(alpha = 0.62f),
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
                        .background(Color(0x22FFFFFF))
                )

                // Column 3: Active Codec (slightly wider so aptX Adaptive fits cleanly)
                Column(
                    modifier = Modifier.weight(1.16f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Кодек",
                        color = Color.White.copy(alpha = 0.62f),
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
                    if (!style.floatingCardsLayout) {
                        Text(
                            text = "Керування шумом",
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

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
                            .padding(
                                horizontal = if (isOneUi) 14.dp else 12.dp,
                                vertical = if (isOneUi) 16.dp else 14.dp
                            ),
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
                            QuickGenericAncRow(
                                ancMode = state.ancMode,
                                style = style,
                                onSelect = { mode ->
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    HeadphoneMonitorService.notifyAncModeChanged(context, mode)
                                }
                            )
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
                    .padding(horizontal = 14.dp, vertical = if (isOneUi) 14.dp else 12.dp),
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
                        color = Color.White.copy(alpha = 0.68f),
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
                val barHeight = if (isOneUi) 36.dp else 30.dp
                val barRadius = when (style.uiTheme) {
                    AppUiTheme.SMART_CONTROL -> 8.dp
                    AppUiTheme.ONE_UI -> 18.dp
                    else -> 15.dp
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(barHeight)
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
                            .fillMaxWidth(volumeFraction.coerceAtLeast(0.12f))
                            .clip(RoundedCornerShape(barRadius))
                            .then(
                                if (isOneUi) {
                                    Modifier.background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xFFD5DAE0),
                                                Color(0xFFF6F8FB)
                                            )
                                        )
                                    )
                                } else {
                                    Modifier.background(style.volFillBg)
                                }
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(start = if (isOneUi) 12.dp else 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = style.volIconTint,
                            modifier = Modifier.size(if (isOneUi) 18.dp else 16.dp)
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
                        if (style.buttonBorder != Color.Transparent) {
                            Modifier.border(0.9.dp, style.buttonBorder, btnShape)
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
                    fontWeight = if (isOneUi) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun QuickGenericAncRow(
    ancMode: AncMode,
    style: QuickPanelStyle,
    onSelect: (AncMode) -> Unit
) {
    val isOneUi = style.uiTheme == AppUiTheme.ONE_UI
    Box(modifier = Modifier.fillMaxWidth()) {
        // One UI signature horizontal connector bar running between the circular mode nodes
        if (isOneUi) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 46.dp, vertical = 25.dp)
                    .height(3.dp)
                    .background(Color(0x3DFFFFFF))
                    .align(Alignment.TopCenter)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ControlCenterModeButton(
                label = "Прозорість",
                selected = ancMode == AncMode.TRANSPARENCY,
                style = style,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AncMode.TRANSPARENCY) },
                iconContent = { tint ->
                    AncSilhouetteGlyph(
                        mode = AncMode.TRANSPARENCY,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            )
            ControlCenterModeButton(
                label = "Шумопо-\nглинання",
                selected = ancMode == AncMode.ANC,
                style = style,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AncMode.ANC) },
                iconContent = { tint ->
                    AncSilhouetteGlyph(
                        mode = AncMode.ANC,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            )
            ControlCenterModeButton(
                label = "Вимк.",
                selected = ancMode == AncMode.OFF,
                style = style,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AncMode.OFF) },
                iconContent = { tint ->
                    AncSilhouetteGlyph(
                        mode = AncMode.OFF,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            )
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
    val isCustom = displayedMode == SennheiserNoiseMode.CUSTOM
    val isOff = displayedMode == SennheiserNoiseMode.OFF
    val isOneUi = style.uiTheme == AppUiTheme.ONE_UI

    val displayedLevel = sliderFloat.roundToInt().coerceIn(0, 100)
    val ancPct = if (isCustom) ((50 - displayedLevel).coerceAtLeast(0) * 2) else 0
    val trPct = if (isCustom) ((displayedLevel - 50).coerceAtLeast(0) * 2) else 0

    Box(modifier = Modifier.fillMaxWidth()) {
        if (isOneUi) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 46.dp, vertical = 25.dp)
                    .height(3.dp)
                    .background(Color(0x3DFFFFFF))
                    .align(Alignment.TopCenter)
            )
        }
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
    }

    // Theme-adapted Bipolar ANC <-> Transparency Slider (active ONLY in CUSTOM mode; locked & dimmed in ADAPTIVE/OFF)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isCustom) 1f else 0.45f)
            .padding(horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ANC $ancPct%",
                color = if (isCustom && ancPct > 0) style.accent else Color.White.copy(alpha = 0.56f),
                fontSize = 11.5.sp,
                fontWeight = if (isCustom && ancPct > 0) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                text = "$trPct% Прозорість",
                color = if (isCustom && trPct > 0) style.accent else Color.White.copy(alpha = 0.56f),
                fontSize = 11.5.sp,
                fontWeight = if (isCustom && trPct > 0) FontWeight.SemiBold else FontWeight.Normal
            )
        }

        val frac = if (isOff) 0.5f else (sliderFloat / 100f).coerceIn(0f, 1f)
        val isM3E = style.uiTheme == AppUiTheme.MATERIAL_YOU
        val isScp = style.uiTheme == AppUiTheme.SMART_CONTROL

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .onSizeChanged { sliderWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(isCustom) {
                    if (!isCustom) return@pointerInput
                    detectTapGestures { offset ->
                        val lvl = ((offset.x / sliderWidthPx).coerceIn(0f, 1f) * 100f).roundToInt()
                        sliderFloat = lvl.toFloat()
                        onApply(SennheiserNoiseMode.CUSTOM, lvl)
                    }
                }
                .pointerInput(isCustom) {
                    if (!isCustom) return@pointerInput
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
                    color = if (isOneUi) Color(0x38FFFFFF) else Color(0xFF42454E),
                    topLeft = Offset(padX, cy - trackH / 2f),
                    size = Size(usableW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
                val activeLeft = minOf(centerX, thumbX)
                val activeW = kotlin.math.abs(thumbX - centerX)
                if (isCustom && activeW > 1f) {
                    drawRoundRect(
                        color = style.accent,
                        topLeft = Offset(activeLeft, cy - trackH / 2f),
                        size = Size(activeW, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                }
                drawCircle(
                    color = Color.White.copy(alpha = if (isCustom) 0.55f else 0.25f),
                    radius = 3.dp.toPx(),
                    center = Offset(centerX, cy)
                )

                if (!isOff) {
                    val mutedThumb = Color(0xFF8C929E)
                    val thumbTint = if (isCustom) style.accent else mutedThumb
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
                            if (isCustom) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.24f),
                                    radius = 11.dp.toPx(),
                                    center = Offset(thumbX, cy)
                                )
                            }
                            drawCircle(
                                color = if (isCustom) Color.White else mutedThumb,
                                radius = 7.5.dp.toPx(),
                                center = Offset(thumbX, cy)
                            )
                        }
                        else -> {
                            drawCircle(
                                color = if (isCustom) Color.White else mutedThumb,
                                radius = 8.dp.toPx(),
                                center = Offset(thumbX, cy)
                            )
                            if (isCustom) {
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
    ControlCenterModeButton(
        label = label,
        selected = selected,
        style = style,
        modifier = modifier,
        onClick = onClick,
        iconContent = { tint ->
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    )
}

@Composable
private fun ControlCenterModeButton(
    label: String,
    selected: Boolean,
    style: QuickPanelStyle,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    iconContent: @Composable (tint: Color) -> Unit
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
                iconContent(Color.White)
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
                    iconContent(if (selected) style.onAccent else Color.White.copy(alpha = 0.85f))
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
            // Samsung One UI Buds-inspired circular node: crisp white active circle + dark icon; frosted grey inactive
            Column(
                modifier = modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onClick)
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (selected) Color.White else Color(0x45FFFFFF))
                        .then(
                            if (!selected) Modifier.border(0.8.dp, Color(0x28FFFFFF), CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    iconContent(if (selected) Color(0xFF1A1C1E) else Color.White.copy(alpha = 0.68f))
                }
                Text(
                    text = label,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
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
                    iconContent(Color.White)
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

/**
 * Samsung One UI / HyperOS style person-silhouette ANC icons for non-Sennheiser headphones:
 * - OFF: plain head + shoulders silhouette
 * - TRANSPARENCY: head + shoulders with semicircular dotted ambient halo
 * - ANC: head + shoulders with solid concentric sound-blocking shield arc
 */
@Composable
private fun AncSilhouetteGlyph(
    mode: AncMode,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        // Person head
        drawCircle(
            color = tint,
            radius = w * 0.145f,
            center = Offset(cx, h * 0.48f)
        )

        // Person shoulders (clean rounded semi-ellipse)
        val shoulderW = w * 0.52f
        val shoulderH = h * 0.36f
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - shoulderW / 2f, h * 0.65f),
            size = Size(shoulderW, shoulderH)
        )

        when (mode) {
            AncMode.TRANSPARENCY -> {
                // Dotted semicircular ambient sound halo around the head
                val orbitR = w * 0.35f
                val orbitCy = h * 0.50f
                val dotR = w * 0.036f
                val dotCount = 7
                val startDeg = -195.0
                val endDeg = 15.0
                for (i in 0 until dotCount) {
                    val deg = startDeg + (endDeg - startDeg) * i / (dotCount - 1)
                    val rad = deg * PI / 180.0
                    val dx = cx + (orbitR * cos(rad)).toFloat()
                    val dy = orbitCy + (orbitR * sin(rad)).toFloat()
                    drawCircle(
                        color = tint,
                        radius = dotR,
                        center = Offset(dx, dy)
                    )
                }
            }
            AncMode.ANC -> {
                // Solid protective noise-canceling arc around the head
                val arcR = w * 0.34f
                val arcCy = h * 0.50f
                drawArc(
                    color = tint,
                    startAngle = 165f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, arcCy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = w * 0.078f, cap = StrokeCap.Round)
                )
            }
            AncMode.OFF -> {
                // Clean head + shoulders silhouette only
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
