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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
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
import com.sennheiser.hyperisland.model.BatteryColorTheme
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.HeadphoneModel
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.model.HeadphoneStateStore
import com.sennheiser.hyperisland.prefs.AppPreferences
import kotlin.math.roundToInt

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
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF1D8CFF),
                    background = Color(0xFF0B0D12),
                    surface = Color(0xFF151922)
                )
            ) {
                AccentumIslandScreen(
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentumIslandScreen(onRequestPermissions: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { AppPreferences(context) }
    val state by HeadphoneStateStore.state.collectAsState()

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

    val hyperOsVersion = remember { HyperIslandNotifier.getHyperOsVersion() ?: "Не визначено" }
    val hasFocusPerm = remember { HyperIslandNotifier.hasFocusNotificationPermission(context) }
    val hasOverlayPerm = Settings.canDrawOverlays(context)
    val hasBtPerm = ContextCompat.checkSelfPermission(
        context, Manifest.permission.BLUETOOTH_CONNECT
    ) == PackageManager.PERMISSION_GRANTED
    val ignoringBatteryOpt = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
        .isIgnoringBatteryOptimizations(context.packageName)

    val pairedDevices = remember(hasBtPerm) { loadPairedDevices(context, hasBtPerm) }

    Scaffold(containerColor = Color(0xFF0B0D12)) { innerPadding ->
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
                Text(
                    text = "SennHyperApp",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "v1.4.0",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
            }

            // Live Hyper Island Preview
            HyperIslandPreview(
                context = context,
                state = state.copy(model = previewModel),
                displayMode = batteryDisplayMode,
                colorTheme = batteryColorTheme
            )

            // Test + Dismiss Row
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
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D8CFF))
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Тест (${autoHideSeconds.roundToInt()}с)", fontWeight = FontWeight.SemiBold)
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

            // Visual Island Style Picker (4 live mini-pills including HyperOS Battery!)
            SectionCard(title = "Стиль відображення на острові") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BatteryDisplayMode.entries.forEach { mode ->
                        VisualStyleOptionPill(
                            context = context,
                            model = previewModel,
                            batteryLevel = previewLevel,
                            mode = mode,
                            colorTheme = batteryColorTheme,
                            selected = batteryDisplayMode == mode,
                            onClick = {
                                batteryDisplayMode = mode
                                prefs.batteryDisplayMode = mode
                                HeadphoneMonitorService.refreshIsland(context)
                            }
                        )
                    }
                }
            }

            // Battery Color Theme Toggle
            SectionCard(title = "Колір індикатора заряду") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ColorThemeCard(
                        title = "Динамічний",
                        dotColors = listOf(Color(0xFF34C759), Color(0xFFFF9F0A), Color(0xFFFF3B30)),
                        selected = batteryColorTheme == BatteryColorTheme.DYNAMIC,
                        onClick = {
                            batteryColorTheme = BatteryColorTheme.DYNAMIC
                            prefs.batteryColorTheme = BatteryColorTheme.DYNAMIC
                            HeadphoneMonitorService.refreshIsland(context)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ColorThemeCard(
                        title = "Smart Control",
                        dotColors = listOf(Color(0xFF1D8CFF)),
                        selected = batteryColorTheme == BatteryColorTheme.SENNHEISER_BLUE,
                        onClick = {
                            batteryColorTheme = BatteryColorTheme.SENNHEISER_BLUE
                            prefs.batteryColorTheme = BatteryColorTheme.SENNHEISER_BLUE
                            HeadphoneMonitorService.refreshIsland(context)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Model Assets Selector with thumbnails
            SectionCard(title = "Модель навушників") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedModelPref == "auto",
                        onClick = {
                            selectedModelPref = "auto"
                            prefs.manualModelPref = "auto"
                            HeadphoneMonitorService.refreshIsland(context)
                        },
                        label = { Text("Авто") }
                    )
                    HeadphoneModel.entries.forEach { model ->
                        FilterChip(
                            selected = selectedModelPref == model.prefValue,
                            onClick = {
                                selectedModelPref = model.prefValue
                                prefs.manualModelPref = model.prefValue
                                HeadphoneMonitorService.refreshIsland(context)
                            },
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

            // ANC Quick Control Card
            SectionCard(title = "Режим шумозаглушення (ANC)") {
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

            // Display Modes & Auto-Hide Timer
            SectionCard(title = "Режими та таймер") {
                ToggleRow(
                    title = "Нативний Xiaomi Hyper Island",
                    subtitle = "Системні сповіщення miui.focus.param (HyperOS 2/3)",
                    checked = nativeIslandEnabled,
                    onCheckedChange = {
                        nativeIslandEnabled = it
                        prefs.enableNativeHyperIsland = it
                    }
                )
                Spacer(Modifier.height(12.dp))
                ToggleRow(
                    title = "Новий дизайн розгорнутої картки",
                    subtitle = "Велике фото, кодек, 3 кнопки ANC та перехід у Smart Control",
                    checked = customExpandedEnabled,
                    onCheckedChange = {
                        customExpandedEnabled = it
                        prefs.enableCustomExpandedCard = it
                        HeadphoneMonitorService.refreshIsland(context)
                    }
                )
                Spacer(Modifier.height(12.dp))
                ToggleRow(
                    title = "Overlay-острівець (резерв)",
                    subtitle = "Додаткова капсула поверх камери, якщо системний острів вимкнено",
                    checked = overlayEnabled,
                    onCheckedChange = {
                        overlayEnabled = it
                        prefs.enableOverlayFallback = it
                    }
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Автоприховування Hyper Island: ${autoHideSeconds.roundToInt()} сек",
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.sp
                )
                Slider(
                    value = autoHideSeconds,
                    onValueChange = {
                        autoHideSeconds = it
                        prefs.islandAutoHideSeconds = it.roundToInt()
                    },
                    valueRange = 3f..20f,
                    steps = 16
                )
            }

            // Paired Device Binding
            SectionCard(title = "Цільові навушники Bluetooth") {
                FilterChip(
                    selected = pinnedMac.isEmpty(),
                    onClick = {
                        pinnedMac = ""
                        prefs.targetDeviceMac = ""
                    },
                    label = { Text("Авто (усі Sennheiser)") }
                )
                pairedDevices.forEach { (name, mac) ->
                    Spacer(Modifier.height(6.dp))
                    FilterChip(
                        selected = pinnedMac.equals(mac, ignoreCase = true),
                        onClick = {
                            pinnedMac = mac
                            prefs.targetDeviceMac = mac
                        },
                        label = { Text("$name ($mac)") }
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
    }
}

@Composable
private fun VisualStyleOptionPill(
    context: Context,
    model: HeadphoneModel,
    batteryLevel: Int,
    mode: BatteryDisplayMode,
    colorTheme: BatteryColorTheme,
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

    val borderColor = if (selected) Color(0xFF1D8CFF) else Color(0x22FFFFFF)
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
                    tint = Color(0xFF1D8CFF),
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) Color(0xFF1D8CFF) else Color(0x22FFFFFF)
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
