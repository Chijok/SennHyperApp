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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import com.sennheiser.hyperisland.model.ChangelogRepository
import com.sennheiser.hyperisland.model.HeadphoneModel
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.model.HeadphoneStateStore
import com.sennheiser.hyperisland.model.ReleaseKind
import com.sennheiser.hyperisland.prefs.AppPreferences
import kotlin.math.roundToInt

private const val GITHUB_REPO_URL = "https://github.com/Chijok/SennHyperApp/"

private enum class AppTab(val label: String) {
    STATS("Статистика"),
    APPEARANCE("Оформлення"),
    SETTINGS("Налаштування")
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
            var appUiTheme by remember { mutableStateOf(prefs.appUiTheme) }

            val scheme = remember(appUiTheme) { buildAppColorScheme(context, appUiTheme) }

            MaterialTheme(colorScheme = scheme) {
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
            primary = Color(0xFF007BE5),
            onPrimary = Color.White,
            background = Color(0xFF000000),
            surface = Color(0xFF1C1C1E),
            surfaceVariant = Color(0xFF262629),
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
            NavigationBar(containerColor = cardColor) {
                NavigationBarItem(
                    selected = selectedTab == AppTab.STATS,
                    onClick = { selectedTab = AppTab.STATS },
                    icon = { Icon(Icons.Rounded.Headphones, contentDescription = null) },
                    label = { Text(AppTab.STATS.label) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.APPEARANCE,
                    onClick = { selectedTab = AppTab.APPEARANCE },
                    icon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                    label = { Text(AppTab.APPEARANCE.label) }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.SETTINGS,
                    onClick = { selectedTab = AppTab.SETTINGS },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                    label = { Text(AppTab.SETTINGS.label) }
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
                Text(
                    text = "v1.7.0",
                    fontSize = 12.sp,
                    color = subtleText
                )
            }

            when (selectedTab) {
                AppTab.STATS -> StatsTabContent(
                    context = context,
                    state = state.copy(model = previewModel),
                    displayMode = batteryDisplayMode,
                    colorTheme = batteryColorTheme,
                    autoHideSeconds = autoHideSeconds.roundToInt()
                )

                AppTab.APPEARANCE -> AppearanceTabContent(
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
                    colorTheme = batteryColorTheme,
                    onColorThemeChange = {
                        batteryColorTheme = it
                        prefs.batteryColorTheme = it
                        HeadphoneMonitorService.refreshIsland(context)
                    },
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
                    }
                )

                AppTab.SETTINGS -> SettingsTabContent(
                    context = context,
                    appUiTheme = appUiTheme,
                    onAppUiThemeChange = onAppUiThemeChange,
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
    autoHideSeconds: Int
) {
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
            onClick = { HeadphoneMonitorService.triggerTestIsland(context, 84) },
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
            onClick = { HeadphoneMonitorService.dismissTestIsland(context) },
            modifier = Modifier.height(50.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Приховати")
        }
    }

    SectionCard(title = "Стан підключення") {
        StatRow("Статус", if (state.isConnected) (if (state.isTestMode) "Тестовий режим" else "Підключено") else "Відключено")
        StatRow("Модель", state.model.displayName)
        StatRow("Заряд", if (state.batteryLevel in 0..100) "${state.batteryLevel}% (≈ ${state.estimatedHoursLeft} год)" else "—")
        StatRow("Кодек", state.codecName.ifBlank { "—" })
        StatRow("Джерело заряду", state.source.label)
    }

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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    onColorThemeChange: (BatteryColorTheme) -> Unit,
    selectedModelPref: String,
    onModelPrefChange: (String) -> Unit,
    nativeIslandEnabled: Boolean,
    onNativeIslandChange: (Boolean) -> Unit,
    overlayEnabled: Boolean,
    onOverlayChange: (Boolean) -> Unit,
    autoHideSeconds: Float,
    onAutoHideChange: (Float) -> Unit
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

    SectionCard(title = "Модель навушників") {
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
    }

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
        Slider(
            value = autoHideSeconds,
            onValueChange = onAutoHideChange,
            valueRange = 3f..20f,
            steps = 16
        )
    }
}

@Composable
private fun SettingsTabContent(
    context: Context,
    appUiTheme: AppUiTheme,
    onAppUiThemeChange: (AppUiTheme) -> Unit,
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
    var showChangelog by remember { mutableStateOf(false) }

    // 1. App UI Theme Selector (HyperOS / Smart Control / Material You)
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

    // 2. Permissions & HyperOS Diagnostics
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

    // 3. Bluetooth & Target Device
    SectionCard(title = "Bluetooth і пристрій") {
        Text(
            text = "Оберіть конкретну пару навушників або залиште автоматичне розпізнавання Sennheiser:",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(8.dp))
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

    // 4. About, GitHub Repository & Changelog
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

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { showChangelog = !showChangelog }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Історія оновлень (фічі / фікси)", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Версія v1.7.0", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            Icon(
                imageVector = if (showChangelog) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (showChangelog) {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(entry.version, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = entry.kind.badge,
                                color = badgeText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeBg)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        entry.items.forEach { bullet ->
                            Text("• $bullet", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
            }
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
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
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
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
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
    val codecLabel = state.codecName.ifBlank { "aptX Adaptive" }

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
