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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.sennheiser.hyperisland.island.HeadphoneIconRenderer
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
import androidx.compose.ui.res.stringResource
import com.sennheiser.hyperisland.R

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

internal enum class NoiseGlyphKind {
    OFF,
    AMBIENT,
    ADAPTIVE,
    CUSTOM,
    ANC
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
        // Sennheiser Smart Control Plus: deep OLED black, smooth rounded borderless charcoal cards, cyan accents
        AppUiTheme.SMART_CONTROL -> QuickPanelStyle(
            uiTheme = uiTheme,
            floatingCardsLayout = false,
            accent = Color(0xFF009CDE),
            onAccent = Color.White,
            panelBg = Color(0xF508090B),
            panelBorder = Color(0xFF1D2027),
            subCardBg = Color(0xFF141518),
            subCardBorder = Color.Transparent,
            panelCornerDp = 26,
            subCardCornerDp = 18,
            buttonBg = Color(0xFF141518),
            buttonBorder = Color(0xFF2E333C),
            buttonText = Color.White,
            buttonCornerDp = 14,
            volTrackBg = Color(0xFF23262D),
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

    val state = when {
        rawState.isConnected && !rawState.isTestMode -> {
            val liveModel = prefs.resolveModel(rawState.deviceName)
            rawState.copy(model = liveModel)
        }
        prefs.enableTestMode -> {
            val testModel = prefs.resolveTestModel()
            HeadphoneState(
                isConnected = true,
                isTestMode = true,
                deviceName = testModel.displayName,
                deviceAddress = "00:1B:66:XX:XX:XX",
                model = testModel,
                batteryLevel = if (testModel.isTws) 82 else 80,
                leftBattery = if (testModel.isTws) 88 else -1,
                rightBattery = if (testModel.isTws) 82 else -1,
                caseBattery = if (testModel.isTws) 64 else -1,
                caseCharging = testModel.isTws,
                codecName = testModel.defaultPreviewCodec,
                ancMode = rawState.ancMode,
                sennheiserNoiseMode = rawState.sennheiserNoiseMode,
                sennheiserTransparencyLevel = rawState.sennheiserTransparencyLevel,
                source = BatterySource.SIMULATED
            )
        }
        else -> {
            val lastModel = prefs.resolveLastConnectedModel()
            val lastName = prefs.lastConnectedDeviceName.ifBlank { lastModel.displayName }
            rawState.copy(
                deviceName = lastName,
                model = lastModel
            )
        }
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
    val isScp = style.uiTheme == AppUiTheme.SMART_CONTROL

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
                .widthIn(max = if (style.floatingCardsLayout) 380.dp else 368.dp)
                .fillMaxWidth()
                .scale(scale)
                .alpha(alpha)
                .then(
                    if (style.floatingCardsLayout) {
                        Modifier
                    } else {
                        Modifier
                            .clip(panelShape)
                            .background(
                                if (isScp) {
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color(0xF50B1822),
                                            0.26f to style.panelBg,
                                            1.0f to style.panelBg
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(listOf(style.panelBg, style.panelBg))
                                }
                            )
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
            val colorTheme = remember { prefs.batteryColorTheme }
            if (state.isTws) {
                val leftPct = if (!state.isConnected) -1 else if (state.leftBattery in 0..100) state.leftBattery else state.batteryLevel
                val rightPct = if (!state.isConnected) -1 else if (state.rightBattery in 0..100) state.rightBattery else state.batteryLevel
                val casePct = if (!state.isConnected) -1 else state.caseBattery
                val caseTitle = stringResource(R.string.tws_case_short)

                // 1. Compact TWS Header: Model Title + Connection Badge + Codec Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (style.floatingCardsLayout) 6.dp else 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = state.deviceName.ifBlank { state.model.displayName },
                            color = Color.White,
                            fontSize = if (isOneUi) 19.sp else 18.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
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
                                    state.isConnected && !state.isTestMode -> stringResource(R.string.status_connected)
                                    state.isTestMode -> stringResource(R.string.status_test_mode)
                                    else -> stringResource(R.string.status_disconnected)
                                },
                                color = Color.White.copy(alpha = 0.74f),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                    val codecLabel = state.effectiveCodecLabel.ifBlank { "" }
                    if (codecLabel.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = codecLabel,
                                color = Color.White.copy(alpha = 0.90f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 2. TWS 3-Column Visual Battery Card (L | Case | R + individual progress bars + runtime/codec)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            Triple(state.model.effectiveLeftBudRes, "L", Pair(leftPct, state.leftCharging)),
                            Triple(state.model.effectiveCaseRes, caseTitle, Pair(casePct, state.caseCharging)),
                            Triple(state.model.effectiveRightBudRes, "R", Pair(rightPct, state.rightCharging))
                        ).forEach { (imgRes, label, battPair) ->
                            val (pct, charging) = battPair
                            val hasPct = pct in 0..100
                            val barColor = if (!hasPct) {
                                Color.White.copy(alpha = 0.25f)
                            } else when (style.uiTheme) {
                                AppUiTheme.SMART_CONTROL -> Color(HeadphoneIconRenderer.batteryColor(pct, colorTheme))
                                AppUiTheme.MATERIAL_YOU -> style.accent
                                AppUiTheme.HYPER_OS, AppUiTheme.ONE_UI ->
                                    if (charging) Color(0xFF34C759) else Color.White
                                else ->
                                    if (charging) Color(0xFF34C759) else Color.White
                            }
                            val boltColor = when (style.uiTheme) {
                                AppUiTheme.SMART_CONTROL -> barColor
                                AppUiTheme.MATERIAL_YOU -> style.accent
                                else -> Color(0xFF34C759)
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(68.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (hasPct) {
                                        Box(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.radialGradient(
                                                        colors = listOf(
                                                            barColor.copy(alpha = if (style.uiTheme == AppUiTheme.SMART_CONTROL || charging) 0.22f else 0.13f),
                                                            Color.Transparent
                                                        )
                                                    )
                                                )
                                        )
                                    }
                                    Image(
                                        painter = painterResource(imgRes),
                                        contentDescription = label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .alpha(if (hasPct) 1f else 0.42f)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = Color.White.copy(alpha = 0.62f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (hasPct) "$pct%" else "—",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    TwsThemedBatteryBar(
                                        level = pct,
                                        hasLevel = hasPct,
                                        charging = charging,
                                        uiTheme = style.uiTheme,
                                        barColor = barColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (hasPct && charging) {
                                        MiniLightningBolt(
                                            color = boltColor,
                                            modifier = Modifier.size(width = 8.dp, height = 11.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.7.dp)
                            .background(Color(0x1EFFFFFF))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.qs_panel_remaining),
                                color = Color.White.copy(alpha = 0.58f),
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            )
                            Text(
                                text = if (state.batteryLevel in 0..100) stringResource(R.string.hours_approx_fmt, state.estimatedHoursLeft) else "—",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 10.dp)
                                .width(1.dp)
                                .height(26.dp)
                                .background(Color(0x22FFFFFF))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.stat_codec),
                                color = Color.White.copy(alpha = 0.58f),
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            )
                            Text(
                                text = state.effectiveCodecLabel.ifBlank { "—" },
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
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
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        (if (isOneUi) Color.White else style.accent).copy(
                                            alpha = if (state.isConnected) (if (isScp) 0.30f else 0.22f) else 0.08f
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
                        text = state.deviceName.ifBlank { state.model.displayName },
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
                                state.isConnected && !state.isTestMode -> stringResource(R.string.status_connected)
                                state.isTestMode -> stringResource(R.string.status_test_mode)
                                else -> stringResource(R.string.status_disconnected)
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
                Column(
                    modifier = Modifier.weight(1.02f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.qs_panel_charge),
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

                Column(
                    modifier = Modifier.weight(0.92f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.qs_panel_remaining),
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp
                    )
                    Text(
                        text = if (state.batteryLevel in 0..100) stringResource(R.string.hours_approx_fmt, state.estimatedHoursLeft) else "—",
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

                Column(
                    modifier = Modifier.weight(1.16f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(R.string.stat_codec),
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp
                    )
                    Text(
                        text = state.effectiveCodecLabel.ifBlank { "—" },
                        color = Color.White,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            }

            // 3. Noise Control Section (Theme-adaptive buttons + Sennheiser bipolar slider)
            if (state.model.supportsAnc && state.isConnected) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!style.floatingCardsLayout) {
                        Text(
                            text = stringResource(R.string.section_noise_control),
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

            // 4. Volume Card (Theme-specific slider: HyperOS flat-cut, M3E vertical handle + stop dot, One UI glass pill, SCP cyan pill)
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
                        text = stringResource(R.string.cd_volume),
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

                ThemedVolumeSlider(
                    volumeFraction = volumeFraction,
                    maxVolume = maxVolume,
                    style = style,
                    onVolumeLevelChange = { newVol ->
                        if (newVol != volumeLevel) {
                            volumeLevel = newVol
                            MediaPlaybackController.setMediaVolume(context, newVol)
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                )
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
                    text = stringResource(R.string.qs_panel_more_settings),
                    color = style.buttonText,
                    fontSize = 14.5.sp,
                    fontWeight = if (isOneUi) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun ThemedVolumeSlider(
    volumeFraction: Float,
    maxVolume: Int,
    style: QuickPanelStyle,
    onVolumeLevelChange: (Int) -> Unit
) {
    var barWidthPx by remember { mutableFloatStateOf(1f) }
    val applyFrac: (Float) -> Unit = { frac ->
        val newVol = (frac.coerceIn(0f, 1f) * maxVolume).roundToInt().coerceIn(0, maxVolume)
        onVolumeLevelChange(newVol)
    }

    when (style.uiTheme) {
        AppUiTheme.MATERIAL_YOU -> {
            // Material 3 Expressive: thick rounded active track + gap + tall vertical handle + gap + inactive track + right stop dot
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(maxVolume) {
                        detectTapGestures { offset -> applyFrac(offset.x / barWidthPx) }
                    }
                    .pointerInput(maxVolume) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            applyFrac(change.position.x / barWidthPx)
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val trackH = 26.dp.toPx()
                    val trackTop = (h - trackH) / 2f
                    val outerR = trackH / 2f
                    val innerR = 4.dp.toPx()
                    val handleW = 4.dp.toPx()
                    val handleGap = 4.5.dp.toPx()

                    val minHandleX = (trackH * 0.95f).coerceAtMost(w * 0.25f)
                    val maxHandleX = (w - handleW / 2f).coerceAtLeast(minHandleX)
                    val handleX = (minHandleX + (maxHandleX - minHandleX) * volumeFraction.coerceIn(0f, 1f))
                        .coerceIn(minHandleX, maxHandleX)

                    // Left active track (rounded outer left, subtle 4dp inner right)
                    val activeRight = (handleX - handleW / 2f - handleGap).coerceAtLeast(outerR)
                    if (activeRight > 2f) {
                        val activePath = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    rect = Rect(0f, trackTop, activeRight, trackTop + trackH),
                                    topLeft = CornerRadius(outerR, outerR),
                                    bottomLeft = CornerRadius(outerR, outerR),
                                    topRight = CornerRadius(innerR, innerR),
                                    bottomRight = CornerRadius(innerR, innerR)
                                )
                            )
                        }
                        drawPath(path = activePath, color = style.volFillBg)
                    }

                    // Right inactive track (subtle 4dp inner left, rounded outer right)
                    val inactiveLeft = handleX + handleW / 2f + handleGap
                    if (w - inactiveLeft > 4f) {
                        val inactivePath = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    rect = Rect(inactiveLeft, trackTop, w, trackTop + trackH),
                                    topLeft = CornerRadius(innerR, innerR),
                                    bottomLeft = CornerRadius(innerR, innerR),
                                    topRight = CornerRadius(outerR, outerR),
                                    bottomRight = CornerRadius(outerR, outerR)
                                )
                            )
                        }
                        drawPath(path = inactivePath, color = style.volTrackBg)

                        // Signature M3E end stop dot
                        val dotX = w - outerR * 0.58f
                        if (dotX - inactiveLeft > 6.dp.toPx()) {
                            drawCircle(
                                color = style.volFillBg.copy(alpha = 0.72f),
                                radius = 2.4.dp.toPx(),
                                center = Offset(dotX, h / 2f)
                            )
                        }
                    }

                    // Signature M3E vertical pill handle/divider
                    drawRoundRect(
                        color = style.volFillBg,
                        topLeft = Offset(handleX - handleW / 2f, 0f),
                        size = Size(handleW, h),
                        cornerRadius = CornerRadius(handleW / 2f, handleW / 2f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(start = 8.dp),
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
        AppUiTheme.HYPER_OS -> {
            // HyperOS Control Center: outer rounded pill, inner white fill with a FLAT vertical right edge
            val pillShape = RoundedCornerShape(15.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(pillShape)
                    .background(style.volTrackBg)
                    .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(maxVolume) {
                        detectTapGestures { offset -> applyFrac(offset.x / barWidthPx) }
                    }
                    .pointerInput(maxVolume) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            applyFrac(change.position.x / barWidthPx)
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(volumeFraction.coerceAtLeast(0.11f))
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
        AppUiTheme.ONE_UI -> {
            // Samsung One UI: thick glass pill with rounded silver-white gradient fill
            val pillShape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(pillShape)
                    .background(style.volTrackBg)
                    .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(maxVolume) {
                        detectTapGestures { offset -> applyFrac(offset.x / barWidthPx) }
                    }
                    .pointerInput(maxVolume) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            applyFrac(change.position.x / barWidthPx)
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(volumeFraction.coerceAtLeast(0.12f))
                        .clip(pillShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFFD5DAE0), Color(0xFFF6F8FB))
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(start = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = style.volIconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        else -> {
            // Smart Control Plus: smooth rounded pill in Sennheiser cyan
            val pillShape = RoundedCornerShape(15.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(pillShape)
                    .background(style.volTrackBg)
                    .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(maxVolume) {
                        detectTapGestures { offset -> applyFrac(offset.x / barWidthPx) }
                    }
                    .pointerInput(maxVolume) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            applyFrac(change.position.x / barWidthPx)
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(volumeFraction.coerceAtLeast(0.11f))
                        .clip(pillShape)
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
    }
}

/**
 * Draws One UI's horizontal connector bars strictly BETWEEN the 3 circular mode nodes
 * (never bleeding underneath the translucent circles).
 */
@Composable
private fun OneUiNodeConnectors(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(54.dp)) {
        val gapPx = 6.dp.toPx()
        val colW = (size.width - gapPx * 2f) / 3f
        val circleR = 23.dp.toPx() // matches 46.dp circle
        val cy = 4.dp.toPx() + circleR // matches vertical padding(4.dp) + radius
        val barH = 3.5.dp.toPx()
        val barColor = Color(0x45FFFFFF)

        val cx0 = colW / 2f
        val cx1 = colW + gapPx + colW / 2f
        val cx2 = size.width - colW / 2f

        val seg1Start = cx0 + circleR
        val seg1End = cx1 - circleR
        if (seg1End > seg1Start) {
            drawRect(
                color = barColor,
                topLeft = Offset(seg1Start, cy - barH / 2f),
                size = Size(seg1End - seg1Start, barH)
            )
        }

        val seg2Start = cx1 + circleR
        val seg2End = cx2 - circleR
        if (seg2End > seg2Start) {
            drawRect(
                color = barColor,
                topLeft = Offset(seg2Start, cy - barH / 2f),
                size = Size(seg2End - seg2Start, barH)
            )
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
        if (isOneUi) {
            OneUiNodeConnectors(modifier = Modifier.align(Alignment.TopCenter))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ControlCenterModeButton(
                label = stringResource(R.string.anc_tile_label),
                glyph = NoiseGlyphKind.ANC,
                materialIcon = Icons.Rounded.Hearing,
                selected = ancMode == AncMode.ANC,
                style = style,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AncMode.ANC) }
            )
            ControlCenterModeButton(
                label = stringResource(R.string.trans_label),
                glyph = NoiseGlyphKind.AMBIENT,
                materialIcon = Icons.Rounded.SurroundSound,
                selected = ancMode == AncMode.TRANSPARENCY,
                style = style,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AncMode.TRANSPARENCY) }
            )
            ControlCenterModeButton(
                label = stringResource(R.string.off_dot),
                glyph = NoiseGlyphKind.OFF,
                materialIcon = Icons.Rounded.NoiseControlOff,
                selected = ancMode == AncMode.OFF,
                style = style,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(AncMode.OFF) }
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
    val ancPct = if (isOff) 0 else ((50 - displayedLevel).coerceAtLeast(0) * 2)
    val trPct = if (isOff) 0 else ((displayedLevel - 50).coerceAtLeast(0) * 2)

    Box(modifier = Modifier.fillMaxWidth()) {
        if (isOneUi) {
            OneUiNodeConnectors(modifier = Modifier.align(Alignment.TopCenter))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ControlCenterModeButton(
                label = stringResource(R.string.senn_adaptive_short),
                glyph = NoiseGlyphKind.ADAPTIVE,
                materialIcon = Icons.Rounded.AutoAwesome,
                selected = displayedMode == SennheiserNoiseMode.ADAPTIVE,
                style = style,
                modifier = Modifier.weight(1f),
                onClick = { onApply(SennheiserNoiseMode.ADAPTIVE, displayedLevel) }
            )
            ControlCenterModeButton(
                label = stringResource(R.string.senn_custom_short),
                glyph = NoiseGlyphKind.CUSTOM,
                materialIcon = Icons.Rounded.Tune,
                selected = displayedMode == SennheiserNoiseMode.CUSTOM,
                style = style,
                modifier = Modifier.weight(1f),
                onClick = { onApply(SennheiserNoiseMode.CUSTOM, displayedLevel) }
            )
            ControlCenterModeButton(
                label = stringResource(R.string.off_dot),
                glyph = NoiseGlyphKind.OFF,
                materialIcon = Icons.Rounded.HearingDisabled,
                selected = displayedMode == SennheiserNoiseMode.OFF,
                style = style,
                modifier = Modifier.weight(1f),
                onClick = { onApply(SennheiserNoiseMode.OFF, displayedLevel) }
            )
        }
    }

    // Theme-adapted Bipolar ANC <-> Transparency Slider (shows position & % in Adaptive like SCP, locked until Custom)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isOff) 0.50f else 1f)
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
                text = stringResource(R.string.trans_pct_prefix_fmt, trPct),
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
                val trackH = if (isM3E) 6.dp.toPx() else if (isScp) 3.dp.toPx() else 5.dp.toPx()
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
    glyph: NoiseGlyphKind,
    materialIcon: ImageVector,
    selected: Boolean,
    style: QuickPanelStyle,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    when (style.uiTheme) {
        AppUiTheme.SMART_CONTROL -> {
            // Smart Control Plus "My sound" tile style: smooth 16dp rounded card, solid cyan active, thin-bordered dark inactive
            val tileShape = RoundedCornerShape(16.dp)
            Column(
                modifier = modifier
                    .clip(tileShape)
                    .background(if (selected) style.accent else Color(0xFF141518))
                    .then(
                        if (!selected) Modifier.border(1.dp, Color(0xFF2E333C), tileShape)
                        else Modifier
                    )
                    .clickable(onClick = onClick)
                    .padding(vertical = 12.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = materialIcon,
                    contentDescription = label,
                    tint = if (selected) Color.White else Color.White.copy(alpha = 0.80f),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = label,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.86f),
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
                        imageVector = materialIcon,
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
                    NoiseSilhouetteGlyph(
                        kind = glyph,
                        tint = if (selected) Color(0xFF1A1C1E) else Color.White.copy(alpha = 0.68f),
                        modifier = Modifier.size(28.dp)
                    )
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
                        .size(54.dp)
                        .then(
                            if (selected) {
                                Modifier
                                    .clip(CircleShape)
                                    .border(2.2.dp, style.accent, CircleShape)
                                    .padding(4.dp)
                            } else {
                                Modifier.padding(4.dp)
                            }
                        )
                        .clip(CircleShape)
                        .background(if (selected) style.accent else Color(0xFF3E4048)),
                    contentAlignment = Alignment.Center
                ) {
                    HyperOsNoiseSilhouetteGlyph(
                        kind = glyph,
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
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

/**
 * Samsung One UI / HyperOS style person-silhouette ANC icons:
 * - OFF: plain head + shoulders silhouette
 * - AMBIENT: head + shoulders with semicircular dotted ambient halo
 * - ADAPTIVE: head + left shoulder + 4 vertical equalizer/soundwave bars (Samsung Adaptive icon)
 * - ANC: head + shoulders with solid concentric sound-blocking shield arc
 */
@Composable
private fun NoiseSilhouetteGlyph(
    kind: NoiseGlyphKind,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        when (kind) {
            NoiseGlyphKind.ADAPTIVE -> {
                // Head slightly higher to balance the bars below-right
                drawCircle(
                    color = tint,
                    radius = w * 0.145f,
                    center = Offset(cx, h * 0.34f)
                )
                // Left half of shoulder dome
                val shoulderW = w * 0.54f
                val shoulderH = h * 0.38f
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 92f,
                    useCenter = true,
                    topLeft = Offset(cx - shoulderW / 2f, h * 0.55f),
                    size = Size(shoulderW, shoulderH)
                )
                // 4 vertical adaptive soundwave bars on the right half
                val barW = w * 0.058f
                val barBaseY = h * 0.80f
                val barXs = floatArrayOf(cx + w * 0.04f, cx + w * 0.13f, cx + w * 0.22f, cx + w * 0.31f)
                val barHeights = floatArrayOf(h * 0.18f, h * 0.28f, h * 0.22f, h * 0.13f)
                for (i in barXs.indices) {
                    val bh = barHeights[i]
                    val topY = barBaseY - bh / 2f - h * 0.10f
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(barXs[i] - barW / 2f, topY),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
            else -> {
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

                when (kind) {
                    NoiseGlyphKind.AMBIENT -> {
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
                    NoiseGlyphKind.ANC, NoiseGlyphKind.CUSTOM -> {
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
                    else -> Unit
                }
            }
        }
    }
}

/**
 * HyperOS Control Center style person-silhouette ANC icons (full-scale inside 32.dp box matching HyperOS reference):
 * - OFF: head + pill shoulders + muted translucent arc (alpha 0.45)
 * - AMBIENT: head + pill shoulders + 11 tight dots arcing over head (158..382 deg)
 * - ANC: head + pill shoulders + solid bright arc over head (158..382 deg)
 * - CUSTOM: head + pill shoulders + split solid (left ANC) + 5 tight dots (right Ambient) halo
 * - ADAPTIVE: head + left pill shoulder + 4 vertical soundwave bars on the right
 */
@Composable
internal fun HyperOsNoiseSilhouetteGlyph(
    kind: NoiseGlyphKind,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        if (kind == NoiseGlyphKind.ADAPTIVE) {
            val headCy = cy - h * 0.16f
            val headR = w * 0.185f
            drawCircle(
                color = tint,
                radius = headR,
                center = Offset(cx, headCy)
            )
            // Left half of the rounded pill torso
            val torsoTop = cy + h * 0.10f
            val torsoH = h * 0.27f
            val torsoW = w * 0.34f
            drawRoundRect(
                color = tint,
                topLeft = Offset(cx - w * 0.35f, torsoTop),
                size = Size(torsoW, torsoH),
                cornerRadius = CornerRadius(torsoH / 2f, torsoH / 2f)
            )
            // 4 vertical soundwave bars on the right
            val barW = w * 0.072f
            val barCenterY = torsoTop + torsoH * 0.46f
            val barXs = floatArrayOf(cx + w * 0.05f, cx + w * 0.165f, cx + w * 0.28f, cx + w * 0.39f)
            val barHeights = floatArrayOf(h * 0.23f, h * 0.36f, h * 0.28f, h * 0.17f)
            for (i in barXs.indices) {
                val bh = barHeights[i]
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(barXs[i] - barW / 2f, barCenterY - bh / 2f),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
            return@Canvas
        }

        // Exact HyperOS person head + rounded pill torso proportions scaled to fill 32.dp boldly
        val headCy = cy - h * 0.07f
        val headR = w * 0.185f
        drawCircle(
            color = tint,
            radius = headR,
            center = Offset(cx, headCy)
        )

        val shoulderTop = cy + h * 0.185f
        val shoulderH = h * 0.255f
        val shoulderHalfW = w * 0.33f
        drawRoundRect(
            color = tint,
            topLeft = Offset(cx - shoulderHalfW, shoulderTop),
            size = Size(shoulderHalfW * 2f, shoulderH),
            cornerRadius = CornerRadius(shoulderH / 2f, shoulderH / 2f)
        )

        val haloR = w * 0.325f
        val haloTopLeft = Offset(cx - haloR, headCy - haloR)
        val haloSize = Size(haloR * 2f, haloR * 2f)
        val haloStroke = w * 0.076f

        when (kind) {
            NoiseGlyphKind.ANC -> {
                drawArc(
                    color = tint,
                    startAngle = 158f,
                    sweepAngle = 224f,
                    useCenter = false,
                    topLeft = haloTopLeft,
                    size = haloSize,
                    style = Stroke(width = haloStroke, cap = StrokeCap.Round)
                )
            }
            NoiseGlyphKind.AMBIENT -> {
                val dotCount = 11
                val dotR = w * 0.037f
                val startDeg = 158.0
                val sweepDeg = 224.0
                for (i in 0 until dotCount) {
                    val rad = (startDeg + sweepDeg * i / (dotCount - 1)) * PI / 180.0
                    drawCircle(
                        color = tint,
                        radius = dotR,
                        center = Offset(cx + (haloR * cos(rad)).toFloat(), headCy + (haloR * sin(rad)).toFloat())
                    )
                }
            }
            NoiseGlyphKind.OFF -> {
                drawArc(
                    color = tint.copy(alpha = 0.45f),
                    startAngle = 158f,
                    sweepAngle = 224f,
                    useCenter = false,
                    topLeft = haloTopLeft,
                    size = haloSize,
                    style = Stroke(width = haloStroke, cap = StrokeCap.Round)
                )
            }
            NoiseGlyphKind.CUSTOM -> {
                drawArc(
                    color = tint,
                    startAngle = 158f,
                    sweepAngle = 104f,
                    useCenter = false,
                    topLeft = haloTopLeft,
                    size = haloSize,
                    style = Stroke(width = haloStroke, cap = StrokeCap.Round)
                )
                val dotCount = 5
                val dotR = w * 0.038f
                val startDeg = -72.0
                val endDeg = 22.0
                for (i in 0 until dotCount) {
                    val rad = (startDeg + (endDeg - startDeg) * i / (dotCount - 1)) * PI / 180.0
                    drawCircle(
                        color = tint,
                        radius = dotR,
                        center = Offset(cx + (haloR * cos(rad)).toFloat(), headCy + (haloR * sin(rad)).toFloat())
                    )
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun TwsThemedBatteryBar(
    level: Int,
    hasLevel: Boolean,
    charging: Boolean,
    uiTheme: AppUiTheme,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val fraction = if (hasLevel) (level / 100f).coerceIn(0.06f, 1f) else 0f
    val showM3eWave = uiTheme == AppUiTheme.MATERIAL_YOU && charging && hasLevel

    if (showM3eWave) {
        val infiniteTransition = rememberInfiniteTransition(label = "twsM3eWave")
        val phase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "twsM3eWavePhase"
        )
        Canvas(modifier = modifier.height(10.dp)) {
            val cy = size.height / 2f
            val strokePx = 2.6.dp.toPx()
            val fillEnd = (size.width * fraction).coerceIn(strokePx, size.width)
            // Inactive straight track on the right
            if (fillEnd < size.width - strokePx) {
                drawLine(
                    color = Color.White.copy(alpha = 0.14f),
                    start = Offset(fillEnd + strokePx * 0.8f, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }
            // Flowing M3E sine wave for active charging segment
            val wavePath = Path()
            val amplitude = 2.3.dp.toPx()
            val wavelength = 11.dp.toPx()
            val steps = (fillEnd / 1.5f).roundToInt().coerceAtLeast(12)
            for (i in 0..steps) {
                val x = (i.toFloat() / steps.toFloat()) * fillEnd
                // Smoothly taper amplitude at endpoints so caps stay centered
                val edgeTaper = (minOf(x, fillEnd - x) / (wavelength * 0.35f)).coerceIn(0f, 1f)
                val y = cy + sin((x / wavelength) * (2.0 * PI) - phase).toFloat() * amplitude * edgeTaper
                if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
            }
            drawPath(
                path = wavePath,
                color = barColor,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    } else {
        Box(
            modifier = modifier
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
        ) {
            if (hasLevel) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barColor)
                )
            }
        }
    }
}

@Composable
private fun MiniLightningBolt(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.62f, 0f)
            lineTo(w * 0.12f, h * 0.54f)
            lineTo(w * 0.48f, h * 0.54f)
            lineTo(w * 0.34f, h)
            lineTo(w * 0.88f, h * 0.42f)
            lineTo(w * 0.52f, h * 0.42f)
            close()
        }
        drawPath(path = path, color = color)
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
