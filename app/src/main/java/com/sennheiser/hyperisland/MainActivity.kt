package com.sennheiser.hyperisland

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.ui.platform.LocalView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sennheiser.hyperisland.bluetooth.HeadphoneMonitorService
import com.sennheiser.hyperisland.island.HeadphoneIconRenderer
import com.sennheiser.hyperisland.island.HyperIslandNotifier
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.AppUiTheme
import com.sennheiser.hyperisland.model.BatteryColorTheme
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.HeadphoneModel
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.model.HeadphoneStateStore
import com.sennheiser.hyperisland.prefs.AppPreferences
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import com.sennheiser.hyperisland.media.MediaPlaybackController
import com.sennheiser.hyperisland.media.MediaPlaybackState
import kotlin.math.roundToInt

private const val GITHUB_REPO_URL = "https://github.com/Chijok/SennHyperApp/"

private enum class AppTab(val label: String) {
    STATS("Статистика"),
    APPEARANCE("Оформлення"),
    SETTINGS("Налаштування")
}

private val LocalAppUiTheme = staticCompositionLocalOf { AppUiTheme.HYPER_OS }

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        HeadphoneMonitorService.startService(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestRuntimePermissions()
        HeadphoneMonitorService.startService(this)

        setContent {
            val context = LocalContext.current
            val prefs = remember { AppPreferences(context) }
            var appUiTheme by remember { mutableStateOf(prefs.appUiTheme) }

            val scheme = remember(appUiTheme) { buildAppColorScheme(context, appUiTheme) }

            MaterialTheme(colorScheme = scheme) {
                CompositionLocalProvider(LocalAppUiTheme provides appUiTheme) {
                    SennHyperAppRoot(
                    appUiTheme = appUiTheme,
                    onAppUiThemeChange = {
                        appUiTheme = it
                        prefs.appUiTheme = it
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    onRequestPermissions = { requestRuntimePermissions() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        MediaPlaybackController.refresh(this)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            == PackageManager.PERMISSION_GRANTED
        ) {
            HeadphoneMonitorService.syncConnectedState(this)
        }
    }

    private fun requestRuntimePermissions() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.BLUETOOTH_CONNECT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }
}

private fun buildAppColorScheme(context: Context, theme: AppUiTheme): ColorScheme {
    return when (theme) {
        AppUiTheme.HYPER_OS -> darkColorScheme(
            primary = Color(0xFF267AF7),
            onPrimary = Color.White,
            background = Color(0xFF000000),
            surface = Color(0xFF202022),
            surfaceVariant = Color(0xFF2A2A2D),
            onBackground = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = Color(0xFF9E9EA4)
        )
        AppUiTheme.SMART_CONTROL -> darkColorScheme(
            primary = Color(0xFF009CDE),
            onPrimary = Color.White,
            background = Color(0xFF000000),
            surface = Color(0xFF141416),
            surfaceVariant = Color(0xFF1E1F23),
            onBackground = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = Color(0xFF9A9CA3)
        )
        AppUiTheme.MATERIAL_YOU -> dynamicDarkColorScheme(context)
    }
}

@Composable
private fun SennHyperAppRoot(
    appUiTheme: AppUiTheme,
    onAppUiThemeChange: (AppUiTheme) -> Unit,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { AppPreferences(context) }
    val state by HeadphoneStateStore.state.collectAsState()

    var selectedTab by remember { mutableStateOf(AppTab.STATS) }
    var nativeIslandEnabled by remember { mutableStateOf(prefs.enableNativeHyperIsland) }
    var customExpandedEnabled by remember { mutableStateOf(prefs.enableCustomExpandedCard) }
    var overlayEnabled by remember { mutableStateOf(prefs.enableOverlayFallback) }
    var autoHideSeconds by remember { mutableFloatStateOf(prefs.islandAutoHideSeconds.toFloat()) }
    var pinnedMac by remember { mutableStateOf(prefs.targetDeviceMac) }
    var batteryDisplayMode by remember { mutableStateOf(prefs.batteryDisplayMode) }
    var batteryColorTheme by remember { mutableStateOf(prefs.batteryColorTheme) }
    var selectedModelPref by remember { mutableStateOf(prefs.manualModelPref) }
    var statsBlockOrder by remember { mutableStateOf(prefs.statsBlockOrder) }
    var isEditingStatsOrder by remember { mutableStateOf(false) }

    val previewModel = remember(selectedModelPref, state.deviceName) {
        HeadphoneModel.fromPref(selectedModelPref) ?: state.model
    }
    val previewLevel = if (state.batteryLevel in 0..100) state.batteryLevel else 84
    val accentColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surface
    val subtleText = MaterialTheme.colorScheme.onSurfaceVariant

    Scaffold(
        containerColor = bgColor,
        bottomBar = {
            ThemedBottomNavBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                cardColor = cardColor
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SennHyperApp",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = selectedTab.label,
                        fontSize = 12.sp,
                        color = accentColor
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selectedTab == AppTab.STATS) {
                        val headerView = LocalView.current
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isEditingStatsOrder) accentColor.copy(alpha = 0.22f) else cardColor)
                                .border(
                                    1.dp,
                                    if (isEditingStatsOrder) accentColor else Color(0x26FFFFFF),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    headerView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    isEditingStatsOrder = !isEditingStatsOrder
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Порядок блоків",
                                tint = if (isEditingStatsOrder) accentColor else subtleText,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isEditingStatsOrder) "Готово" else "Порядок",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isEditingStatsOrder) accentColor else subtleText
                            )
                        }
                    }
                    Text(
                        text = remember(context) { "v" + (runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.8.3") },
                        fontSize = 12.sp,
                        color = subtleText
                    )
                }
            }

            when (selectedTab) {
                AppTab.STATS -> StatsTabContent(
                    context = context,
                    state = state.copy(model = previewModel),
                    displayMode = batteryDisplayMode,
                    colorTheme = batteryColorTheme,
                    autoHideSeconds = autoHideSeconds.roundToInt(),
                    blockOrder = statsBlockOrder,
                    isEditingOrder = isEditingStatsOrder,
                    onMoveBlock = { index, delta ->
                        val target = index + delta
                        if (target in statsBlockOrder.indices) {
                            val updated = statsBlockOrder.toMutableList().apply {
                                val item = removeAt(index)
                                add(target, item)
                            }
                            statsBlockOrder = updated
                            prefs.statsBlockOrder = updated
                        }
                    }
                )

                AppTab.APPEARANCE -> AppearanceTabContent(
                    context = context,
                    previewModel = previewModel,
                    previewLevel = previewLevel,
                    ancMode = state.ancMode,
                    codecName = state.codecName.ifBlank { previewModel.defaultPreviewCodec },
                    displayMode = batteryDisplayMode,
                    onDisplayModeChange = {
                        batteryDisplayMode = it
                        prefs.batteryDisplayMode = it
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    customExpandedEnabled = customExpandedEnabled,
                    onCustomExpandedChange = {
                        customExpandedEnabled = it
                        prefs.enableCustomExpandedCard = it
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    colorTheme = batteryColorTheme,
                    onColorThemeChange = {
                        batteryColorTheme = it
                        prefs.batteryColorTheme = it
                        HeadphoneMonitorService.refreshIsland(context)
                    }
                )

                AppTab.SETTINGS -> SettingsTabContent(
                    context = context,
                    appUiTheme = appUiTheme,
                    onAppUiThemeChange = onAppUiThemeChange,
                    selectedModelPref = selectedModelPref,
                    onModelPrefChange = {
                        selectedModelPref = it
                        prefs.manualModelPref = it
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    nativeIslandEnabled = nativeIslandEnabled,
                    onNativeIslandChange = {
                        nativeIslandEnabled = it
                        prefs.enableNativeHyperIsland = it
                    },
                    overlayEnabled = overlayEnabled,
                    onOverlayChange = {
                        overlayEnabled = it
                        prefs.enableOverlayFallback = it
                    },
                    autoHideSeconds = autoHideSeconds,
                    onAutoHideChange = {
                        autoHideSeconds = it
                        prefs.islandAutoHideSeconds = it.roundToInt()
                    },
                    pinnedMac = pinnedMac,
                    onPinnedMacChange = {
                        pinnedMac = it
                        prefs.targetDeviceMac = it
                    },
                    onRequestPermissions = onRequestPermissions
                )
            }
        }
    }
}

@Composable
private fun StatsTabContent(
    context: Context,
    state: HeadphoneState,
    displayMode: BatteryDisplayMode,
    colorTheme: BatteryColorTheme,
    autoHideSeconds: Int,
    blockOrder: List<String>,
    isEditingOrder: Boolean,
    onMoveBlock: (index: Int, delta: Int) -> Unit
) {
    val view = LocalView.current

    // Fixed top section: Hyper Island preview + Test/Hide buttons
    HyperIslandPreview(
        context = context,
        state = state,
        displayMode = displayMode,
        colorTheme = colorTheme
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                HeadphoneMonitorService.triggerTestIsland(context, 84)
            },
            modifier = Modifier
                .weight(1f)
                .height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Тест (${autoHideSeconds}с)", fontWeight = FontWeight.SemiBold)
        }

        OutlinedButton(
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                HeadphoneMonitorService.dismissTestIsland(context)
            },
            modifier = Modifier.height(50.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Приховати")
        }
    }

    val mediaState by MediaPlaybackController.state.collectAsState()

    // Reorderable blocks below preview & test buttons
    blockOrder.forEachIndexed { idx, blockId ->
        val blockLabel = when (blockId) {
            "STATUS" -> "Стан підключення"
            "SMART_CONTROL" -> "Кнопка Smart Control"
            "ANC" -> "Керування ANC"
            "MEDIA" -> "Медіаплеєр"
            else -> blockId
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (isEditingOrder) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${idx + 1}. $blockLabel",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onMoveBlock(idx, -1)
                        },
                        enabled = idx > 0,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Вгору",
                            tint = if (idx > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onMoveBlock(idx, 1)
                        },
                        enabled = idx < blockOrder.lastIndex,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Вниз",
                            tint = if (idx < blockOrder.lastIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                    }
                }
            }

            when (blockId) {
                "STATUS" -> {
                    SectionCard(title = "Стан підключення") {
                        StatRow("Статус", if (state.isConnected) (if (state.isTestMode) "Тестовий режим" else "Підключено") else "Відключено")
                        StatRow("Модель", state.model.displayName)
                        StatRow("Заряд", if (state.batteryLevel in 0..100) "${state.batteryLevel}% (≈ ${state.estimatedHoursLeft} год)" else "—")
                        StatRow("Кодек", state.codecName.ifBlank { state.codecStatusNote.ifBlank { "—" } })
                        StatRow("Джерело заряду", state.source.label)
                    }
                }

                "SMART_CONTROL" -> {
                    OutlinedButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            HyperIslandNotifier.openSmartControl(context)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Відкрити Smart Control", fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                "ANC" -> {
                    SectionCard(title = "Керування ANC") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AncMode.entries.forEach { mode ->
                                ThemedChip(
                                    selected = state.ancMode == mode,
                                    onClick = { HeadphoneMonitorService.notifyAncModeChanged(context, mode) },
                                    label = mode.shortLabel,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (state.lastAncStatus.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = state.lastAncStatus,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                "MEDIA" -> {
                    SystemMediaPlayerCard(
                        context = context,
                        media = mediaState
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceTabContent(
    context: Context,
    previewModel: HeadphoneModel,
    previewLevel: Int,
    ancMode: AncMode,
    codecName: String,
    displayMode: BatteryDisplayMode,
    onDisplayModeChange: (BatteryDisplayMode) -> Unit,
    customExpandedEnabled: Boolean,
    onCustomExpandedChange: (Boolean) -> Unit,
    colorTheme: BatteryColorTheme,
    onColorThemeChange: (BatteryColorTheme) -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary

    SectionCard(title = "Стиль згорнутого острівця") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BatteryDisplayMode.entries.forEach { mode ->
                VisualStyleOptionPill(
                    context = context,
                    model = previewModel,
                    batteryLevel = previewLevel,
                    mode = mode,
                    colorTheme = colorTheme,
                    accentColor = accentColor,
                    selected = displayMode == mode,
                    onClick = { onDisplayModeChange(mode) }
                )
            }
        }
    }

    SectionCard(title = "Дизайн розгорнутої картки") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExpandedCardStyleVisual(
                title = "Новий стиль (RemoteViews)",
                subtitle = "Фото, кодек, ANC та Smart Control",
                isNewStyle = true,
                model = previewModel,
                batteryLevel = previewLevel,
                codecName = codecName,
                ancMode = ancMode,
                colorTheme = colorTheme,
                accentColor = accentColor,
                selected = customExpandedEnabled,
                onClick = { onCustomExpandedChange(true) }
            )
            ExpandedCardStyleVisual(
                title = "Старий стиль (HyperOS Шаблон)",
                subtitle = "Компактна системна картка + кнопки ANC",
                isNewStyle = false,
                model = previewModel,
                batteryLevel = previewLevel,
                codecName = codecName,
                ancMode = ancMode,
                colorTheme = colorTheme,
                accentColor = accentColor,
                selected = !customExpandedEnabled,
                onClick = { onCustomExpandedChange(false) }
            )
        }
    }

    SectionCard(title = "Колір індикатора острівця") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ColorThemeCard(
                title = "Динамічний",
                dotColors = listOf(Color(0xFF34C759), Color(0xFFFF9F0A), Color(0xFFFF3B30)),
                selected = colorTheme == BatteryColorTheme.DYNAMIC,
                accentColor = accentColor,
                onClick = { onColorThemeChange(BatteryColorTheme.DYNAMIC) },
                modifier = Modifier.weight(1f)
            )
            ColorThemeCard(
                title = "Smart Control",
                dotColors = listOf(Color(0xFF009CDE)),
                selected = colorTheme == BatteryColorTheme.SENNHEISER_BLUE,
                accentColor = accentColor,
                onClick = { onColorThemeChange(BatteryColorTheme.SENNHEISER_BLUE) },
                modifier = Modifier.weight(1f)
            )
            ColorThemeCard(
                title = "HyperOS",
                dotColors = listOf(Color(0xFFF2F4F8), Color(0xFF6E7482)),
                selected = colorTheme == BatteryColorTheme.HYPER_OS,
                accentColor = accentColor,
                onClick = { onColorThemeChange(BatteryColorTheme.HYPER_OS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsTabContent(
    context: Context,
    appUiTheme: AppUiTheme,
    onAppUiThemeChange: (AppUiTheme) -> Unit,
    selectedModelPref: String,
    onModelPrefChange: (String) -> Unit,
    nativeIslandEnabled: Boolean,
    onNativeIslandChange: (Boolean) -> Unit,
    overlayEnabled: Boolean,
    onOverlayChange: (Boolean) -> Unit,
    autoHideSeconds: Float,
    onAutoHideChange: (Float) -> Unit,
    pinnedMac: String,
    onPinnedMacChange: (String) -> Unit,
    onRequestPermissions: () -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val materialYouDot = remember { Color(HeadphoneIconRenderer.getMaterialYouAccent(context)) }
    val hyperOsVersion = remember { HyperIslandNotifier.getHyperOsVersion() ?: "Не визначено" }
    val hasFocusPerm = remember { HyperIslandNotifier.hasFocusNotificationPermission(context) }
    val hasOverlayPerm = Settings.canDrawOverlays(context)
    val hasBtPerm = ContextCompat.checkSelfPermission(
        context, Manifest.permission.BLUETOOTH_CONNECT
    ) == PackageManager.PERMISSION_GRANTED
    val ignoringBatteryOpt = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
        .isIgnoringBatteryOptimizations(context.packageName)

    val pairedDevices = remember(hasBtPerm) { loadPairedDevices(context, hasBtPerm) }

    // 1. App UI Theme Selector
    SectionCard(title = "Тема додатку") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppUiTheme.entries.forEach { theme ->
                val swatchColor = when (theme) {
                    AppUiTheme.HYPER_OS -> Color(0xFF007BE5)
                    AppUiTheme.SMART_CONTROL -> Color(0xFF009CDE)
                    AppUiTheme.MATERIAL_YOU -> materialYouDot
                }
                val selected = appUiTheme == theme
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) accentColor else Color(0x22FFFFFF),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onAppUiThemeChange(theme) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(theme.label, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(theme.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                    if (selected) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }

    // 2. Model Selection (moved from Appearance)
    SectionCard(title = "Модель навушників") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemedChip(
                selected = selectedModelPref == "auto",
                onClick = { onModelPrefChange("auto") },
                label = "Авто"
            )
            HeadphoneModel.entries.forEach { model ->
                ThemedChip(
                    selected = selectedModelPref == model.prefValue,
                    onClick = { onModelPrefChange(model.prefValue) },
                    label = model.displayName,
                    leadingContent = {
                        Image(
                            painter = painterResource(id = model.imageRes),
                            contentDescription = model.displayName,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                        )
                    }
                )
            }
        }
    }

    // 3. Modes & Timer (moved from Appearance)
    SectionCard(title = "Режими та таймер") {
        ToggleRow(
            title = "Нативний Xiaomi Hyper Island",
            subtitle = "Системні сповіщення HyperOS 2/3",
            checked = nativeIslandEnabled,
            onCheckedChange = onNativeIslandChange
        )
        Spacer(Modifier.height(12.dp))
        ToggleRow(
            title = "Overlay-острівець (резерв)",
            subtitle = "Додаткова капсула поверх камери",
            checked = overlayEnabled,
            onCheckedChange = onOverlayChange
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Автоприховування Hyper Island: ${autoHideSeconds.roundToInt()} сек",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(8.dp))
        ThemedSlider(
            value = autoHideSeconds,
            onValueChange = onAutoHideChange,
            valueRange = 3f..20f
        )
    }

    // 4. Permissions & HyperOS Diagnostics
    SectionCard(title = "Дозволи та діагностика HyperOS") {
        DiagnosticRow("Версія HyperOS", hyperOsVersion, ok = hyperOsVersion != "Не визначено")
        DiagnosticRow("Дозвіл Bluetooth", if (hasBtPerm) "Надано" else "Потрібен", ok = hasBtPerm)
        DiagnosticRow("Поверх інших вікон", if (hasOverlayPerm) "Надано" else "Вимкнено", ok = hasOverlayPerm)
        DiagnosticRow("Focus Notification", if (hasFocusPerm) "Дозволено" else "Debug / Системне", ok = hasFocusPerm)
        DiagnosticRow("Без обмежень батареї", if (ignoringBatteryOpt) "Увімкнено" else "Рекомендовано", ok = ignoringBatteryOpt)

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!hasBtPerm) {
                OutlinedButton(onClick = onRequestPermissions, modifier = Modifier.weight(1f)) {
                    Text("Bluetooth")
                }
            }
            if (!hasOverlayPerm) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Overlay")
                }
            }
            if (!ignoringBatteryOpt) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Батарея")
                }
            }
        }
    }

    // 5. Bluetooth & Target Device
    SectionCard(title = "Bluetooth і пристрій") {
        Text(
            text = "Оберіть конкретну пару навушників або залиште автоматичне розпізнавання Sennheiser:",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(8.dp))
        ThemedChip(
            selected = pinnedMac.isEmpty(),
            onClick = { onPinnedMacChange("") },
            label = "Авто (усі Sennheiser)"
        )
        pairedDevices.forEach { (name, mac) ->
            Spacer(Modifier.height(6.dp))
            ThemedChip(
                selected = pinnedMac.equals(mac, ignoreCase = true),
                onClick = { onPinnedMacChange(mac) },
                label = "$name ($mac)"
            )
        }
    }

    // 6. About & GitHub Repository (no in-app changelog)
    SectionCard(title = "Про додаток") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_REPO_URL))
                    context.startActivity(intent)
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("GitHub Репозиторій", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("github.com/Chijok/SennHyperApp", color = accentColor, fontSize = 12.sp)
            }
            Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ExpandedCardStyleVisual(
    title: String,
    subtitle: String,
    isNewStyle: Boolean,
    model: HeadphoneModel,
    batteryLevel: Int,
    codecName: String,
    ancMode: AncMode,
    colorTheme: BatteryColorTheme,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) accentColor else Color(0x22FFFFFF)
    val bgColor = MaterialTheme.colorScheme.surfaceVariant
    val batteryColor = Color(HeadphoneIconRenderer.batteryColor(batteryLevel, colorTheme))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF05070A))
                .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(16.dp))
                .padding(10.dp)
        ) {
            if (isNewStyle) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = model.imageRes),
                            contentDescription = null,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Sennheiser ${model.displayName}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("$batteryLevel%", color = batteryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = codecName,
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 9.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF1F2633))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(3) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 0) accentColor else Color(0xFF2A2F3B))
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(22.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1E2430)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Smart Control ↗", color = Color(0xFFE2E8F0), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Image(
                            painter = painterResource(id = model.imageRes),
                            contentDescription = null,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(2.dp, batteryColor, CircleShape)
                                .padding(3.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("${model.displayName} · $batteryLevel%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${ancMode.fullLabel} · $codecName", color = Color(0xFF94A3B8), fontSize = 10.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(3) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 0) accentColor else Color(0xFF2A2F3B))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualStyleOptionPill(
    context: Context,
    model: HeadphoneModel,
    batteryLevel: Int,
    mode: BatteryDisplayMode,
    colorTheme: BatteryColorTheme,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val leftBmp = remember(model, batteryLevel, mode, colorTheme) {
        HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
            context = context,
            model = model,
            batteryPercentForRing = if (mode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) batteryLevel else null,
            colorTheme = colorTheme,
            sizePx = 128
        ).asImageBitmap()
    }
    val rightBmp = remember(batteryLevel, mode, colorTheme) {
        when (mode) {
            BatteryDisplayMode.HYPER_OS_BATTERY ->
                HeadphoneIconRenderer.createHyperOsBatteryBitmap(batteryLevel, colorTheme)
            BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT ->
                HeadphoneIconRenderer.createPercentTextBitmap(batteryLevel, colorTheme, 128)
            BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                HeadphoneIconRenderer.createBatteryRingBitmap(batteryLevel, showTextInside = false, colorTheme = colorTheme, sizePx = 128)
            BatteryDisplayMode.INSIDE_RING_ONLY ->
                HeadphoneIconRenderer.createBatteryRingBitmap(batteryLevel, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
        }.asImageBitmap()
    }

    val borderColor = if (selected) accentColor else Color(0x22FFFFFF)
    val bgColor = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(bgColor)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF040507))
                .border(1.dp, Color(0x30FFFFFF), RoundedCornerShape(24.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                bitmap = leftBmp,
                contentDescription = null,
                modifier = Modifier.size(30.dp)
            )
            if (mode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "$batteryLevel%",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF151922))
            )
            Spacer(Modifier.width(16.dp))
            Image(
                bitmap = rightBmp,
                contentDescription = null,
                modifier = if (mode == BatteryDisplayMode.HYPER_OS_BATTERY) {
                    Modifier.width(42.dp).height(26.dp)
                } else {
                    Modifier.size(30.dp)
                }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = mode.shortTitle,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
            if (selected) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ColorThemeCard(
    title: String,
    dotColors: List<Color>,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) accentColor else Color(0x22FFFFFF)
    val bgColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier
            .height(78.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            dotColors.forEach { c ->
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(c)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            textAlign = TextAlign.Center,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 2
        )
    }
}

@Composable
private fun HyperIslandPreview(
    context: Context,
    state: HeadphoneState,
    displayMode: BatteryDisplayMode,
    colorTheme: BatteryColorTheme
) {
    val displayLevel = if (state.batteryLevel in 0..100) state.batteryLevel else 84
    val codecLabel = if (state.isConnected && !state.isTestMode) state.codecName else state.codecName.ifBlank { state.model.defaultPreviewCodec }

    val leftBmp = remember(state.model, displayLevel, displayMode, colorTheme) {
        HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
            context = context,
            model = state.model,
            batteryPercentForRing = if (displayMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) displayLevel else null,
            colorTheme = colorTheme,
            sizePx = 144
        ).asImageBitmap()
    }

    val rightBmp = remember(displayLevel, displayMode, colorTheme) {
        when (displayMode) {
            BatteryDisplayMode.HYPER_OS_BATTERY ->
                HeadphoneIconRenderer.createHyperOsBatteryBitmap(displayLevel, colorTheme)
            BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT ->
                HeadphoneIconRenderer.createPercentTextBitmap(displayLevel, colorTheme, 128)
            BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                HeadphoneIconRenderer.createBatteryRingBitmap(displayLevel, showTextInside = false, colorTheme = colorTheme, sizePx = 128)
            BatteryDisplayMode.INSIDE_RING_ONLY ->
                HeadphoneIconRenderer.createBatteryRingBitmap(displayLevel, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
        }.asImageBitmap()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(36.dp))
            .background(Color(0xFF07080B))
            .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(36.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Image(
                bitmap = leftBmp,
                contentDescription = state.model.displayName,
                modifier = Modifier.size(46.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING) {
                        "$displayLevel% · ${state.model.displayName}"
                    } else {
                        state.model.displayName
                    },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = listOfNotNull(state.ancMode.shortLabel, codecLabel.takeIf { it.isNotBlank() }, "≈ ${state.estimatedHoursLeft} год").joinToString(" · "),
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
            }
            Image(
                bitmap = rightBmp,
                contentDescription = "Заряд $displayLevel%",
                modifier = if (displayMode == BatteryDisplayMode.HYPER_OS_BATTERY) {
                    Modifier.width(56.dp).height(34.dp)
                } else {
                    Modifier.size(44.dp)
                }
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        Spacer(Modifier.width(12.dp))
        ThemedSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String, ok: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
            contentDescription = null,
            tint = if (ok) Color(0xFF34C759) else Color(0xFFFF9F0A),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@SuppressLint("MissingPermission")
private fun loadPairedDevices(context: Context, hasBtPerm: Boolean): List<Pair<String, String>> {
    if (!hasBtPerm) return emptyList()
    return try {
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        btManager.adapter?.bondedDevices
            ?.map { (it.name ?: "Bluetooth Device") to (it.address ?: "") }
            ?.sortedByDescending {
                it.first.contains("ACCENTUM", ignoreCase = true) ||
                    it.first.contains("MOMENTUM", ignoreCase = true) ||
                    it.first.contains("Sennheiser", ignoreCase = true)
            }
            ?: emptyList()
    } catch (_: Throwable) {
        emptyList()
    }
}
@Composable
private fun ThemedBottomNavBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    cardColor: Color
) {
    val navView = LocalView.current
    val uiTheme = LocalAppUiTheme.current
    if (uiTheme == AppUiTheme.MATERIAL_YOU) {
        NavigationBar(containerColor = cardColor) {
            NavigationBarItem(
                selected = selectedTab == AppTab.STATS,
                onClick = { navView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onSelectTab(AppTab.STATS) },
                icon = { Icon(Icons.Rounded.Headphones, contentDescription = null) },
                label = { Text(AppTab.STATS.label) }
            )
            NavigationBarItem(
                selected = selectedTab == AppTab.APPEARANCE,
                onClick = { navView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onSelectTab(AppTab.APPEARANCE) },
                icon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                label = { Text(AppTab.APPEARANCE.label) }
            )
            NavigationBarItem(
                selected = selectedTab == AppTab.SETTINGS,
                onClick = { navView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onSelectTab(AppTab.SETTINGS) },
                icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                label = { Text(AppTab.SETTINGS.label) }
            )
        }
        return
    }

    val activeColor = if (uiTheme == AppUiTheme.SMART_CONTROL) Color(0xFF009CDE) else Color.White
    val inactiveColor = if (uiTheme == AppUiTheme.SMART_CONTROL) Color(0xFF8A8F98) else Color(0xFF6E737D)
    val items = listOf(
        Triple(AppTab.STATS, Icons.Rounded.Headphones, AppTab.STATS.label),
        Triple(AppTab.APPEARANCE, Icons.Rounded.Palette, AppTab.APPEARANCE.label),
        Triple(AppTab.SETTINGS, Icons.Rounded.Settings, AppTab.SETTINGS.label)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF000000))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = Color(0xFF1C1C1E), thickness = 0.6.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (tab, icon, label) ->
                val selected = selectedTab == tab
                val tint = if (selected) activeColor else inactiveColor
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { navView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onSelectTab(tab) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier.size(23.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = label,
                        color = tint,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemedSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val swView = LocalView.current
    val uiTheme = LocalAppUiTheme.current
    if (uiTheme == AppUiTheme.MATERIAL_YOU) {
        Switch(checked = checked, onCheckedChange = { swView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onCheckedChange(it) })
        return
    }

    if (uiTheme == AppUiTheme.SMART_CONTROL) {
        // Sennheiser Smart Control Plus switch: solid #009CDE when ON, outlined dark pill when OFF
        val thumbOffset by animateDpAsState(
            targetValue = if (checked) 25.dp else 4.dp,
            label = "scSwitchThumb"
        )
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(31.dp)
                .clip(CircleShape)
                .background(if (checked) Color(0xFF009CDE) else Color(0xFF141416))
                .then(
                    if (!checked) Modifier.border(1.6.dp, Color(0xFF7D838C), CircleShape) else Modifier
                )
                .clickable { swView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onCheckedChange(!checked) },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(23.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
        return
    }

    // Xiaomi HyperOS switch: 50x29dp, #267AF7 ON / #424244 OFF, 23dp white thumb
    val trackColor = if (checked) Color(0xFF267AF7) else Color(0xFF424244)
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 3.dp,
        label = "hyperSwitchThumb"
    )

    Box(
        modifier = Modifier
            .width(50.dp)
            .height(29.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable { swView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(23.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
private fun ThemedSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>
) {
    val uiTheme = LocalAppUiTheme.current
    if (uiTheme == AppUiTheme.MATERIAL_YOU) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = (valueRange.endInclusive - valueRange.start).roundToInt() - 1
        )
        return
    }

    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
    var widthPx by remember { mutableStateOf(1f) }

    val sliderView = LocalView.current
    fun updateFromX(x: Float) {
        val f = (x / widthPx).coerceIn(0f, 1f)
        val raw = valueRange.start + f * (valueRange.endInclusive - valueRange.start)
        val snapped = raw.roundToInt().toFloat().coerceIn(valueRange.start, valueRange.endInclusive)
        if (snapped != value) {
            sliderView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onValueChange(snapped)
        }
    }

    if (uiTheme == AppUiTheme.SMART_CONTROL) {
        // Sennheiser Smart Control Plus thin-line slider with #009CDE circular thumb
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .onSizeChanged { if (it.width > 0) widthPx = it.width.toFloat() }
                .pointerInput(valueRange) {
                    detectTapGestures { offset -> updateFromX(offset.x) }
                }
                .pointerInput(valueRange) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        updateFromX(change.position.x)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cy = size.height / 2f
                val thumbR = 8.dp.toPx()
                val usableW = (size.width - thumbR * 2f).coerceAtLeast(1f)
                val cx = thumbR + usableW * fraction
                val strokeW = 3.2.dp.toPx()
                drawLine(
                    color = Color(0xFF484D54),
                    start = Offset(thumbR, cy),
                    end = Offset(size.width - thumbR, cy),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF009CDE),
                    start = Offset(thumbR, cy),
                    end = Offset(cx, cy),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = Color(0xFF009CDE),
                    radius = thumbR,
                    center = Offset(cx, cy)
                )
            }
        }
        return
    }

    // Xiaomi HyperOS capsule slider: 29dp height, #4788FE active, #424244 inactive, 23dp white thumb
    val barHeight = 29.dp
    val thumbSize = 23.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(CircleShape)
            .background(Color(0xFF424244))
            .onSizeChanged { if (it.width > 0) widthPx = it.width.toFloat() }
            .pointerInput(valueRange) {
                detectTapGestures { offset -> updateFromX(offset.x) }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateFromX(change.position.x)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val fillFraction = fraction.coerceAtLeast(0.09f)
        Box(
            modifier = Modifier
                .fillMaxWidth(fillFraction)
                .height(barHeight)
                .clip(CircleShape)
                .background(Color(0xFF4788FE)),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(
                modifier = Modifier
                    .padding(end = 3.dp)
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(Color(0xFFF4F7FC))
            )
        }
    }
}

@Composable
private fun ThemedChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val chipView = LocalView.current
    val uiTheme = LocalAppUiTheme.current
    if (uiTheme == AppUiTheme.MATERIAL_YOU) {
        FilterChip(
            selected = selected,
            onClick = { chipView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onClick() },
            leadingIcon = leadingContent,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = modifier
        )
        return
    }

    val shape = if (uiTheme == AppUiTheme.SMART_CONTROL) RoundedCornerShape(10.dp) else RoundedCornerShape(14.dp)
    val bgColor = when {
        selected && uiTheme == AppUiTheme.SMART_CONTROL -> Color(0xFF009CDE)
        selected -> Color(0x28267AF7)
        uiTheme == AppUiTheme.SMART_CONTROL -> Color(0xFF141416)
        else -> Color(0xFF262629)
    }
    val borderColor = when {
        selected && uiTheme == AppUiTheme.SMART_CONTROL -> Color(0xFF009CDE)
        selected -> Color(0xFF267AF7)
        uiTheme == AppUiTheme.SMART_CONTROL -> Color(0xFF3A3F47)
        else -> Color(0x22FFFFFF)
    }
    val textColor = when {
        selected -> Color.White
        uiTheme == AppUiTheme.SMART_CONTROL -> Color(0xFFD6DAE0)
        else -> Color(0xFFB6BCC6)
    }

    Row(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(bgColor)
            .border(width = if (selected) 1.5.dp else 1.dp, color = borderColor, shape = shape)
            .clickable { chipView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); onClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingContent != null) {
            leadingContent()
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatMediaTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

@Composable
private fun SystemMediaPlayerCard(
    context: Context,
    media: MediaPlaybackState
) {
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

    when (LocalAppUiTheme.current) {
        AppUiTheme.HYPER_OS -> HyperOsMediaPlayerCard(context, media, currentPosMs, durationMs, progress)
        AppUiTheme.MATERIAL_YOU -> MaterialYouMediaPlayerCard(context, media, currentPosMs, durationMs, progress)
        AppUiTheme.SMART_CONTROL -> SmartControlMediaPlayerCard(context, media, currentPosMs, durationMs, progress)
    }
}

@Composable
private fun HyperOsMediaPlayerCard(
    context: Context,
    media: MediaPlaybackState,
    currentPosMs: Long,
    durationMs: Long,
    progress: Float
) {
    val mediaView = LocalView.current
    val c1 = remember(media.artworkColors) {
        media.artworkColors.getOrNull(0)?.let { Color(it) } ?: Color(0xFF7B2CBF)
    }
    val c2 = remember(media.artworkColors) {
        media.artworkColors.getOrNull(1)?.let { Color(it) } ?: Color(0xFF267AF7)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "hyperMediaGlow")
    val glowShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowShift"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.36f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )
    val activeAlpha = if (media.isPlaying) pulse else 0.28f

    val titleText = media.title.ifBlank { if (media.isPlaying) "Відтворюється аудіо" else "Медіаплеєр" }
    val artistText = media.artist.ifBlank {
        if (media.hasNotificationAccess) (if (media.isPlaying) "Системне відтворення" else "На паузі")
        else "Керування активним плеєром"
    }

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF050507))
    ) {
        // Bottom-edge ambient color wash matching Xiaomi HyperOS player
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val x1 = w * (0.22f + 0.50f * glowShift)
            val x2 = w * (0.82f - 0.50f * glowShift)
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.42f to Color.Transparent,
                        0.78f to c1.copy(alpha = activeAlpha * 0.55f),
                        1.0f to c1.copy(alpha = activeAlpha * 0.95f)
                    )
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(c2.copy(alpha = activeAlpha * 0.65f), Color.Transparent),
                    center = Offset(x1, h * 1.04f),
                    radius = w * 0.60f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(c1.copy(alpha = activeAlpha * 0.50f), Color.Transparent),
                    center = Offset(x2, h * 1.02f),
                    radius = w * 0.55f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E1F24)),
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
                            tint = Color(0xFF8EA8FF),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = artistText,
                        color = Color(0xFF9EA3AE),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { HyperIslandNotifier.openSmartControl(context) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cast,
                        contentDescription = "Аудіопристрій",
                        tint = Color(0xFFB4B9C4),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Centered large HyperOS transport controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { mediaView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); MediaPlaybackController.skipPrevious(context) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Попередній трек",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(Modifier.width(28.dp))
                IconButton(
                    onClick = { mediaView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); MediaPlaybackController.togglePlayPause(context) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (media.isPlaying) "Пауза" else "Відтворити",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.width(28.dp))
                IconButton(
                    onClick = { mediaView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); MediaPlaybackController.skipNext(context) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Наступний трек",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Time + glowing white progress bar + duration
            var barWidthPx by remember { mutableStateOf(1f) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (durationMs > 0L) formatMediaTime(currentPosMs) else "--:--",
                    color = Color(0xFF9297A3),
                    fontSize = 11.sp
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(18.dp)
                        .onSizeChanged { if (it.width > 0) barWidthPx = it.width.toFloat() }
                        .pointerInput(durationMs) {
                            detectTapGestures { offset ->
                                if (durationMs > 0L) {
                                    val f = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                    MediaPlaybackController.seekTo(context, (durationMs * f).toLong())
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cy = size.height / 2f
                        val h = 4.5.dp.toPx()
                        drawLine(
                            color = Color(0x38FFFFFF),
                            start = Offset(0f, cy),
                            end = Offset(size.width, cy),
                            strokeWidth = h,
                            cap = StrokeCap.Round
                        )
                        val fillEnd = (size.width * progress).coerceAtLeast(if (progress > 0f) h else 0f)
                        if (fillEnd > 0f) {
                            // Crisp filled bar fading subtly toward bright white at the playhead
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color(0xFFB4BCC6), Color(0xFFF6F8FC)),
                                    startX = 0f,
                                    endX = fillEnd.coerceAtLeast(1f)
                                ),
                                start = Offset(0f, cy),
                                end = Offset(fillEnd, cy),
                                strokeWidth = h,
                                cap = StrokeCap.Round
                            )
                            // Localized soft white glow ONLY at the current playhead tip
                            val glowR = 11.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.75f),
                                        Color.White.copy(alpha = 0.22f),
                                        Color.Transparent
                                    ),
                                    center = Offset(fillEnd, cy),
                                    radius = glowR
                                ),
                                radius = glowR,
                                center = Offset(fillEnd, cy)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = h * 0.62f,
                                center = Offset(fillEnd, cy)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (durationMs > 0L) formatMediaTime(durationMs) else "--:--",
                    color = Color(0xFF9297A3),
                    fontSize = 11.sp
                )
            }

            if (!media.hasNotificationAccess) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Надати доступ до сповіщень для назви треку й обкладинки →",
                    color = Color(0xFF4788FE),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        MediaPlaybackController.openNotificationAccessSettings(context)
                    }
                )
            }
        }
    }
}

@Composable
private fun MaterialYouMediaPlayerCard(
    context: Context,
    media: MediaPlaybackState,
    currentPosMs: Long,
    durationMs: Long,
    progress: Float
) {
    val mediaView = LocalView.current
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val surfaceTint = MaterialTheme.colorScheme.primaryContainer

    val infiniteTransition = rememberInfiniteTransition(label = "m3Wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val titleText = media.title.ifBlank { if (media.isPlaying) "Відтворюється аудіо" else "Медіаплеєр" }
    val artistText = media.artist.ifBlank {
        if (media.hasNotificationAccess) (if (media.isPlaying) "Системне відтворення" else "На паузі")
        else "Керування активним плеєром"
    }

    val cardShape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(surfaceTint)
    ) {
        if (media.artwork != null) {
            Image(
                bitmap = media.artwork.asImageBitmap(),
                contentDescription = titleText,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x88151A2E),
                                Color(0xAA101426),
                                Color(0xCC0D1020)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.28f),
                                Color(0xFF1A1F33)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Top row: badge + output pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = onAccent,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0x55000000))
                        .clickable { HyperIslandNotifier.openSmartControl(context) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cast,
                        contentDescription = "Аудіопристрій",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Middle row: Title/Artist + M3 rounded-square Play/Pause pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = artistText,
                        color = Color(0xFFD6DCE8),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(12.dp))

                val playShape = if (media.isPlaying) RoundedCornerShape(16.dp) else CircleShape
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(46.dp)
                        .clip(playShape)
                        .background(accent)
                        .clickable { mediaView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); MediaPlaybackController.togglePlayPause(context) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (media.isPlaying) "Пауза" else "Відтворити",
                        tint = onAccent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Bottom row: Prev | Squiggly M3 progress bar | Next
            var barWidthPx by remember { mutableStateOf(1f) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { mediaView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); MediaPlaybackController.skipPrevious(context) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Попередній трек",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(22.dp)
                        .onSizeChanged { if (it.width > 0) barWidthPx = it.width.toFloat() }
                        .pointerInput(durationMs) {
                            detectTapGestures { offset ->
                                if (durationMs > 0L) {
                                    val f = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                    MediaPlaybackController.seekTo(context, (durationMs * f).toLong())
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cy = size.height / 2f
                        val thumbX = (size.width * progress).coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())
                        val amp = if (media.isPlaying) 3.2.dp.toPx() else 0f
                        val wavelength = 24.dp.toPx()

                        // Played squiggly path
                        val path = Path()
                        val steps = 48
                        val endX = if (durationMs > 0L) thumbX else size.width * 0.35f
                        for (i in 0..steps) {
                            val x = endX * i / steps
                            val y = cy + amp * sin((x / wavelength) * 2f * PI.toFloat() - wavePhase)
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = Color.White,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Remaining straight track
                        val trackStart = (endX + 6.dp.toPx()).coerceAtMost(size.width)
                        if (trackStart < size.width) {
                            drawLine(
                                color = Color(0x55FFFFFF),
                                start = Offset(trackStart, cy),
                                end = Offset(size.width, cy),
                                strokeWidth = 2.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Vertical pill thumb
                        drawLine(
                            color = Color.White,
                            start = Offset(endX, cy - 7.dp.toPx()),
                            end = Offset(endX, cy + 7.dp.toPx()),
                            strokeWidth = 3.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                IconButton(
                    onClick = { mediaView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); MediaPlaybackController.skipNext(context) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Наступний трек",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (!media.hasNotificationAccess) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Надати доступ до сповіщень для назви треку й обкладинки →",
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        MediaPlaybackController.openNotificationAccessSettings(context)
                    }
                )
            }
        }
    }
}

@Composable
private fun SmartControlMediaPlayerCard(
    context: Context,
    media: MediaPlaybackState,
    currentPosMs: Long,
    durationMs: Long,
    progress: Float
) {
    val mediaView = LocalView.current
    val accent = Color(0xFF009CDE)
    val titleText = media.title.ifBlank { if (media.isPlaying) "Відтворюється аудіо" else "Медіаплеєр" }
    val artistText = media.artist.ifBlank {
        if (media.hasNotificationAccess) (if (media.isPlaying) "Системне відтворення" else "На паузі")
        else "Керування активним плеєром"
    }

    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF141416))
            .border(1.dp, Color(0xFF262A32), shape)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1E222A)),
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
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = artistText,
                    color = Color(0xFF9A9CA3),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { mediaView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); MediaPlaybackController.skipPrevious(context) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Попередній трек",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent)
                        .clickable { mediaView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); MediaPlaybackController.togglePlayPause(context) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (media.isPlaying) "Пауза" else "Відтворити",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = { mediaView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); MediaPlaybackController.skipNext(context) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Наступний трек",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (durationMs > 0L) {
            Spacer(Modifier.height(10.dp))
            var barWidthPx by remember { mutableStateOf(1f) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .onSizeChanged { if (it.width > 0) barWidthPx = it.width.toFloat() }
                    .pointerInput(durationMs) {
                        detectTapGestures { offset ->
                            val f = (offset.x / barWidthPx).coerceIn(0f, 1f)
                            MediaPlaybackController.seekTo(context, (durationMs * f).toLong())
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cy = size.height / 2f
                    val r = 4.5.dp.toPx()
                    val cx = r + (size.width - r * 2f) * progress
                    drawLine(Color(0xFF3E424A), Offset(r, cy), Offset(size.width - r, cy), 2.2.dp.toPx(), StrokeCap.Round)
                    drawLine(accent, Offset(r, cy), Offset(cx, cy), 2.2.dp.toPx(), StrokeCap.Round)
                    drawCircle(accent, r, Offset(cx, cy))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatMediaTime(currentPosMs), color = Color(0xFF8A8F98), fontSize = 10.sp)
                Text(formatMediaTime(durationMs), color = Color(0xFF8A8F98), fontSize = 10.sp)
            }
        }

        if (!media.hasNotificationAccess) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Надати доступ до сповіщень для назви треку й обкладинки →",
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable {
                    MediaPlaybackController.openNotificationAccessSettings(context)
                }
            )
        }
    }
}
