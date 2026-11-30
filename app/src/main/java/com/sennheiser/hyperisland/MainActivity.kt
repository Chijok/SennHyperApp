package com.sennheiser.hyperisland

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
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
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sennheiser.hyperisland.bluetooth.HeadphoneMonitorService
import com.sennheiser.hyperisland.island.HeadphoneIconRenderer
import com.sennheiser.hyperisland.island.HyperIslandNotifier
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.BatteryColorTheme
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.ChangelogRepository
import com.sennheiser.hyperisland.model.HeadphoneModel
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.model.HeadphoneStateStore
import com.sennheiser.hyperisland.model.ReleaseKind
import com.sennheiser.hyperisland.prefs.AppPreferences
import kotlin.math.roundToInt

private enum class AppTab(val label: String) {
    STATS("Статистика"),
    SETTINGS("Налаштування"),
    CHANGELOG("Оновлення")
}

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
            var colorTheme by remember { mutableStateOf(prefs.batteryColorTheme) }
            var customRgb by remember { mutableIntStateOf(prefs.customAccentRgb) }

            val accentInt = remember(colorTheme, customRgb) {
                HeadphoneIconRenderer.resolveAccentColor(context, colorTheme, customRgb)
            }
            val accentComposeColor = Color(accentInt)
            val onAccentColor = if (HeadphoneIconRenderer.isColorBright(accentInt)) Color(0xFF0B0D12) else Color.WHITE

            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = accentComposeColor,
                    onPrimary = onAccentColor,
                    background = Color(0xFF0B0D12),
                    surface = Color(0xFF151922)
                )
            ) {
                SennHyperAppRoot(
                    colorTheme = colorTheme,
                    customRgb = customRgb,
                    accentColor = accentComposeColor,
                    onColorThemeChange = {
                        colorTheme = it
                        prefs.batteryColorTheme = it
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    onCustomRgbChange = {
                        customRgb = it
                        prefs.customAccentRgb = it
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    onRequestPermissions = { requestRuntimePermissions() }
                )
            }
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

@Composable
private fun SennHyperAppRoot(
    colorTheme: BatteryColorTheme,
    customRgb: Int,
    accentColor: Color,
    onColorThemeChange: (BatteryColorTheme) -> Unit,
    onCustomRgbChange: (Int) -> Unit,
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
    var selectedModelPref by remember { mutableStateOf(prefs.manualModelPref) }

    val previewModel = remember(selectedModelPref, state.deviceName) {
        HeadphoneModel.fromPref(selectedModelPref) ?: state.model
    }
    val previewLevel = if (state.batteryLevel in 0..100) state.batteryLevel else 84

    Scaffold(
        containerColor = Color(0xFF0B0D12),
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF11151E)) {
                NavigationBarItem(
                    selected = selectedTab == AppTab.STATS,
                    onClick = { selectedTab = AppTab.STATS },
                    icon = { Icon(Icons.Rounded.Headphones, contentDescription = null) },
                    label = { Text(AppTab.STATS.label) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.SETTINGS,
                    onClick = { selectedTab = AppTab.SETTINGS },
                    icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                    label = { Text(AppTab.SETTINGS.label) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.CHANGELOG,
                    onClick = { selectedTab = AppTab.CHANGELOG },
                    icon = { Icon(Icons.Rounded.History, contentDescription = null) },
                    label = { Text(AppTab.CHANGELOG.label) }
                )
            }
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
            // App Header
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
                        color = Color.White
                    )
                    Text(
                        text = selectedTab.label,
                        fontSize = 12.sp,
                        color = accentColor
                    )
                }
                Text(
                    text = "v1.6.0",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
            }

            when (selectedTab) {
                AppTab.STATS -> StatsTabContent(
                    context = context,
                    state = state.copy(model = previewModel),
                    displayMode = batteryDisplayMode,
                    colorTheme = colorTheme,
                    customRgb = customRgb,
                    accentColor = accentColor,
                    autoHideSeconds = autoHideSeconds.roundToInt(),
                    onRequestPermissions = onRequestPermissions
                )

                AppTab.SETTINGS -> SettingsTabContent(
                    context = context,
                    previewModel = previewModel,
                    previewLevel = previewLevel,
                    ancMode = state.ancMode,
                    codecName = state.codecName.ifBlank { "aptX Adaptive" },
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
                    colorTheme = colorTheme,
                    customRgb = customRgb,
                    accentColor = accentColor,
                    onColorThemeChange = onColorThemeChange,
                    onCustomRgbChange = onCustomRgbChange,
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
                    }
                )

                AppTab.CHANGELOG -> ChangelogTabContent(accentColor = accentColor)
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
    customRgb: Int,
    accentColor: Color,
    autoHideSeconds: Int,
    onRequestPermissions: () -> Unit
) {
    val hyperOsVersion = remember { HyperIslandNotifier.getHyperOsVersion() ?: "Не визначено" }
    val hasFocusPerm = remember { HyperIslandNotifier.hasFocusNotificationPermission(context) }
    val hasOverlayPerm = Settings.canDrawOverlays(context)
    val hasBtPerm = ContextCompat.checkSelfPermission(
        context, Manifest.permission.BLUETOOTH_CONNECT
    ) == PackageManager.PERMISSION_GRANTED
    val ignoringBatteryOpt = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
        .isIgnoringBatteryOptimizations(context.packageName)

    HyperIslandPreview(
        context = context,
        state = state,
        displayMode = displayMode,
        colorTheme = colorTheme,
        customRgb = customRgb
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = { HeadphoneMonitorService.triggerTestIsland(context, 84) },
            modifier = Modifier
                .weight(1f)
                .height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Тест (${autoHideSeconds}с)", fontWeight = FontWeight.SemiBold)
        }

        OutlinedButton(
            onClick = { HeadphoneMonitorService.dismissTestIsland(context) },
            modifier = Modifier.height(50.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Приховати")
        }
    }

    // Live Telemetry Card
    SectionCard(title = "Стан підключення") {
        StatRow("Статус", if (state.isConnected) (if (state.isTestMode) "Тестовий режим" else "Підключено") else "Відключено")
        StatRow("Модель", state.model.displayName)
        StatRow("Заряд", if (state.batteryLevel in 0..100) "${state.batteryLevel}% (≈ ${state.estimatedHoursLeft} год)" else "—")
        StatRow("Кодек", state.codecName.ifBlank { "—" })
        StatRow("Джерело заряду", state.source.label)
    }

    // ANC Control Card
    SectionCard(title = "Керування ANC") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AncMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.ancMode == mode,
                    onClick = { HeadphoneMonitorService.notifyAncModeChanged(context, mode) },
                    label = { Text(mode.shortLabel) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (state.lastAncStatus.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = state.lastAncStatus,
                color = Color(0xFF94A3B8),
                fontSize = 12.sp
            )
        }
    }

    // HyperOS Diagnostics & Permissions
    SectionCard(title = "Діагностика Xiaomi HyperOS") {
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsTabContent(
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
    customRgb: Int,
    accentColor: Color,
    onColorThemeChange: (BatteryColorTheme) -> Unit,
    onCustomRgbChange: (Int) -> Unit,
    selectedModelPref: String,
    onModelPrefChange: (String) -> Unit,
    nativeIslandEnabled: Boolean,
    onNativeIslandChange: (Boolean) -> Unit,
    overlayEnabled: Boolean,
    onOverlayChange: (Boolean) -> Unit,
    autoHideSeconds: Float,
    onAutoHideChange: (Float) -> Unit,
    pinnedMac: String,
    onPinnedMacChange: (String) -> Unit
) {
    val hasBtPerm = ContextCompat.checkSelfPermission(
        context, Manifest.permission.BLUETOOTH_CONNECT
    ) == PackageManager.PERMISSION_GRANTED
    val pairedDevices = remember(hasBtPerm) { loadPairedDevices(context, hasBtPerm) }
    val materialYouColor = remember { Color(HeadphoneIconRenderer.getMaterialYouAccent(context)) }

    // 1. Visual Island Pill Styles
    SectionCard(title = "Стиль згорнутого острівця") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BatteryDisplayMode.entries.forEach { mode ->
                VisualStyleOptionPill(
                    context = context,
                    model = previewModel,
                    batteryLevel = previewLevel,
                    mode = mode,
                    colorTheme = colorTheme,
                    customRgb = customRgb,
                    accentColor = accentColor,
                    selected = displayMode == mode,
                    onClick = { onDisplayModeChange(mode) }
                )
            }
        }
    }

    // 2. Visual Expanded Card Style Picker (New vs Old)
    SectionCard(title = "Дизайн розгорнутої картки") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExpandedCardStyleVisual(
                context = context,
                title = "Новий стиль (RemoteViews)",
                subtitle = "Фото, кодек, ANC та Smart Control",
                isNewStyle = true,
                model = previewModel,
                batteryLevel = previewLevel,
                codecName = codecName,
                ancMode = ancMode,
                colorTheme = colorTheme,
                customRgb = customRgb,
                accentColor = accentColor,
                selected = customExpandedEnabled,
                onClick = { onCustomExpandedChange(true) }
            )
            ExpandedCardStyleVisual(
                context = context,
                title = "Старий стиль (HyperOS Шаблон)",
                subtitle = "Компактна системна картка + кнопки ANC",
                isNewStyle = false,
                model = previewModel,
                batteryLevel = previewLevel,
                codecName = codecName,
                ancMode = ancMode,
                colorTheme = colorTheme,
                customRgb = customRgb,
                accentColor = accentColor,
                selected = !customExpandedEnabled,
                onClick = { onCustomExpandedChange(false) }
            )
        }
    }

    // 3. Exact Color Settings (Dynamic, Smart Control, Material You, Custom RGB)
    SectionCard(title = "Колір індикатора та акценту") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ColorThemeCard(
                    title = "HyperOS",
                    dotColors = listOf(Color(0xFFF2F4F8), Color(0xFF6E7482)),
                    selected = colorTheme == BatteryColorTheme.HYPER_OS,
                    accentColor = accentColor,
                    onClick = { onColorThemeChange(BatteryColorTheme.HYPER_OS) },
                    modifier = Modifier.weight(1f)
                )
                ColorThemeCard(
                    title = "Material You",
                    dotColors = listOf(materialYouColor),
                    selected = colorTheme == BatteryColorTheme.MATERIAL_YOU,
                    accentColor = accentColor,
                    onClick = { onColorThemeChange(BatteryColorTheme.MATERIAL_YOU) },
                    modifier = Modifier.weight(1f)
                )
            }
            ColorThemeCard(
                title = "Свій RGB",
                dotColors = listOf(Color(customRgb)),
                selected = colorTheme == BatteryColorTheme.CUSTOM_RGB,
                accentColor = accentColor,
                onClick = { onColorThemeChange(BatteryColorTheme.CUSTOM_RGB) },
                modifier = Modifier.fillMaxWidth()
            )

            if (colorTheme == BatteryColorTheme.CUSTOM_RGB) {
                Spacer(Modifier.height(4.dp))
                RgbColorPickerPanel(
                    currentRgb = customRgb,
                    onRgbChanged = onCustomRgbChange
                )
            }
        }
    }

    // 4. Model & Bluetooth Device Binding
    SectionCard(title = "Модель та Bluetooth-пристрій") {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedModelPref == "auto",
                onClick = { onModelPrefChange("auto") },
                label = { Text("Авто") }
            )
            HeadphoneModel.entries.forEach { model ->
                FilterChip(
                    selected = selectedModelPref == model.prefValue,
                    onClick = { onModelPrefChange(model.prefValue) },
                    leadingIcon = {
                        Image(
                            painter = painterResource(id = model.imageRes),
                            contentDescription = model.displayName,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                        )
                    },
                    label = { Text(model.displayName) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Прив'язка до спареного пристрою:", color = Color(0xFF94A3B8), fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        FilterChip(
            selected = pinnedMac.isEmpty(),
            onClick = { onPinnedMacChange("") },
            label = { Text("Авто (усі Sennheiser)") }
        )
        pairedDevices.forEach { (name, mac) ->
            Spacer(Modifier.height(4.dp))
            FilterChip(
                selected = pinnedMac.equals(mac, ignoreCase = true),
                onClick = { onPinnedMacChange(mac) },
                label = { Text("$name ($mac)") }
            )
        }
    }

    // 5. Modes & Timer
    SectionCard(title = "Поведінка та таймер") {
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
            color = Color(0xFFCBD5E1),
            fontSize = 13.sp
        )
        Slider(
            value = autoHideSeconds,
            onValueChange = onAutoHideChange,
            valueRange = 3f..20f,
            steps = 16
        )
    }
}

@Composable
private fun RgbColorPickerPanel(
    currentRgb: Int,
    onRgbChanged: (Int) -> Unit
) {
    val r = AndroidColor.red(currentRgb)
    val g = AndroidColor.green(currentRgb)
    val b = AndroidColor.blue(currentRgb)
    val hexText = HeadphoneIconRenderer.toHexColor(currentRgb)

    val presets = listOf(
        0xFF009CDE.toInt(),
        0xFF34C759.toInt(),
        0xFF8B5CF6.toInt(),
        0xFFEC4899.toInt(),
        0xFFFF6B35.toInt(),
        0xFFF59E0B.toInt(),
        0xFF06B6D4.toInt(),
        0xFFFFFFFF.toInt()
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0B0D12))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(currentRgb))
                        .border(1.dp, Color(0x55FFFFFF), CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = hexText,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "RGB($r, $g, $b)",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp
            )
        }

        // Quick preset swatches
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            presets.forEach { preset ->
                val isCurrent = (preset and 0xFFFFFF) == (currentRgb and 0xFFFFFF)
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(preset))
                        .border(if (isCurrent) 2.dp else 1.dp, if (isCurrent) Color.White else Color(0x33FFFFFF), CircleShape)
                        .clickable { onRgbChanged(preset) }
                )
            }
        }

        RgbChannelSlider("R", r, Color(0xFFFF453A)) { newR ->
            onRgbChanged(AndroidColor.rgb(newR, g, b))
        }
        RgbChannelSlider("G", g, Color(0xFF32D74B)) { newG ->
            onRgbChanged(AndroidColor.rgb(r, newG, b))
        }
        RgbChannelSlider("B", b, Color(0xFF0A84FF)) { newB ->
            onRgbChanged(AndroidColor.rgb(r, g, newB))
        }
    }
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Int,
    trackColor: Color,
    onValueChange: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = trackColor, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.width(18.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = trackColor,
                activeTrackColor = trackColor
            )
        )
        Text("$value", color = Color(0xFFCBD5E1), fontSize = 12.sp, modifier = Modifier.width(30.dp))
    }
}

@Composable
private fun ExpandedCardStyleVisual(
    context: Context,
    title: String,
    subtitle: String,
    isNewStyle: Boolean,
    model: HeadphoneModel,
    batteryLevel: Int,
    codecName: String,
    ancMode: AncMode,
    colorTheme: BatteryColorTheme,
    customRgb: Int,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) accentColor else Color(0x22FFFFFF)
    val bgColor = if (selected) Color(0xFF101929) else Color(0xFF0B0D12)
    val batteryColor = Color(HeadphoneIconRenderer.batteryColor(context, batteryLevel, colorTheme, customRgb))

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
                Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Color(0xFF94A3B8), fontSize = 11.sp)
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
            }
        }

        // Miniature visual mockup of the expanded Hyper Island card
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
private fun ChangelogTabContent(accentColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Правило версій: 2-га цифра — нові фічі, 3-тя цифра — баг-фікси.",
            color = Color(0xFF94A3B8),
            fontSize = 12.sp
        )
        ChangelogRepository.entries.forEach { entry ->
            val badgeBg = when (entry.kind) {
                ReleaseKind.FEATURE -> accentColor.copy(alpha = 0.22f)
                ReleaseKind.FIX -> Color(0x3334C759)
                ReleaseKind.RELEASE -> Color(0x338B5CF6)
            }
            val badgeText = when (entry.kind) {
                ReleaseKind.FEATURE -> accentColor
                ReleaseKind.FIX -> Color(0xFF34C759)
                ReleaseKind.RELEASE -> Color(0xFFA78BFA)
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF151922))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.version, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = entry.kind.badge,
                            color = badgeText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(badgeBg)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    entry.items.forEach { bullet ->
                        Text("• $bullet", color = Color(0xFFCBD5E1), fontSize = 13.sp)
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
    customRgb: Int,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val leftBmp = remember(model, batteryLevel, mode, colorTheme, customRgb) {
        HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
            context = context,
            model = model,
            batteryPercentForRing = if (mode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) batteryLevel else null,
            colorTheme = colorTheme,
            customRgb = customRgb,
            sizePx = 128
        ).asImageBitmap()
    }
    val rightBmp = remember(batteryLevel, mode, colorTheme, customRgb) {
        when (mode) {
            BatteryDisplayMode.HYPER_OS_BATTERY ->
                HeadphoneIconRenderer.createHyperOsBatteryBitmap(context, batteryLevel, colorTheme, customRgb)
            BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT ->
                HeadphoneIconRenderer.createPercentTextBitmap(context, batteryLevel, colorTheme, customRgb, 128)
            BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                HeadphoneIconRenderer.createBatteryRingBitmap(context, batteryLevel, showTextInside = false, colorTheme = colorTheme, customRgb = customRgb, sizePx = 128)
            BatteryDisplayMode.INSIDE_RING_ONLY ->
                HeadphoneIconRenderer.createBatteryRingBitmap(context, batteryLevel, showTextInside = true, colorTheme = colorTheme, customRgb = customRgb, sizePx = 128)
        }.asImageBitmap()
    }

    val borderColor = if (selected) accentColor else Color(0x22FFFFFF)
    val bgColor = if (selected) Color(0xFF101929) else Color(0xFF0B0D12)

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
                color = if (selected) Color.White else Color(0xFF94A3B8),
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
    val bgColor = if (selected) Color(0xFF101929) else Color(0xFF0B0D12)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            dotColors.forEach { c ->
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(c)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            color = if (selected) Color.White else Color(0xFF94A3B8),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun HyperIslandPreview(
    context: Context,
    state: HeadphoneState,
    displayMode: BatteryDisplayMode,
    colorTheme: BatteryColorTheme,
    customRgb: Int
) {
    val displayLevel = if (state.batteryLevel in 0..100) state.batteryLevel else 84
    val codecLabel = state.codecName.ifBlank { "aptX Adaptive" }

    val leftBmp = remember(state.model, displayLevel, displayMode, colorTheme, customRgb) {
        HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
            context = context,
            model = state.model,
            batteryPercentForRing = if (displayMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) displayLevel else null,
            colorTheme = colorTheme,
            customRgb = customRgb,
            sizePx = 144
        ).asImageBitmap()
    }

    val rightBmp = remember(displayLevel, displayMode, colorTheme, customRgb) {
        when (displayMode) {
            BatteryDisplayMode.HYPER_OS_BATTERY ->
                HeadphoneIconRenderer.createHyperOsBatteryBitmap(context, displayLevel, colorTheme, customRgb)
            BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT ->
                HeadphoneIconRenderer.createPercentTextBitmap(context, displayLevel, colorTheme, customRgb, 128)
            BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                HeadphoneIconRenderer.createBatteryRingBitmap(context, displayLevel, showTextInside = false, colorTheme = colorTheme, customRgb = customRgb, sizePx = 128)
            BatteryDisplayMode.INSIDE_RING_ONLY ->
                HeadphoneIconRenderer.createBatteryRingBitmap(context, displayLevel, showTextInside = true, colorTheme = colorTheme, customRgb = customRgb, sizePx = 128)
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
                    text = "${state.ancMode.shortLabel} · $codecLabel · ≈ ${state.estimatedHoursLeft} год",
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
        colors = CardDefaults.cardColors(containerColor = Color(0xFF151922))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = Color.White,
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
        Text(label, color = Color(0xFF94A3B8), fontSize = 13.sp)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Color(0xFF94A3B8), fontSize = 12.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
        Text(label, color = Color(0xFFCBD5E1), fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
