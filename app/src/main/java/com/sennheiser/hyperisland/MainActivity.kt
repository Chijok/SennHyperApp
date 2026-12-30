package com.sennheiser.hyperisland

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.widget.Toast
import android.graphics.drawable.Icon as AndroidIcon
import android.content.pm.PackageManager
import android.net.Uri
import android.graphics.BlurMaskFilter
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.VibratorManager
import android.view.View
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalView
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.widthIn
import kotlinx.coroutines.CoroutineStart
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuOpen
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
import android.view.WindowManager
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sennheiser.hyperisland.bluetooth.HeadphoneMonitorService
import com.sennheiser.hyperisland.design.DesignAssets
import com.sennheiser.hyperisland.design.DesignSystem
import com.sennheiser.hyperisland.design.OneUiKit
import com.sennheiser.hyperisland.oneui9.OneUi
import com.sennheiser.hyperisland.oneui9.OneUiCardGroup
import com.sennheiser.hyperisland.oneui9.OneUiChip
import com.sennheiser.hyperisland.oneui9.OneUiDimens
import com.sennheiser.hyperisland.oneui9.OneUiFloatingBottomBar
import com.sennheiser.hyperisland.oneui9.OneUiNavItem
import com.sennheiser.hyperisland.oneui9.OneUiSectionLabel
import com.sennheiser.hyperisland.oneui9.OneUiTheme
import com.sennheiser.hyperisland.design.SystemUiDetector
import com.sennheiser.hyperisland.design.SystemUiInfo
import com.sennheiser.hyperisland.design.SystemVendor
import com.sennheiser.hyperisland.island.HeadphoneIconRenderer
import com.sennheiser.hyperisland.island.HyperIslandNotifier
import com.sennheiser.hyperisland.island.LiveUpdatesCompat
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.AppUiTheme
import com.sennheiser.hyperisland.model.BatteryColorTheme
import com.sennheiser.hyperisland.model.AodDisplayStyle
import com.sennheiser.hyperisland.model.LiveCardStyle
import com.sennheiser.hyperisland.model.TwsIslandLayoutMode
import com.sennheiser.hyperisland.model.BatteryDisplayMode
import com.sennheiser.hyperisland.model.BatterySource
import com.sennheiser.hyperisland.model.HeadphoneBrand
import com.sennheiser.hyperisland.model.HeadphoneModel
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.model.HeadphoneStateStore
import com.sennheiser.hyperisland.model.SennheiserNoiseMode
import com.sennheiser.hyperisland.model.SennheiserAntiWindMode
import com.sennheiser.hyperisland.model.SennheiserAudioPromptMode
import com.sennheiser.hyperisland.model.SennheiserSoundMode
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.sennheiser.hyperisland.prefs.CustomEqPreset
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import kotlin.math.abs
import kotlin.math.exp
import com.sennheiser.hyperisland.prefs.AppPreferences
import com.sennheiser.hyperisland.prefs.FloatingBarPosition
import com.sennheiser.hyperisland.qs.HeadphoneQuickTileService
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.unit.Dp
import com.sennheiser.hyperisland.media.AudioOutputSwitcherDialog
import com.sennheiser.hyperisland.media.MediaCustomAction
import com.sennheiser.hyperisland.media.MediaPlaybackController
import com.sennheiser.hyperisland.media.MediaPlaybackState
import kotlin.math.roundToInt
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import com.sennheiser.hyperisland.R
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity

private const val GITHUB_REPO_URL = "https://github.com/Chijok/SennHyperApp/"
private const val DEV_CHIJOK_URL = "https://github.com/Chijok"
private const val DEV_COLLALAOO_URL = "https://github.com/Collalaoo"
private const val KEEP_ANDROID_OPEN_URL = "https://keepandroidopen.org/uk/"

private enum class AppTab(@StringRes val labelRes: Int) {
    STATS(R.string.tab_stats),
    APPEARANCE(R.string.tab_appearance),
    SETTINGS(R.string.tab_settings)
}

private val LocalAppUiTheme = staticCompositionLocalOf { AppUiTheme.HYPER_OS }

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        HeadphoneMonitorService.startService(this)
    }

    private fun updateOrientationLock() {
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val isLargeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.maximumWindowMetrics.bounds
            (minOf(bounds.width(), bounds.height()) / density) >= 600f
        } else {
            resources.configuration.smallestScreenWidthDp >= 600
        }
        val desiredOrientation = if (isLargeDisplay) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        if (requestedOrientation != desiredOrientation) {
            requestedOrientation = desiredOrientation
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateOrientationLock()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        updateOrientationLock()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }

        requestRuntimePermissions()
        HeadphoneMonitorService.startService(this)

        setContent {
            val context = LocalContext.current
            val prefs = remember { AppPreferences(context) }
            val systemInfo = remember { SystemUiDetector.detect() }
            var appUiTheme by remember { mutableStateOf(prefs.appUiTheme) }
            var selectedTab by remember { mutableStateOf(AppTab.STATS) }
            val effectiveTheme = remember(appUiTheme, systemInfo) {
                DesignSystem.resolveTheme(appUiTheme, systemInfo)
            }

            val scheme = remember(effectiveTheme) {
                buildAppColorScheme(context, effectiveTheme)
            }

            val rootContent: @Composable () -> Unit = {
                CompositionLocalProvider(LocalAppUiTheme provides effectiveTheme) {
                    SennHyperAppRoot(
                    appUiTheme = appUiTheme,
                    effectiveTheme = effectiveTheme,
                    systemInfo = systemInfo,
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    onAppUiThemeChange = {
                        appUiTheme = it
                        prefs.appUiTheme = it
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    onRequestPermissions = { requestRuntimePermissions() }
                    )
                }
            }
            if (effectiveTheme == AppUiTheme.ONE_UI) {
                OneUiTheme(darkTheme = true) { rootContent() }
            } else {
                MaterialTheme(colorScheme = scheme) { rootContent() }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        MediaPlaybackController.refresh(this)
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
    if (theme == AppUiTheme.MATERIAL_YOU) {
        val dyn = dynamicDarkColorScheme(context)
        val tintedBg = lerp(Color(0xFF06090B), dyn.primaryContainer, 0.30f)
        val tintedTile = lerp(Color(0xFF0E1316), dyn.primaryContainer, 0.46f)
        val tintedHigh = lerp(Color(0xFF151C20), dyn.primaryContainer, 0.60f)
        return dyn.copy(
            background = tintedBg,
            surface = tintedTile,
            surfaceVariant = tintedHigh,
            secondaryContainer = dyn.primaryContainer,
            onSecondaryContainer = dyn.onPrimaryContainer
        )
    }
    val tokens = DesignSystem.forTheme(theme, context)
    return darkColorScheme(
        primary = Color(tokens.accent),
        onPrimary = Color(tokens.onAccent),
        background = Color(tokens.background),
        surface = Color(tokens.surface),
        surfaceVariant = Color(tokens.surfaceVariant),
        onBackground = Color(tokens.onBackground),
        onSurface = Color(tokens.onSurface),
        onSurfaceVariant = Color(tokens.onSurfaceVariant)
    )
}

@Composable
private fun SennHyperAppRoot(
    appUiTheme: AppUiTheme,
    effectiveTheme: AppUiTheme,
    systemInfo: SystemUiInfo,
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onAppUiThemeChange: (AppUiTheme) -> Unit,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { AppPreferences(context) }
    val state by HeadphoneStateStore.state.collectAsState()
    var nativeIslandEnabled by remember { mutableStateOf(prefs.enableNativeHyperIsland) }
    var customExpandedEnabled by remember { mutableStateOf(prefs.enableCustomExpandedCard) }
    var liveCardStyle by remember { mutableStateOf(prefs.liveCardStyle) }
    var overlayEnabled by remember { mutableStateOf(prefs.enableOverlayFallback) }
    var testModeEnabled by remember { mutableStateOf(prefs.enableTestMode) }
    var testModeModelPref by remember { mutableStateOf(prefs.testModeModelPref) }
    val realHeadphonesConnected = state.isConnected && !state.isTestMode
    LaunchedEffect(realHeadphonesConnected) {
        if (realHeadphonesConnected && (testModeEnabled || prefs.enableTestMode)) {
            testModeEnabled = false
            prefs.enableTestMode = false
        }
    }
    var hyperOsFloatingBarEnabled by remember { mutableStateOf(prefs.enableHyperOsFloatingBar) }
    var expressiveFloatingBarEnabled by remember { mutableStateOf(prefs.enableExpressiveFloatingBar) }
    var oneUiFloatingBarEnabled by remember { mutableStateOf(prefs.enableOneUiFloatingBar) }
    var floatingBarPosition by remember { mutableStateOf(prefs.floatingBarPosition) }
    var liveUpdatesEnabled by remember { mutableStateOf(prefs.enableLiveUpdates) }
    var nowBarEnabled by remember { mutableStateOf(prefs.enableNowBar) }
    var liveAlertsEnabled by remember { mutableStateOf(prefs.enableLiveAlerts) }
    var customOutputMenuEnabled by remember { mutableStateOf(prefs.enableCustomOutputMenu) }
    var lowBatteryAlertsEnabled by remember { mutableStateOf(prefs.enableLowBatteryAlerts) }
    var lowBatteryStepMode by remember { mutableStateOf(prefs.lowBatteryStepMode) }
    var lowBatteryThresholds5 by remember { mutableStateOf(prefs.lowBatteryThresholds5) }
    var lowBatteryThresholds10 by remember { mutableStateOf(prefs.lowBatteryThresholds10) }
    var showLowBatteryDialog by remember { mutableStateOf(false) }
    var showAudioOutputDialog by remember { mutableStateOf(false) }
    val rootMediaState by MediaPlaybackController.state.collectAsState()
    val rootView = LocalView.current
    var autoHideSeconds by remember { mutableFloatStateOf(prefs.islandAutoHideSeconds.toFloat()) }
    var pinnedMac by remember { mutableStateOf(prefs.targetDeviceMac) }
    var batteryDisplayMode by remember { mutableStateOf(prefs.batteryDisplayMode) }
    var batteryColorTheme by remember { mutableStateOf(prefs.batteryColorTheme) }
    var aodDisplayStyle by remember { mutableStateOf(prefs.aodDisplayStyle) }
    var twsIslandLayoutMode by remember { mutableStateOf(prefs.twsIslandLayoutMode) }
    var enableGenericHeadphones by remember { mutableStateOf(prefs.enableGenericHeadphones) }
    var bluetoothDenylist by remember { mutableStateOf(prefs.bluetoothDenylist) }
    var selectedModelPref by remember { mutableStateOf(prefs.manualModelPref) }
    var statsBlockOrder by remember { mutableStateOf(prefs.statsBlockOrder) }
    var isEditingStatsOrder by remember { mutableStateOf(false) }

    val previewModel = remember(selectedModelPref, state.deviceName, testModeEnabled, testModeModelPref, realHeadphonesConnected) {
        when {
            !realHeadphonesConnected && testModeEnabled -> HeadphoneModel.fromPref(testModeModelPref) ?: HeadphoneModel.ACCENTUM_PLUS
            else -> HeadphoneModel.fromPref(selectedModelPref) ?: state.model
        }
    }
    val previewLevel = if (state.batteryLevel in 0..100) state.batteryLevel else 84
    val accentColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surface
    val subtleText = MaterialTheme.colorScheme.onSurfaceVariant
    val config = LocalConfiguration.current
    val isWideScreen = config.screenWidthDp >= 600
    val isTallPortrait = config.screenHeightDp > config.screenWidthDp * 1.15f
    val supportsSideNav = isWideScreen && !isTallPortrait
    val oneUi = effectiveTheme == AppUiTheme.ONE_UI
    val oneUiFloating = oneUi && (!supportsSideNav || oneUiFloatingBarEnabled)
    val hyperOs4Floating = effectiveTheme == AppUiTheme.HYPER_OS && hyperOsFloatingBarEnabled
    val expressiveFloating = effectiveTheme == AppUiTheme.MATERIAL_YOU && expressiveFloatingBarEnabled
    val useFloatingBottomBar = oneUiFloating || hyperOs4Floating || expressiveFloating
    val pagerState = rememberPagerState(initialPage = selectedTab.ordinal) { AppTab.entries.size }
    val pagerScope = rememberCoroutineScope()
    val pagePosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
        .coerceIn(0f, (AppTab.entries.size - 1).toFloat())
    val activeTab = AppTab.entries[pagerState.targetPage.coerceIn(0, AppTab.entries.lastIndex)]

    LaunchedEffect(pagerState.settledPage) {
        val settled = AppTab.entries[pagerState.settledPage.coerceIn(0, AppTab.entries.lastIndex)]
        if (settled != selectedTab) {
            onSelectTab(settled)
        }
    }

    var scrubJob by remember { mutableStateOf<Job?>(null) }
    val scrubToPosition: (Float) -> Unit = { pos ->
        val clamped = pos.coerceIn(0f, AppTab.entries.lastIndex.toFloat())
        val nearestPage = clamped.roundToInt().coerceIn(0, AppTab.entries.lastIndex)
        val fraction = (clamped - nearestPage).coerceIn(-0.5f, 0.5f)
        scrubJob?.cancel()
        scrubJob = pagerScope.launch {
            pagerState.scrollToPage(nearestPage, fraction)
        }
    }
    val navigateToTab: (AppTab) -> Unit = { target ->
        scrubJob?.cancel()
        onSelectTab(target)
        pagerScope.launch {
            pagerState.animateScrollToPage(
                page = target.ordinal,
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val statsScrollState = rememberScrollState()
    val appearanceScrollState = rememberScrollState()
    val settingsScrollState = rememberScrollState()

    // Pull-down to expand top headphone showcase in Stats tab (Smart Control style)
    val statsHeroExpandAnim = remember { Animatable(0f) }
    val heroDragRangePx = with(LocalDensity.current) { 210.dp.toPx() }
    val statsPullNestedScroll = remember(statsScrollState, heroDragRangePx, pagerScope) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && statsHeroExpandAnim.value > 0f) {
                    val current = statsHeroExpandAnim.value
                    val next = (current + available.y / heroDragRangePx).coerceIn(0f, 1f)
                    val consumedY = (next - current) * heroDragRangePx
                    pagerScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        statsHeroExpandAnim.snapTo(next)
                    }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && statsScrollState.value == 0) {
                    val current = statsHeroExpandAnim.value
                    if (current < 1f) {
                        val next = (current + (available.y * 0.85f) / heroDragRangePx).coerceIn(0f, 1f)
                        pagerScope.launch(start = CoroutineStart.UNDISPATCHED) {
                            statsHeroExpandAnim.snapTo(next)
                        }
                        return Offset(0f, available.y)
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val cur = statsHeroExpandAnim.value
                if (cur > 0.001f && cur < 0.999f) {
                    val target = when {
                        available.y > 420f -> 1f
                        available.y < -420f -> 0f
                        cur >= 0.35f -> 1f
                        else -> 0f
                    }
                    pagerScope.launch {
                        statsHeroExpandAnim.animateTo(
                            targetValue = target,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = 420f
                            )
                        )
                    }
                    return available
                }
                return Velocity.Zero
            }
        }
    }
    var diagnosticsScrollY by remember { mutableIntStateOf(0) }
    var highlightNotifPermsToken by remember { mutableIntStateOf(0) }
    var highlightNotifPerms by remember { mutableStateOf(false) }

    LaunchedEffect(highlightNotifPermsToken) {
        if (highlightNotifPermsToken > 0) {
            highlightNotifPerms = true
            delay(260)
            val targetY = (diagnosticsScrollY - 40).coerceAtLeast(0)
            settingsScrollState.animateScrollTo(targetY)
            delay(3600)
            highlightNotifPerms = false
        }
    }

    val openNotifPermissionGuide: () -> Unit = {
        navigateToTab(AppTab.SETTINGS)
        highlightNotifPermsToken += 1
    }

    val rootNavBottomDp = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val useVerticalFloatingBar = supportsSideNav && useFloatingBottomBar && floatingBarPosition != FloatingBarPosition.BOTTOM
    val useDockedSideRail = supportsSideNav && !useFloatingBottomBar
    val useSideRail = useDockedSideRail || useVerticalFloatingBar
    val sideRailOnRight = useSideRail && floatingBarPosition == FloatingBarPosition.RIGHT
    val showBottomFloatingBar = useFloatingBottomBar && !useVerticalFloatingBar
    Scaffold(
        containerColor = bgColor,
        contentWindowInsets = if (showBottomFloatingBar || useSideRail) WindowInsets.statusBars else ScaffoldDefaults.contentWindowInsets,
        bottomBar = {
            if (!showBottomFloatingBar && !useSideRail) {
                ThemedBottomNavBar(
                    selectedTab = activeTab,
                    onSelectTab = navigateToTab,
                    cardColor = cardColor,
                    isHyperOs4 = false,
                    isExpressiveFloating = false,
                    isOneUiFloating = false,
                    pagePosition = pagePosition
                )
            }
        }
    ) { innerPadding ->
        var sideRailExpanded by remember { mutableStateOf(false) }
        LaunchedEffect(activeTab, useSideRail) {
            sideRailExpanded = false
        }
        val activeScrollState = when (activeTab) {
            AppTab.STATS -> statsScrollState
            AppTab.APPEARANCE -> appearanceScrollState
            AppTab.SETTINGS -> settingsScrollState
        }
        val disableHeaderCollapse = isWideScreen && activeTab == AppTab.STATS
        val collapseRangePx = with(LocalDensity.current) { 56.dp.toPx() }
        val collapseFraction by remember(activeScrollState, disableHeaderCollapse) {
            derivedStateOf {
                if (disableHeaderCollapse) 0f
                else (activeScrollState.value / collapseRangePx).coerceIn(0f, 1f)
            }
        }
        val headerHeight = lerp(66.dp, 44.dp, collapseFraction)
        val expandedAlpha = (1f - collapseFraction * 1.45f).coerceIn(0f, 1f)
        val collapsedAlpha = ((collapseFraction - 0.35f) / 0.65f).coerceIn(0f, 1f)
        val hPad = if (oneUi) OneUiDimens.PageMargin else 20.dp
        val railWidthInset = 78.dp
        val railStartInsetDp = if (useSideRail && !sideRailOnRight) railWidthInset else 0.dp
        val railEndInsetDp = if (useSideRail && sideRailOnRight) railWidthInset else 0.dp

        Box(Modifier.fillMaxSize().padding(innerPadding)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = AppTab.entries.size,
            key = { AppTab.entries[it].name }
        ) { page ->
        val tab = AppTab.entries[page]
        val tabScrollState = when (tab) {
            AppTab.STATS -> statsScrollState
            AppTab.APPEARANCE -> appearanceScrollState
            AppTab.SETTINGS -> settingsScrollState
        }
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val effectiveGridWidth = (maxWidth - railStartInsetDp - railEndInsetDp).coerceAtLeast(320.dp)
            val pageMaxHeight = (maxHeight - headerHeight - 6.dp).coerceAtLeast(320.dp)
            val layoutColumns = when {
                effectiveGridWidth >= 960.dp -> 3
                effectiveGridWidth >= 520.dp -> 2
                else -> 1
            }
            val isWideStats = tab == AppTab.STATS && layoutColumns >= 2
            val horizPad = if (layoutColumns >= 2) 20.dp else if (oneUi) OneUiDimens.PageMargin else 20.dp
            val bottomPad = when {
                useSideRail -> 20.dp + rootNavBottomDp
                showBottomFloatingBar -> 96.dp + rootNavBottomDp
                else -> 16.dp
            }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (tab == AppTab.STATS && !isWideStats) Modifier.nestedScroll(statsPullNestedScroll) else Modifier)
                .then(if (!isWideStats) Modifier.verticalScroll(tabScrollState) else Modifier)
                .padding(
                    start = horizPad + railStartInsetDp,
                    end = horizPad + railEndInsetDp,
                    top = headerHeight + 6.dp,
                    bottom = if (isWideStats) 0.dp else bottomPad
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            when (tab) {
                AppTab.STATS -> {
                    val effectiveStatsState = when {
                        state.isConnected && !state.isTestMode -> state.copy(model = previewModel)
                        testModeEnabled -> state.copy(
                            isConnected = true,
                            isTestMode = true,
                            deviceName = previewModel.displayName,
                            deviceAddress = "00:1B:66:XX:XX:XX",
                            model = previewModel,
                            batteryLevel = if (previewModel.isTws) 82 else previewLevel,
                            leftBattery = if (previewModel.isTws) 88 else -1,
                            rightBattery = if (previewModel.isTws) 82 else -1,
                            caseBattery = if (previewModel.isTws) 64 else -1,
                            codecName = previewModel.defaultPreviewCodec,
                            source = BatterySource.SIMULATED,
                            lastUpdatedMs = System.currentTimeMillis()
                        )
                        else -> {
                            val lastRealModel = prefs.resolveLastConnectedModel()
                            state.copy(
                                isConnected = false,
                                isTestMode = false,
                                deviceName = prefs.lastConnectedDeviceName,
                                model = lastRealModel,
                                batteryLevel = -1,
                                codecName = "",
                                codecStatusNote = "",
                                source = BatterySource.UNKNOWN
                            )
                        }
                    }
                    StatsTabContent(
                    context = context,
                    state = effectiveStatsState,
                    displayMode = batteryDisplayMode,
                    colorTheme = batteryColorTheme,
                    autoHideSeconds = autoHideSeconds.roundToInt(),
                    heroExpandFractionProvider = { statsHeroExpandAnim.value },
                    onToggleHeroExpand = {
                        val target = if (statsHeroExpandAnim.value >= 0.5f) 0f else 1f
                        pagerScope.launch {
                            statsHeroExpandAnim.animateTo(
                                targetValue = target,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = 420f
                                )
                            )
                        }
                    },
                    blockOrder = statsBlockOrder,
                    isEditingOrder = isEditingStatsOrder,
                    onToggleEditOrder = { isEditingStatsOrder = !isEditingStatsOrder },
                    onMoveBlock = { fromIndex, toIndex ->
                        if (fromIndex != toIndex && fromIndex in statsBlockOrder.indices && toIndex in statsBlockOrder.indices) {
                            val updated = statsBlockOrder.toMutableList().apply {
                                val item = removeAt(fromIndex)
                                add(toIndex, item)
                            }
                            statsBlockOrder = updated
                            prefs.statsBlockOrder = updated
                        }
                    },
                    onOpenNotifPermissionGuide = openNotifPermissionGuide,
                    onOpenOutputSwitcher = {
                        if (customOutputMenuEnabled) {
                            showAudioOutputDialog = true
                        } else {
                            MediaPlaybackController.openAudioOutputSwitcher(context)
                        }
                    },
                    layoutColumns = layoutColumns,
                    availableHeight = pageMaxHeight,
                    rightScrollState = tabScrollState,
                    bottomContentPad = bottomPad
                )
                }

                AppTab.APPEARANCE -> {
                    val previewPlatform = when {
                        nativeIslandEnabled -> LivePreviewPlatform.HYPER_ISLAND
                        nowBarEnabled -> LivePreviewPlatform.SAMSUNG_NOW_BAR
                        liveAlertsEnabled -> LivePreviewPlatform.OPLUS_LIVE_ALERTS
                        liveUpdatesEnabled -> LivePreviewPlatform.PIXEL_LIVE_UPDATES
                        else -> LivePreviewPlatform.HYPER_ISLAND
                    }
                    AppearanceTabContent(
                    context = context,
                    previewModel = previewModel,
                    previewPlatform = previewPlatform,
                    previewLevel = previewLevel,
                    ancMode = state.ancMode,
                    codecName = state.effectiveCodecLabel.ifBlank { previewModel.defaultPreviewCodec },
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
                    liveCardStyle = liveCardStyle,
                    onLiveCardStyleChange = {
                        liveCardStyle = it
                        prefs.liveCardStyle = it
                        if (it == LiveCardStyle.EXPANDED || it == LiveCardStyle.COMPACT) {
                            customExpandedEnabled = it == LiveCardStyle.EXPANDED
                        }
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    colorTheme = batteryColorTheme,
                    onColorThemeChange = {
                        batteryColorTheme = it
                        prefs.batteryColorTheme = it
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    aodDisplayStyle = aodDisplayStyle,
                    onAodDisplayStyleChange = {
                        aodDisplayStyle = it
                        prefs.aodDisplayStyle = it
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    twsIslandLayoutMode = twsIslandLayoutMode,
                    onTwsIslandLayoutModeChange = {
                        twsIslandLayoutMode = it
                        prefs.twsIslandLayoutMode = it
                        if (it == TwsIslandLayoutMode.SPLIT_BUDS && batteryDisplayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING) {
                            batteryDisplayMode = BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT
                            prefs.batteryDisplayMode = BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT
                        }
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    layoutColumns = layoutColumns
                )
                }

                AppTab.SETTINGS -> SettingsTabContent(
                    context = context,
                    appUiTheme = appUiTheme,
                    effectiveTheme = effectiveTheme,
                    systemInfo = systemInfo,
                    onAppUiThemeChange = onAppUiThemeChange,
                    hyperOsFloatingBarEnabled = hyperOsFloatingBarEnabled,
                    onHyperOsFloatingBarChange = {
                        hyperOsFloatingBarEnabled = it
                        prefs.enableHyperOsFloatingBar = it
                    },
                    expressiveFloatingBarEnabled = expressiveFloatingBarEnabled,
                    onExpressiveFloatingBarChange = {
                        expressiveFloatingBarEnabled = it
                        prefs.enableExpressiveFloatingBar = it
                    },
                    oneUiFloatingBarEnabled = oneUiFloatingBarEnabled,
                    onOneUiFloatingBarChange = {
                        oneUiFloatingBarEnabled = it
                        prefs.enableOneUiFloatingBar = it
                    },
                    floatingBarPosition = floatingBarPosition,
                    onFloatingBarPositionChange = {
                        floatingBarPosition = it
                        prefs.floatingBarPosition = it
                    },
                    selectedModelPref = selectedModelPref,
                    onModelPrefChange = {
                        selectedModelPref = it
                        prefs.manualModelPref = it
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    nativeIslandEnabled = nativeIslandEnabled,
                    onNativeIslandChange = { enabled ->
                        nativeIslandEnabled = enabled
                        if (enabled) {
                            liveUpdatesEnabled = false
                            nowBarEnabled = false
                            liveAlertsEnabled = false
                        }
                        prefs.enableNativeHyperIsland = enabled
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    overlayEnabled = overlayEnabled,
                    onOverlayChange = {
                        overlayEnabled = it
                        prefs.enableOverlayFallback = it
                    },
                    liveUpdatesEnabled = liveUpdatesEnabled,
                    onLiveUpdatesChange = { enabled ->
                        liveUpdatesEnabled = enabled
                        if (enabled) {
                            nativeIslandEnabled = false
                            nowBarEnabled = false
                            liveAlertsEnabled = false
                        }
                        prefs.enableLiveUpdates = enabled
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    nowBarEnabled = nowBarEnabled,
                    onNowBarChange = { enabled ->
                        nowBarEnabled = enabled
                        if (enabled) {
                            nativeIslandEnabled = false
                            liveUpdatesEnabled = false
                            liveAlertsEnabled = false
                        }
                        prefs.enableNowBar = enabled
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    liveAlertsEnabled = liveAlertsEnabled,
                    onLiveAlertsChange = { enabled ->
                        liveAlertsEnabled = enabled
                        if (enabled) {
                            nativeIslandEnabled = false
                            liveUpdatesEnabled = false
                            nowBarEnabled = false
                        }
                        prefs.enableLiveAlerts = enabled
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    testModeEnabled = testModeEnabled && !realHeadphonesConnected,
                    testModeToggleEnabled = !realHeadphonesConnected,
                    onTestModeChange = { enabled ->
                        if (!realHeadphonesConnected) {
                            testModeEnabled = enabled
                            prefs.enableTestMode = enabled
                            if (!enabled && state.isTestMode) {
                                HeadphoneMonitorService.dismissTestIsland(context)
                            } else {
                                HeadphoneMonitorService.refreshIsland(context)
                            }
                        }
                    },
                    testModeModelPref = testModeModelPref,
                    onTestModeModelChange = { prefVal ->
                        testModeModelPref = prefVal
                        prefs.testModeModelPref = prefVal
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    customOutputMenuEnabled = customOutputMenuEnabled,
                    onCustomOutputMenuChange = {
                        customOutputMenuEnabled = it
                        prefs.enableCustomOutputMenu = it
                    },
                    lowBatteryAlertsEnabled = lowBatteryAlertsEnabled,
                    lowBatterySummary = run {
                        val effStep = when (lowBatteryStepMode) {
                            AppPreferences.STEP_MODE_5 -> 5
                            AppPreferences.STEP_MODE_10 -> 10
                            else -> if (previewModel.lowBatteryStep10Default) 10 else 5
                        }
                        val activeVals = if (effStep == 10) lowBatteryThresholds10 else lowBatteryThresholds5
                        val valsText = activeVals.joinToString(", ") { "$it%" }
                        when (lowBatteryStepMode) {
                            AppPreferences.STEP_MODE_5 -> stringResource(R.string.low_batt_step_5_fmt, valsText)
                            AppPreferences.STEP_MODE_10 -> stringResource(R.string.low_batt_step_10_fmt, valsText)
                            else -> stringResource(R.string.low_batt_step_auto_fmt, effStep, valsText)
                        }
                    },
                    onLowBatteryAlertsChange = {
                        lowBatteryAlertsEnabled = it
                        prefs.enableLowBatteryAlerts = it
                    },
                    onOpenLowBatteryConfig = {
                        showLowBatteryDialog = true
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
                    enableGenericHeadphones = enableGenericHeadphones,
                    onEnableGenericHeadphonesChange = {
                        enableGenericHeadphones = it
                        prefs.enableGenericHeadphones = it
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    bluetoothDenylist = bluetoothDenylist,
                    onToggleDeviceDenied = { mac ->
                        prefs.toggleDeviceDenied(mac)
                        bluetoothDenylist = prefs.bluetoothDenylist
                        HeadphoneMonitorService.refreshIsland(context)
                    },
                    onRequestPermissions = onRequestPermissions,
                    highlightNotifPerms = highlightNotifPerms,
                    onDiagnosticsPositioned = { diagnosticsScrollY = it },
                    layoutColumns = layoutColumns,
                    supportsSideNav = supportsSideNav
                )
            }
        }
        }
        }

        // Translucent collapsing top header so content softly scrolls underneath
        val headerBgAlpha = (0.96f - collapseFraction * 0.22f).coerceIn(0.72f, 0.96f)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(10f)
                .fillMaxWidth()
                .height(headerHeight)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            bgColor.copy(alpha = headerBgAlpha),
                            bgColor.copy(alpha = headerBgAlpha * 0.88f)
                        )
                    )
                )
        ) {
            if (expandedAlpha > 0.01f) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = hPad + railStartInsetDp, end = hPad + railEndInsetDp)
                        .alpha(expandedAlpha)
                ) {
                    Text(
                        text = "SennHyperApp",
                        style = if (oneUi) OneUi.type.hero.copy(fontSize = 26.sp, lineHeight = 32.sp)
                        else androidx.compose.ui.text.TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(activeTab.labelRes),
                        style = if (oneUi) OneUi.type.caption else androidx.compose.ui.text.TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
                        color = accentColor,
                        maxLines = 1
                    )
                }
            }
            if (collapsedAlpha > 0.01f) {
                Text(
                    text = stringResource(activeTab.labelRes),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(start = hPad + railStartInsetDp, end = hPad + railEndInsetDp)
                        .alpha(collapsedAlpha)
                )
            }
            if (collapseFraction > 0.05f) {
                HorizontalDivider(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .alpha(collapseFraction * 0.14f),
                    color = MaterialTheme.colorScheme.onBackground,
                    thickness = 0.6.dp
                )
            }
        }

        // Translucent expandable Side Rail OR Vertical Floating Bar (Left / Right on wide screens)
        if (useSideRail) {
            if (sideRailExpanded) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(22f)
                        .background(Color.Black.copy(alpha = 0.34f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { sideRailExpanded = false }
                )
            }
            Box(
                modifier = Modifier
                    .align(if (sideRailOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .zIndex(25f)
                    .fillMaxHeight()
            ) {
                ThemedSideNavRail(
                    selectedTab = activeTab,
                    onSelectTab = { tab ->
                        sideRailExpanded = false
                        navigateToTab(tab)
                    },
                    bgColor = bgColor,
                    cardColor = cardColor,
                    pagePosition = pagePosition,
                    onScrubPosition = scrubToPosition,
                    expanded = sideRailExpanded,
                    onToggleExpand = { sideRailExpanded = !sideRailExpanded },
                    isFloatingBarMode = useVerticalFloatingBar,
                    onRightSide = sideRailOnRight
                )
            }
        }

        if (showBottomFloatingBar) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(20f)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                bgColor.copy(alpha = 0.56f),
                                bgColor.copy(alpha = 0.84f)
                            )
                        )
                    )
            ) {
                ThemedBottomNavBar(
                    selectedTab = activeTab,
                    onSelectTab = navigateToTab,
                    cardColor = cardColor,
                    isHyperOs4 = hyperOs4Floating,
                    isExpressiveFloating = expressiveFloating,
                    isOneUiFloating = oneUiFloating,
                    pagePosition = pagePosition,
                    onScrubPosition = scrubToPosition
                )
            }
        }
        }
    }

    if (showLowBatteryDialog) {
        LowBatteryAlertConfigDialog(
            uiTheme = effectiveTheme,
            stepMode = lowBatteryStepMode,
            modelUsesStep10ByDefault = previewModel.lowBatteryStep10Default,
            modelDisplayName = previewModel.displayName,
            thresholds5 = lowBatteryThresholds5,
            thresholds10 = lowBatteryThresholds10,
            onStepModeChange = { mode ->
                lowBatteryStepMode = mode
                prefs.lowBatteryStepMode = mode
            },
            onThresholds5Change = { list ->
                lowBatteryThresholds5 = list
                prefs.lowBatteryThresholds5 = list
            },
            onThresholds10Change = { list ->
                lowBatteryThresholds10 = list
                prefs.lowBatteryThresholds10 = list
            },
            onDismiss = { showLowBatteryDialog = false }
        )
    }

    if (showAudioOutputDialog) {
        AudioOutputSwitcherDialog(
            context = context,
            uiTheme = effectiveTheme,
            media = rootMediaState,
            onDismiss = { showAudioOutputDialog = false },
            onHaptic = { stronger -> performSystemHaptic(context, rootView, stronger = stronger) }
        )
    }
}

@Composable
private fun StatsTabContent(
    context: Context,
    state: HeadphoneState,
    displayMode: BatteryDisplayMode,
    colorTheme: BatteryColorTheme,
    autoHideSeconds: Int,
    heroExpandFractionProvider: () -> Float = { 0f },
    onToggleHeroExpand: () -> Unit = {},
    blockOrder: List<String>,
    isEditingOrder: Boolean,
    onToggleEditOrder: () -> Unit,
    onMoveBlock: (fromIndex: Int, toIndex: Int) -> Unit,
    onOpenNotifPermissionGuide: () -> Unit = {},
    onOpenOutputSwitcher: () -> Unit = {},
    layoutColumns: Int = 1,
    availableHeight: Dp = 720.dp,
    rightScrollState: ScrollState = rememberScrollState(),
    bottomContentPad: Dp = 16.dp
) {
    val view = LocalView.current
    val isWide = layoutColumns >= 2
    val mediaState by MediaPlaybackController.state.collectAsState()

    // Reorderable blocks state (launcher-widget-style continuous Drag & Drop)
    var draggedBlockId by remember { mutableStateOf<String?>(null) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var targetIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val blockHeightsPx = remember { mutableStateMapOf<String, Int>() }
    val blockRects = remember { mutableStateMapOf<String, Rect>() }
    val latestOrder by rememberUpdatedState(blockOrder)
    val latestOnMove by rememberUpdatedState(onMoveBlock)
    val accentCol = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val blockSpacingPx = with(density) { 16.dp.toPx() }
    var gridContainerOrigin by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(isEditingOrder) {
        if (!isEditingOrder) {
            draggedBlockId = null
            dragStartIndex = -1
            targetIndex = -1
            dragOffsetY = 0f
            dragOffsetX = 0f
        }
    }

    val heroAndActions: @Composable () -> Unit = {
        HyperIslandPreview(
            context = context,
            state = state,
            displayMode = displayMode,
            colorTheme = colorTheme,
            expandFractionProvider = if (isWide) ({ 1f }) else heroExpandFractionProvider,
            onToggleExpand = {
                if (!isWide) {
                    performSystemHaptic(context, view, stronger = false)
                    onToggleHeroExpand()
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    performSystemHaptic(context, view, stronger = true)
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
                Text(stringResource(R.string.btn_test_fmt, autoHideSeconds), fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = {
                    performSystemHaptic(context, view, stronger = true)
                    HeadphoneMonitorService.dismissTestIsland(context)
                },
                modifier = Modifier.height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.btn_hide))
            }
        }
    }

    val renderBlockCardBody: @Composable (String) -> Unit = { blockId ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    when (blockId) {
                "STATUS" -> {
                    val statusVal = if (state.isConnected) (if (state.isTestMode) stringResource(R.string.status_test_mode) else stringResource(R.string.status_connected)) else stringResource(R.string.status_disconnected)
                    val modelVal = if (state.isConnected) state.model.displayName else "—"
                    val battVal = if (state.batteryLevel in 0..100) stringResource(R.string.battery_pct_hours_fmt, state.batteryLevel, state.estimatedHoursLeft) else "—"
                    val codecVal = state.effectiveCodecLabel.ifBlank { state.codecStatusNote.ifBlank { "—" } }
                    val rfcommVal = when {
                        !state.isConnected -> "—"
                        state.isTestMode -> stringResource(R.string.status_test_mode)
                        state.rfcommStatus.isNotBlank() -> state.rfcommStatus
                        state.model.brand == HeadphoneBrand.SENNHEISER && state.model.supportsAnc -> stringResource(R.string.status_waiting)
                        else -> stringResource(R.string.status_on_demand)
                    }
                    if (LocalAppUiTheme.current == AppUiTheme.MATERIAL_YOU) {
                        ExpressiveSegmentedGroup(
                            title = stringResource(R.string.section_connection_status),
                            items = listOf(
                                { StatRow(stringResource(R.string.stat_status), statusVal) },
                                { StatRow(stringResource(R.string.stat_model), modelVal) },
                                { StatRow(stringResource(R.string.stat_battery), battVal) },
                                { StatRow(stringResource(R.string.stat_codec), codecVal) },
                                { StatRow(stringResource(R.string.stat_battery_source), state.source.label(context)) },
                                { StatRow("RFCOMM", rfcommVal) }
                            )
                        )
                    } else {
                        SectionCard(title = stringResource(R.string.section_connection_status)) {
                            StatRow(stringResource(R.string.stat_status), statusVal)
                            StatRow(stringResource(R.string.stat_model), modelVal)
                            StatRow(stringResource(R.string.stat_battery), battVal)
                            StatRow(stringResource(R.string.stat_codec), codecVal)
                            StatRow(stringResource(R.string.stat_battery_source), state.source.label(context))
                            StatRow("RFCOMM", rfcommVal)
                        }
                    }
                }

                "SMART_CONTROL" -> {
                    if (state.model.brand.companionPackages.isNotEmpty() && state.model.brand.companionAppName.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                performSystemHaptic(context, view, stronger = true)
                                HyperIslandNotifier.openCompanionApp(context, state.model)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(stringResource(R.string.btn_open_companion_fmt, state.model.brand.companionAppName), fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                "ANC" -> {
                    if (state.isConnected && state.model.brand == HeadphoneBrand.SENNHEISER && state.model.supportsAnc) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SennheiserNoiseControlCard(
                                state = state,
                                onApply = { noiseMode, transparencyLevel ->
                                    HeadphoneMonitorService.notifySennheiserNoiseControlChanged(
                                        context,
                                        noiseMode,
                                        transparencyLevel
                                    )
                                },
                                onRefresh = {
                                    HeadphoneMonitorService.querySennheiserNoiseControl(context)
                                },
                                onAntiWindChange = { mode ->
                                    HeadphoneMonitorService.applySennheiserAntiWind(context, mode)
                                },
                                onSidetoneChange = { lvl ->
                                    HeadphoneMonitorService.applySennheiserSidetone(context, lvl)
                                },
                                onTransparencyAutoPauseChange = { en ->
                                    HeadphoneMonitorService.applySennheiserTransparencyAutoPause(context, en)
                                }
                            )
                            SennheiserSoundEqualizerCard(
                                state = state,
                                onSoundModeChange = { mode ->
                                    HeadphoneMonitorService.applySennheiserSoundMode(context, mode)
                                },
                                onBassBoostChange = { enabled ->
                                    HeadphoneMonitorService.applySennheiserBassBoost(context, enabled)
                                },
                                onEqBandChange = { idx, gainTenths ->
                                    HeadphoneMonitorService.applySennheiserEqBand(context, idx, gainTenths)
                                },
                                onEqPresetApply = { gains ->
                                    HeadphoneMonitorService.applySennheiserEqPreset(context, gains)
                                }
                            )
                            SennheiserDeviceSettingsCard(
                                state = state,
                                onAutoPowerOffChange = { sec ->
                                    HeadphoneMonitorService.applySennheiserAutoPowerOff(context, sec)
                                },
                                onOnHeadDetectionChange = { en ->
                                    HeadphoneMonitorService.applySennheiserOnHeadDetection(context, en)
                                },
                                onSmartPauseChange = { en ->
                                    HeadphoneMonitorService.applySennheiserSmartPause(context, en)
                                },
                                onAutoAnswerChange = { en ->
                                    HeadphoneMonitorService.applySennheiserAutoAnswer(context, en)
                                },
                                onComfortCallsChange = { en ->
                                    HeadphoneMonitorService.applySennheiserComfortCalls(context, en)
                                },
                                onAudioPromptModeChange = { pm ->
                                    HeadphoneMonitorService.applySennheiserAudioPromptMode(context, pm)
                                },
                                onTouchLockChange = { en ->
                                    HeadphoneMonitorService.applySennheiserTouchLock(context, en)
                                }
                            )
                        }
                    } else if (state.isConnected && state.model.brand == HeadphoneBrand.SOUNDCORE) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SoundcoreAmbientSoundCard(
                                state = state,
                                onAncModeChange = { mode ->
                                    HeadphoneMonitorService.notifyAncModeChanged(context, mode)
                                },
                                onSoundModesChange = { scene, trans ->
                                    HeadphoneMonitorService.applySoundcoreSoundModes(context, scene, trans)
                                },
                                onGameModeChange = { HeadphoneMonitorService.applySoundcoreGameMode(context, it) },
                                onBassUpChange = { HeadphoneMonitorService.applySoundcoreBassUp(context, it) },
                                onWearDetectionChange = { HeadphoneMonitorService.applySoundcoreWearDetection(context, it) },
                                onLdacChange = { HeadphoneMonitorService.applySoundcoreLdac(context, it) },
                                onMultipointChange = { HeadphoneMonitorService.applySoundcoreMultipoint(context, it) }
                            )
                            SoundcoreSoundEffectsEntryCard(
                                state = state,
                                onBassUpChange = { HeadphoneMonitorService.applySoundcoreBassUp(context, it) },
                                onEqApply = { presetId, bands ->
                                    HeadphoneMonitorService.applySoundcoreEq(context, presetId, bands)
                                }
                            )
                        }
                    } else if (state.isConnected && state.model.brand == HeadphoneBrand.XIAOMI) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            XiaomiNoiseControlCard(
                                state = state,
                                onAncModeChange = { mode ->
                                    HeadphoneMonitorService.notifyAncModeChanged(context, mode)
                                },
                                onAncDepthChange = { HeadphoneMonitorService.applyXiaomiAncDepth(context, it) },
                                onTransparencySubModeChange = { HeadphoneMonitorService.applyXiaomiTransparencySubMode(context, it) },
                                onEqPresetChange = { HeadphoneMonitorService.applyXiaomiEqPreset(context, it) },
                                onInEarChange = { HeadphoneMonitorService.applyXiaomiInEarDetection(context, it) },
                                onLowLatencyChange = { HeadphoneMonitorService.applyXiaomiLowLatency(context, it) },
                                onDualDeviceChange = { HeadphoneMonitorService.applyXiaomiDualDevice(context, it) }
                            )
                            XiaomiQuickMenuCard(
                                state = state,
                                onAncDepthChange = { HeadphoneMonitorService.applyXiaomiAncDepth(context, it) },
                                onTransparencySubModeChange = { HeadphoneMonitorService.applyXiaomiTransparencySubMode(context, it) },
                                onEqPresetChange = { HeadphoneMonitorService.applyXiaomiEqPreset(context, it) },
                                onInEarChange = { HeadphoneMonitorService.applyXiaomiInEarDetection(context, it) },
                                onLowLatencyChange = { HeadphoneMonitorService.applyXiaomiLowLatency(context, it) },
                                onDualDeviceChange = { HeadphoneMonitorService.applyXiaomiDualDevice(context, it) }
                            )
                        }
                    } else {
                        val isRfcommBrand = state.isConnected && (
                            state.model.brand == HeadphoneBrand.SONY
                        )
                        var showBrandSettingsDialog by remember(state.model.brand) { mutableStateOf(false) }

                        if (isRfcommBrand) {
                            val brandSub = when (state.model.brand) {
                                HeadphoneBrand.XIAOMI -> stringResource(R.string.xiaomi_device_settings_entry_sub)
                                HeadphoneBrand.SONY -> stringResource(R.string.sony_device_settings_entry_sub)
                                else -> stringResource(R.string.sc_device_settings_entry_sub)
                            }
                            ClickableHeaderSectionCard(
                                title = stringResource(R.string.section_anc_control),
                                subtitle = brandSub,
                                icon = Icons.Rounded.GraphicEq,
                                iconTint = MaterialTheme.colorScheme.primary,
                                onHeaderClick = { showBrandSettingsDialog = true }
                            ) {
                                if (!state.model.supportsAnc) {
                                    Text(
                                        text = stringResource(R.string.anc_not_supported_fmt, state.model.displayName),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AncMode.entries.forEach { mode ->
                                            ThemedChip(
                                                selected = state.ancMode == mode,
                                                onClick = { HeadphoneMonitorService.notifyAncModeChanged(context, mode) },
                                                label = stringResource(mode.shortLabelRes),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            if (showBrandSettingsDialog) {
                                when (state.model.brand) {
                                    HeadphoneBrand.XIAOMI -> XiaomiDeviceSettingsDialog(
                                        state = state,
                                        onAncDepthChange = { HeadphoneMonitorService.applyXiaomiAncDepth(context, it) },
                                        onTransparencySubModeChange = { HeadphoneMonitorService.applyXiaomiTransparencySubMode(context, it) },
                                        onEqPresetChange = { HeadphoneMonitorService.applyXiaomiEqPreset(context, it) },
                                        onInEarChange = { HeadphoneMonitorService.applyXiaomiInEarDetection(context, it) },
                                        onLowLatencyChange = { HeadphoneMonitorService.applyXiaomiLowLatency(context, it) },
                                        onDualDeviceChange = { HeadphoneMonitorService.applyXiaomiDualDevice(context, it) },
                                        onDismiss = { showBrandSettingsDialog = false }
                                    )
                                    HeadphoneBrand.SONY -> SonyDeviceSettingsDialog(
                                        state = state,
                                        onAmbientChange = { lvl, voice ->
                                            HeadphoneMonitorService.applySonyAmbientSound(context, lvl, voice)
                                        },
                                        onSpeakToChatChange = { HeadphoneMonitorService.applySonySpeakToChat(context, it) },
                                        onDseeChange = { HeadphoneMonitorService.applySonyDsee(context, it) },
                                        onWearPauseChange = { HeadphoneMonitorService.applySonyWearPause(context, it) },
                                        onEqPresetChange = { HeadphoneMonitorService.applySonyEqPreset(context, it) },
                                        onDismiss = { showBrandSettingsDialog = false }
                                    )
                                    HeadphoneBrand.SOUNDCORE -> SoundcoreDeviceSettingsDialog(
                                        state = state,
                                        onSoundModesChange = { scene, trans ->
                                            HeadphoneMonitorService.applySoundcoreSoundModes(context, scene, trans)
                                        },
                                        onGameModeChange = { HeadphoneMonitorService.applySoundcoreGameMode(context, it) },
                                        onBassUpChange = { HeadphoneMonitorService.applySoundcoreBassUp(context, it) },
                                        onWearDetectionChange = { HeadphoneMonitorService.applySoundcoreWearDetection(context, it) },
                                        onLdacChange = { HeadphoneMonitorService.applySoundcoreLdac(context, it) },
                                        onMultipointChange = { HeadphoneMonitorService.applySoundcoreMultipoint(context, it) },
                                        onDismiss = { showBrandSettingsDialog = false }
                                    )
                                    else -> {}
                                }
                            }
                        } else {
                            SectionCard(title = stringResource(R.string.section_anc_control)) {
                                if (!state.model.supportsAnc) {
                                    Text(
                                        text = stringResource(R.string.anc_not_supported_fmt, state.model.displayName),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AncMode.entries.forEach { mode ->
                                            ThemedChip(
                                                selected = state.ancMode == mode,
                                                onClick = { HeadphoneMonitorService.notifyAncModeChanged(context, mode) },
                                                label = stringResource(mode.shortLabelRes),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "MEDIA" -> {
                    SystemMediaPlayerCard(
                        context = context,
                        media = mediaState,
                        deviceLabel = if (state.isConnected) state.deviceName else stringResource(R.string.this_device),
                        onOpenNotifPermissionGuide = onOpenNotifPermissionGuide,
                        onOpenOutputSwitcher = onOpenOutputSwitcher
                    )
                }
            }
                }
    }

    val renderStatsBlock: @Composable (Int, String) -> Unit = { itemIdx, blockId ->
        key(blockId) {
        val isDragging = draggedBlockId == blockId
        val slotShape = when {
            blockId == "SMART_CONTROL" -> RoundedCornerShape(16.dp)
            LocalAppUiTheme.current == AppUiTheme.ONE_UI -> RoundedCornerShape(26.dp)
            else -> RoundedCornerShape(24.dp)
        }
        val liftScale by animateFloatAsState(
            targetValue = if (isDragging) 0.94f else 1f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
            label = "widgetDragScale"
        )
        val idleAlpha by animateFloatAsState(
            targetValue = when {
                isDragging && isWide -> 0.22f
                isDragging -> 0.96f
                draggedBlockId != null -> 0.78f
                else -> 1f
            },
            animationSpec = tween(durationMillis = 180),
            label = "widgetDragAlpha"
        )

        // Smooth displacement of non-dragged cards to open a gap at targetIndex
        val draggedStepPx = (draggedBlockId?.let { blockHeightsPx[it] } ?: 160).toFloat() + blockSpacingPx
        val isWideDropTarget = isWide && draggedBlockId != null && !isDragging && itemIdx == targetIndex
        val targetOtherShiftY = if (
            !isWide &&
            !isDragging &&
            draggedBlockId != null &&
            dragStartIndex in blockOrder.indices &&
            targetIndex in blockOrder.indices
        ) {
            when {
                targetIndex > dragStartIndex && itemIdx in (dragStartIndex + 1)..targetIndex -> -draggedStepPx
                targetIndex < dragStartIndex && itemIdx in targetIndex until dragStartIndex -> draggedStepPx
                else -> 0f
            }
        } else {
            0f
        }
        val otherShiftAnim = remember { Animatable(0f) }
        LaunchedEffect(targetOtherShiftY, draggedBlockId) {
            if (draggedBlockId == null) {
                otherShiftAnim.snapTo(0f)
            } else {
                otherShiftAnim.animateTo(
                    targetValue = targetOtherShiftY,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }

        // Exact drop-zone outline Y offset relative to the dragged item's starting slot
        val targetSlotOffsetY = if (
            !isWide &&
            isDragging &&
            dragStartIndex in blockOrder.indices &&
            targetIndex in blockOrder.indices
        ) {
            when {
                targetIndex > dragStartIndex -> {
                    var sum = 0f
                    for (k in (dragStartIndex + 1)..targetIndex) {
                        sum += (blockHeightsPx[blockOrder[k]] ?: 160).toFloat() + blockSpacingPx
                    }
                    sum
                }
                targetIndex < dragStartIndex -> {
                    var sum = 0f
                    for (k in targetIndex until dragStartIndex) {
                        sum += (blockHeightsPx[blockOrder[k]] ?: 160).toFloat() + blockSpacingPx
                    }
                    -sum
                }
                else -> 0f
            }
        } else {
            0f
        }
        val slotOffsetAnim = remember { Animatable(0f) }
        LaunchedEffect(targetSlotOffsetY, isDragging) {
            if (!isDragging) {
                slotOffsetAnim.snapTo(0f)
            } else {
                slotOffsetAnim.animateTo(
                    targetValue = targetSlotOffsetY,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(if (isDragging) 20f else 0f)
                .onSizeChanged { sz ->
                    blockHeightsPx[blockId] = sz.height
                }
                .onGloballyPositioned { coords ->
                    if (!isDragging) {
                        val p = coords.positionInWindow()
                        blockRects[blockId] = Rect(
                            left = p.x,
                            top = p.y,
                            right = p.x + coords.size.width,
                            bottom = p.y + coords.size.height
                        )
                    }
                }
        ) {
            // Highlighted target drop-zone outline gliding smoothly to the drop slot (1D vertical phone mode)
            if (isDragging && !isWide) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            translationY = slotOffsetAnim.value
                        }
                        .clip(slotShape)
                        .background(accentCol.copy(alpha = 0.11f))
                        .border(1.8.dp, accentCol.copy(alpha = 0.75f), slotShape)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = 0f
                        translationY = when {
                            isDragging && !isWide -> dragOffsetY
                            !isWide && draggedBlockId != null -> otherShiftAnim.value
                            else -> 0f
                        }
                        scaleX = if (isWide && isDragging) 1f else liftScale
                        scaleY = if (isWide && isDragging) 1f else liftScale
                        alpha = idleAlpha
                    }
                    .then(
                        if (isEditingOrder) {
                            Modifier
                                .then(
                                    if (isWideDropTarget) Modifier.background(accentCol.copy(alpha = 0.14f), slotShape)
                                    else Modifier
                                )
                                .border(
                                    width = when {
                                        isWideDropTarget -> 2.dp
                                        isDragging -> 1.5.dp
                                        else -> 1.dp
                                    },
                                    color = when {
                                        isWideDropTarget -> accentCol
                                        isDragging -> accentCol.copy(alpha = 0.85f)
                                        else -> Color(0x28FFFFFF)
                                    },
                                    shape = slotShape
                                )
                        } else {
                            Modifier
                        }
                    )
            ) {
                renderBlockCardBody(blockId)
            }

            if (isEditingOrder) {
                // Lives on the untransformed outer Box so dragAmount.y stays 1:1 in screen pixels
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(slotShape)
                        .pointerInput(blockId) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    val startIdx = latestOrder.indexOf(blockId)
                                    if (startIdx >= 0) {
                                        draggedBlockId = blockId
                                        dragStartIndex = startIdx
                                        targetIndex = startIdx
                                        dragOffsetY = 0f
                                        dragOffsetX = 0f
                                        performSystemHaptic(context, view, stronger = true)
                                    }
                                },
                                onDragEnd = {
                                    val fromIdx = dragStartIndex
                                    val toIdx = targetIndex
                                    draggedBlockId = null
                                    dragStartIndex = -1
                                    targetIndex = -1
                                    dragOffsetY = 0f
                                    dragOffsetX = 0f
                                    if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                        latestOnMove(fromIdx, toIdx)
                                    }
                                    performSystemHaptic(context, view, stronger = false)
                                },
                                onDragCancel = {
                                    draggedBlockId = null
                                    dragStartIndex = -1
                                    targetIndex = -1
                                    dragOffsetY = 0f
                                    dragOffsetX = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val order = latestOrder
                                    val startIdx = dragStartIndex
                                    if (startIdx !in order.indices) return@detectDragGesturesAfterLongPress

                                    val heights = FloatArray(order.size) { i ->
                                        (blockHeightsPx[order[i]] ?: 160).toFloat()
                                    }
                                    val tops = FloatArray(order.size)
                                    var curY = 0f
                                    for (i in order.indices) {
                                        tops[i] = curY
                                        curY += heights[i] + blockSpacingPx
                                    }
                                    val totalHeight = (curY - blockSpacingPx).coerceAtLeast(0f)
                                    val draggedH = heights[startIdx]

                                    var bestSlot = startIdx
                                    if (isWide) {
                                        // True 2D grid drag & drop using real window bounding rects
                                        dragOffsetX += dragAmount.x
                                        dragOffsetY += dragAmount.y
                                        val startRect = blockRects[blockId]
                                        if (startRect != null) {
                                            val dragCenterX = startRect.center.x + dragOffsetX
                                            val dragCenterY = startRect.center.y + dragOffsetY
                                            var hitIdx = -1
                                            for (i in order.indices) {
                                                val r = blockRects[order[i]] ?: continue
                                                if (r.width <= 1f || r.height <= 1f) continue
                                                if (dragCenterX >= r.left && dragCenterX <= r.right &&
                                                    dragCenterY >= r.top && dragCenterY <= r.bottom
                                                ) {
                                                    hitIdx = i
                                                    break
                                                }
                                            }
                                            if (hitIdx >= 0) {
                                                bestSlot = hitIdx
                                            } else {
                                                var bestDistSq = Float.MAX_VALUE
                                                for (i in order.indices) {
                                                    val r = blockRects[order[i]] ?: continue
                                                    if (r.width <= 1f || r.height <= 1f) continue
                                                    val dx = dragCenterX - r.center.x
                                                    val dy = dragCenterY - r.center.y
                                                    val dSq = dx * dx + dy * dy
                                                    if (dSq < bestDistSq) {
                                                        bestDistSq = dSq
                                                        bestSlot = i
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        val minOffset = -tops[startIdx] - 32f
                                        val maxOffset = (totalHeight - tops[startIdx] - draggedH) + 32f
                                        dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(minOffset, maxOffset)

                                        val draggedCenterY = tops[startIdx] + dragOffsetY + draggedH / 2f
                                        val otherHeights = ArrayList<Float>(order.size - 1)
                                        for (i in order.indices) {
                                            if (i != startIdx) otherHeights.add(heights[i])
                                        }
                                        var bestDist = Float.MAX_VALUE
                                        var slotTop = 0f
                                        for (slot in 0..otherHeights.size) {
                                            val slotCenter = slotTop + draggedH / 2f
                                            val dist = kotlin.math.abs(draggedCenterY - slotCenter)
                                            if (dist < bestDist) {
                                                bestDist = dist
                                                bestSlot = slot
                                            }
                                            if (slot < otherHeights.size) {
                                                slotTop += otherHeights[slot] + blockSpacingPx
                                            }
                                        }
                                    }
                                    if (bestSlot != targetIndex) {
                                        targetIndex = bestSlot
                                        performSystemHaptic(context, view, stronger = false)
                                    }
                                }
                            )
                        }
                )
            }
        }
        }
    }

    val reorderButton: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isEditingOrder) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface)
                .border(
                    width = 1.dp,
                    color = if (isEditingOrder) MaterialTheme.colorScheme.primary else Color(0x22FFFFFF),
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable {
                    performSystemHaptic(context, view, stronger = false)
                    onToggleEditOrder()
                }
                .padding(vertical = 12.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapVert,
                contentDescription = null,
                tint = if (isEditingOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isEditingOrder) stringResource(R.string.btn_done) else stringResource(R.string.btn_reorder),
                color = if (isEditingOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }

    if (!isWide) {
        heroAndActions()
        blockOrder.forEachIndexed { idx, id -> renderStatsBlock(idx, id) }
        reorderButton()
    } else {
        val tileMaxWidth = if (layoutColumns == 3) 368.dp else 396.dp
        val maxGridWidth = tileMaxWidth * layoutColumns + 16.dp * (layoutColumns - 1)
        val usableHeightDp = (availableHeight.value - 12f).coerceAtLeast(360f)

        fun estBlockHeight(blockId: String): Float = when (blockId) {
            "MEDIA" -> 192f
            "ANC" -> when {
                !state.model.supportsAnc -> 92f
                state.model.brand == HeadphoneBrand.SENNHEISER -> 272f
                else -> 146f
            }
            "STATUS" -> 268f
            "SMART_CONTROL" -> 58f
            else -> 156f
        }

        // Fill columns top-to-bottom, then left-to-right using actual available viewport height;
        // Column 0 starts with the pinned expanded hero card + Test/Hide buttons (~334dp),
        // and any widgets that fit underneath flow right into Column 0 before spilling to the next column.
        val colHeights = MutableList(layoutColumns) { 0f }
        colHeights[0] = 334f
        val colBlocks = List(layoutColumns) { mutableListOf<Pair<Int, String>>() }
        val isDefaultOrder = blockOrder == AppPreferences.DEFAULT_STATS_BLOCKS
        if (layoutColumns == 3 && isDefaultOrder) {
            // Standard 3-column tablet layout:
            // Col 0: Hero + Test/Hide + MEDIA | Col 1: ANC | Col 2: STATUS + SMART_CONTROL + Reorder
            colBlocks[0].add(0 to "MEDIA")
            colBlocks[1].add(1 to "ANC")
            colBlocks[2].add(2 to "STATUS")
            colBlocks[2].add(3 to "SMART_CONTROL")
        } else if (layoutColumns == 2 && isDefaultOrder) {
            // Standard balanced 2-column layout (Fold & portrait Tablet):
            // Col 0: Hero + Test/Hide + MEDIA | Col 1: ANC + STATUS + SMART_CONTROL + Reorder
            colBlocks[0].add(0 to "MEDIA")
            colBlocks[1].add(1 to "ANC")
            colBlocks[1].add(2 to "STATUS")
            colBlocks[1].add(3 to "SMART_CONTROL")
        } else {
            // Custom reordered blocks: balance across all columns by shortest column height
            // (prevents overfilling Column 0 on tall portrait tablets)
            blockOrder.forEachIndexed { idx, id ->
                val h = estBlockHeight(id)
                var bestCol = 0
                for (c in 1 until layoutColumns) {
                    if (colHeights[c] < colHeights[bestCol]) {
                        bestCol = c
                    }
                }
                colBlocks[bestCol].add(idx to id)
                colHeights[bestCol] += h + 16f
            }
        }

        val leftPaneScroll = rememberScrollState()
        val middlePaneScroll = rememberScrollState()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    gridContainerOrigin = coords.positionInWindow()
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxHeight()
                    .widthIn(max = maxGridWidth)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                for (colIdx in 0 until layoutColumns) {
                    val colScroll = when {
                        colIdx == layoutColumns - 1 -> rightScrollState
                        colIdx == 0 -> leftPaneScroll
                        else -> middlePaneScroll
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(colScroll, enabled = draggedBlockId == null)
                            .padding(bottom = bottomContentPad),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (colIdx == 0) {
                            heroAndActions()
                        }
                        colBlocks[colIdx].forEach { (idx, id) ->
                            renderStatsBlock(idx, id)
                        }
                        if (colIdx == layoutColumns - 1) {
                            reorderButton()
                        }
                    }
                }
            }

            // Unclipped top-level floating drag overlay so the dragged card glides freely across all columns
            val activeDragId = draggedBlockId
            val activeStartRect = activeDragId?.let { blockRects[it] }
            if (activeDragId != null && activeStartRect != null && activeStartRect.width > 1f) {
                val floatShape = when {
                    activeDragId == "SMART_CONTROL" -> RoundedCornerShape(16.dp)
                    LocalAppUiTheme.current == AppUiTheme.ONE_UI -> RoundedCornerShape(26.dp)
                    else -> RoundedCornerShape(24.dp)
                }
                val relX = activeStartRect.left - gridContainerOrigin.x + dragOffsetX
                val relY = activeStartRect.top - gridContainerOrigin.y + dragOffsetY
                val cardWidthDp = with(density) { activeStartRect.width.toDp() }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .zIndex(50f)
                        .width(cardWidthDp)
                        .graphicsLayer {
                            translationX = relX
                            translationY = relY
                            scaleX = 0.95f
                            scaleY = 0.95f
                            alpha = 0.96f
                            shadowElevation = with(density) { 18.dp.toPx() }
                            shape = floatShape
                            clip = false
                        }
                        .border(1.8.dp, accentCol.copy(alpha = 0.9f), floatShape)
                ) {
                    renderBlockCardBody(activeDragId)
                }
            }
        }
    }
}

@Composable
private fun AdaptiveCardGrid(
    columns: Int,
    maxTileWidth: Dp = 400.dp,
    items: List<@Composable () -> Unit>,
    weights: List<Float> = emptyList(),
    explicitBuckets: List<List<Int>>? = null
) {
    if (columns <= 1) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items.forEach { it() }
        }
        return
    }
    val nonEmpty: List<List<@Composable () -> Unit>> = if (explicitBuckets != null && explicitBuckets.isNotEmpty()) {
        explicitBuckets.map { indices ->
            indices.mapNotNull { idx -> items.getOrNull(idx) }
        }.filter { it.isNotEmpty() }
    } else {
        val colCount = columns.coerceAtLeast(2).coerceAtMost(items.size.coerceAtLeast(1))
        val colHeights = FloatArray(colCount)
        val buckets = List(colCount) { mutableListOf<@Composable () -> Unit>() }
        items.forEachIndexed { idx, item ->
            var targetCol = 0
            for (c in 1 until colCount) {
                if (colHeights[c] < colHeights[targetCol]) {
                    targetCol = c
                }
            }
            buckets[targetCol].add(item)
            colHeights[targetCol] += (weights.getOrNull(idx) ?: 200f) + 16f
        }
        buckets.filter { it.isNotEmpty() }
    }
    val maxGridWidth = maxTileWidth * nonEmpty.size + 16.dp * (nonEmpty.size - 1).coerceAtLeast(0)
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = maxGridWidth)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            nonEmpty.forEach { colItems ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    colItems.forEach { it() }
                }
            }
        }
    }
}

private enum class LivePreviewPlatform {
    HYPER_ISLAND,
    PIXEL_LIVE_UPDATES,
    SAMSUNG_NOW_BAR,
    OPLUS_LIVE_ALERTS;

    val isLiveMode: Boolean get() = this != HYPER_ISLAND
    val isMonochromeM3e: Boolean get() = this == PIXEL_LIVE_UPDATES
}

@Composable
private fun AppearanceTabContent(
    context: Context,
    previewModel: HeadphoneModel,
    previewPlatform: LivePreviewPlatform,
    previewLevel: Int,
    ancMode: AncMode,
    codecName: String,
    displayMode: BatteryDisplayMode,
    onDisplayModeChange: (BatteryDisplayMode) -> Unit,
    customExpandedEnabled: Boolean,
    onCustomExpandedChange: (Boolean) -> Unit,
    liveCardStyle: LiveCardStyle = LiveCardStyle.EXPANDED,
    onLiveCardStyleChange: (LiveCardStyle) -> Unit = {},
    colorTheme: BatteryColorTheme,
    onColorThemeChange: (BatteryColorTheme) -> Unit,
    aodDisplayStyle: AodDisplayStyle,
    onAodDisplayStyleChange: (AodDisplayStyle) -> Unit,
    twsIslandLayoutMode: TwsIslandLayoutMode,
    onTwsIslandLayoutModeChange: (TwsIslandLayoutMode) -> Unit,
    layoutColumns: Int = 1
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val isLiveUpdatesMode = previewPlatform.isLiveMode
    val pillSectionTitle = when (previewPlatform) {
        LivePreviewPlatform.HYPER_ISLAND,
        LivePreviewPlatform.OPLUS_LIVE_ALERTS -> stringResource(R.string.section_pill_island)
        LivePreviewPlatform.PIXEL_LIVE_UPDATES,
        LivePreviewPlatform.SAMSUNG_NOW_BAR -> stringResource(R.string.section_pill_live)
    }

    val appearanceCards = listOf<@Composable () -> Unit>(
        {
    SectionCard(
        title = pillSectionTitle
    ) {
        val isTwsSplitActive = !isLiveUpdatesMode &&
            previewModel.isTws &&
            twsIslandLayoutMode == TwsIslandLayoutMode.SPLIT_BUDS
        val visibleModes = if (isTwsSplitActive) {
            BatteryDisplayMode.entries.filter { it != BatteryDisplayMode.LEFT_TEXT_CLEAN_RING }
        } else {
            BatteryDisplayMode.entries
        }
        val effectiveSelectedMode = if (isTwsSplitActive && displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING) {
            BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT
        } else {
            displayMode
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            visibleModes.forEach { mode ->
                if (isLiveUpdatesMode) {
                    LiveUpdateStyleOptionPill(
                        context = context,
                        model = previewModel,
                        batteryLevel = previewLevel,
                        ancMode = ancMode,
                        mode = mode,
                        colorTheme = colorTheme,
                        accentColor = accentColor,
                        selected = effectiveSelectedMode == mode,
                        twsLayoutMode = twsIslandLayoutMode,
                        previewPlatform = previewPlatform,
                        onClick = { onDisplayModeChange(mode) }
                    )
                } else {
                    VisualStyleOptionPill(
                        context = context,
                        model = previewModel,
                        batteryLevel = previewLevel,
                        mode = mode,
                        colorTheme = colorTheme,
                        accentColor = accentColor,
                        selected = effectiveSelectedMode == mode,
                        isTwsSplit = isTwsSplitActive,
                        onClick = { onDisplayModeChange(mode) }
                    )
                }
            }
        }
    }

        },
        {
    SectionCard(title = if (isLiveUpdatesMode) stringResource(R.string.section_card_live) else stringResource(R.string.section_card_island)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isLiveUpdatesMode) {
                ExpandedCardStyleVisual(
                    title = stringResource(R.string.style_expanded_title),
                    subtitle = stringResource(R.string.style_expanded_sub_live),
                    isNewStyle = true,
                    previewPlatform = previewPlatform,
                    liveCardStyle = LiveCardStyle.EXPANDED,
                    model = previewModel,
                    batteryLevel = previewLevel,
                    codecName = codecName,
                    ancMode = ancMode,
                    colorTheme = colorTheme,
                    accentColor = accentColor,
                    selected = liveCardStyle == LiveCardStyle.EXPANDED,
                    twsLayoutMode = twsIslandLayoutMode,
                    onClick = { onLiveCardStyleChange(LiveCardStyle.EXPANDED) }
                )
                ExpandedCardStyleVisual(
                    title = stringResource(R.string.style_compact_title),
                    subtitle = stringResource(R.string.style_compact_sub_live),
                    isNewStyle = false,
                    previewPlatform = previewPlatform,
                    liveCardStyle = LiveCardStyle.COMPACT,
                    model = previewModel,
                    batteryLevel = previewLevel,
                    codecName = codecName,
                    ancMode = ancMode,
                    colorTheme = colorTheme,
                    accentColor = accentColor,
                    selected = liveCardStyle == LiveCardStyle.COMPACT,
                    twsLayoutMode = twsIslandLayoutMode,
                    onClick = { onLiveCardStyleChange(LiveCardStyle.COMPACT) }
                )
                ExpandedCardStyleVisual(
                    title = stringResource(R.string.style_progress_title),
                    subtitle = stringResource(R.string.style_progress_sub),
                    isNewStyle = true,
                    previewPlatform = previewPlatform,
                    liveCardStyle = LiveCardStyle.PROGRESS,
                    model = previewModel,
                    batteryLevel = previewLevel,
                    codecName = codecName,
                    ancMode = ancMode,
                    colorTheme = colorTheme,
                    accentColor = accentColor,
                    selected = liveCardStyle == LiveCardStyle.PROGRESS,
                    twsLayoutMode = twsIslandLayoutMode,
                    onClick = { onLiveCardStyleChange(LiveCardStyle.PROGRESS) }
                )
                ExpandedCardStyleVisual(
                    title = stringResource(R.string.style_metrics_title),
                    subtitle = stringResource(R.string.style_metrics_sub),
                    isNewStyle = true,
                    previewPlatform = previewPlatform,
                    liveCardStyle = LiveCardStyle.METRICS,
                    model = previewModel,
                    batteryLevel = previewLevel,
                    codecName = codecName,
                    ancMode = ancMode,
                    colorTheme = colorTheme,
                    accentColor = accentColor,
                    selected = liveCardStyle == LiveCardStyle.METRICS,
                    twsLayoutMode = twsIslandLayoutMode,
                    onClick = { onLiveCardStyleChange(LiveCardStyle.METRICS) }
                )
            } else {
                val effectiveHyperStyle = when (liveCardStyle) {
                    LiveCardStyle.COMPACT -> LiveCardStyle.COMPACT
                    LiveCardStyle.METRICS -> LiveCardStyle.METRICS
                    else -> if (customExpandedEnabled) LiveCardStyle.EXPANDED else LiveCardStyle.COMPACT
                }
                ExpandedCardStyleVisual(
                    title = stringResource(R.string.style_expanded_title),
                    subtitle = stringResource(R.string.style_expanded_sub_island),
                    isNewStyle = true,
                    previewPlatform = previewPlatform,
                    liveCardStyle = LiveCardStyle.EXPANDED,
                    model = previewModel,
                    batteryLevel = previewLevel,
                    codecName = codecName,
                    ancMode = ancMode,
                    colorTheme = colorTheme,
                    accentColor = accentColor,
                    selected = effectiveHyperStyle == LiveCardStyle.EXPANDED,
                    twsLayoutMode = twsIslandLayoutMode,
                    onClick = {
                        onCustomExpandedChange(true)
                        onLiveCardStyleChange(LiveCardStyle.EXPANDED)
                    }
                )
                ExpandedCardStyleVisual(
                    title = stringResource(R.string.style_compact_title),
                    subtitle = stringResource(R.string.style_compact_sub_island),
                    isNewStyle = false,
                    previewPlatform = previewPlatform,
                    liveCardStyle = LiveCardStyle.COMPACT,
                    model = previewModel,
                    batteryLevel = previewLevel,
                    codecName = codecName,
                    ancMode = ancMode,
                    colorTheme = colorTheme,
                    accentColor = accentColor,
                    selected = effectiveHyperStyle == LiveCardStyle.COMPACT,
                    twsLayoutMode = twsIslandLayoutMode,
                    onClick = {
                        onCustomExpandedChange(false)
                        onLiveCardStyleChange(LiveCardStyle.COMPACT)
                    }
                )
                ExpandedCardStyleVisual(
                    title = stringResource(R.string.style_metrics_island_title),
                    subtitle = stringResource(R.string.style_metrics_island_sub),
                    isNewStyle = true,
                    previewPlatform = previewPlatform,
                    liveCardStyle = LiveCardStyle.METRICS,
                    model = previewModel,
                    batteryLevel = previewLevel,
                    codecName = codecName,
                    ancMode = ancMode,
                    colorTheme = colorTheme,
                    accentColor = accentColor,
                    selected = effectiveHyperStyle == LiveCardStyle.METRICS,
                    twsLayoutMode = twsIslandLayoutMode,
                    onClick = {
                        onCustomExpandedChange(true)
                        onLiveCardStyleChange(LiveCardStyle.METRICS)
                    }
                )
            }
        }
    }

        },
        {
    SectionCard(title = stringResource(R.string.section_indicator_color)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ColorThemeCard(
                title = stringResource(R.string.color_dynamic),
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
            ColorThemeCard(
                title = "One UI",
                dotColors = listOf(Color(0xFFF2F4F8), Color(0xFF3E91FF)),
                selected = colorTheme == BatteryColorTheme.ONE_UI,
                accentColor = accentColor,
                onClick = { onColorThemeChange(BatteryColorTheme.ONE_UI) },
                modifier = Modifier.weight(1f)
            )
        }
    }
        }
    )

    val twsLayoutCard: @Composable () -> Unit = {
        SectionCard(title = stringResource(R.string.section_tws_island)) {
            val twsPreviewModel = if (previewModel.isTws) previewModel else HeadphoneModel.REDMI_BUDS_5_PRO
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TwsIslandLayoutMode.entries.forEach { mode ->
                    TwsLayoutOptionCard(
                        context = context,
                        model = twsPreviewModel,
                        displayMode = displayMode,
                        ancMode = ancMode,
                        colorTheme = colorTheme,
                        layoutMode = mode,
                        previewPlatform = previewPlatform,
                        accentColor = accentColor,
                        selected = twsIslandLayoutMode == mode,
                        onClick = { onTwsIslandLayoutModeChange(mode) }
                    )
                }
            }
        }
    }

    val allAppearanceCards = if (!isLiveUpdatesMode) {
        appearanceCards + listOf<@Composable () -> Unit>(
            twsLayoutCard,
            {
                SectionCard(title = stringResource(R.string.section_aod_style)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AodDisplayStyle.entries.forEach { style ->
                            AodStyleOptionCard(
                                context = context,
                                model = previewModel,
                                batteryLevel = previewLevel,
                                ancMode = ancMode,
                                codecName = codecName,
                                displayMode = displayMode,
                                colorTheme = colorTheme,
                                aodStyle = style,
                                accentColor = accentColor,
                                selected = aodDisplayStyle == style,
                                onClick = { onAodDisplayStyleChange(style) }
                            )
                        }
                    }
                }
            }
        )
    } else {
        appearanceCards + listOf(twsLayoutCard)
    }

    val appearanceBuckets = when {
        layoutColumns != 2 -> null
        isLiveUpdatesMode -> listOf(listOf(0, 3, 2), listOf(1))
        else -> listOf(listOf(0, 4, 2), listOf(1, 3))
    }

    AdaptiveCardGrid(
        columns = layoutColumns,
        maxTileWidth = if (layoutColumns == 3) 372.dp else 400.dp,
        items = allAppearanceCards,
        weights = if (!isLiveUpdatesMode) listOf(340f, 660f, 140f, 260f, 380f) else listOf(340f, 900f, 140f, 260f),
        explicitBuckets = appearanceBuckets
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsTabContent(
    context: Context,
    appUiTheme: AppUiTheme,
    effectiveTheme: AppUiTheme,
    systemInfo: SystemUiInfo,
    onAppUiThemeChange: (AppUiTheme) -> Unit,
    hyperOsFloatingBarEnabled: Boolean,
    onHyperOsFloatingBarChange: (Boolean) -> Unit,
    expressiveFloatingBarEnabled: Boolean,
    onExpressiveFloatingBarChange: (Boolean) -> Unit,
    oneUiFloatingBarEnabled: Boolean,
    onOneUiFloatingBarChange: (Boolean) -> Unit,
    floatingBarPosition: FloatingBarPosition,
    onFloatingBarPositionChange: (FloatingBarPosition) -> Unit,
    selectedModelPref: String,
    onModelPrefChange: (String) -> Unit,
    nativeIslandEnabled: Boolean,
    onNativeIslandChange: (Boolean) -> Unit,
    overlayEnabled: Boolean,
    onOverlayChange: (Boolean) -> Unit,
    liveUpdatesEnabled: Boolean,
    onLiveUpdatesChange: (Boolean) -> Unit,
    nowBarEnabled: Boolean,
    onNowBarChange: (Boolean) -> Unit,
    liveAlertsEnabled: Boolean,
    onLiveAlertsChange: (Boolean) -> Unit,
    testModeEnabled: Boolean,
    testModeToggleEnabled: Boolean,
    onTestModeChange: (Boolean) -> Unit,
    testModeModelPref: String,
    onTestModeModelChange: (String) -> Unit,
    customOutputMenuEnabled: Boolean,
    onCustomOutputMenuChange: (Boolean) -> Unit,
    lowBatteryAlertsEnabled: Boolean,
    lowBatterySummary: String,
    onLowBatteryAlertsChange: (Boolean) -> Unit,
    onOpenLowBatteryConfig: () -> Unit,
    autoHideSeconds: Float,
    onAutoHideChange: (Float) -> Unit,
    pinnedMac: String,
    onPinnedMacChange: (String) -> Unit,
    enableGenericHeadphones: Boolean,
    onEnableGenericHeadphonesChange: (Boolean) -> Unit,
    bluetoothDenylist: Set<String>,
    onToggleDeviceDenied: (String) -> Unit,
    onRequestPermissions: () -> Unit,
    highlightNotifPerms: Boolean = false,
    onDiagnosticsPositioned: (Int) -> Unit = {},
    layoutColumns: Int = 1,
    supportsSideNav: Boolean = layoutColumns >= 2
) {
    val accentColor = MaterialTheme.colorScheme.primary
    var showTestModelOverlay by remember { mutableStateOf(false) }
    var showNavBarOverlay by remember { mutableStateOf(false) }
    val selectedTestModel = remember(testModeModelPref) {
        HeadphoneModel.fromPref(testModeModelPref) ?: HeadphoneModel.ACCENTUM_PLUS
    }
    val activeVendor = DesignSystem.resolveVendor(effectiveTheme, systemInfo)
    val designPack = remember(activeVendor) { DesignAssets.forVendor(activeVendor) }
    val canPromote = LiveUpdatesCompat.canPostPromotedNotifications(context)
    val materialYouDot = remember { Color(HeadphoneIconRenderer.getMaterialYouAccent(context)) }
    val hyperOsVersion = remember { HyperIslandNotifier.getHyperOsVersion() ?: context.getString(R.string.status_unknown) }
    val hasFocusPerm = remember { HyperIslandNotifier.hasFocusNotificationPermission(context) }
    val hasOverlayPerm = Settings.canDrawOverlays(context)
    val hasBtPerm = ContextCompat.checkSelfPermission(
        context, Manifest.permission.BLUETOOTH_CONNECT
    ) == PackageManager.PERMISSION_GRANTED
    val ignoringBatteryOpt = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
        .isIgnoringBatteryOptimizations(context.packageName)

    val pairedDevices = remember(hasBtPerm) { loadPairedDevices(context, hasBtPerm) }

    val settingsView = LocalView.current
    val settingsCards = listOf<@Composable () -> Unit>(
        {
    // 1. App UI Theme Selector
    SectionCard(title = stringResource(R.string.section_app_theme)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppUiTheme.entries.forEach { theme ->
                val swatchColor = when (theme) {
                    AppUiTheme.AUTO -> when (systemInfo.vendor) {
                        SystemVendor.ONE_UI -> Color(0xFF3E91FF)
                        SystemVendor.AOSP_EXPRESSIVE, SystemVendor.STOCK_ANDROID -> materialYouDot
                        SystemVendor.HYPER_OS -> Color(0xFF007BE5)
                    }
                    AppUiTheme.HYPER_OS -> Color(0xFF007BE5)
                    AppUiTheme.ONE_UI -> Color(0xFF3E91FF)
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
                        Text(theme.labelRes?.let { stringResource(it) } ?: theme.label, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(stringResource(theme.subtitleRes), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                    if (selected) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                    }
                }
            }

            val themeDividerCol = when (effectiveTheme) {
                AppUiTheme.ONE_UI -> OneUi.colors.divider
                AppUiTheme.MATERIAL_YOU -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                else -> Color(0x1EFFFFFF)
            }
            val showFloatingToggle = effectiveTheme == AppUiTheme.HYPER_OS ||
                effectiveTheme == AppUiTheme.MATERIAL_YOU ||
                (effectiveTheme == AppUiTheme.ONE_UI && supportsSideNav)
            val isFloatChecked = when (effectiveTheme) {
                AppUiTheme.HYPER_OS -> hyperOsFloatingBarEnabled
                AppUiTheme.MATERIAL_YOU -> expressiveFloatingBarEnabled
                AppUiTheme.ONE_UI -> oneUiFloatingBarEnabled
                else -> false
            }
            if (showFloatingToggle || supportsSideNav) {
                val effectiveSelectedPos = if (!isFloatChecked && floatingBarPosition == FloatingBarPosition.BOTTOM) {
                    FloatingBarPosition.LEFT
                } else {
                    floatingBarPosition
                }
                val posLabel = when (effectiveSelectedPos) {
                    FloatingBarPosition.LEFT -> stringResource(R.string.floating_nav_pos_left)
                    FloatingBarPosition.RIGHT -> stringResource(R.string.floating_nav_pos_right)
                    FloatingBarPosition.BOTTOM -> stringResource(R.string.floating_nav_pos_bottom)
                }
                val baseSub = when (effectiveTheme) {
                    AppUiTheme.HYPER_OS -> stringResource(R.string.floating_nav_sub_hyperos)
                    AppUiTheme.MATERIAL_YOU -> stringResource(R.string.floating_nav_sub_m3e)
                    else -> stringResource(R.string.floating_nav_sub_oneui)
                }
                val navSummary = if (supportsSideNav) {
                    if (isFloatChecked) "${stringResource(R.string.floating_nav_title)} · $posLabel" else posLabel
                } else {
                    baseSub
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = themeDividerCol,
                    thickness = 0.7.dp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp))
                        .clickable { showNavBarOverlay = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = if (supportsSideNav) stringResource(R.string.nav_position_title) else stringResource(R.string.floating_nav_title),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = navSummary,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

        },
        {
    // 2. Modes & Timer: mutually exclusive native platform modes grouped at top, Overlay fallback at bottom
    val anyNativeOn = nativeIslandEnabled || liveUpdatesEnabled || nowBarEnabled || liveAlertsEnabled
    if (effectiveTheme == AppUiTheme.MATERIAL_YOU) {
        ExpressiveSegmentedGroup(
            title = stringResource(R.string.section_modes_timer),
            items = listOf(
                {
                    ToggleRow(
                        title = stringResource(R.string.mode_hyper_title),
                        subtitle = stringResource(R.string.mode_hyper_sub),
                        checked = nativeIslandEnabled,
                        enabled = !anyNativeOn || nativeIslandEnabled,
                        onCheckedChange = onNativeIslandChange
                    )
                },
                {
                    ToggleRow(
                        title = "Google Live Updates API",
                        subtitle = stringResource(R.string.mode_live_sub),
                        checked = liveUpdatesEnabled,
                        enabled = !anyNativeOn || liveUpdatesEnabled,
                        onCheckedChange = onLiveUpdatesChange
                    )
                },
                {
                    ToggleRow(
                        title = "Samsung Now Bar",
                        subtitle = stringResource(R.string.mode_now_sub),
                        checked = nowBarEnabled,
                        enabled = !anyNativeOn || nowBarEnabled,
                        onCheckedChange = onNowBarChange
                    )
                },
                {
                    ToggleRow(
                        title = "Live Alerts (ColorOS / OxygenOS / Realme)",
                        subtitle = stringResource(R.string.mode_live_alerts_sub),
                        checked = liveAlertsEnabled,
                        enabled = !anyNativeOn || liveAlertsEnabled,
                        onCheckedChange = onLiveAlertsChange
                    )
                },
                {
                    ToggleRow(
                        title = stringResource(R.string.mode_overlay_title),
                        subtitle = stringResource(R.string.mode_overlay_sub),
                        checked = overlayEnabled,
                        onCheckedChange = onOverlayChange
                    )
                },
                {
                    Column {
                        ToggleRow(
                            title = stringResource(R.string.status_test_mode),
                            subtitle = if (testModeToggleEnabled) {
                                stringResource(R.string.mode_test_sub_on)
                            } else {
                                stringResource(R.string.mode_test_sub_off)
                            },
                            checked = testModeEnabled && testModeToggleEnabled,
                            enabled = testModeToggleEnabled,
                            onCheckedChange = onTestModeChange
                        )
                        if (testModeEnabled && testModeToggleEnabled) {
                            Spacer(Modifier.height(10.dp))
                            TestModeModelRow(
                                selectedModel = selectedTestModel,
                                onClick = { showTestModelOverlay = true }
                            )
                        }
                    }
                },
                {
                    ToggleRow(
                        title = stringResource(R.string.mode_output_title),
                        subtitle = stringResource(R.string.mode_output_sub),
                        checked = customOutputMenuEnabled,
                        onCheckedChange = onCustomOutputMenuChange
                    )
                },
                {
                    ToggleRow(
                        title = stringResource(R.string.mode_low_batt_title),
                        subtitle = lowBatterySummary,
                        checked = lowBatteryAlertsEnabled,
                        onCheckedChange = onLowBatteryAlertsChange,
                        onLabelClick = onOpenLowBatteryConfig
                    )
                },
                {
                    SettingsNavRow(
                        title = stringResource(R.string.mode_qs_tile_title),
                        subtitle = stringResource(R.string.mode_qs_tile_sub),
                        onClick = { requestAddQuickSettingsTile(context) }
                    )
                },
                {
                    Column {
                        Text(
                            text = stringResource(R.string.autohide_fmt, autoHideSeconds.roundToInt()),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        ThemedSlider(
                            value = autoHideSeconds,
                            onValueChange = onAutoHideChange,
                            valueRange = 3f..20f
                        )
                    }
                }
            )
        )
    } else {
        SectionCard(title = stringResource(R.string.section_modes_timer)) {
            val isOneUiCard = effectiveTheme == AppUiTheme.ONE_UI

            ToggleRow(
                title = stringResource(R.string.mode_hyper_title),
                subtitle = stringResource(R.string.mode_hyper_sub),
                checked = nativeIslandEnabled,
                enabled = !anyNativeOn || nativeIslandEnabled,
                onCheckedChange = onNativeIslandChange
            )
            if (isOneUiCard) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = Color(0xFF2C2C2E), thickness = 0.6.dp)
            else Spacer(Modifier.height(12.dp))

            ToggleRow(
                title = "Google Live Updates API",
                subtitle = stringResource(R.string.mode_live_sub),
                checked = liveUpdatesEnabled,
                enabled = !anyNativeOn || liveUpdatesEnabled,
                onCheckedChange = onLiveUpdatesChange
            )
            if (isOneUiCard) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = Color(0xFF2C2C2E), thickness = 0.6.dp)
            else Spacer(Modifier.height(12.dp))

            ToggleRow(
                title = "Samsung Now Bar",
                subtitle = stringResource(R.string.mode_now_sub),
                checked = nowBarEnabled,
                enabled = !anyNativeOn || nowBarEnabled,
                onCheckedChange = onNowBarChange
            )
            if (isOneUiCard) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = Color(0xFF2C2C2E), thickness = 0.6.dp)
            else Spacer(Modifier.height(12.dp))

            ToggleRow(
                title = "Live Alerts (ColorOS / OxygenOS / Realme)",
                subtitle = stringResource(R.string.mode_live_alerts_sub),
                checked = liveAlertsEnabled,
                enabled = !anyNativeOn || liveAlertsEnabled,
                onCheckedChange = onLiveAlertsChange
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = if (isOneUiCard) Color(0xFF2C2C2E) else Color(0x1EFFFFFF),
                thickness = 0.7.dp
            )

            ToggleRow(
                title = stringResource(R.string.mode_overlay_title),
                subtitle = stringResource(R.string.mode_overlay_sub),
                checked = overlayEnabled,
                onCheckedChange = onOverlayChange
            )
            if (isOneUiCard) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = Color(0xFF2C2C2E), thickness = 0.6.dp)
            else Spacer(Modifier.height(12.dp))

            ToggleRow(
                title = stringResource(R.string.status_test_mode),
                subtitle = if (testModeToggleEnabled) {
                    stringResource(R.string.mode_test_sub_on)
                } else {
                    stringResource(R.string.mode_test_sub_off)
                },
                checked = testModeEnabled && testModeToggleEnabled,
                enabled = testModeToggleEnabled,
                onCheckedChange = onTestModeChange
            )
                        if (testModeEnabled && testModeToggleEnabled) {
                            Spacer(Modifier.height(10.dp))
                            TestModeModelRow(
                                selectedModel = selectedTestModel,
                                onClick = { showTestModelOverlay = true }
                            )
                        }
            if (isOneUiCard) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = Color(0xFF2C2C2E), thickness = 0.6.dp)
            else Spacer(Modifier.height(12.dp))

            ToggleRow(
                title = stringResource(R.string.mode_output_title),
                subtitle = stringResource(R.string.mode_output_sub),
                checked = customOutputMenuEnabled,
                onCheckedChange = onCustomOutputMenuChange
            )
            if (isOneUiCard) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = Color(0xFF2C2C2E), thickness = 0.6.dp)
            else Spacer(Modifier.height(12.dp))

            ToggleRow(
                title = stringResource(R.string.mode_low_batt_title),
                subtitle = lowBatterySummary,
                checked = lowBatteryAlertsEnabled,
                onCheckedChange = onLowBatteryAlertsChange,
                onLabelClick = onOpenLowBatteryConfig
            )
            if (isOneUiCard) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = Color(0xFF2C2C2E), thickness = 0.6.dp)
            else Spacer(Modifier.height(12.dp))

            SettingsNavRow(
                title = stringResource(R.string.mode_qs_tile_title),
                subtitle = stringResource(R.string.mode_qs_tile_sub),
                onClick = { requestAddQuickSettingsTile(context) }
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.autohide_fmt, autoHideSeconds.roundToInt()),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(8.dp))
            ThemedSlider(
                value = autoHideSeconds,
                onValueChange = onAutoHideChange,
                valueRange = 3f..20f
            )
        }
    }

        },
        {
    val hasNotifAccess = MediaPlaybackController.hasNotificationAccess(context)
    val routingPermSupported = MediaPlaybackController.isMediaRoutingControlSupported()
    val hasRoutingPerm = MediaPlaybackController.hasMediaRoutingControlPermission(context)

    // 3. Unified Permissions & System Diagnostics
    val luSupported = LiveUpdatesCompat.isPlatformLiveUpdatesSupported()
    val hyperOsApiSupported = systemInfo.isHyperOs
    val nowBarApiSupported = systemInfo.isOneUi && luSupported
    val hasAnySupportedApi = hyperOsApiSupported || luSupported || nowBarApiSupported
    val devOptionsEnabled = remember(context) {
        runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        }.getOrDefault(false)
    }

    val diagItems: List<@Composable () -> Unit> = buildList {
        add {
            DiagnosticRow(
                label = stringResource(R.string.diag_system),
                value = systemInfo.displayName,
                ok = systemInfo.vendor != SystemVendor.STOCK_ANDROID,
                optional = hasAnySupportedApi
            )
        }
        add {
            DiagnosticRow(
                label = "Live Updates API",
                value = when {
                    !luSupported -> stringResource(R.string.diag_needs_android16)
                    canPromote -> stringResource(R.string.diag_supported)
                    else -> stringResource(R.string.diag_allow_arrow)
                },
                ok = luSupported && canPromote,
                optional = !luSupported && hasAnySupportedApi,
                onClick = if (luSupported && !canPromote) {
                    {
                        performSystemHaptic(context, settingsView)
                        LiveUpdatesCompat.openPromotedNotificationSettings(context)
                    }
                } else null
            )
        }
        add {
            DiagnosticRow(
                label = "Now Bar",
                value = when {
                    !systemInfo.isOneUi -> stringResource(R.string.diag_only_oneui7)
                    !luSupported -> stringResource(R.string.diag_needs_android16)
                    canPromote -> stringResource(R.string.diag_supported)
                    else -> stringResource(R.string.diag_allow_arrow)
                },
                ok = nowBarApiSupported && canPromote,
                optional = !nowBarApiSupported && hasAnySupportedApi,
                onClick = if (nowBarApiSupported && !canPromote) {
                    {
                        performSystemHaptic(context, settingsView)
                        LiveUpdatesCompat.openPromotedNotificationSettings(context)
                    }
                } else null
            )
        }
        add {
            DiagnosticRow(
                label = stringResource(R.string.diag_nowbar_dev),
                subtitle = stringResource(R.string.diag_nowbar_dev_sub),
                value = if (devOptionsEnabled) stringResource(R.string.diag_open_arrow) else stringResource(R.string.diag_dev_arrow),
                ok = false,
                optional = !systemInfo.isOneUi && !nowBarEnabled,
                onClick = {
                    performSystemHaptic(context, settingsView)
                    val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (runCatching { context.startActivity(devIntent) }.isFailure) {
                        val fallback = Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(fallback) }
                    }
                }
            )
        }
        add {
            DiagnosticRow(
                label = stringResource(R.string.diag_bt_perm),
                value = if (hasBtPerm) stringResource(R.string.diag_granted) else stringResource(R.string.diag_grant_arrow),
                ok = hasBtPerm,
                onClick = if (!hasBtPerm) {
                    {
                        performSystemHaptic(context, settingsView)
                        onRequestPermissions()
                    }
                } else null
            )
        }
        add {
            DiagnosticRow(
                label = stringResource(R.string.diag_overlay_perm),
                value = if (hasOverlayPerm) stringResource(R.string.diag_granted) else stringResource(R.string.diag_enable_arrow),
                ok = hasOverlayPerm,
                optional = !overlayEnabled,
                onClick = {
                    performSystemHaptic(context, settingsView)
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                    runCatching { context.startActivity(intent) }
                }
            )
        }
        add {
            DiagnosticRow(
                label = "Focus Notification",
                value = if (hasFocusPerm) stringResource(R.string.diag_focus_allowed) else stringResource(R.string.diag_focus_debug),
                ok = hasFocusPerm,
                optional = !systemInfo.isHyperOs && hasAnySupportedApi
            )
        }
        add {
            DiagnosticRow(
                label = stringResource(R.string.diag_battery_opt),
                value = if (ignoringBatteryOpt) stringResource(R.string.diag_enabled) else stringResource(R.string.diag_configure_arrow),
                ok = ignoringBatteryOpt,
                onClick = {
                    performSystemHaptic(context, settingsView)
                    val intent = Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}")
                    )
                    runCatching { context.startActivity(intent) }
                }
            )
        }
        add {
            DiagnosticRow(
                label = stringResource(R.string.diag_notif_access),
                value = if (hasNotifAccess) stringResource(R.string.diag_granted) else stringResource(R.string.diag_enable_arrow),
                ok = hasNotifAccess,
                highlighted = highlightNotifPerms,
                onClick = {
                    performSystemHaptic(context, settingsView)
                    MediaPlaybackController.openNotificationAccessSettings(context)
                }
            )
        }
        add {
            DiagnosticRow(
                label = stringResource(R.string.diag_media_routing),
                subtitle = if (!routingPermSupported) stringResource(R.string.diag_media_routing_sub) else null,
                value = when {
                    !routingPermSupported -> "Android 15+"
                    hasRoutingPerm -> stringResource(R.string.diag_granted)
                    else -> stringResource(R.string.diag_open_arrow)
                },
                ok = hasRoutingPerm,
                optional = !customOutputMenuEnabled || !routingPermSupported,
                onClick = if (routingPermSupported) {
                    {
                        performSystemHaptic(context, settingsView)
                        MediaPlaybackController.openMediaRoutingControlSettings(context)
                    }
                } else null
            )
        }
        add {
            DiagnosticRow(
                label = stringResource(R.string.diag_restricted_settings),
                value = stringResource(R.string.diag_open_arrow),
                ok = hasNotifAccess,
                highlighted = highlightNotifPerms,
                onClick = {
                    performSystemHaptic(context, settingsView)
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}")
                    )
                    runCatching { context.startActivity(intent) }
                }
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                onDiagnosticsPositioned(coords.positionInParent().y.roundToInt())
            }
    ) {
        if (effectiveTheme == AppUiTheme.MATERIAL_YOU) {
            ExpressiveSegmentedGroup(title = stringResource(R.string.section_diagnostics), items = diagItems)
        } else {
            SectionCard(title = stringResource(R.string.section_diagnostics)) {
                diagItems.forEach { it() }
            }
        }
    }

        },
        {
    // 4. Expandable Model Selection Card (collapses into single bar, expands in-place)
    val selectedModelObj = HeadphoneModel.fromPref(selectedModelPref)
    val modelSummary = selectedModelObj?.fullTitle() ?: stringResource(R.string.auto_detect_bt)
    var modelExpanded by remember { mutableStateOf(false) }

    ExpandableSectionCard(
        title = stringResource(R.string.section_headphone_model),
        summary = modelSummary,
        expanded = modelExpanded,
        onToggle = {
            performSystemHaptic(context, settingsView, stronger = false)
            modelExpanded = !modelExpanded
        }
    ) {
        ThemedChip(
            selected = selectedModelPref == "auto",
            onClick = { onModelPrefChange("auto") },
            label = stringResource(R.string.auto_detect_bt)
        )
        HeadphoneBrand.entries.forEach { brand ->
            val brandModels = HeadphoneModel.entries.filter { it.brand == brand }
            Spacer(Modifier.height(10.dp))
            Text(
                text = brand.groupTitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                brandModels.forEach { model ->
                    ThemedChip(
                        selected = selectedModelPref == model.prefValue,
                        onClick = { onModelPrefChange(model.prefValue) },
                        label = model.displayName
                    )
                }
            }
        }
    }

        },
        {
    // 5. Expandable Bluetooth Device Card (collapses into single bar, expands in-place)
    val activeDevice = pairedDevices.firstOrNull { pinnedMac.equals(it.second, ignoreCase = true) }
    val baseSummary = if (pinnedMac.isEmpty()) stringResource(R.string.auto_all_supported) else (activeDevice?.first ?: pinnedMac)
    val deviceSummary = if (bluetoothDenylist.isNotEmpty()) {
        "$baseSummary · ${stringResource(R.string.denylist_blocked_count_fmt, bluetoothDenylist.size)}"
    } else {
        baseSummary
    }
    var deviceExpanded by remember { mutableStateOf(false) }

    ExpandableSectionCard(
        title = stringResource(R.string.section_bt_device),
        summary = deviceSummary,
        expanded = deviceExpanded,
        onToggle = {
            performSystemHaptic(context, settingsView, stronger = false)
            deviceExpanded = !deviceExpanded
        }
    ) {
        ToggleRow(
            title = stringResource(R.string.generic_headphones_title),
            subtitle = stringResource(R.string.generic_headphones_sub),
            checked = enableGenericHeadphones,
            onCheckedChange = onEnableGenericHeadphonesChange
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = Color(0x1EFFFFFF),
            thickness = 0.7.dp
        )
        Text(
            text = stringResource(R.string.bt_device_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
        Spacer(Modifier.height(8.dp))
        ThemedChip(
            selected = pinnedMac.isEmpty(),
            onClick = { onPinnedMacChange("") },
            label = stringResource(R.string.auto_all_supported)
        )
        pairedDevices.forEach { (name, mac) ->
            Spacer(Modifier.height(6.dp))
            ThemedChip(
                selected = pinnedMac.equals(mac, ignoreCase = true),
                onClick = { onPinnedMacChange(mac) },
                label = "$name ($mac)"
            )
        }
        if (pairedDevices.isNotEmpty()) {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = Color(0x1EFFFFFF),
                thickness = 0.7.dp
            )
            Text(
                text = stringResource(R.string.bluetooth_denylist_title),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.bluetooth_denylist_sub),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                lineHeight = 15.sp
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                pairedDevices.forEach { (name, mac) ->
                    val normalizedMac = mac.trim().uppercase()
                    val isDenied = bluetoothDenylist.contains(normalizedMac)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isDenied) Color(0x22FF453A) else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(
                                width = 1.dp,
                                color = if (isDenied) Color(0x66FF453A) else Color(0x16FFFFFF),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                performSystemHaptic(context, settingsView, stronger = false)
                                onToggleDeviceDenied(mac)
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name,
                                color = if (isDenied) Color(0xFFFF6961) else MaterialTheme.colorScheme.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = normalizedMac,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isDenied) Color(0x33FF453A) else accentColor.copy(alpha = 0.14f)
                                )
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isDenied) stringResource(R.string.denylist_blocked) else stringResource(R.string.denylist_allow),
                                color = if (isDenied) Color(0xFFFF6961) else accentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

        },
        {
    // 6. About, Version, Developers & GitHub Repository
    val appVersionText = remember(context) {
        "v" + (runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.22.0")
    }
    SectionCard(title = stringResource(R.string.section_about)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "SennHyperApp",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = appVersionText,
                color = accentColor,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.about_developers),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top
            ) {
                DeveloperAvatarItem(
                    name = "Chijok",
                    drawableRes = R.drawable.avatar_chijok,
                    accentColor = accentColor,
                    onClick = {
                        performSystemHaptic(context, settingsView, stronger = false)
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(DEV_CHIJOK_URL)))
                        }
                    }
                )
                DeveloperAvatarItem(
                    name = "Collalaoo",
                    drawableRes = R.drawable.avatar_collalaoo,
                    accentColor = accentColor,
                    onClick = {
                        performSystemHaptic(context, settingsView, stronger = false)
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(DEV_COLLALAOO_URL)))
                        }
                    }
                )
                GeminiAvatarItem(
                    onClick = {
                        performSystemHaptic(context, settingsView, stronger = false)
                        Toast.makeText(context, context.getString(R.string.about_gemini_toast), Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable {
                    performSystemHaptic(context, settingsView, stronger = false)
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_REPO_URL)))
                    }
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.about_github_repo), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                Text("github.com/Chijok/SennHyperApp", color = accentColor, fontSize = 12.sp, lineHeight = 16.sp)
            }
            Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
        }
    }

        },
        {
    // 7. Why Play Protect may flag the app (Keep Android Open)
    SectionCard(title = stringResource(R.string.section_play_protect)) {
        Text(
            text = stringResource(R.string.play_protect_desc),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.5.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable {
                    performSystemHaptic(context, settingsView, stronger = false)
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(context.getString(R.string.keep_android_open_url))))
                    }
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Keep Android Open",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.keep_android_open_url).removePrefix("https://").trimEnd('/'),
                    color = accentColor,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
        }
    }
        }
    )

    AdaptiveCardGrid(
        columns = layoutColumns,
        maxTileWidth = if (layoutColumns == 3) 372.dp else 400.dp,
        items = settingsCards,
        weights = listOf(220f, 340f, 620f, 95f, 95f, 240f, 160f),
        explicitBuckets = when (layoutColumns) {
            3 -> listOf(
                listOf(0, 3),       // Left: App Theme + Headphone Model
                listOf(1, 4),       // Middle: Modes & Timer + Bluetooth & Device
                listOf(2, 5, 6)     // Right: Permissions & Diagnostics + About + Play Protect
            )
            2 -> listOf(
                listOf(0, 3, 2),    // Left: App Theme + Headphone Model + Permissions & Diagnostics
                listOf(1, 4, 5, 6)  // Right: Modes & Timer + Bluetooth & Device + About + Play Protect
            )
            else -> null
        }
    )

    if (showTestModelOverlay) {
        TestModeModelOverlayDialog(
            selectedModel = selectedTestModel,
            accentColor = accentColor,
            onSelectModel = { onTestModeModelChange(it.prefValue) },
            onDismiss = { showTestModelOverlay = false }
        )
    }

    if (showNavBarOverlay) {
        val showFloatingToggle = effectiveTheme == AppUiTheme.HYPER_OS ||
            effectiveTheme == AppUiTheme.MATERIAL_YOU ||
            (effectiveTheme == AppUiTheme.ONE_UI && supportsSideNav)
        val isFloatChecked = when (effectiveTheme) {
            AppUiTheme.HYPER_OS -> hyperOsFloatingBarEnabled
            AppUiTheme.MATERIAL_YOU -> expressiveFloatingBarEnabled
            AppUiTheme.ONE_UI -> oneUiFloatingBarEnabled
            else -> false
        }
        val onFloatChange: (Boolean) -> Unit = when (effectiveTheme) {
            AppUiTheme.HYPER_OS -> onHyperOsFloatingBarChange
            AppUiTheme.MATERIAL_YOU -> onExpressiveFloatingBarChange
            else -> onOneUiFloatingBarChange
        }
        val floatSub = when (effectiveTheme) {
            AppUiTheme.HYPER_OS -> stringResource(R.string.floating_nav_sub_hyperos)
            AppUiTheme.MATERIAL_YOU -> stringResource(R.string.floating_nav_sub_m3e)
            else -> stringResource(R.string.floating_nav_sub_oneui)
        }
        NavigationBarOverlayDialog(
            showFloatingToggle = showFloatingToggle,
            isFloatingEnabled = isFloatChecked,
            floatingSubtitle = floatSub,
            onFloatingChange = onFloatChange,
            supportsSideNav = supportsSideNav,
            selectedPosition = floatingBarPosition,
            onPositionChange = onFloatingBarPositionChange,
            accentColor = accentColor,
            onDismiss = { showNavBarOverlay = false }
        )
    }
}

@Composable
private fun DeveloperAvatarItem(
    name: String,
    @androidx.annotation.DrawableRes drawableRes: Int,
    accentColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .border(1.5.dp, accentColor.copy(alpha = 0.55f), CircleShape)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = name,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun GeminiAvatarItem(
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF161B2E), Color(0xFF1E223A))
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF4E8CFF), Color(0xFF9B72FF), Color(0xFF38D9D9))
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(28.dp)) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f
                val star = Path().apply {
                    moveTo(cx, h * 0.04f)
                    cubicTo(cx, cy * 0.86f, cx * 1.14f, cy, w * 0.96f, cy)
                    cubicTo(cx * 1.14f, cy, cx, cy * 1.14f, cx, h * 0.96f)
                    cubicTo(cx, cy * 1.14f, cx * 0.86f, cy, w * 0.04f, cy)
                    cubicTo(cx * 0.86f, cy, cx, cy * 0.86f, cx, h * 0.04f)
                    close()
                }
                drawPath(
                    path = star,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF4E8CFF), Color(0xFF8B6BFF), Color(0xFF3FD6F5))
                    )
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Gemini",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun ExpandedCardStyleVisual(
    title: String,
    subtitle: String,
    isNewStyle: Boolean,
    previewPlatform: LivePreviewPlatform = LivePreviewPlatform.HYPER_ISLAND,
    liveCardStyle: LiveCardStyle = if (isNewStyle) LiveCardStyle.EXPANDED else LiveCardStyle.COMPACT,
    model: HeadphoneModel,
    batteryLevel: Int,
    codecName: String,
    ancMode: AncMode,
    colorTheme: BatteryColorTheme,
    accentColor: Color,
    selected: Boolean,
    twsLayoutMode: TwsIslandLayoutMode = TwsIslandLayoutMode.SPLIT_BUDS,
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
            }
        }

        if (previewPlatform.isLiveMode) {
            val previewContext = LocalContext.current
            val previewUiTheme = LocalAppUiTheme.current
            val isTwsSplit = model.isTws && twsLayoutMode == TwsIslandLayoutMode.SPLIT_BUDS
            val caseWord = stringResource(R.string.tws_case_short)
            val twsBatterySummary = "L 88% · $caseWord 64% · R 82%"
            val estHours = ((if (model.isTws) 82 else batteryLevel) / 100f * model.ratedHours).roundToInt()
            val hoursText = stringResource(R.string.hours_runtime_fmt, estHours)
            val transShort = stringResource(R.string.trans_short)
            val offShort = stringResource(R.string.off_short)

            val badgeBmp = remember(model, batteryLevel, colorTheme, isTwsSplit) {
                HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
                    context = previewContext,
                    model = model,
                    batteryPercentForRing = if (isTwsSplit) 82 else batteryLevel,
                    colorTheme = colorTheme,
                    sizePx = 144,
                    leftBattery = if (isTwsSplit) 88 else -1,
                    rightBattery = if (isTwsSplit) 82 else -1,
                    isTwsSplit = isTwsSplit
                ).asImageBitmap()
            }

            if (liveCardStyle == LiveCardStyle.PROGRESS || liveCardStyle == LiveCardStyle.METRICS) {
                val cardShape = RoundedCornerShape(if (previewPlatform == LivePreviewPlatform.PIXEL_LIVE_UPDATES) 22.dp else 24.dp)
                val cardBorder = Color(0x24FFFFFF)
                val cardBgModifier = when (previewPlatform) {
                    LivePreviewPlatform.SAMSUNG_NOW_BAR -> Modifier.background(
                        Brush.horizontalGradient(listOf(Color(0xFF283446), Color(0xFF2F3640)))
                    )
                    LivePreviewPlatform.OPLUS_LIVE_ALERTS -> Modifier.background(
                        Brush.verticalGradient(listOf(Color(0xFF06080D), Color(0xFF10172A)))
                    )
                    else -> Modifier.background(Color(0xFF1A1D21))
                }
                val activeAccentInt = remember(previewUiTheme) {
                    HeadphoneIconRenderer.resolveAppAccentColor(previewContext, previewUiTheme)
                }
                val ancOnBmp = remember(ancMode, activeAccentInt) {
                    HeadphoneIconRenderer.createAncButtonBitmap(AncMode.ANC, ancMode == AncMode.ANC, activeAccentInt).asImageBitmap()
                }
                val ancTransBmp = remember(ancMode, activeAccentInt) {
                    HeadphoneIconRenderer.createAncButtonBitmap(AncMode.TRANSPARENCY, ancMode == AncMode.TRANSPARENCY, activeAccentInt).asImageBitmap()
                }
                val ancOffBmp = remember(ancMode, activeAccentInt) {
                    HeadphoneIconRenderer.createAncButtonBitmap(AncMode.OFF, ancMode == AncMode.OFF, activeAccentInt).asImageBitmap()
                }
                val effPercent = if (model.isTws) 82 else batteryLevel
                val fillFraction = (effPercent / 100f).coerceIn(0.08f, 1f)
                val shortHours = stringResource(R.string.hours_approx_short_fmt, estHours)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .then(cardBgModifier)
                        .border(1.dp, cardBorder, cardShape)
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (liveCardStyle == LiveCardStyle.PROGRESS) {
                            // Native Android 16+ ProgressStyle visual preview
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (previewPlatform == LivePreviewPlatform.OPLUS_LIVE_ALERTS) {
                                    Image(
                                        bitmap = badgeBmp,
                                        contentDescription = null,
                                        modifier = Modifier.size(36.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(if (previewPlatform == LivePreviewPlatform.SAMSUNG_NOW_BAR) RoundedCornerShape(9.dp) else CircleShape)
                                            .background(Color.Black),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                            contentDescription = null,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (model.isTws) model.displayName else "${batteryLevel}% · ${model.displayName}",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (model.isTws) "$twsBatterySummary · $codecName" else "$codecName · $hoursText",
                                        color = Color(0xFFD1D5DB),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (previewPlatform == LivePreviewPlatform.PIXEL_LIVE_UPDATES ||
                                    previewPlatform == LivePreviewPlatform.SAMSUNG_NOW_BAR
                                ) {
                                    Spacer(Modifier.width(8.dp))
                                    Image(
                                        bitmap = badgeBmp,
                                        contentDescription = null,
                                        modifier = Modifier.size(34.dp)
                                    )
                                } else if (previewPlatform == LivePreviewPlatform.OPLUS_LIVE_ALERTS) {
                                    Spacer(Modifier.width(8.dp))
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_accentum_plus),
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(Color.White),
                                        modifier = Modifier.size(16.dp).align(Alignment.Top)
                                    )
                                }
                            }
                            // ProgressStyle bar with tracker icon
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(20.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x2EFFFFFF))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(fillFraction)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(batteryColor)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .background(batteryColor)
                                            .border(1.25.dp, Color(0x55FFFFFF), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                    }
                                    if (fillFraction < 0.98f) {
                                        Spacer(Modifier.weight((1f - fillFraction).coerceAtLeast(0.02f)))
                                    }
                                }
                            }
                        } else {
                            // Native Android 17+ MetricStyle visual preview (3 metrics + AOD badge, no largeIcon)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(if (previewPlatform == LivePreviewPlatform.SAMSUNG_NOW_BAR) RoundedCornerShape(7.dp) else CircleShape)
                                        .background(Color.Black),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = model.displayName,
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0x22FFFFFF))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "AOD",
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            val metricItems = if (model.isTws) {
                                listOf(
                                    "L" to "88%",
                                    caseWord to "64%",
                                    "R" to "82%"
                                )
                            } else {
                                listOf(
                                    stringResource(R.string.metric_battery_short) to "${batteryLevel}%",
                                    stringResource(R.string.metric_codec_short) to codecName,
                                    stringResource(R.string.metric_time_short) to shortHours
                                )
                            }
                            val metricWeights = if (model.isTws) {
                                listOf(1f, 1f, 1f)
                            } else {
                                listOf(0.78f, 1.47f, 0.75f)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                metricItems.forEachIndexed { idx, (mLabel, mVal) ->
                                    Column(
                                        modifier = Modifier.weight(metricWeights.getOrElse(idx) { 1f }),
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        Text(
                                            text = mLabel,
                                            color = Color(0xFF94A3B8),
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = mVal,
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Platform-authentic bottom ANC buttons
                        when (previewPlatform) {
                            LivePreviewPlatform.SAMSUNG_NOW_BAR -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val actions = listOf(
                                        if (ancMode == AncMode.ANC) "● ANC" else "ANC",
                                        if (ancMode == AncMode.TRANSPARENCY) "● $transShort" else transShort,
                                        if (ancMode == AncMode.OFF) "● $offShort" else offShort
                                    )
                                    actions.forEachIndexed { idx, label ->
                                        if (idx > 0) {
                                            Box(Modifier.width(1.dp).height(12.dp).background(Color(0x38FFFFFF)))
                                        }
                                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                            Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            LivePreviewPlatform.OPLUS_LIVE_ALERTS -> {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(ancOnBmp to "ANC", ancTransBmp to transShort, ancOffBmp to offShort).forEach { (bmp, label) ->
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CircleShape)
                                                .background(Color(0xFF252D40))
                                                .border(0.75.dp, Color(0x28FFFFFF), CircleShape)
                                                .padding(horizontal = 6.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Image(bitmap = bmp, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(label, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            else -> {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        (if (ancMode == AncMode.ANC) "● ANC" else "ANC") to (ancMode == AncMode.ANC),
                                        (if (ancMode == AncMode.TRANSPARENCY) "● $transShort" else transShort) to (ancMode == AncMode.TRANSPARENCY),
                                        (if (ancMode == AncMode.OFF) "● $offShort" else offShort) to (ancMode == AncMode.OFF)
                                    ).forEach { (label, active) ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CircleShape)
                                                .background(Color(0x0AFFFFFF))
                                                .border(1.dp, Color(0x409CA3AF), CircleShape)
                                                .padding(vertical = 6.dp, horizontal = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (active) Color(0xFFCADBFF) else Color(0xFFE5E7EB),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else when (previewPlatform) {
                LivePreviewPlatform.PIXEL_LIVE_UPDATES -> {
                    // Authentic Google Pixel Android 16/17 Live Updates card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF1A1D21))
                            .border(1.dp, Color(0x1EFFFFFF), RoundedCornerShape(22.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                        contentDescription = null,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (model.isTws) {
                                            if (!isNewStyle) twsBatterySummary else model.displayName
                                        } else {
                                            if (!isNewStyle) "${batteryLevel}%" else "${batteryLevel}% · ${model.displayName}"
                                        },
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (model.isTws) {
                                            if (!isNewStyle) {
                                                "${model.displayName} · $codecName"
                                            } else {
                                                "$twsBatterySummary\n$codecName · $hoursText"
                                            }
                                        } else if (!isNewStyle) {
                                            "${model.displayName} · $codecName"
                                        } else {
                                            "$codecName · $hoursText"
                                        },
                                        color = Color(0xFFD1D5DB),
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp,
                                        maxLines = if (!isNewStyle) 1 else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Image(
                                    bitmap = badgeBmp,
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val pixelButtons = listOf(
                                    Triple(AncMode.ANC, if (ancMode == AncMode.ANC) "● ANC" else "ANC", ancMode == AncMode.ANC),
                                    Triple(AncMode.TRANSPARENCY, if (ancMode == AncMode.TRANSPARENCY) "● $transShort" else transShort, ancMode == AncMode.TRANSPARENCY),
                                    Triple(AncMode.OFF, if (ancMode == AncMode.OFF) "● $offShort" else offShort, ancMode == AncMode.OFF)
                                )
                                pixelButtons.forEach { (_, label, active) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(Color(0x0AFFFFFF))
                                            .border(1.dp, Color(0x409CA3AF), CircleShape)
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (active) Color(0xFFCADBFF) else Color(0xFFE5E7EB),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LivePreviewPlatform.SAMSUNG_NOW_BAR -> {
                    // Authentic Samsung One UI 8/9 Now Bar card (squircle app icon, no right ring, flat divider actions)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF283446), Color(0xFF2F3640))
                                )
                            )
                            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(24.dp))
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                        contentDescription = null,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (model.isTws) {
                                            if (!isNewStyle) twsBatterySummary else model.displayName
                                        } else {
                                            if (!isNewStyle) "${batteryLevel}%" else "${batteryLevel}% · ${model.displayName}"
                                        },
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (model.isTws) {
                                            if (!isNewStyle) {
                                                "${model.displayName} · $codecName"
                                            } else {
                                                "$twsBatterySummary\n$codecName · $hoursText"
                                            }
                                        } else if (!isNewStyle) {
                                            "${model.displayName} · $codecName"
                                        } else {
                                            "$codecName · $hoursText"
                                        },
                                        color = Color(0xFFD5DCE8),
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp,
                                        maxLines = if (!isNewStyle) 1 else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val samsungActions = listOf(
                                    if (ancMode == AncMode.ANC) "● ANC" else "ANC",
                                    if (ancMode == AncMode.TRANSPARENCY) "● $transShort" else transShort,
                                    if (ancMode == AncMode.OFF) "● $offShort" else offShort,
                                    "App ↗"
                                )
                                samsungActions.forEachIndexed { idx, label ->
                                    if (idx > 0) {
                                        Box(
                                            modifier = Modifier
                                                .width(1.dp)
                                                .height(12.dp)
                                                .background(Color(0x38FFFFFF))
                                        )
                                    }
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LivePreviewPlatform.OPLUS_LIVE_ALERTS -> {
                    // Authentic ColorOS / OxygenOS / Realme UI Live Alerts card (left headphone ring, top-right glyph, filled glass ANC pills without bullet dot)
                    val activeAccentInt = remember(previewUiTheme) {
                        HeadphoneIconRenderer.resolveAppAccentColor(previewContext, previewUiTheme)
                    }
                    val ancOnBmp = remember(ancMode, activeAccentInt) {
                        HeadphoneIconRenderer.createAncButtonBitmap(
                            mode = AncMode.ANC,
                            isSelected = ancMode == AncMode.ANC,
                            activeAccentColor = activeAccentInt
                        ).asImageBitmap()
                    }
                    val ancTransBmp = remember(ancMode, activeAccentInt) {
                        HeadphoneIconRenderer.createAncButtonBitmap(
                            mode = AncMode.TRANSPARENCY,
                            isSelected = ancMode == AncMode.TRANSPARENCY,
                            activeAccentColor = activeAccentInt
                        ).asImageBitmap()
                    }
                    val ancOffBmp = remember(ancMode, activeAccentInt) {
                        HeadphoneIconRenderer.createAncButtonBitmap(
                            mode = AncMode.OFF,
                            isSelected = ancMode == AncMode.OFF,
                            activeAccentColor = activeAccentInt
                        ).asImageBitmap()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF06080D), Color(0xFF10172A))
                                )
                            )
                            .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(24.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    bitmap = badgeBmp,
                                    contentDescription = null,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (model.isTws) {
                                            if (!isNewStyle) "L 88% · R 82%" else model.displayName
                                        } else {
                                            if (!isNewStyle) "${batteryLevel}%" else "${batteryLevel}%"
                                        },
                                        color = Color.White,
                                        fontSize = if (!isNewStyle && !model.isTws) 16.sp else 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(1.dp))
                                    Text(
                                        text = if (model.isTws) {
                                            if (!isNewStyle) {
                                                "${model.displayName} · $codecName"
                                            } else {
                                                "$twsBatterySummary\n$codecName · $hoursText"
                                            }
                                        } else if (!isNewStyle) {
                                            "${model.displayName} · $codecName"
                                        } else {
                                            "${model.displayName} · $codecName\n$hoursText"
                                        },
                                        color = Color(0xFFE2E8F0),
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp,
                                        maxLines = if (!isNewStyle) 1 else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Image(
                                    painter = painterResource(id = R.drawable.ic_accentum_plus),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(Color.White),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.Top)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val oplusButtons = listOf(
                                    Triple(ancOnBmp, "ANC", ancMode == AncMode.ANC),
                                    Triple(ancTransBmp, transShort, ancMode == AncMode.TRANSPARENCY),
                                    Triple(ancOffBmp, offShort, ancMode == AncMode.OFF)
                                )
                                oplusButtons.forEach { (bmp, label, _) ->
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(Color(0xFF252D40))
                                            .border(0.75.dp, Color(0x28FFFFFF), CircleShape)
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = label,
                                            color = Color.White,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LivePreviewPlatform.HYPER_ISLAND -> Unit
            }
        } else Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF05070A))
                .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(16.dp))
                .padding(10.dp)
        ) {
            if (liveCardStyle == LiveCardStyle.METRICS) {
                val previewContext = LocalContext.current
                val previewUiTheme = LocalAppUiTheme.current
                val activeAccentInt = remember(previewUiTheme) {
                    HeadphoneIconRenderer.resolveAppAccentColor(previewContext, previewUiTheme)
                }
                val ancOnBmp = remember(ancMode, activeAccentInt) {
                    HeadphoneIconRenderer.createAncButtonBitmap(
                        mode = AncMode.ANC,
                        isSelected = ancMode == AncMode.ANC,
                        activeAccentColor = activeAccentInt
                    ).asImageBitmap()
                }
                val ancTransBmp = remember(ancMode, activeAccentInt) {
                    HeadphoneIconRenderer.createAncButtonBitmap(
                        mode = AncMode.TRANSPARENCY,
                        isSelected = ancMode == AncMode.TRANSPARENCY,
                        activeAccentColor = activeAccentInt
                    ).asImageBitmap()
                }
                val ancOffBmp = remember(ancMode, activeAccentInt) {
                    HeadphoneIconRenderer.createAncButtonBitmap(
                        mode = AncMode.OFF,
                        isSelected = ancMode == AncMode.OFF,
                        activeAccentColor = activeAccentInt
                    ).asImageBitmap()
                }
                val estHours = (batteryLevel / 100f * model.ratedHours).roundToInt()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = model.imageRes),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = model.fullTitle(model.displayName),
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (model.isTws && codecName.isNotBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = codecName,
                                color = Color(0xFFD5DCE8),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF1A202B))
                                    .border(0.8.dp, Color(0xFF394252), CircleShape)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (model.isTws) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF151B25))
                                    .border(0.8.dp, Color(0x24FFFFFF), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("L", color = Color(0xFF94A3B8), fontSize = 8.5.sp, maxLines = 1)
                                Text("88%", color = batteryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF151B25))
                                    .border(0.8.dp, Color(0x24FFFFFF), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(stringResource(R.string.tws_case_short), color = Color(0xFF94A3B8), fontSize = 8.5.sp, maxLines = 1)
                                Text("64%", color = batteryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF151B25))
                                    .border(0.8.dp, Color(0x24FFFFFF), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("R", color = Color(0xFF94A3B8), fontSize = 8.5.sp, maxLines = 1)
                                Text("82%", color = batteryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .weight(0.95f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF151B25))
                                    .border(0.8.dp, Color(0x24FFFFFF), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(stringResource(R.string.metric_battery_short), color = Color(0xFF94A3B8), fontSize = 8.5.sp, maxLines = 1)
                                Text("$batteryLevel%", color = batteryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(
                                    text = stringResource(R.string.hours_approx_fmt, estHours),
                                    color = Color(0xFF94A3B8),
                                    fontSize = 8.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1.15f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF151B25))
                                    .border(0.8.dp, Color(0x24FFFFFF), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(stringResource(R.string.metric_codec_short), color = Color(0xFF94A3B8), fontSize = 8.5.sp, maxLines = 1)
                                Text(
                                    text = codecName.ifBlank { "BT" },
                                    color = Color(0xFFF1F5F9),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text("48 kHz", color = Color(0xFF60A5FA), fontSize = 8.5.sp, maxLines = 1)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(0.95f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF151B25))
                                    .border(0.8.dp, Color(0x24FFFFFF), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("ANC", color = Color(0xFF94A3B8), fontSize = 8.5.sp, maxLines = 1)
                                Text(
                                    text = if (model.supportsAnc) stringResource(ancMode.shortLabelRes) else "—",
                                    color = Color(0xFFF1F5F9),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (model.supportsAnc) {
                                    Text("100%", color = Color(0xFF60A5FA), fontSize = 8.5.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (model.supportsAnc) {
                            Image(bitmap = ancOnBmp, contentDescription = null, modifier = Modifier.size(28.dp))
                            Image(bitmap = ancTransBmp, contentDescription = null, modifier = Modifier.size(28.dp))
                            Image(bitmap = ancOffBmp, contentDescription = null, modifier = Modifier.size(28.dp))
                        }
                        if (model.brand.companionAppName.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF171C25))
                                    .border(0.8.dp, Color(0xFF343C4A), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${model.brand.companionAppName} ↗",
                                    color = Color(0xFFEDF2F7),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else if (isNewStyle) {
                val previewContext = LocalContext.current
                val previewUiTheme = LocalAppUiTheme.current
                val activeAccentInt = remember(previewUiTheme) {
                    HeadphoneIconRenderer.resolveAppAccentColor(previewContext, previewUiTheme)
                }
                val ancOnBmp = remember(ancMode, activeAccentInt) {
                    HeadphoneIconRenderer.createAncButtonBitmap(
                        mode = AncMode.ANC,
                        isSelected = ancMode == AncMode.ANC,
                        activeAccentColor = activeAccentInt
                    ).asImageBitmap()
                }
                val ancTransBmp = remember(ancMode, activeAccentInt) {
                    HeadphoneIconRenderer.createAncButtonBitmap(
                        mode = AncMode.TRANSPARENCY,
                        isSelected = ancMode == AncMode.TRANSPARENCY,
                        activeAccentColor = activeAccentInt
                    ).asImageBitmap()
                }
                val ancOffBmp = remember(ancMode, activeAccentInt) {
                    HeadphoneIconRenderer.createAncButtonBitmap(
                        mode = AncMode.OFF,
                        isSelected = ancMode == AncMode.OFF,
                        activeAccentColor = activeAccentInt
                    ).asImageBitmap()
                }
                val estHours = (batteryLevel / 100f * model.ratedHours).roundToInt()
                val thirdLine = listOfNotNull(
                    stringResource(ancMode.fullLabelRes).takeIf { model.supportsAnc },
                    stringResource(R.string.hours_approx_fmt, estHours)
                ).joinToString(" · ")
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = model.imageRes),
                            contentDescription = null,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = model.fullTitle(model.displayName),
                                color = Color.White,
                                fontSize = 13.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "$batteryLevel%",
                                    color = batteryColor,
                                    fontSize = 13.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (codecName.isNotBlank()) {
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = codecName,
                                        color = Color(0xFFD5DCE8),
                                        fontSize = 9.5.sp,
                                        lineHeight = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0xFF1A202B))
                                            .border(0.8.dp, Color(0xFF394252), CircleShape)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = thirdLine,
                                color = Color(0xFF9AA4B5),
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (model.supportsAnc) {
                            Image(bitmap = ancOnBmp, contentDescription = null, modifier = Modifier.size(30.dp))
                            Image(bitmap = ancTransBmp, contentDescription = null, modifier = Modifier.size(30.dp))
                            Image(bitmap = ancOffBmp, contentDescription = null, modifier = Modifier.size(30.dp))
                        }
                        if (model.brand.companionAppName.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF171C25))
                                    .border(0.8.dp, Color(0xFF343C4A), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${model.brand.companionAppName} ↗",
                                    color = Color(0xFFEDF2F7),
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                val previewContext = LocalContext.current
                val previewUiTheme = LocalAppUiTheme.current
                val activeAccentInt = remember(previewUiTheme) {
                    HeadphoneIconRenderer.resolveAppAccentColor(previewContext, previewUiTheme)
                }
                val headphoneRingBmp = remember(model, batteryLevel, colorTheme) {
                    HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
                        context = previewContext,
                        model = model,
                        batteryPercentForRing = batteryLevel,
                        colorTheme = colorTheme,
                        sizePx = 144
                    ).asImageBitmap()
                }
                val singleAncBmp = remember(ancMode, activeAccentInt) {
                    HeadphoneIconRenderer.createAncButtonBitmap(
                        mode = ancMode,
                        isSelected = ancMode != AncMode.OFF,
                        activeAccentColor = activeAccentInt
                    ).asImageBitmap()
                }
                val estHours = (batteryLevel / 100f * model.ratedHours).roundToInt()
                val secondLine = buildString {
                    append(previewContext.getString(R.string.hours_approx_fmt, estHours))
                    if (codecName.isNotBlank()) {
                        append(" · ")
                        append(codecName)
                    } else if (model.supportsAnc) {
                        append(" · ")
                        append(ancMode.shortLabel(previewContext))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            bitmap = headphoneRingBmp,
                            contentDescription = null,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${model.displayName} · $batteryLevel%",
                                color = Color.White,
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = secondLine,
                                color = Color(0xFF94A3B8),
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (model.supportsAnc) {
                        Spacer(Modifier.width(10.dp))
                        Image(
                            bitmap = singleAncBmp,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LivePlatformStatusChipPreview(
    previewPlatform: LivePreviewPlatform,
    iconBmp: ImageBitmap,
    chipText: String
) {
    when (previewPlatform) {
        LivePreviewPlatform.OPLUS_LIVE_ALERTS -> {
            // ColorOS / OxygenOS / Realme UI: centered island around camera cutout
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF000000))
                    .border(1.dp, Color(0x2EFFFFFF), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = iconBmp,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF14171F))
                        .border(0.75.dp, Color(0x30FFFFFF), CircleShape)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = chipText,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        LivePreviewPlatform.SAMSUNG_NOW_BAR -> {
            // Samsung One UI 8/9 Now Bar status pill
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF1D293D))
                    .border(1.dp, Color(0x4560A5FA), CircleShape)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = iconBmp,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = chipText,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        else -> {
            // Google Pixel Android 16/17 Live Updates status chip (monochrome M3E pill)
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF0E1116))
                    .border(1.dp, Color(0x1EFFFFFF), CircleShape)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = iconBmp,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = chipText,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LiveUpdateStyleOptionPill(
    context: Context,
    model: HeadphoneModel,
    batteryLevel: Int,
    ancMode: AncMode,
    mode: BatteryDisplayMode,
    colorTheme: BatteryColorTheme,
    accentColor: Color,
    selected: Boolean,
    twsLayoutMode: TwsIslandLayoutMode = TwsIslandLayoutMode.SPLIT_BUDS,
    previewPlatform: LivePreviewPlatform = LivePreviewPlatform.PIXEL_LIVE_UPDATES,
    onClick: () -> Unit
) {
    val isTwsSplit = model.isTws && twsLayoutMode == TwsIslandLayoutMode.SPLIT_BUDS
    val monochromeForM3e = previewPlatform.isMonochromeM3e
    val iconBmp = remember(model, batteryLevel, mode, colorTheme, isTwsSplit, monochromeForM3e) {
        HeadphoneIconRenderer.createLiveUpdateSmallIconBitmap(
            context = context,
            model = model,
            mode = mode,
            batteryPercent = if (isTwsSplit) 82 else batteryLevel,
            isConnected = true,
            colorTheme = colorTheme,
            sizePx = 128,
            leftBattery = if (isTwsSplit) 88 else -1,
            rightBattery = if (isTwsSplit) 82 else -1,
            isTwsSplit = isTwsSplit,
            monochromeForM3e = monochromeForM3e
        ).asImageBitmap()
    }
    val chipText = if (isTwsSplit) {
        when (mode) {
            BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                if (model.supportsAnc) "88|82 ${stringResource(ancMode.shortLabelRes)}" else "L88 R82"
            BatteryDisplayMode.INSIDE_RING_ONLY ->
                if (model.supportsAnc) stringResource(ancMode.shortLabelRes) else "L88 R82"
            else -> "L88 R82"
        }
    } else {
        when (mode) {
            BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                if (model.supportsAnc) "$batteryLevel% ${stringResource(ancMode.shortLabelRes)}" else "$batteryLevel%"
            BatteryDisplayMode.INSIDE_RING_ONLY ->
                if (model.supportsAnc) stringResource(ancMode.shortLabelRes) else stringResource(R.string.hours_approx_short_fmt, 30)
            else -> "$batteryLevel%"
        }
    }
    val modeLabel = when (mode) {
        BatteryDisplayMode.HYPER_OS_BATTERY -> stringResource(R.string.display_hyperos_battery)
        BatteryDisplayMode.ONE_UI_BATTERY -> stringResource(R.string.display_oneui_battery)
        BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT -> stringResource(R.string.display_photo_ring)
        BatteryDisplayMode.LEFT_TEXT_CLEAN_RING -> stringResource(R.string.display_ring_anc)
        BatteryDisplayMode.INSIDE_RING_ONLY -> stringResource(R.string.display_inside_ring)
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
        LivePlatformStatusChipPreview(
            previewPlatform = previewPlatform,
            iconBmp = iconBmp,
            chipText = chipText
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = modeLabel,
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
private fun AodStyleOptionCard(
    context: Context,
    model: HeadphoneModel,
    batteryLevel: Int,
    ancMode: AncMode,
    codecName: String,
    displayMode: BatteryDisplayMode,
    colorTheme: BatteryColorTheme,
    aodStyle: AodDisplayStyle,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val aodBmp = remember(model, batteryLevel, displayMode, colorTheme) {
        HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
            context = context,
            model = model,
            batteryPercentForRing = if (displayMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) batteryLevel else null,
            colorTheme = colorTheme,
            sizePx = 128
        ).asImageBitmap()
    }
    val previewTitle = remember(context, model, batteryLevel, ancMode, codecName, aodStyle) {
        aodStyle.formatPreview(context, model, batteryLevel, ancMode, codecName)
    }
    val borderColor = if (selected) accentColor else Color(0x22FFFFFF)
    val bgColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = aodStyle.label(context),
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF000000))
                .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(22.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                bitmap = aodBmp,
                contentDescription = null,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = previewTitle,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TestModeModelRow(
    selectedModel: HeadphoneModel,
    onClick: () -> Unit
) {
    val caseWord = stringResource(R.string.tws_case_short)
    val subtitleText = if (selectedModel.isTws) {
        "TWS · L / $caseWord / R"
    } else {
        "Over-ear"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A0D13))
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = selectedModel.imageRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selectedModel.displayName,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun TestModeModelOverlayDialog(
    selectedModel: HeadphoneModel,
    accentColor: Color,
    onSelectModel: (HeadphoneModel) -> Unit,
    onDismiss: () -> Unit
) {
    val caseWord = stringResource(R.string.tws_case_short)
    val demoModels = listOf(
        HeadphoneModel.ACCENTUM_PLUS,
        HeadphoneModel.REDMI_BUDS_5_PRO
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(28.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.status_test_mode),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Live headphone preview at the top
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF07090D))
                    .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(22.dp))
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedModel.isTws) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            Triple(selectedModel.effectiveLeftBudRes, "L", 88),
                            Triple(selectedModel.effectiveCaseRes, caseWord, 64),
                            Triple(selectedModel.effectiveRightBudRes, "R", 82)
                        ).forEach { (imgRes, label, pct) ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Image(
                                    painter = painterResource(id = imgRes),
                                    contentDescription = label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(76.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .border(0.7.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 5.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(accentColor)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "$pct%",
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "${selectedModel.displayName} · ANC · LDAC",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Image(
                        painter = painterResource(id = selectedModel.imageRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(96.dp)
                    )
                    Text(
                        text = selectedModel.displayName,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF151C28))
                            .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "84% · ANC · aptX Adaptive",
                            color = Color(0xFFE2E8F0),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Selectable test models below
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                demoModels.forEach { demoModel ->
                    val selected = selectedModel == demoModel
                    val sub = if (demoModel.isTws) {
                        "TWS · L / $caseWord / R · ANC"
                    } else {
                        "Over-ear · ANC"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) accentColor else Color(0x22FFFFFF),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { onSelectModel(demoModel) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0A0D13))
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = demoModel.imageRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = demoModel.displayName,
                                    color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = sub,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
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
private fun NavigationBarOverlayDialog(
    showFloatingToggle: Boolean,
    isFloatingEnabled: Boolean,
    floatingSubtitle: String,
    onFloatingChange: (Boolean) -> Unit,
    supportsSideNav: Boolean,
    selectedPosition: FloatingBarPosition,
    onPositionChange: (FloatingBarPosition) -> Unit,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val effectivePos = if (!supportsSideNav) {
        FloatingBarPosition.BOTTOM
    } else if (!isFloatingEnabled && selectedPosition == FloatingBarPosition.BOTTOM) {
        FloatingBarPosition.LEFT
    } else {
        selectedPosition
    }
    val posOptions = if (isFloatingEnabled) {
        listOf(
            FloatingBarPosition.LEFT to stringResource(R.string.floating_nav_pos_left),
            FloatingBarPosition.BOTTOM to stringResource(R.string.floating_nav_pos_bottom),
            FloatingBarPosition.RIGHT to stringResource(R.string.floating_nav_pos_right)
        )
    } else {
        listOf(
            FloatingBarPosition.LEFT to stringResource(R.string.floating_nav_pos_left),
            FloatingBarPosition.RIGHT to stringResource(R.string.floating_nav_pos_right)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(28.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (supportsSideNav) stringResource(R.string.nav_position_title) else stringResource(R.string.floating_nav_title),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Live device & navigation bar preview at the top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF07090D))
                    .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(22.dp))
                    .padding(vertical = 18.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                val frameW = if (supportsSideNav) 224.dp else 132.dp
                val frameH = if (supportsSideNav) 136.dp else 174.dp
                Box(
                    modifier = Modifier
                        .width(frameW)
                        .height(frameH)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF10141C))
                        .border(1.5.dp, Color(0x33FFFFFF), RoundedCornerShape(18.dp))
                ) {
                    // Mock content cards inside the preview screen
                    val contentStartPad = if (supportsSideNav && effectivePos == FloatingBarPosition.LEFT) 42.dp else 12.dp
                    val contentEndPad = if (supportsSideNav && effectivePos == FloatingBarPosition.RIGHT) 42.dp else 12.dp
                    val contentBottomPad = if (effectivePos == FloatingBarPosition.BOTTOM) 42.dp else 12.dp
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = contentStartPad, end = contentEndPad, top = 12.dp, bottom = contentBottomPad),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1A202C))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.85f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1A202C))
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1A202C))
                            )
                        }
                    }

                    // Live Navigation Bar / Side Rail mockup
                    val navIcons = listOf(
                        Icons.Rounded.Headphones,
                        Icons.Rounded.Palette,
                        Icons.Rounded.Settings
                    )
                    if (effectivePos == FloatingBarPosition.BOTTOM) {
                        val barModifier = if (isFloatingEnabled) {
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E2634))
                                .border(1.dp, accentColor.copy(alpha = 0.55f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        } else {
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color(0xFF181E2A))
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        }
                        Row(
                            modifier = barModifier,
                            horizontalArrangement = if (isFloatingEnabled) Arrangement.spacedBy(10.dp) else Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            navIcons.forEachIndexed { idx, icon ->
                                val active = idx == 0
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (active) accentColor.copy(alpha = 0.28f) else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (active) accentColor else Color(0xFF94A3B8),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        val isLeft = effectivePos == FloatingBarPosition.LEFT
                        val railAlign = if (isLeft) Alignment.CenterStart else Alignment.CenterEnd
                        val railModifier = if (isFloatingEnabled) {
                            Modifier
                                .align(railAlign)
                                .padding(horizontal = 7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E2634))
                                .border(1.dp, accentColor.copy(alpha = 0.55f), CircleShape)
                                .padding(horizontal = 5.dp, vertical = 8.dp)
                        } else {
                            Modifier
                                .align(railAlign)
                                .fillMaxHeight()
                                .background(Color(0xFF181E2A))
                                .padding(horizontal = 7.dp, vertical = 12.dp)
                        }
                        Column(
                            modifier = railModifier,
                            verticalArrangement = if (isFloatingEnabled) Arrangement.spacedBy(8.dp) else Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            navIcons.forEachIndexed { idx, icon ->
                                val active = idx == 0
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (active) accentColor.copy(alpha = 0.28f) else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (active) accentColor else Color(0xFF94A3B8),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating bar toggle inside overlay
            if (showFloatingToggle) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    ToggleRow(
                        title = stringResource(R.string.floating_nav_title),
                        subtitle = floatingSubtitle,
                        checked = isFloatingEnabled,
                        onCheckedChange = onFloatingChange
                    )
                }
            }

            // Position options (shown on wide screens supporting side navigation)
            if (supportsSideNav) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    posOptions.forEach { (pos, label) ->
                        val selected = effectivePos == pos
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) accentColor else Color(0x22FFFFFF),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { onPositionChange(pos) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun TwsLayoutOptionCard(
    context: Context,
    model: HeadphoneModel,
    displayMode: BatteryDisplayMode,
    ancMode: AncMode = AncMode.ANC,
    colorTheme: BatteryColorTheme,
    layoutMode: TwsIslandLayoutMode,
    previewPlatform: LivePreviewPlatform = LivePreviewPlatform.HYPER_ISLAND,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val effectiveSplitMode = if (displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING) {
        BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT
    } else {
        displayMode
    }
    val leftBudBmp = remember(model, effectiveSplitMode, colorTheme) {
        when (effectiveSplitMode) {
            BatteryDisplayMode.HYPER_OS_BATTERY ->
                HeadphoneIconRenderer.createHyperOsBatteryBitmap(88, colorTheme)
            BatteryDisplayMode.ONE_UI_BATTERY ->
                HeadphoneIconRenderer.createOneUiBatteryBitmap(88, colorTheme)
            BatteryDisplayMode.INSIDE_RING_ONLY ->
                HeadphoneIconRenderer.createBatteryRingBitmap(88, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
            else ->
                HeadphoneIconRenderer.createSingleBudBadgeBitmap(
                    context = context,
                    budResId = model.effectiveLeftBudRes,
                    batteryPercentForRing = 88,
                    colorTheme = colorTheme,
                    sizePx = 128
                )
        }.asImageBitmap()
    }
    val rightBudBmp = remember(model, effectiveSplitMode, colorTheme) {
        when (effectiveSplitMode) {
            BatteryDisplayMode.HYPER_OS_BATTERY ->
                HeadphoneIconRenderer.createHyperOsBatteryBitmap(82, colorTheme)
            BatteryDisplayMode.ONE_UI_BATTERY ->
                HeadphoneIconRenderer.createOneUiBatteryBitmap(82, colorTheme)
            BatteryDisplayMode.INSIDE_RING_ONLY ->
                HeadphoneIconRenderer.createBatteryRingBitmap(82, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
            else ->
                HeadphoneIconRenderer.createSingleBudBadgeBitmap(
                    context = context,
                    budResId = model.effectiveRightBudRes,
                    batteryPercentForRing = 82,
                    colorTheme = colorTheme,
                    sizePx = 128
                )
        }.asImageBitmap()
    }
    val compactLeftBmp = remember(model, displayMode, colorTheme) {
        HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
            context = context,
            model = model,
            batteryPercentForRing = if (displayMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) 82 else null,
            colorTheme = colorTheme,
            sizePx = 128
        ).asImageBitmap()
    }
    val compactRightBmp = remember(displayMode, colorTheme) {
        when (displayMode) {
            BatteryDisplayMode.HYPER_OS_BATTERY ->
                HeadphoneIconRenderer.createHyperOsBatteryBitmap(82, colorTheme)
            BatteryDisplayMode.ONE_UI_BATTERY ->
                HeadphoneIconRenderer.createOneUiBatteryBitmap(82, colorTheme)
            BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT ->
                HeadphoneIconRenderer.createPercentTextBitmap(82, colorTheme, 128)
            BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                HeadphoneIconRenderer.createBatteryRingBitmap(82, showTextInside = false, colorTheme = colorTheme, sizePx = 128)
            BatteryDisplayMode.INSIDE_RING_ONLY ->
                HeadphoneIconRenderer.createBatteryRingBitmap(82, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
        }.asImageBitmap()
    }

    val borderColor = if (selected) accentColor else Color(0x22FFFFFF)
    val bgColor = MaterialTheme.colorScheme.surfaceVariant
    val subtitleRes = if (layoutMode == TwsIslandLayoutMode.SPLIT_BUDS) {
        R.string.tws_layout_split_sub
    } else {
        R.string.tws_layout_compact_sub
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = layoutMode.label(context),
                    color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
                Text(
                    text = stringResource(subtitleRes),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }

        // Mini-pill preview
        if (previewPlatform.isLiveMode) {
            val isSplit = layoutMode == TwsIslandLayoutMode.SPLIT_BUDS
            val monochromeForM3e = previewPlatform.isMonochromeM3e
            val liveIconBmp = remember(model, displayMode, colorTheme, isSplit, monochromeForM3e) {
                HeadphoneIconRenderer.createLiveUpdateSmallIconBitmap(
                    context = context,
                    model = model,
                    mode = displayMode,
                    batteryPercent = 82,
                    isConnected = true,
                    colorTheme = colorTheme,
                    sizePx = 128,
                    leftBattery = if (isSplit) 88 else -1,
                    rightBattery = if (isSplit) 82 else -1,
                    isTwsSplit = isSplit,
                    monochromeForM3e = monochromeForM3e
                ).asImageBitmap()
            }
            val liveChipText = if (isSplit) {
                when (displayMode) {
                    BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                        if (model.supportsAnc) "88|82 ${stringResource(ancMode.shortLabelRes)}" else "L88 R82"
                    BatteryDisplayMode.INSIDE_RING_ONLY ->
                        if (model.supportsAnc) stringResource(ancMode.shortLabelRes) else "L88 R82"
                    else -> "L88 R82"
                }
            } else {
                when (displayMode) {
                    BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                        if (model.supportsAnc) "82% ${stringResource(ancMode.shortLabelRes)}" else "82%"
                    BatteryDisplayMode.INSIDE_RING_ONLY ->
                        if (model.supportsAnc) stringResource(ancMode.shortLabelRes) else "82%"
                    else -> "82%"
                }
            }
            LivePlatformStatusChipPreview(
                previewPlatform = previewPlatform,
                iconBmp = liveIconBmp,
                chipText = liveChipText
            )
        } else Row(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF000000))
                .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(22.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (layoutMode == TwsIslandLayoutMode.SPLIT_BUDS) {
                val isWidePill = effectiveSplitMode == BatteryDisplayMode.HYPER_OS_BATTERY ||
                    effectiveSplitMode == BatteryDisplayMode.ONE_UI_BATTERY
                val leftText = if (effectiveSplitMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) "88%" else "L"
                val rightText = if (effectiveSplitMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) "82%" else "R"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Image(
                        bitmap = leftBudBmp,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = if (isWidePill) Modifier.width(36.dp).height(22.dp) else Modifier.size(26.dp)
                    )
                    Text(
                        text = leftText,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1A1A))
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = rightText,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Image(
                        bitmap = rightBudBmp,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = if (isWidePill) Modifier.width(36.dp).height(22.dp) else Modifier.size(26.dp)
                    )
                }
            } else {
                Image(
                    bitmap = compactLeftBmp,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1A1A))
                )
                Image(
                    bitmap = compactRightBmp,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(24.dp)
                )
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
    isTwsSplit: Boolean = false,
    onClick: () -> Unit
) {
    val leftBmp = remember(model, batteryLevel, mode, colorTheme, isTwsSplit) {
        if (isTwsSplit) {
            when (mode) {
                BatteryDisplayMode.HYPER_OS_BATTERY ->
                    HeadphoneIconRenderer.createHyperOsBatteryBitmap(batteryLevel, colorTheme)
                BatteryDisplayMode.ONE_UI_BATTERY ->
                    HeadphoneIconRenderer.createOneUiBatteryBitmap(batteryLevel, colorTheme)
                BatteryDisplayMode.INSIDE_RING_ONLY ->
                    HeadphoneIconRenderer.createBatteryRingBitmap(batteryLevel, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
                else ->
                    HeadphoneIconRenderer.createSingleBudBadgeBitmap(
                        context = context,
                        budResId = model.effectiveLeftBudRes,
                        batteryPercentForRing = batteryLevel,
                        colorTheme = colorTheme,
                        sizePx = 128
                    )
            }
        } else {
            HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
                context = context,
                model = model,
                batteryPercentForRing = if (mode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) batteryLevel else null,
                colorTheme = colorTheme,
                sizePx = 128
            )
        }.asImageBitmap()
    }
    val rightBmp = remember(model, batteryLevel, mode, colorTheme, isTwsSplit) {
        if (isTwsSplit) {
            when (mode) {
                BatteryDisplayMode.HYPER_OS_BATTERY ->
                    HeadphoneIconRenderer.createHyperOsBatteryBitmap(batteryLevel, colorTheme)
                BatteryDisplayMode.ONE_UI_BATTERY ->
                    HeadphoneIconRenderer.createOneUiBatteryBitmap(batteryLevel, colorTheme)
                BatteryDisplayMode.INSIDE_RING_ONLY ->
                    HeadphoneIconRenderer.createBatteryRingBitmap(batteryLevel, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
                else ->
                    HeadphoneIconRenderer.createSingleBudBadgeBitmap(
                        context = context,
                        budResId = model.effectiveRightBudRes,
                        batteryPercentForRing = batteryLevel,
                        colorTheme = colorTheme,
                        sizePx = 128
                    )
            }
        } else {
            when (mode) {
                BatteryDisplayMode.HYPER_OS_BATTERY ->
                    HeadphoneIconRenderer.createHyperOsBatteryBitmap(batteryLevel, colorTheme)
                BatteryDisplayMode.ONE_UI_BATTERY ->
                    HeadphoneIconRenderer.createOneUiBatteryBitmap(batteryLevel, colorTheme)
                BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT ->
                    HeadphoneIconRenderer.createPercentTextBitmap(batteryLevel, colorTheme, 128)
                BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                    HeadphoneIconRenderer.createBatteryRingBitmap(batteryLevel, showTextInside = false, colorTheme = colorTheme, sizePx = 128)
                BatteryDisplayMode.INSIDE_RING_ONLY ->
                    HeadphoneIconRenderer.createBatteryRingBitmap(batteryLevel, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
            }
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
            val isWidePill = mode == BatteryDisplayMode.HYPER_OS_BATTERY ||
                mode == BatteryDisplayMode.ONE_UI_BATTERY
            if (isTwsSplit) {
                val leftSplitLabel = if (mode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) "$batteryLevel%" else "L"
                val rightSplitLabel = if (mode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) "$batteryLevel%" else "R"
                Image(
                    bitmap = leftBmp,
                    contentDescription = null,
                    modifier = if (isWidePill) Modifier.width(36.dp).height(22.dp) else Modifier.size(26.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = leftSplitLabel,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF151922))
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = rightSplitLabel,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(5.dp))
                Image(
                    bitmap = rightBmp,
                    contentDescription = null,
                    modifier = if (isWidePill) Modifier.width(36.dp).height(22.dp) else Modifier.size(26.dp)
                )
            } else {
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
                    modifier = if (isWidePill) {
                        Modifier.width(42.dp).height(26.dp)
                    } else {
                        Modifier.size(30.dp)
                    }
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = mode.shortTitleRes?.let { stringResource(it) } ?: mode.shortTitle,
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
            .padding(horizontal = 4.dp, vertical = 8.dp),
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
            fontSize = 10.sp,
            lineHeight = 12.sp,
            textAlign = TextAlign.Center,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HyperIslandPreview(
    context: Context,
    state: HeadphoneState,
    displayMode: BatteryDisplayMode,
    colorTheme: BatteryColorTheme,
    expandFractionProvider: () -> Float = { 0f },
    onToggleExpand: () -> Unit = {}
) {
    val isConnected = state.isConnected
    val displayLevel = if (state.batteryLevel in 0..100) state.batteryLevel else -1
    val codecLabel = state.effectiveCodecLabel
    val f = expandFractionProvider().coerceIn(0f, 1f)

    val leftBmp = remember(isConnected, state.model, displayLevel, displayMode, colorTheme) {
        if (!isConnected) {
            HeadphoneIconRenderer.createDisconnectedHeadphoneBadgeBitmap(context, sizePx = 144)
        } else {
            HeadphoneIconRenderer.createHeadphoneBadgeBitmap(
                context = context,
                model = state.model,
                batteryPercentForRing = if (displayMode == BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT) displayLevel else null,
                colorTheme = colorTheme,
                sizePx = 144
            )
        }.asImageBitmap()
    }

    val rightBmp = remember(isConnected, displayLevel, displayMode, colorTheme) {
        if (!isConnected) {
            HeadphoneIconRenderer.createDisconnectedCrossBadgeBitmap(sizePx = 128)
        } else {
            when (displayMode) {
                BatteryDisplayMode.HYPER_OS_BATTERY ->
                    HeadphoneIconRenderer.createHyperOsBatteryBitmap(displayLevel, colorTheme)
                BatteryDisplayMode.ONE_UI_BATTERY ->
                    HeadphoneIconRenderer.createOneUiBatteryBitmap(displayLevel, colorTheme)
                BatteryDisplayMode.RING_AROUND_ICON_RIGHT_TEXT ->
                    HeadphoneIconRenderer.createPercentTextBitmap(displayLevel, colorTheme, 128)
                BatteryDisplayMode.LEFT_TEXT_CLEAN_RING ->
                    HeadphoneIconRenderer.createBatteryRingBitmap(displayLevel, showTextInside = false, colorTheme = colorTheme, sizePx = 128)
                BatteryDisplayMode.INSIDE_RING_ONLY ->
                    HeadphoneIconRenderer.createBatteryRingBitmap(displayLevel, showTextInside = true, colorTheme = colorTheme, sizePx = 128)
            }
        }.asImageBitmap()
    }

    val tokens = DesignSystem.forTheme(LocalAppUiTheme.current, context)
    val islandColor = Color(HeadphoneIconRenderer.batteryColor(displayLevel, colorTheme))
    val ringColor = if (isConnected) islandColor else Color(tokens.onSurfaceVariant).copy(alpha = 0.35f)
    val sweepAngle = if (isConnected && displayLevel in 0..100) (displayLevel / 100f) * 360f else 0f
    val previewShape = RoundedCornerShape(lerp(tokens.cardCornerDp.dp, 24.dp, f))
    val compactAlpha = (1f - f * 2.2f).coerceIn(0f, 1f)
    val expandedAlpha = ((f - 0.16f) / 0.84f).coerceIn(0f, 1f)
    val interactionSource = remember { MutableInteractionSource() }

    val heroTitle = if (isConnected) {
        state.deviceName.ifBlank { state.model.fullTitle() }
    } else {
        stringResource(R.string.status_disconnected)
    }
    val btStatusText = if (isConnected) {
        codecLabel.ifBlank { stringResource(R.string.status_connected) }
    } else {
        stringResource(R.string.status_headphones_disconnected)
    }
    val ancLabel = if (isConnected && state.model.supportsAnc) {
        state.ancDisplayShortLabel(LocalContext.current)
    } else {
        ""
    }
    val isAncOff = if (state.model.brand == HeadphoneBrand.SENNHEISER) {
        state.sennheiserNoiseMode == SennheiserNoiseMode.OFF
    } else {
        state.ancMode == AncMode.OFF
    }
    val ancTint = if (isAncOff) Color(tokens.onSurfaceVariant) else islandColor

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(lerp(72.dp, if (state.isTws) 292.dp else 270.dp, f))
            .clip(previewShape)
            .background(Color(tokens.islandBackground))
            .border(1.dp, Color(tokens.islandStroke), previewShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onToggleExpand
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        // Compact Hyper Island preview
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = compactAlpha }
        ) {
            Image(
                bitmap = leftBmp,
                contentDescription = if (isConnected) state.model.displayName else stringResource(R.string.status_disconnected),
                modifier = Modifier.size(46.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        !isConnected -> stringResource(R.string.status_disconnected)
                        displayMode == BatteryDisplayMode.LEFT_TEXT_CLEAN_RING && displayLevel in 0..100 ->
                            "$displayLevel% · ${state.model.displayName}"
                        else -> state.model.displayName
                    },
                    color = Color(tokens.onSurface),
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (!isConnected) {
                        stringResource(R.string.status_headphones_disconnected)
                    } else {
                        listOfNotNull(
                            ancLabel.takeIf { it.isNotBlank() },
                            codecLabel.takeIf { it.isNotBlank() },
                            if (displayLevel in 0..100) stringResource(R.string.hours_approx_fmt, state.estimatedHoursLeft) else null
                        ).joinToString(" · ")
                    },
                    color = Color(tokens.onSurfaceVariant),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Image(
                bitmap = rightBmp,
                contentDescription = if (isConnected && displayLevel in 0..100) stringResource(R.string.battery_desc_fmt, displayLevel) else stringResource(R.string.status_disconnected),
                modifier = if (isConnected && (
                        displayMode == BatteryDisplayMode.HYPER_OS_BATTERY ||
                            displayMode == BatteryDisplayMode.ONE_UI_BATTERY
                        )
                ) {
                    Modifier.width(56.dp).height(34.dp)
                } else {
                    Modifier.size(44.dp)
                }
            )
        }

        // Expanded Smart Control-style showcase (measured once at target height, revealed via graphicsLayer)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(align = Alignment.Top, unbounded = true)
                .padding(vertical = 16.dp)
                .graphicsLayer {
                    alpha = expandedAlpha
                    val sc = 0.94f + 0.06f * expandedAlpha
                    scaleX = sc
                    scaleY = sc
                }
        ) {
            if (state.isTws) {
                val leftPct = if (!isConnected) -1 else if (state.leftBattery in 0..100) state.leftBattery else displayLevel
                val rightPct = if (!isConnected) -1 else if (state.rightBattery in 0..100) state.rightBattery else displayLevel
                val casePct = if (!isConnected) -1 else state.caseBattery
                val caseTitle = stringResource(R.string.tws_case_short)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(166.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        Triple(state.model.effectiveLeftBudRes, "L", Pair(leftPct, state.leftCharging)),
                        Triple(state.model.effectiveCaseRes, caseTitle, Pair(casePct, state.caseCharging)),
                        Triple(state.model.effectiveRightBudRes, "R", Pair(rightPct, state.rightCharging))
                    ).forEach { (imgRes, label, battPair) ->
                        val (pct, charging) = battPair
                        val itemColor = if (pct in 0..100) {
                            Color(HeadphoneIconRenderer.batteryColor(pct, colorTheme))
                        } else {
                            Color(tokens.onSurfaceVariant)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = imgRes),
                                contentDescription = label,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(98.dp)
                                    .graphicsLayer { alpha = if (isConnected) 1f else 0.55f }
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .border(0.7.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(itemColor)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    color = Color(tokens.onSurfaceVariant),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (pct in 0..100) "${pct}%${if (charging) "⚡" else ""}" else "—",
                                    color = Color(tokens.onSurface),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = state.model.imageRes),
                        contentDescription = heroTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(154.dp)
                            .graphicsLayer { alpha = if (isConnected) 1f else 0.55f }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = heroTitle,
                    color = Color(tokens.onSurface),
                    fontSize = 18.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (ancLabel.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ancTint.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = ancLabel,
                            color = ancTint,
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (state.isUsbAudio) Icons.Rounded.Usb else Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        tint = if (isConnected) islandColor else Color(tokens.onSurfaceVariant),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = btStatusText,
                        color = if (isConnected) islandColor else Color(tokens.onSurfaceVariant),
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 2.8.dp.toPx()
                            val inset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)
                            drawArc(
                                color = Color.White.copy(alpha = 0.16f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx)
                            )
                            if (sweepAngle > 0f) {
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = sweepAngle,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = null,
                            tint = if (isConnected) Color(tokens.onSurface) else Color(tokens.onSurfaceVariant),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isConnected && displayLevel in 0..100) "$displayLevel%" else "—",
                        color = Color(tokens.onSurface),
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    val oneUi = LocalAppUiTheme.current == AppUiTheme.ONE_UI
    if (oneUi) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OneUiSectionLabel(title)
            OneUiCardGroup {
                Column(modifier = Modifier.padding(16.dp)) {
                    content()
                }
            }
        }
        return
    }
    val isExpressive = LocalAppUiTheme.current == AppUiTheme.MATERIAL_YOU
    if (isExpressive) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    content()
                }
            }
        }
        return
    }
    val shape = RoundedCornerShape(20.dp)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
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

private fun expressiveTileShape(index: Int, count: Int): RoundedCornerShape {
    return when {
        count <= 1 -> RoundedCornerShape(24.dp)
        index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        index == count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
        else -> RoundedCornerShape(6.dp)
    }
}

@Composable
private fun ExpressiveSegmentedGroup(
    title: String,
    items: List<@Composable () -> Unit>
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
            items.forEachIndexed { index, itemContent ->
                val tileShape = expressiveTileShape(index, items.size)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(tileShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    itemContent()
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Text(
            value,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    onLabelClick: (() -> Unit)? = null
) {
    val alpha = if (enabled) 1f else 0.48f
    val context = LocalContext.current
    val view = LocalView.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (onLabelClick != null) {
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = enabled) {
                                performSystemHaptic(context, view, stronger = false)
                                onLabelClick()
                            }
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                    } else {
                        Modifier
                    }
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            if (onLabelClick != null) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "›",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f * alpha),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        if (onLabelClick != null) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .width(1.dp)
                    .height(24.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
            )
        } else {
            Spacer(Modifier.width(12.dp))
        }
        ThemedSwitch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LowBatteryAlertConfigDialog(
    uiTheme: AppUiTheme,
    stepMode: String,
    modelUsesStep10ByDefault: Boolean,
    modelDisplayName: String,
    thresholds5: List<Int>,
    thresholds10: List<Int>,
    onStepModeChange: (String) -> Unit,
    onThresholds5Change: (List<Int>) -> Unit,
    onThresholds10Change: (List<Int>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isOneUi = uiTheme == AppUiTheme.ONE_UI
    val isScp = uiTheme == AppUiTheme.SMART_CONTROL
    val isM3E = uiTheme == AppUiTheme.MATERIAL_YOU
    val isHyperSheet = !isOneUi && !isScp && !isM3E

    val accent = when {
        isScp -> Color(0xFF009CDE)
        isOneUi -> Color(0xFF3E91FF)
        isM3E -> MaterialTheme.colorScheme.primary
        else -> Color(0xFF007BE5)
    }
    val cardShape = when {
        isHyperSheet -> RoundedCornerShape(32.dp)
        isScp -> RoundedCornerShape(20.dp)
        else -> RoundedCornerShape(28.dp)
    }
    val cardBg = when {
        isHyperSheet -> Color(0xE81E1F23)
        isOneUi -> Color(0xEA1B1D24)
        isScp -> Color(0xF00E1014)
        else -> MaterialTheme.colorScheme.surface
    }
    val cardBorder = when {
        isHyperSheet -> Color(0x18FFFFFF)
        isOneUi -> Color(0x24FFFFFF)
        isScp -> Color(0xFF232830)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    }
    val chipCorner = when {
        isOneUi -> 20.dp
        isScp -> 10.dp
        isM3E -> 16.dp
        else -> 14.dp
    }
    val tileBg = when {
        isHyperSheet -> Color(0xFF2B2C32)
        isOneUi -> Color(0x22FFFFFF)
        isScp -> Color(0xFF161A20)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }

    val effectiveStep = when (stepMode) {
        AppPreferences.STEP_MODE_5 -> 5
        AppPreferences.STEP_MODE_10 -> 10
        else -> if (modelUsesStep10ByDefault) 10 else 5
    }
    val allowedValues = if (effectiveStep == 10) AppPreferences.ALLOWED_THRESHOLDS_10 else AppPreferences.ALLOWED_THRESHOLDS_5
    val activeValues = if (effectiveStep == 10) thresholds10 else thresholds5

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isHyperSheet) 36.dp else 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = if (isHyperSheet) 360.dp else 400.dp)
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(cardBg)
                    .border(1.dp, cardBorder, cardShape)
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.low_batt_title),
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.low_batt_thresholds),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "$effectiveStep%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.low_batt_step),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val modes = listOf(
                            AppPreferences.STEP_MODE_AUTO to stringResource(R.string.theme_auto_label),
                            AppPreferences.STEP_MODE_5 to "5%",
                            AppPreferences.STEP_MODE_10 to "10%"
                        )
                        modes.forEach { (modeKey, label) ->
                            val selected = stepMode == modeKey
                            val shape = RoundedCornerShape(chipCorner)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(shape)
                                    .background(
                                        when {
                                            selected && (isOneUi || isScp || isM3E) -> accent
                                            selected -> accent.copy(alpha = 0.24f)
                                            else -> tileBg
                                        }
                                    )
                                    .then(
                                        if (isHyperSheet) {
                                            Modifier.border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) accent else Color(0x22FFFFFF),
                                                shape = shape
                                            )
                                        } else Modifier
                                    )
                                    .clickable {
                                        performSystemHaptic(context, view, stronger = false)
                                        onStepModeChange(modeKey)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                    if (stepMode == AppPreferences.STEP_MODE_AUTO) {
                        Text(
                            text = if (modelUsesStep10ByDefault) {
                                stringResource(R.string.low_batt_hint_10_fmt, modelDisplayName)
                            } else {
                                stringResource(R.string.low_batt_hint_5_fmt, modelDisplayName)
                            },
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            color = Color.White.copy(alpha = 0.56f)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.low_batt_show_at),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allowedValues.forEach { pct ->
                            val selected = pct in activeValues
                            val shape = RoundedCornerShape(chipCorner)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(shape)
                                    .background(if (selected) accent else tileBg)
                                    .clickable {
                                        performSystemHaptic(context, view, stronger = false)
                                        val next = if (selected) {
                                            if (activeValues.size > 1) activeValues - pct else activeValues
                                        } else {
                                            (activeValues + pct).distinct().sortedDescending()
                                        }
                                        if (effectiveStep == 10) onThresholds10Change(next)
                                        else onThresholds5Change(next)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$pct%",
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.76f)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(if (isScp) 10.dp else 21.dp))
                        .background(if (isHyperSheet) Color(0xFF2E3037) else accent)
                        .clickable {
                            performSystemHaptic(context, view, stronger = false)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.btn_done),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandableSectionCard(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val uiTheme = LocalAppUiTheme.current
    val accent = MaterialTheme.colorScheme.primary
    val arrowRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "expandChevron"
    )
    val cardShape = when (uiTheme) {
        AppUiTheme.ONE_UI -> RoundedCornerShape(26.dp)
        AppUiTheme.MATERIAL_YOU -> RoundedCornerShape(24.dp)
        else -> RoundedCornerShape(22.dp)
    }
    val borderCol = when {
        expanded -> accent.copy(alpha = 0.45f)
        uiTheme == AppUiTheme.MATERIAL_YOU -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        else -> Color(0x16FFFFFF)
    }
    val cardBg = MaterialTheme.colorScheme.surface

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardBg)
            .border(0.8.dp, borderCol, cardShape)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.88f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (!expanded) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = summary,
                        color = accent,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = arrowRot }
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(180)) + expandVertically(
                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 16.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    ok: Boolean,
    optional: Boolean = false,
    highlighted: Boolean = false,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null
) {
    val isActionLink = onClick != null && !ok
    val accent = MaterialTheme.colorScheme.primary
    val highlightBg by animateColorAsState(
        targetValue = if (highlighted) accent.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "diagHighlightBg"
    )
    val highlightBorder by animateColorAsState(
        targetValue = if (highlighted) accent.copy(alpha = 0.72f) else Color.Transparent,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "diagHighlightBorder"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(highlightBg)
            .then(
                if (highlighted) Modifier.border(1.2.dp, highlightBorder, RoundedCornerShape(12.dp))
                else Modifier
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 7.dp, horizontal = if (highlighted) 8.dp else 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isExprDiag = LocalAppUiTheme.current == AppUiTheme.MATERIAL_YOU
        val iconVector = when {
            ok -> Icons.Rounded.CheckCircle
            optional -> Icons.Rounded.Close
            else -> Icons.Rounded.Warning
        }
        val iconTint = when {
            isExprDiag && ok -> MaterialTheme.colorScheme.primary
            optional -> Color(0xFF7D828C)
            isExprDiag -> MaterialTheme.colorScheme.onSurfaceVariant
            ok -> Color(0xFF34C759)
            else -> Color(0xFFFF9F0A)
        }
        Icon(
            imageVector = iconVector,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = if (onClick != null || highlighted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            color = if (isActionLink) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = if (isActionLink) FontWeight.SemiBold else FontWeight.Medium
        )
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
private fun ThemedSideNavRail(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    bgColor: Color,
    cardColor: Color,
    pagePosition: Float = selectedTab.ordinal.toFloat(),
    onScrubPosition: ((Float) -> Unit)? = null,
    expanded: Boolean = false,
    onToggleExpand: () -> Unit = {},
    isFloatingBarMode: Boolean = false,
    onRightSide: Boolean = false
) {
    val navContext = LocalContext.current
    val navView = LocalView.current
    val uiTheme = LocalAppUiTheme.current
    val density = LocalDensity.current
    val navItems = listOf(
        Triple(AppTab.STATS, Icons.Rounded.Headphones, stringResource(AppTab.STATS.labelRes)),
        Triple(AppTab.APPEARANCE, Icons.Rounded.Palette, stringResource(AppTab.APPEARANCE.labelRes)),
        Triple(AppTab.SETTINGS, Icons.Rounded.Settings, stringResource(AppTab.SETTINGS.labelRes))
    )
    val navCount = navItems.size
    val clampedPagePos = pagePosition.coerceIn(0f, (navCount - 1).toFloat())
    val latestPagePos by rememberUpdatedState(clampedPagePos)
    val latestSelectedTab by rememberUpdatedState(selectedTab)
    val latestSelectTab by rememberUpdatedState(onSelectTab)
    val latestScrub by rememberUpdatedState(onScrubPosition)

    // Measure longest localized label so expanded panel / capsule fits tightly with zero wasted width
    val textMeasurer = rememberTextMeasurer()
    val maxLabelWidthDp = remember(navItems, density) {
        val maxPx = navItems.maxOf { (_, _, lbl) ->
            textMeasurer.measure(
                text = lbl,
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            ).size.width
        }
        with(density) { maxPx.toDp() }
    }
    val expandedCapsuleWidth = (maxLabelWidthDp + 84.dp).coerceIn(144.dp, 240.dp)
    val expandedDockedWidth = (maxLabelWidthDp + 96.dp).coerceIn(156.dp, 252.dp)

    val animatedIndicatorPos by animateFloatAsState(
        targetValue = clampedPagePos,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMedium),
        label = "railGlidePos"
    )

    val slotStepPx = with(density) { 56.dp.toPx() }
    val flickThresholdPx = with(density) { 24.dp.toPx() }
    var dragStartPos by remember { mutableFloatStateOf(0f) }
    var accumulatedDy by remember { mutableFloatStateOf(0f) }
    var lastHapticSlot by remember { mutableIntStateOf(selectedTab.ordinal) }
    var currentScrubPos by remember { mutableFloatStateOf(selectedTab.ordinal.toFloat()) }

    val verticalSwipeModifier = Modifier.pointerInput(navCount) {
        detectVerticalDragGestures(
            onDragStart = {
                dragStartPos = latestPagePos
                accumulatedDy = 0f
                currentScrubPos = latestPagePos
                lastHapticSlot = latestSelectedTab.ordinal
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                accumulatedDy += dragAmount
                val newPos = (dragStartPos + accumulatedDy / slotStepPx)
                    .coerceIn(0f, (navCount - 1).toFloat())
                currentScrubPos = newPos
                latestScrub?.invoke(newPos)
                val slot = newPos.roundToInt().coerceIn(0, navCount - 1)
                if (slot != lastHapticSlot) {
                    lastHapticSlot = slot
                    performSystemHaptic(navContext, navView, stronger = false)
                }
            },
            onDragEnd = {
                val startSlot = dragStartPos.roundToInt().coerceIn(0, navCount - 1)
                var targetSlot = currentScrubPos.roundToInt().coerceIn(0, navCount - 1)
                if (targetSlot == startSlot && kotlin.math.abs(accumulatedDy) >= flickThresholdPx) {
                    targetSlot = (startSlot + if (accumulatedDy > 0f) 1 else -1).coerceIn(0, navCount - 1)
                }
                if (targetSlot != latestSelectedTab.ordinal) {
                    performSystemHaptic(navContext, navView, stronger = false)
                }
                latestSelectTab(AppTab.entries[targetSlot])
                accumulatedDy = 0f
            },
            onDragCancel = {
                accumulatedDy = 0f
                latestSelectTab(latestSelectedTab)
            }
        )
    }

    val isHyper = uiTheme == AppUiTheme.HYPER_OS
    val isScp = uiTheme == AppUiTheme.SMART_CONTROL
    val isOneUi = uiTheme == AppUiTheme.ONE_UI
    val isM3E = uiTheme == AppUiTheme.MATERIAL_YOU

    val accent = when {
        isScp -> Color(0xFF009CDE)
        isOneUi -> OneUi.colors.onSurface
        else -> MaterialTheme.colorScheme.primary
    }

    val renderTabIcon: @Composable (AppTab, androidx.compose.ui.graphics.vector.ImageVector, String, Color, Float) -> Unit =
        { tab, fallbackIcon, label, tint, scale ->
            when {
                isOneUi -> {
                    val kitIcon = when (tab) {
                        AppTab.STATS -> OneUiKit.iconHeadphones
                        AppTab.APPEARANCE -> OneUiKit.iconBrush
                        AppTab.SETTINGS -> OneUiKit.iconSettings
                    }
                    Icon(
                        painter = painterResource(kitIcon),
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier
                            .size(23.dp)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                    )
                }
                isHyper -> {
                    val hyperIconRes = when (tab) {
                        AppTab.STATS -> R.drawable.ic_hyperos_nav_stats
                        AppTab.APPEARANCE -> R.drawable.ic_hyperos_nav_appearance
                        AppTab.SETTINGS -> R.drawable.ic_hyperos_nav_settings
                    }
                    Icon(
                        painter = painterResource(hyperIconRes),
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                    )
                }
                else -> {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                    )
                }
            }
        }

    // =========================================================================
    // MODE A: FLOATING BAR ON SIDE (Left or Right) — Concentric Floating Bars
    // =========================================================================
    if (isFloatingBarMode) {
        val topAlign = if (onRightSide) Alignment.TopEnd else Alignment.TopStart
        val centerAlign = if (onRightSide) Alignment.CenterEnd else Alignment.CenterStart

        val menuBtnShape = if (isHyper) RoundedCornerShape(18.dp) else CircleShape
        val menuBgColor by animateColorAsState(
            targetValue = when {
                expanded && isM3E -> MaterialTheme.colorScheme.secondaryContainer
                isM3E -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.56f)
                expanded && isOneUi -> OneUi.colors.selectedCapsule
                isOneUi -> OneUi.colors.glass.copy(alpha = 0.88f)
                expanded && isHyper -> Color(0xFF383A40)
                else -> Color(0xEB141518)
            },
            animationSpec = tween(180),
            label = "floatMenuBg"
        )
        val menuIconTint by animateColorAsState(
            targetValue = when {
                isM3E -> MaterialTheme.colorScheme.onSecondaryContainer
                isOneUi -> OneUi.colors.onSurface
                else -> Color.White.copy(alpha = 0.92f)
            },
            animationSpec = tween(180),
            label = "floatMenuTint"
        )

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .navigationBarsPadding()
                .padding(
                    start = if (onRightSide) 6.dp else 12.dp,
                    end = if (onRightSide) 12.dp else 6.dp,
                    top = 10.dp,
                    bottom = 10.dp
                )
        ) {
            // Separate top expand button (in ALL floating bar designs)
            Box(
                modifier = Modifier
                    .align(topAlign)
                    .padding(horizontal = 6.dp)
                    .size(48.dp)
                    .clip(menuBtnShape)
                    .background(menuBgColor)
                    .then(
                        when {
                            isOneUi -> Modifier
                            isHyper -> Modifier.border(1.dp, Color(0x30FFFFFF), menuBtnShape)
                            else -> Modifier.border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = if (expanded) 0.45f else 0.22f),
                                menuBtnShape
                            )
                        }
                    )
                    .clickable {
                        performSystemHaptic(navContext, navView, stronger = false)
                        onToggleExpand()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.MenuOpen else Icons.Rounded.Menu,
                    contentDescription = null,
                    tint = menuIconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            // 1. M3E Vertical Floating Bar:
            //    All buttons share uniform width matching the longest label, and all labels expand/hide together!
            if (isM3E) {
                var showAllPeekLabels by remember { mutableStateOf(true) }
                var isM3eBarHeld by remember { mutableStateOf(false) }
                LaunchedEffect(selectedTab, expanded, isM3eBarHeld) {
                    if (expanded || isM3eBarHeld) {
                        showAllPeekLabels = true
                    } else {
                        showAllPeekLabels = true
                        delay(550L)
                        showAllPeekLabels = false
                    }
                }
                val showAllLabels = expanded || isM3eBarHeld || showAllPeekLabels
                val m3eExpandedWidth = (maxLabelWidthDp + 76.dp).coerceIn(144.dp, 240.dp)
                val m3eCapsuleWidth by animateDpAsState(
                    targetValue = if (showAllLabels) m3eExpandedWidth else 58.dp,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 320f),
                    label = "m3eFloatCapWidth"
                )
                val activePillBg = MaterialTheme.colorScheme.secondaryContainer
                val activeContent = MaterialTheme.colorScheme.onSecondaryContainer
                val inactiveContent = MaterialTheme.colorScheme.onSurfaceVariant
                val barSurface = MaterialTheme.colorScheme.surface
                val barOutline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f)
                // Concentric: 48dp CircleShape item (r=24dp) + 5dp uniform padding -> 29dp outer corner radius
                Column(
                    modifier = Modifier
                        .align(centerAlign)
                        .pointerInput(navCount) {
                            awaitEachGesture {
                                awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                isM3eBarHeld = true
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        if (event.changes.none { it.pressed }) break
                                    }
                                } finally {
                                    isM3eBarHeld = false
                                }
                            }
                        }
                        .then(verticalSwipeModifier)
                        .width(m3eCapsuleWidth.coerceAtLeast(58.dp))
                        .clip(RoundedCornerShape(29.dp))
                        .background(barSurface.copy(alpha = 0.86f))
                        .border(1.dp, barOutline, RoundedCornerShape(29.dp))
                        .padding(5.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = if (onRightSide) Alignment.End else Alignment.Start
                ) {
                    navItems.forEach { (tab, icon, label) ->
                        val selected = selectedTab == tab
                        val showLabel = showAllLabels
                        val itemBg by animateColorAsState(
                            targetValue = if (selected) activePillBg else Color.Transparent,
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            label = "m3eFloatBg"
                        )
                        val itemTint by animateColorAsState(
                            targetValue = if (selected) activeContent else inactiveContent,
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                            label = "m3eFloatTint"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(itemBg)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    performSystemHaptic(navContext, navView, stronger = false)
                                    onSelectTab(tab)
                                }
                                .padding(horizontal = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (onRightSide) Arrangement.End else Arrangement.Start
                        ) {
                            if (onRightSide) {
                                AnimatedVisibility(
                                    visible = showLabel,
                                    enter = fadeIn(tween(220, delayMillis = 30, easing = FastOutSlowInEasing)) +
                                        expandHorizontally(
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 320f),
                                            expandFrom = Alignment.End
                                        ),
                                    exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                        shrinkHorizontally(
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 320f),
                                            shrinkTowards = Alignment.End
                                        )
                                ) {
                                    Row {
                                        Text(
                                            text = label,
                                            color = if (selected) activeContent else MaterialTheme.colorScheme.onSurface,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                }
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = itemTint,
                                modifier = Modifier.size(22.dp)
                            )
                            if (!onRightSide) {
                                AnimatedVisibility(
                                    visible = showLabel,
                                    enter = fadeIn(tween(220, delayMillis = 30, easing = FastOutSlowInEasing)) +
                                        expandHorizontally(
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 320f),
                                            expandFrom = Alignment.Start
                                        ),
                                    exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                        shrinkHorizontally(
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 320f),
                                            shrinkTowards = Alignment.Start
                                        )
                                ) {
                                    Row {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = label,
                                            color = if (selected) activeContent else MaterialTheme.colorScheme.onSurface,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                return
            }

            // 2. HyperOS 4 Vertical Floating Capsule:
            //    Exact HyperOS 4 bottom-bar physics (press-scale 0.94f, 1:1 active-pill drag, activeWeight) + concentric corners!
            if (isHyper) {
                var hyperDragPos by remember { mutableStateOf<Float?>(null) }
                var hyperPressingActive by remember { mutableStateOf(false) }
                var hyperDraggingActive by remember { mutableStateOf(false) }
                var hyperLastSlot by remember { mutableIntStateOf(selectedTab.ordinal.coerceIn(0, navCount - 1)) }

                val effectiveHyperPos = (hyperDragPos ?: clampedPagePos).coerceIn(0f, (navCount - 1).toFloat())
                val isHyperHeld = hyperPressingActive || hyperDraggingActive
                val hyperPillScale by animateFloatAsState(
                    targetValue = if (isHyperHeld) 0.94f else 1f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                    label = "hyperSidePillScale"
                )
                val capsuleWidth by animateDpAsState(
                    targetValue = if (expanded) expandedCapsuleWidth else 60.dp,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    label = "hyperFloatCapWidth"
                )
                // Concentric: 50dp CircleShape item (r=25dp) + 5dp uniform padding -> 30dp outer corner radius!
                val itemHeight = 50.dp
                val itemGap = 6.dp
                val stepPx = with(density) { (itemHeight + itemGap).toPx() }
                Box(
                    modifier = Modifier
                        .align(centerAlign)
                        .width(capsuleWidth)
                        .clip(RoundedCornerShape(30.dp))
                        .background(Color(0xEB141518))
                        .border(1.dp, Color(0x30FFFFFF), RoundedCornerShape(30.dp))
                        .padding(5.dp)
                        .pointerInput(navCount) {
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                val slotPx = (size.height.toFloat() / navCount).coerceAtLeast(1f)
                                val activeCenterPx = (latestPagePos + 0.5f) * slotPx
                                if (kotlin.math.abs(down.position.y - activeCenterPx) <= slotPx * 0.65f) {
                                    hyperPressingActive = true
                                }
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        if (event.changes.none { it.pressed }) break
                                    }
                                } finally {
                                    hyperPressingActive = false
                                }
                            }
                        }
                        .pointerInput(navCount) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    hyperDraggingActive = true
                                    hyperDragPos = latestPagePos
                                    hyperLastSlot = latestPagePos.roundToInt().coerceIn(0, navCount - 1)
                                    performSystemHaptic(navContext, navView, stronger = false)
                                },
                                onDragEnd = {
                                    if (hyperDraggingActive) {
                                        val finalSlot = (hyperDragPos ?: latestPagePos).roundToInt().coerceIn(0, navCount - 1)
                                        hyperDraggingActive = false
                                        hyperDragPos = null
                                        latestSelectTab(AppTab.entries[finalSlot])
                                    }
                                },
                                onDragCancel = {
                                    if (hyperDraggingActive) {
                                        val finalSlot = (hyperDragPos ?: latestPagePos).roundToInt().coerceIn(0, navCount - 1)
                                        hyperDraggingActive = false
                                        hyperDragPos = null
                                        latestSelectTab(AppTab.entries[finalSlot])
                                    }
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    if (!hyperDraggingActive) return@detectVerticalDragGestures
                                    change.consume()
                                    val slotPx = (size.height.toFloat() / navCount).coerceAtLeast(1f)
                                    val nextPos = ((hyperDragPos ?: latestPagePos) + dragAmount / slotPx)
                                        .coerceIn(0f, (navCount - 1).toFloat())
                                    hyperDragPos = nextPos
                                    latestScrub?.invoke(nextPos)
                                    val hoveredSlot = nextPos.roundToInt().coerceIn(0, navCount - 1)
                                    if (hoveredSlot != hyperLastSlot) {
                                        hyperLastSlot = hoveredSlot
                                        performSystemHaptic(navContext, navView, stronger = false)
                                    }
                                }
                            )
                        }
                ) {
                    // 1:1 sliding HyperOS 4 pill with press-scale physics
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight)
                            .graphicsLayer {
                                translationY = effectiveHyperPos * stepPx
                                scaleX = hyperPillScale
                                scaleY = hyperPillScale
                            }
                            .clip(CircleShape)
                            .background(Color(0xFF383A40))
                            .border(0.8.dp, Color(0x2EFFFFFF), CircleShape)
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(itemGap)
                    ) {
                        navItems.forEachIndexed { idx, (tab, icon, label) ->
                            val activeWeight = (1f - kotlin.math.abs(effectiveHyperPos - idx)).coerceIn(0f, 1f)
                            val isSelected = activeWeight > 0.5f
                            val tint = Color.White.copy(alpha = 0.70f + 0.30f * activeWeight)
                            val itemScale = 1f - (1f - hyperPillScale) * activeWeight
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(itemHeight)
                                    .graphicsLayer {
                                        scaleX = itemScale
                                        scaleY = itemScale
                                    }
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        performSystemHaptic(navContext, navView, stronger = false)
                                        onSelectTab(tab)
                                    }
                                    .padding(horizontal = if (expanded) 15.dp else 0.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = when {
                                    !expanded -> Arrangement.Center
                                    onRightSide -> Arrangement.End
                                    else -> Arrangement.Start
                                }
                            ) {
                                if (expanded && onRightSide) {
                                    Text(
                                        text = label,
                                        color = tint,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.width(12.dp))
                                }
                                renderTabIcon(tab, icon, label, tint, 1f)
                                if (expanded && !onRightSide) {
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = label,
                                        color = tint,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                return
            }

            // 3. One UI Vertical Floating Capsule (concentric 5dp uniform padding, neutral borderless glass)
            val capsuleWidth by animateDpAsState(
                targetValue = if (expanded) expandedCapsuleWidth else 60.dp,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "oneUiFloatCapWidth"
            )
            val itemHeight = 50.dp
            val itemGap = 6.dp
            val stepPx = with(density) { (itemHeight + itemGap).toPx() }
            Box(
                modifier = Modifier
                    .align(centerAlign)
                    .then(verticalSwipeModifier)
                    .width(capsuleWidth)
                    .clip(RoundedCornerShape(30.dp))
                    .background(OneUi.colors.glass.copy(alpha = 0.88f))
                    .padding(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .graphicsLayer { translationY = animatedIndicatorPos * stepPx }
                        .clip(CircleShape)
                        .background(OneUi.colors.selectedCapsule)
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(itemGap)
                ) {
                    navItems.forEach { (tab, icon, label) ->
                        val isSelected = selectedTab == tab
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 1.04f else 0.94f,
                            animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
                            label = "oneUiCapScale"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) OneUi.colors.onSurface else OneUi.colors.onSurfaceVariant,
                            animationSpec = tween(200),
                            label = "oneUiCapTint"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight)
                                .clip(CircleShape)
                                .clickable {
                                    performSystemHaptic(navContext, navView, stronger = false)
                                    onSelectTab(tab)
                                }
                                .padding(horizontal = if (expanded) 15.dp else 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = when {
                                !expanded -> Arrangement.Center
                                onRightSide -> Arrangement.End
                                else -> Arrangement.Start
                            }
                        ) {
                            if (expanded && onRightSide) {
                                Text(
                                    text = label,
                                    color = iconTint,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            renderTabIcon(tab, icon, label, iconTint, scale)
                            if (expanded && !onRightSide) {
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = label,
                                    color = iconTint,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // =========================================================================
    // MODE B: CONNECTED TRANSLUCENT SIDE PANEL (when Floating Bar is OFF)
    // =========================================================================
    val panelWidth by animateDpAsState(
        targetValue = if (expanded) expandedDockedWidth else 76.dp,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "dockedPanelWidth"
    )
    val panelStepPx = with(density) { 66.dp.toPx() }
    val itemShape = when {
        isHyper -> RoundedCornerShape(16.dp)
        isScp -> RoundedCornerShape(14.dp)
        else -> CircleShape
    }

    val m3eMenuBg by animateColorAsState(
        targetValue = if (expanded) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.56f),
        animationSpec = tween(180),
        label = "m3eDockedMenuBg"
    )
    val panelMenuTint by animateColorAsState(
        targetValue = when {
            isM3E -> MaterialTheme.colorScheme.onSecondaryContainer
            isOneUi -> OneUi.colors.onSurface
            isScp && expanded -> accent
            isScp -> Color(0xFFA0A6B0)
            isHyper && expanded -> Color.White
            else -> Color.White.copy(alpha = 0.85f)
        },
        animationSpec = tween(180),
        label = "panelMenuTint"
    )

    Row(
        modifier = Modifier
            .fillMaxHeight()
            .width(panelWidth)
            .background(bgColor.copy(alpha = if (expanded) 0.90f else 0.78f))
            .navigationBarsPadding()
            .then(verticalSwipeModifier)
    ) {
        if (onRightSide && !isOneUi) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(0.6.dp)
                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(if (onRightSide) Alignment.TopEnd else Alignment.TopStart)
                    .padding(horizontal = 13.dp)
                    .size(50.dp)
                    .clip(itemShape)
                    .then(
                        when {
                            isM3E -> Modifier.background(m3eMenuBg)
                            isHyper && expanded -> Modifier.background(Color(0xFF1F2228))
                            else -> Modifier
                        }
                    )
                    .clickable {
                        performSystemHaptic(navContext, navView, stronger = false)
                        onToggleExpand()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.MenuOpen else Icons.Rounded.Menu,
                    contentDescription = null,
                    tint = panelMenuTint,
                    modifier = Modifier.size(23.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = if (isScp) 0.dp else 11.dp)
            ) {
                if (isScp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .graphicsLayer { translationY = animatedIndicatorPos * panelStepPx },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .align(if (onRightSide) Alignment.CenterEnd else Alignment.CenterStart)
                                .width(3.dp)
                                .height(26.dp)
                                .clip(
                                    if (onRightSide) RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
                                    else RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp)
                                )
                                .background(accent)
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 14.dp)
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(itemShape)
                                .background(Color(0xFF1A1F26).copy(alpha = 0.92f))
                                .border(0.9.dp, accent.copy(alpha = 0.55f), itemShape)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .align(
                                when {
                                    expanded && onRightSide -> Alignment.TopEnd
                                    expanded -> Alignment.TopStart
                                    else -> Alignment.TopCenter
                                }
                            )
                            .then(if (expanded) Modifier.fillMaxWidth() else Modifier.width(54.dp))
                            .height(54.dp)
                            .graphicsLayer { translationY = animatedIndicatorPos * panelStepPx }
                            .clip(itemShape)
                            .then(
                                when {
                                    isHyper -> Modifier
                                        // Clean Xiaomi Pad HyperOS matte charcoal squircle (no noisy neon gradient)
                                        .background(Color(0xFF1F2228))
                                        .border(0.8.dp, Color(0x1FFFFFFF), itemShape)
                                    isOneUi -> Modifier
                                        .background(OneUi.colors.selectedCapsule)
                                    else -> Modifier
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                }
                            )
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = when {
                        !expanded -> Alignment.CenterHorizontally
                        onRightSide -> Alignment.End
                        else -> Alignment.Start
                    }
                ) {
                    navItems.forEach { (tab, icon, label) ->
                        val isSelected = selectedTab == tab
                        val scale by animateFloatAsState(
                            targetValue = if (isSelected) 1.04f else 0.94f,
                            animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
                            label = "panelItemScale"
                        )
                        val activeIconColor = when {
                            isM3E -> MaterialTheme.colorScheme.onSecondaryContainer
                            isHyper -> Color.White
                            isOneUi -> OneUi.colors.onSurface
                            else -> accent
                        }
                        val inactiveIconColor = when {
                            isHyper -> Color(0xFF7E8490)
                            isScp -> Color(0xFF8A8F98)
                            isOneUi -> OneUi.colors.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) activeIconColor else inactiveIconColor,
                            animationSpec = tween(200),
                            label = "panelIconTint"
                        )
                        val labelTint by animateColorAsState(
                            targetValue = when {
                                isSelected && (isHyper || isScp) -> Color.White
                                isSelected -> activeIconColor
                                isHyper || isScp -> Color(0xFFB4BCC8)
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            animationSpec = tween(200),
                            label = "panelLabelTint"
                        )
                        Row(
                            modifier = Modifier
                                .padding(horizontal = if (isScp) 14.dp else 0.dp)
                                .then(if (expanded || isScp) Modifier.fillMaxWidth() else Modifier.width(54.dp))
                                .height(54.dp)
                                .clip(itemShape)
                                .clickable {
                                    performSystemHaptic(navContext, navView, stronger = false)
                                    onSelectTab(tab)
                                }
                                .padding(horizontal = if (expanded) 16.dp else 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = when {
                                !expanded -> Arrangement.Center
                                onRightSide -> Arrangement.End
                                else -> Arrangement.Start
                            }
                        ) {
                            if (expanded && onRightSide) {
                                Text(
                                    text = label,
                                    color = labelTint,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(12.dp))
                            }
                            renderTabIcon(tab, icon, label, iconTint, scale)
                            if (expanded && !onRightSide) {
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = label,
                                    color = labelTint,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!onRightSide && !isOneUi) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(0.6.dp)
                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
            )
        }
    }
}

@Composable
private fun ThemedBottomNavBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    cardColor: Color,
    isHyperOs4: Boolean = false,
    isExpressiveFloating: Boolean = false,
    isOneUiFloating: Boolean = false,
    pagePosition: Float = selectedTab.ordinal.toFloat(),
    onScrubPosition: ((Float) -> Unit)? = null
) {
    val navContext = LocalContext.current
    val navView = LocalView.current
    val uiTheme = LocalAppUiTheme.current
    val navBottomInsetDp = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val isThreeButtonNav = navBottomInsetDp >= 36.dp
    val navItemsTriple = listOf(
        Triple(AppTab.STATS, Icons.Rounded.Headphones, stringResource(AppTab.STATS.labelRes)),
        Triple(AppTab.APPEARANCE, Icons.Rounded.Palette, stringResource(AppTab.APPEARANCE.labelRes)),
        Triple(AppTab.SETTINGS, Icons.Rounded.Settings, stringResource(AppTab.SETTINGS.labelRes))
    )

    if (uiTheme == AppUiTheme.MATERIAL_YOU) {
        if (isExpressiveFloating) {
            // Material 3 Expressive floating bar: high-contrast tonal pill + bouncy press-scale + smooth spring expansion
            val activePillBg = MaterialTheme.colorScheme.secondaryContainer
            val activeContent = MaterialTheme.colorScheme.onSecondaryContainer
            val inactiveContent = MaterialTheme.colorScheme.onSurfaceVariant
            val barSurface = MaterialTheme.colorScheme.surface
            val barOutline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.34f)

            val exprCount = navItemsTriple.size.coerceAtLeast(1)
            val latestExprPos by rememberUpdatedState(pagePosition.coerceIn(0f, (exprCount - 1).toFloat()))
            val latestExprTab by rememberUpdatedState(selectedTab)
            val latestExprSelect by rememberUpdatedState(onSelectTab)
            val latestExprScrub by rememberUpdatedState(onScrubPosition)
            var exprDragging by remember { mutableStateOf(false) }
            var exprDragPos by remember { mutableStateOf<Float?>(null) }
            var exprLastSlot by remember { mutableIntStateOf(selectedTab.ordinal) }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = if (isThreeButtonNav) 10.dp else 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(barSurface.copy(alpha = 0.84f))
                        .border(1.dp, barOutline, CircleShape)
                        .pointerInput(exprCount) {
                            detectHorizontalDragGestures(
                                onDragStart = { startOffset ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val fracX = (startOffset.x / w).coerceIn(0f, 1f)
                                    val activeIdx = latestExprTab.ordinal
                                    val inActive = when (activeIdx) {
                                        0 -> fracX <= 0.56f
                                        exprCount - 1 -> fracX >= 0.44f
                                        else -> fracX in 0.22f..0.78f
                                    }
                                    if (inActive) {
                                        exprDragging = true
                                        exprDragPos = latestExprPos
                                        exprLastSlot = activeIdx
                                        performSystemHaptic(navContext, navView, stronger = false)
                                    } else {
                                        exprDragging = false
                                    }
                                },
                                onDragEnd = {
                                    if (exprDragging) {
                                        val finalSlot = (exprDragPos ?: latestExprPos).roundToInt().coerceIn(0, exprCount - 1)
                                        exprDragging = false
                                        exprDragPos = null
                                        latestExprSelect(navItemsTriple[finalSlot].first)
                                    }
                                },
                                onDragCancel = {
                                    if (exprDragging) {
                                        val finalSlot = (exprDragPos ?: latestExprPos).roundToInt().coerceIn(0, exprCount - 1)
                                        exprDragging = false
                                        exprDragPos = null
                                        latestExprSelect(navItemsTriple[finalSlot].first)
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    if (!exprDragging) return@detectHorizontalDragGestures
                                    change.consume()
                                    val stepPx = (size.width.toFloat() / exprCount).coerceAtLeast(1f)
                                    val nextPos = ((exprDragPos ?: latestExprPos) + dragAmount / stepPx)
                                        .coerceIn(0f, (exprCount - 1).toFloat())
                                    exprDragPos = nextPos
                                    latestExprScrub?.invoke(nextPos)
                                    val hoveredSlot = nextPos.roundToInt().coerceIn(0, exprCount - 1)
                                    if (hoveredSlot != exprLastSlot) {
                                        exprLastSlot = hoveredSlot
                                        performSystemHaptic(navContext, navView, stronger = false)
                                    }
                                }
                            )
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = 0.94f,
                                stiffness = 260f
                            )
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    navItemsTriple.forEach { (tab, icon, label) ->
                        val selected = selectedTab == tab
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val pressScale by animateFloatAsState(
                            targetValue = if (pressed) 0.96f else 1f,
                            animationSpec = spring(
                                dampingRatio = 0.92f,
                                stiffness = 360f
                            ),
                            label = "exprBarScale"
                        )
                        val itemBg by animateColorAsState(
                            targetValue = if (selected) activePillBg else Color.Transparent,
                            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                            label = "exprBarBg"
                        )
                        val itemTint by animateColorAsState(
                            targetValue = if (selected) activeContent else inactiveContent,
                            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                            label = "exprBarTint"
                        )
                        val horizPad by animateDpAsState(
                            targetValue = if (selected) 18.dp else 14.dp,
                            animationSpec = spring(
                                dampingRatio = 0.94f,
                                stiffness = 260f
                            ),
                            label = "exprBarPad"
                        )

                        Row(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(itemBg)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) {
                                    performSystemHaptic(navContext, navView, stronger = false)
                                    onSelectTab(tab)
                                }
                                .padding(horizontal = horizPad),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = itemTint,
                                modifier = Modifier.size(22.dp)
                            )
                            AnimatedVisibility(
                                visible = selected,
                                enter = fadeIn(tween(durationMillis = 240, delayMillis = 40, easing = FastOutSlowInEasing)) +
                                    expandHorizontally(
                                        animationSpec = spring(
                                            dampingRatio = 0.94f,
                                            stiffness = 260f
                                        ),
                                        expandFrom = Alignment.Start
                                    ),
                                exit = fadeOut(tween(durationMillis = 180, easing = FastOutSlowInEasing)) +
                                    shrinkHorizontally(
                                        animationSpec = spring(
                                            dampingRatio = 0.94f,
                                            stiffness = 260f
                                        ),
                                        shrinkTowards = Alignment.Start
                                    )
                            ) {
                                Row {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = label,
                                        color = itemTint,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
            return
        }

        // Compact Material 3 Expressive Short Navigation Bar (64dp content height, matching system M3E apps)
        Surface(
            color = cardColor,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItemsTriple.forEach { (tab, icon, label) ->
                    val isSelected = selectedTab == tab
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                        animationSpec = tween(durationMillis = 180),
                        label = "shortNavPill"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 180),
                        label = "shortNavIcon"
                    )
                    val labelTint by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 180),
                        label = "shortNavLabel"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                performSystemHaptic(navContext, navView, stronger = false)
                                onSelectTab(tab)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(30.dp)
                                .clip(CircleShape)
                                .background(pillColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = label,
                            color = labelTint,
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        return
    }

    val activeColor = when (uiTheme) {
        AppUiTheme.SMART_CONTROL -> Color(0xFF009CDE)
        AppUiTheme.ONE_UI -> Color(0xFF3E91FF)
        else -> Color.White
    }
    val inactiveColor = when (uiTheme) {
        AppUiTheme.SMART_CONTROL -> Color(0xFF8A8F98)
        AppUiTheme.ONE_UI -> Color(0xFF8A8A8E)
        else -> Color(0xFF6E737D)
    }
    val items = listOf(
        Triple(AppTab.STATS, Icons.Rounded.Headphones, stringResource(AppTab.STATS.labelRes)),
        Triple(AppTab.APPEARANCE, Icons.Rounded.Palette, stringResource(AppTab.APPEARANCE.labelRes)),
        Triple(AppTab.SETTINGS, Icons.Rounded.Settings, stringResource(AppTab.SETTINGS.labelRes))
    )

    if (uiTheme == AppUiTheme.ONE_UI && isOneUiFloating) {
        val navItems = items.map { (tab, _, label) ->
            val kitIcon = when (tab) {
                AppTab.STATS -> OneUiKit.iconHeadphones
                AppTab.APPEARANCE -> OneUiKit.iconBrush
                AppTab.SETTINGS -> OneUiKit.iconSettings
            }
            OneUiNavItem(label = label, icon = painterResource(kitIcon))
        }
        val selectedIndex = items.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (isThreeButtonNav) 10.dp else 8.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            OneUiFloatingBottomBar(
                items = navItems,
                selectedIndex = selectedIndex,
                pagePosition = pagePosition,
                onScrubPosition = onScrubPosition,
                onTabCrossHaptic = { performSystemHaptic(navContext, navView, stronger = false) },
                onSelect = { index ->
                    performSystemHaptic(navContext, navView, stronger = false)
                    items.getOrNull(index)?.let { onSelectTab(it.first) }
                }
            )
        }
        return
    }

    // HyperOS 4 floating capsule navigation bar with smooth 1:1 sliding active pill synced to swipe + active-pill drag
    if (uiTheme == AppUiTheme.HYPER_OS && isHyperOs4) {
        val count = items.size.coerceAtLeast(1)
        val clampedPos = pagePosition.coerceIn(0f, (count - 1).toFloat())
        var dragPos by remember { mutableStateOf<Float?>(null) }
        var isPressingActive by remember { mutableStateOf(false) }
        var isDraggingActive by remember { mutableStateOf(false) }
        var lastHapticSlot by remember { mutableIntStateOf(selectedTab.ordinal.coerceIn(0, count - 1)) }

        val latestPos by rememberUpdatedState(clampedPos)
        val latestOnSelect by rememberUpdatedState(onSelectTab)
        val latestOnScrub by rememberUpdatedState(onScrubPosition)

        val effectivePos = (dragPos ?: clampedPos).coerceIn(0f, (count - 1).toFloat())
        val isActiveHeld = isPressingActive || isDraggingActive
        val pillScale by animateFloatAsState(
            targetValue = if (isActiveHeld) 0.94f else 1f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
            label = "hyperOsPillDragScale"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    start = 28.dp,
                    end = 28.dp,
                    bottom = if (isThreeButtonNav) 10.dp else 4.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(min = 296.dp, max = 324.dp)
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(CircleShape)
                    .background(Color(0xEB141518))
                    .border(1.dp, Color(0x30FFFFFF), CircleShape)
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                val slotW = maxWidth / count
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(count) {
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                val slotPx = (size.width.toFloat() / count).coerceAtLeast(1f)
                                val activeCenterPx = (latestPos + 0.5f) * slotPx
                                if (kotlin.math.abs(down.position.x - activeCenterPx) <= slotPx * 0.65f) {
                                    isPressingActive = true
                                }
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        if (event.changes.none { it.pressed }) break
                                    }
                                } finally {
                                    isPressingActive = false
                                }
                            }
                        }
                        .pointerInput(count) {
                            detectHorizontalDragGestures(
                                onDragStart = { startOffset ->
                                    val slotPx = (size.width.toFloat() / count).coerceAtLeast(1f)
                                    val activeCenterPx = (latestPos + 0.5f) * slotPx
                                    if (kotlin.math.abs(startOffset.x - activeCenterPx) <= slotPx * 0.65f) {
                                        isDraggingActive = true
                                        dragPos = latestPos
                                        lastHapticSlot = latestPos.roundToInt().coerceIn(0, count - 1)
                                        performSystemHaptic(navContext, navView, stronger = false)
                                    } else {
                                        isDraggingActive = false
                                    }
                                },
                                onDragEnd = {
                                    if (isDraggingActive) {
                                        val finalSlot = (dragPos ?: latestPos).roundToInt().coerceIn(0, count - 1)
                                        isDraggingActive = false
                                        dragPos = null
                                        latestOnSelect(items[finalSlot].first)
                                    }
                                },
                                onDragCancel = {
                                    if (isDraggingActive) {
                                        val finalSlot = (dragPos ?: latestPos).roundToInt().coerceIn(0, count - 1)
                                        isDraggingActive = false
                                        dragPos = null
                                        latestOnSelect(items[finalSlot].first)
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    if (!isDraggingActive) return@detectHorizontalDragGestures
                                    change.consume()
                                    val slotPx = (size.width.toFloat() / count).coerceAtLeast(1f)
                                    val nextPos = ((dragPos ?: latestPos) + dragAmount / slotPx)
                                        .coerceIn(0f, (count - 1).toFloat())
                                    dragPos = nextPos
                                    latestOnScrub?.invoke(nextPos)
                                    val hoveredSlot = nextPos.roundToInt().coerceIn(0, count - 1)
                                    if (hoveredSlot != lastHapticSlot) {
                                        lastHapticSlot = hoveredSlot
                                        performSystemHaptic(navContext, navView, stronger = false)
                                    }
                                }
                            )
                        }
                ) {
                Box(
                    modifier = Modifier
                        .offset(x = slotW * effectivePos)
                        .width(slotW)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .clip(CircleShape)
                        .background(Color(0xFF383A40))
                        .border(0.8.dp, Color(0x2EFFFFFF), CircleShape)
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { idx, (tab, _, label) ->
                        val activeWeight = (1f - kotlin.math.abs(effectivePos - idx)).coerceIn(0f, 1f)
                        val selected = activeWeight > 0.5f
                        val tint = Color.White.copy(alpha = 0.78f + 0.22f * activeWeight)
                        val hyperIconRes = when (tab) {
                            AppTab.STATS -> R.drawable.ic_hyperos_nav_stats
                            AppTab.APPEARANCE -> R.drawable.ic_hyperos_nav_appearance
                            AppTab.SETTINGS -> R.drawable.ic_hyperos_nav_settings
                        }
                        val itemScale = 1f - (1f - pillScale) * activeWeight
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    scaleX = itemScale
                                    scaleY = itemScale
                                }
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    performSystemHaptic(navContext, navView, stronger = false)
                                    onSelectTab(tab)
                                }
                                .padding(horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painter = painterResource(hyperIconRes),
                                contentDescription = label,
                                tint = tint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                color = tint,
                                fontSize = 9.8.sp,
                                lineHeight = 11.5.sp,
                                letterSpacing = (-0.2).sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                }
            }
        }
        return
    }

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
                .height(54.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (tab, icon, label) ->
                val selected = selectedTab == tab
                val tint = if (selected) activeColor else inactiveColor
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { performSystemHaptic(navContext, navView, stronger = false); onSelectTab(tab) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        color = tint,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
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
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val swContext = LocalContext.current
    val swView = LocalView.current
    val uiTheme = LocalAppUiTheme.current
    if (uiTheme == AppUiTheme.MATERIAL_YOU) {
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = { performSystemHaptic(swContext, swView, stronger = false); onCheckedChange(it) }
        )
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
                .clickable(enabled = enabled) { performSystemHaptic(swContext, swView, stronger = false); onCheckedChange(!checked) },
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

    if (uiTheme == AppUiTheme.ONE_UI) {
        // Authentic Samsung One UI switch (46x26dp pill, #3E91FF ON / #525256 OFF, 20dp white thumb)
        val thumbOffset by animateDpAsState(
            targetValue = if (checked) 23.dp else 3.dp,
            label = "oneUiSwitchThumb"
        )
        val track = if (checked) Color(0xFF3E91FF) else Color(0xFF525256)
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(26.dp)
                .clip(CircleShape)
                .background(if (enabled) track else track.copy(alpha = 0.45f))
                .clickable(enabled = enabled) {
                    performSystemHaptic(swContext, swView, stronger = false)
                    onCheckedChange(!checked)
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (enabled) Color.White else Color.White.copy(alpha = 0.65f))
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
            .clickable(enabled = enabled) { performSystemHaptic(swContext, swView, stronger = false); onCheckedChange(!checked) },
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

    val sliderContext = LocalContext.current
    val sliderView = LocalView.current
    fun updateFromX(x: Float) {
        val f = (x / widthPx).coerceIn(0f, 1f)
        val raw = valueRange.start + f * (valueRange.endInclusive - valueRange.start)
        val snapped = raw.roundToInt().toFloat().coerceIn(valueRange.start, valueRange.endInclusive)
        if (snapped != value) {
            performSystemHaptic(sliderContext, sliderView, stronger = false)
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

    if (uiTheme == AppUiTheme.ONE_UI) {
        // Authentic Samsung One UI slider (12dp rounded track + hollow ring thumb with #3E91FF stroke)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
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
                val trackH = 12.dp.toPx()
                val thumbR = 10.dp.toPx()
                val usableW = (size.width - thumbR * 2f).coerceAtLeast(1f)
                val cx = thumbR + usableW * fraction

                drawLine(
                    color = Color(0xFF3A3A3E),
                    start = Offset(thumbR, cy),
                    end = Offset(size.width - thumbR, cy),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF3E91FF),
                    start = Offset(thumbR, cy),
                    end = Offset(cx, cy),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round
                )
                // Hollow dark center + crisp Samsung blue ring
                drawCircle(
                    color = Color(0xFF141416),
                    radius = thumbR,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color(0xFF3E91FF),
                    radius = thumbR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }
        return
    }

    // Xiaomi HyperOS capsule slider
    val barHeight = 29.dp
    val thumbSize = 23.dp
    val inactiveTrack = Color(0xFF424244)
    val activeTrack = Color(0xFF4788FE)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(CircleShape)
            .background(inactiveTrack)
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
                .background(activeTrack),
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
    val chipContext = LocalContext.current
    val chipView = LocalView.current
    val uiTheme = LocalAppUiTheme.current
    if (uiTheme == AppUiTheme.MATERIAL_YOU) {
        FilterChip(
            selected = selected,
            onClick = { performSystemHaptic(chipContext, chipView, stronger = false); onClick() },
            leadingIcon = leadingContent,
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = modifier
        )
        return
    }

    if (uiTheme == AppUiTheme.ONE_UI) {
        OneUiChip(
            text = label,
            selected = selected,
            modifier = modifier,
            onClick = { performSystemHaptic(chipContext, chipView, stronger = false); onClick() }
        )
        return
    }

    val shape = when (uiTheme) {
        AppUiTheme.SMART_CONTROL -> RoundedCornerShape(10.dp)
        AppUiTheme.ONE_UI -> RoundedCornerShape(20.dp)
        else -> RoundedCornerShape(14.dp)
    }
    val bgColor = when {
        selected && uiTheme == AppUiTheme.SMART_CONTROL -> Color(0xFF009CDE)
        selected && uiTheme == AppUiTheme.ONE_UI -> Color(0x2E3E91FF)
        selected -> Color(0x28267AF7)
        uiTheme == AppUiTheme.SMART_CONTROL -> Color(0xFF141416)
        uiTheme == AppUiTheme.ONE_UI -> Color(0xFF2A2A2C)
        else -> Color(0xFF262629)
    }
    val borderColor = when {
        selected && uiTheme == AppUiTheme.SMART_CONTROL -> Color(0xFF009CDE)
        selected && uiTheme == AppUiTheme.ONE_UI -> Color(0xFF3E91FF)
        selected -> Color(0xFF267AF7)
        uiTheme == AppUiTheme.SMART_CONTROL -> Color(0xFF3A3F47)
        uiTheme == AppUiTheme.ONE_UI -> Color(0xFF3A3A3C)
        else -> Color(0x22FFFFFF)
    }
    val textColor = when {
        selected -> Color.White
        uiTheme == AppUiTheme.SMART_CONTROL -> Color(0xFFD6DAE0)
        uiTheme == AppUiTheme.ONE_UI -> Color(0xFFD6D6DA)
        else -> Color(0xFFB6BCC6)
    }

    Row(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(bgColor)
            .border(width = if (selected) 1.5.dp else 1.dp, color = borderColor, shape = shape)
            .clickable { performSystemHaptic(chipContext, chipView, stronger = false); onClick() }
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
private fun MediaCustomActionButton(
    action: MediaCustomAction,
    tint: Color,
    containerColor: Color = Color.Transparent,
    buttonSize: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(buttonSize)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (action.icon != null) {
            Image(
                bitmap = action.icon.asImageBitmap(),
                contentDescription = action.label.ifBlank { action.action },
                colorFilter = ColorFilter.tint(tint),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(iconSize)
            )
        } else {
            val initial = action.label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "•"
            Text(
                text = initial,
                color = tint,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SystemMediaPlayerCard(
    context: Context,
    media: MediaPlaybackState,
    deviceLabel: String = "",
    onOpenNotifPermissionGuide: () -> Unit = {},
    onOpenOutputSwitcher: () -> Unit = { MediaPlaybackController.openAudioOutputSwitcher(context) }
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
        AppUiTheme.HYPER_OS, AppUiTheme.AUTO -> HyperOsMediaPlayerCard(context, media, currentPosMs, durationMs, progress, onOpenNotifPermissionGuide, onOpenOutputSwitcher)
        AppUiTheme.ONE_UI -> OneUiMediaPlayerCard(context, media, currentPosMs, durationMs, progress, deviceLabel, onOpenNotifPermissionGuide, onOpenOutputSwitcher)
        AppUiTheme.MATERIAL_YOU -> MaterialYouMediaPlayerCard(context, media, currentPosMs, durationMs, progress, deviceLabel, onOpenNotifPermissionGuide, onOpenOutputSwitcher)
        AppUiTheme.SMART_CONTROL -> SmartControlMediaPlayerCard(context, media, currentPosMs, durationMs, progress, onOpenNotifPermissionGuide, onOpenOutputSwitcher)
    }
}

@Composable
private fun OneUiMediaOutputIcon(
    tint: Color = Color.White,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)

        // Outer broadcast arc (open on the left for the play triangle)
        val outerPad = 1.6.dp.toPx()
        drawArc(
            color = tint,
            startAngle = -115f,
            sweepAngle = 230f,
            useCenter = false,
            topLeft = Offset(outerPad, outerPad),
            size = Size(w - outerPad * 2f, h - outerPad * 2f),
            style = stroke
        )

        // Inner right-side wave arc
        val innerPad = w * 0.25f
        drawArc(
            color = tint,
            startAngle = -56f,
            sweepAngle = 112f,
            useCenter = false,
            topLeft = Offset(innerPad, innerPad),
            size = Size(w - innerPad * 2f, h - innerPad * 2f),
            style = stroke
        )

        // Crisp filled play triangle on the left
        val tri = Path().apply {
            moveTo(w * 0.14f, h * 0.30f)
            lineTo(w * 0.56f, h * 0.50f)
            lineTo(w * 0.14f, h * 0.70f)
            close()
        }
        drawPath(path = tri, color = tint)
    }
}

@Composable
private fun OneUiMediaPlayerCard(
    context: Context,
    media: MediaPlaybackState,
    currentPosMs: Long,
    durationMs: Long,
    progress: Float,
    deviceLabel: String,
    onOpenNotifPermissionGuide: () -> Unit,
    onOpenOutputSwitcher: () -> Unit
) {
    val mediaView = LocalView.current
    val waveAccent = remember(media.artworkColors) {
        media.artworkColors.getOrNull(0)?.let { Color(it) } ?: Color(0xFF3E91FF)
    }
    val waveAccentLight = remember(media.artworkColors) {
        media.artworkColors.getOrNull(1)?.let { Color(it) } ?: waveAccent.copy(alpha = 0.72f)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "oneUiWave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "oneUiWavePhase"
    )

    val titleText = media.title.ifBlank { if (media.isPlaying) stringResource(R.string.media_playing_audio) else stringResource(R.string.media_title_default) }
    val combinedTitle = if (media.artist.isNotBlank()) "$titleText · ${media.artist}" else titleText

    var barWidthPx by remember { mutableStateOf(1f) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val shownProgress = dragFraction ?: progress
    val shownPosMs = if (dragFraction != null && durationMs > 0L) (durationMs * dragFraction!!).toLong() else currentPosMs

    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF16181E))
    ) {
        // Full-bleed album artwork background with dark atmospheric scrim (One UI 8.5/9 player)
        if (media.artwork != null) {
            Image(
                bitmap = media.artwork.asImageBitmap(),
                contentDescription = titleText,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clickable {
                        performSystemHaptic(context, mediaView, stronger = false)
                        MediaPlaybackController.openSourceApp(context)
                    }
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xA6090B0E),
                                Color(0xBF0B0D11),
                                Color(0xD908090C)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1D222B),
                                Color(0xFF121418)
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
            // Top row: active output device label (left) + output switcher icon (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = deviceLabel,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        performSystemHaptic(context, mediaView, stronger = false)
                        onOpenOutputSwitcher()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    OneUiMediaOutputIcon(
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Centered badge + "Title · Artist"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (media.sourceAppIcon != null) {
                    Image(
                        bitmap = media.sourceAppIcon.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(19.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color(0xFF111317),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Spacer(Modifier.width(7.dp))
                Text(
                    text = combinedTitle,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))

            // Signature One UI filled-peak waveform seekbar with glowing white-ringed thumb (tap + drag)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .onSizeChanged { if (it.width > 0) barWidthPx = it.width.toFloat() }
                    .pointerInput(durationMs) {
                        detectTapGestures { offset ->
                            if (durationMs > 0L) {
                                val f = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                performSystemHaptic(context, mediaView, stronger = false)
                                MediaPlaybackController.seekTo(context, (durationMs * f).toLong())
                            }
                        }
                    }
                    .pointerInput(durationMs) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                if (durationMs > 0L) {
                                    dragFraction = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                }
                            },
                            onHorizontalDrag = { change, _ ->
                                if (durationMs > 0L) {
                                    change.consume()
                                    dragFraction = (change.position.x / barWidthPx).coerceIn(0f, 1f)
                                }
                            },
                            onDragEnd = {
                                val finalF = dragFraction
                                dragFraction = null
                                if (finalF != null && durationMs > 0L) {
                                    performSystemHaptic(context, mediaView, stronger = false)
                                    MediaPlaybackController.seekTo(context, (durationMs * finalF).toLong())
                                }
                            },
                            onDragCancel = { dragFraction = null }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baselineY = size.height * 0.64f
                    val thumbR = 8.dp.toPx()
                    val usableW = (size.width - thumbR * 2f).coerceAtLeast(1f)
                    val thumbX = thumbR + usableW * shownProgress
                    val trackH = 4.5.dp.toPx()

                    // Unplayed straight track on the right
                    val rightStart = (thumbX + thumbR + 4.dp.toPx()).coerceAtMost(size.width - thumbR)
                    if (rightStart < size.width - thumbR) {
                        drawLine(
                            color = Color(0x66FFFFFF),
                            start = Offset(rightStart, baselineY),
                            end = Offset(size.width - thumbR, baselineY),
                            strokeWidth = trackH,
                            cap = StrokeCap.Round
                        )
                    }

                    // Played filled waveform hills above the left segment
                    val leftSpan = (thumbX - thumbR).coerceAtLeast(0f)
                    if (leftSpan > 4f) {
                        val maxHillH = if (media.isPlaying) 12.dp.toPx() else 5.dp.toPx()
                        val phase = if (media.isPlaying) wavePhase else 0.7f
                        val steps = 36

                        // Back soft highlight hill
                        val backHill = Path().apply {
                            moveTo(thumbR, baselineY)
                            for (i in 0..steps) {
                                val t = i.toFloat() / steps
                                val x = thumbR + leftSpan * t
                                val env = sin(t * PI.toFloat())
                                val peak = (0.5f + 0.5f * sin(t * 3.1f * PI.toFloat() - phase)) * env
                                lineTo(x, baselineY - peak * maxHillH)
                            }
                            lineTo(thumbX, baselineY)
                            close()
                        }
                        drawPath(backHill, color = waveAccentLight.copy(alpha = 0.55f))

                        // Front vibrant hill
                        val frontHill = Path().apply {
                            moveTo(thumbR, baselineY)
                            for (i in 0..steps) {
                                val t = i.toFloat() / steps
                                val x = thumbR + leftSpan * t
                                val env = sin(t * PI.toFloat())
                                val peak = (0.45f + 0.55f * sin(t * 2.2f * PI.toFloat() - phase * 1.2f + 1.2f)) * env
                                lineTo(x, baselineY - peak * maxHillH * 0.85f)
                            }
                            lineTo(thumbX, baselineY)
                            close()
                        }
                        drawPath(frontHill, color = waveAccent.copy(alpha = 0.85f))

                        // Crisp played baseline
                        drawLine(
                            color = waveAccent,
                            start = Offset(thumbR, baselineY),
                            end = Offset(thumbX, baselineY),
                            strokeWidth = trackH,
                            cap = StrokeCap.Round
                        )
                    }

                    // Glowing white-ringed circular thumb
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(waveAccent.copy(alpha = 0.55f), Color.Transparent),
                            center = Offset(thumbX, baselineY),
                            radius = thumbR * 2.1f
                        ),
                        radius = thumbR * 2.1f,
                        center = Offset(thumbX, baselineY)
                    )
                    drawCircle(color = waveAccent, radius = thumbR, center = Offset(thumbX, baselineY))
                    drawCircle(
                        color = Color.White,
                        radius = thumbR,
                        center = Offset(thumbX, baselineY),
                        style = Stroke(width = 2.4.dp.toPx())
                    )
                }
            }

            // Timestamps row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (durationMs > 0L) formatMediaTime(shownPosMs) else "--:--",
                    color = Color(0xFFB5BBC6),
                    fontSize = 11.sp
                )
                Text(
                    text = if (durationMs > 0L) formatMediaTime(durationMs) else "--:--",
                    color = Color(0xFFB5BBC6),
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.height(8.dp))

            // One UI transport row: only Prev / Play / Next have translucent circles; custom actions are plain white icons on outer sides
            val oneUiLeftAction = media.customActions.getOrNull(0)
            val oneUiRightAction = media.customActions.getOrNull(1)
            val oneUiHasCustom = oneUiLeftAction != null || oneUiRightAction != null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (oneUiHasCustom) 4.dp else 0.dp),
                horizontalArrangement = if (oneUiHasCustom) Arrangement.SpaceEvenly else Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (oneUiHasCustom) {
                    if (oneUiLeftAction != null) {
                        MediaCustomActionButton(
                            action = oneUiLeftAction,
                            tint = Color.White,
                            containerColor = Color.Transparent,
                            buttonSize = 42.dp,
                            iconSize = 25.dp,
                            onClick = {
                                performSystemHaptic(context, mediaView, stronger = false)
                                MediaPlaybackController.sendCustomAction(oneUiLeftAction)
                            }
                        )
                    } else {
                        Spacer(Modifier.size(42.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0x36FFFFFF))
                        .clickable {
                            performSystemHaptic(context, mediaView, stronger = false)
                            MediaPlaybackController.skipPrevious(context)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_prev_track),
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                if (!oneUiHasCustom) Spacer(Modifier.width(18.dp))

                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Color(0x42FFFFFF))
                        .clickable {
                            performSystemHaptic(context, mediaView, stronger = false)
                            MediaPlaybackController.togglePlayPause(context)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (media.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                if (!oneUiHasCustom) Spacer(Modifier.width(18.dp))

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0x36FFFFFF))
                        .clickable {
                            performSystemHaptic(context, mediaView, stronger = false)
                            MediaPlaybackController.skipNext(context)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next_track),
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                if (oneUiHasCustom) {
                    if (oneUiRightAction != null) {
                        MediaCustomActionButton(
                            action = oneUiRightAction,
                            tint = Color.White,
                            containerColor = Color.Transparent,
                            buttonSize = 42.dp,
                            iconSize = 25.dp,
                            onClick = {
                                performSystemHaptic(context, mediaView, stronger = false)
                                MediaPlaybackController.sendCustomAction(oneUiRightAction)
                            }
                        )
                    } else {
                        Spacer(Modifier.size(42.dp))
                    }
                }
            }

            if (!media.hasNotificationAccess) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.media_grant_notif_access),
                    color = Color(0xFF3E91FF),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        performSystemHaptic(context, mediaView, stronger = false)
                        onOpenNotifPermissionGuide()
                    }
                )
            }
        }
    }
}

@Composable
private fun HyperOsMediaPlayerCard(
    context: Context,
    media: MediaPlaybackState,
    currentPosMs: Long,
    durationMs: Long,
    progress: Float,
    onOpenNotifPermissionGuide: () -> Unit,
    onOpenOutputSwitcher: () -> Unit
) {
    val mediaView = LocalView.current
    val c1 = remember(media.artworkColors, media.artwork != null) {
        media.artworkColors.getOrNull(0)?.let { Color(it) }
            ?: if (media.artwork != null) Color(0xFF6E7685) else Color(0xFF7B2CBF)
    }
    val c2 = remember(media.artworkColors, media.artwork != null) {
        media.artworkColors.getOrNull(1)?.let { Color(it) }
            ?: if (media.artwork != null) Color(0xFF4B5260) else Color(0xFF267AF7)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "hyperMediaGlow")
    val orb1Shift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb1Shift"
    )
    val orb2Shift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb2Shift"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.84f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )
    // Adapt glow intensity to album artwork brightness (dark covers stay moody, bright covers glow richly)
    val brightnessScale = (0.36f + media.artworkBrightness * 0.64f).coerceIn(0.38f, 0.94f)
    val activeAlpha = if (media.isPlaying) brightnessScale * pulse else brightnessScale * 0.50f

    val titleText = media.title.ifBlank { if (media.isPlaying) stringResource(R.string.media_playing_audio) else stringResource(R.string.media_title_default) }
    val artistText = media.artist.ifBlank {
        if (media.hasNotificationAccess) (if (media.isPlaying) stringResource(R.string.media_system_playback) else stringResource(R.string.media_paused))
        else stringResource(R.string.media_control_active)
    }

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF050507))
    ) {
        // Native HyperOS bottom-half ambient glow: strictly <= 50% height with 2 floating horizontal light sources
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val x1 = w * (0.14f + 0.72f * orb1Shift)
            val x2 = w * (0.86f - 0.72f * orb2Shift)
            // Soft bottom lip base gradient (zero tint above 54% height)
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.54f to Color.Transparent,
                        0.80f to c1.copy(alpha = activeAlpha * 0.28f),
                        1.0f to c1.copy(alpha = activeAlpha * 0.58f)
                    )
                )
            )
            // Floating bottom light source #1 (wide horizontally, tightly capped vertically <= 50% card height)
            scale(scaleX = 1.65f, scaleY = 0.62f, pivot = Offset(x1, h * 1.04f)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            c1.copy(alpha = activeAlpha * 0.92f),
                            c1.copy(alpha = activeAlpha * 0.42f),
                            Color.Transparent
                        ),
                        center = Offset(x1, h * 1.04f),
                        radius = h * 0.80f
                    ),
                    radius = h * 0.80f,
                    center = Offset(x1, h * 1.04f)
                )
            }
            // Floating bottom light source #2 (counter-drifting secondary hue)
            scale(scaleX = 1.55f, scaleY = 0.58f, pivot = Offset(x2, h * 1.04f)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            c2.copy(alpha = activeAlpha * 0.82f),
                            c2.copy(alpha = activeAlpha * 0.34f),
                            Color.Transparent
                        ),
                        center = Offset(x2, h * 1.04f),
                        radius = h * 0.74f
                    ),
                    radius = h * 0.74f,
                    center = Offset(x2, h * 1.04f)
                )
            }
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
                        .background(Color(0xFF1E1F24))
                        .clickable {
                            performSystemHaptic(context, mediaView, stronger = false)
                            MediaPlaybackController.openSourceApp(context)
                        },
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
                    if (media.sourceAppMonochromeIcon != null) {
                        Image(
                            bitmap = media.sourceAppMonochromeIcon.asImageBitmap(),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(Color.White),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .size(14.dp)
                        )
                    } else if (media.sourceAppIcon != null) {
                        Image(
                            bitmap = media.sourceAppIcon.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .size(17.dp)
                                .clip(CircleShape)
                                .border(1.dp, Color(0xFF050507), CircleShape)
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
                    onClick = { performSystemHaptic(context, mediaView); onOpenOutputSwitcher() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cast,
                        contentDescription = stringResource(R.string.audio_device),
                        tint = Color(0xFFB4B9C4),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // HyperOS transport controls: evenly spaced across full width when custom actions are present
            val hyperLeftAction = media.customActions.getOrNull(0)
            val hyperRightAction = media.customActions.getOrNull(1)
            val hyperHasCustom = hyperLeftAction != null || hyperRightAction != null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (hyperHasCustom) 6.dp else 0.dp),
                horizontalArrangement = if (hyperHasCustom) Arrangement.SpaceBetween else Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hyperHasCustom) {
                    if (hyperLeftAction != null) {
                        MediaCustomActionButton(
                            action = hyperLeftAction,
                            tint = Color.White,
                            containerColor = Color.Transparent,
                            buttonSize = 44.dp,
                            iconSize = 25.dp,
                            onClick = {
                                performSystemHaptic(context, mediaView, stronger = false)
                                MediaPlaybackController.sendCustomAction(hyperLeftAction)
                            }
                        )
                    } else {
                        Spacer(Modifier.size(44.dp))
                    }
                }
                IconButton(
                    onClick = { performSystemHaptic(context, mediaView, stronger = false); MediaPlaybackController.skipPrevious(context) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_prev_track),
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                if (!hyperHasCustom) Spacer(Modifier.width(28.dp))
                IconButton(
                    onClick = { performSystemHaptic(context, mediaView, stronger = false); MediaPlaybackController.togglePlayPause(context) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (media.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                if (!hyperHasCustom) Spacer(Modifier.width(28.dp))
                IconButton(
                    onClick = { performSystemHaptic(context, mediaView, stronger = false); MediaPlaybackController.skipNext(context) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next_track),
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                if (hyperHasCustom) {
                    if (hyperRightAction != null) {
                        MediaCustomActionButton(
                            action = hyperRightAction,
                            tint = Color.White,
                            containerColor = Color.Transparent,
                            buttonSize = 44.dp,
                            iconSize = 25.dp,
                            onClick = {
                                performSystemHaptic(context, mediaView, stronger = false)
                                MediaPlaybackController.sendCustomAction(hyperRightAction)
                            }
                        )
                    } else {
                        Spacer(Modifier.size(44.dp))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Time + glowing white progress bar + duration (tap + drag scrubbing)
            var barWidthPx by remember { mutableStateOf(1f) }
            var dragFraction by remember { mutableStateOf<Float?>(null) }
            val shownProgress = dragFraction ?: progress
            val shownPosMs = if (dragFraction != null && durationMs > 0L) (durationMs * dragFraction!!).toLong() else currentPosMs
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (durationMs > 0L) formatMediaTime(shownPosMs) else "--:--",
                    color = Color(0xFF9297A3),
                    fontSize = 11.sp
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp)
                        .onSizeChanged { if (it.width > 0) barWidthPx = it.width.toFloat() }
                        .pointerInput(durationMs) {
                            detectTapGestures { offset ->
                                if (durationMs > 0L) {
                                    val f = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                    performSystemHaptic(context, mediaView, stronger = false)
                                    MediaPlaybackController.seekTo(context, (durationMs * f).toLong())
                                }
                            }
                        }
                        .pointerInput(durationMs) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    if (durationMs > 0L) {
                                        dragFraction = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    if (durationMs > 0L) {
                                        change.consume()
                                        dragFraction = (change.position.x / barWidthPx).coerceIn(0f, 1f)
                                    }
                                },
                                onDragEnd = {
                                    val finalF = dragFraction
                                    dragFraction = null
                                    if (finalF != null && durationMs > 0L) {
                                        performSystemHaptic(context, mediaView, stronger = false)
                                        MediaPlaybackController.seekTo(context, (durationMs * finalF).toLong())
                                    }
                                },
                                onDragCancel = { dragFraction = null }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cy = size.height / 2f
                        val h = 5.2.dp.toPx()
                        drawLine(
                            color = Color(0x34FFFFFF),
                            start = Offset(0f, cy),
                            end = Offset(size.width, cy),
                            strokeWidth = h,
                            cap = StrokeCap.Round
                        )
                        val fillEnd = (size.width * shownProgress).coerceAtLeast(if (shownProgress > 0f) h else 0f)
                        if (fillEnd > 0f) {
                            val glowTail = (fillEnd - 26.dp.toPx()).coerceAtLeast(0f)
                            // Authentic Gaussian-blurred soft white comet glow (zero sharp outline)
                            drawIntoCanvas { canvas ->
                                val blurPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                    style = android.graphics.Paint.Style.STROKE
                                    strokeCap = android.graphics.Paint.Cap.ROUND
                                    strokeWidth = h * 1.45f
                                    maskFilter = BlurMaskFilter(9.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                                    shader = android.graphics.LinearGradient(
                                        glowTail, cy,
                                        (fillEnd + 1.dp.toPx()).coerceAtLeast(glowTail + 1f), cy,
                                        intArrayOf(
                                            android.graphics.Color.TRANSPARENT,
                                            android.graphics.Color.argb(140, 255, 255, 255),
                                            android.graphics.Color.argb(235, 255, 255, 255)
                                        ),
                                        floatArrayOf(0f, 0.55f, 1f),
                                        android.graphics.Shader.TileMode.CLAMP
                                    )
                                }
                                canvas.nativeCanvas.drawLine(glowTail, cy, fillEnd, cy, blurPaint)
                            }
                            // Main crisp bar: muted silver-white fading smoothly into pure white at the tip
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color(0xFFA2AAB5),
                                        0.62f to Color(0xFFC4CCD6),
                                        1.0f to Color.White
                                    ),
                                    startX = 0f,
                                    endX = fillEnd.coerceAtLeast(1f)
                                ),
                                start = Offset(0f, cy),
                                end = Offset(fillEnd, cy),
                                strokeWidth = h,
                                cap = StrokeCap.Round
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
                    text = stringResource(R.string.media_grant_notif_access),
                    color = Color(0xFF4788FE),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        performSystemHaptic(context, mediaView, stronger = false)
                        onOpenNotifPermissionGuide()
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
    progress: Float,
    deviceLabel: String,
    onOpenNotifPermissionGuide: () -> Unit,
    onOpenOutputSwitcher: () -> Unit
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

    val titleText = media.title.ifBlank { if (media.isPlaying) stringResource(R.string.media_playing_audio) else stringResource(R.string.media_title_default) }
    val artistText = media.artist.ifBlank {
        if (media.hasNotificationAccess) (if (media.isPlaying) stringResource(R.string.media_system_playback) else stringResource(R.string.media_paused))
        else stringResource(R.string.media_control_active)
    }

    val cardShape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(surfaceTint)
            .clickable {
                performSystemHaptic(context, mediaView, stronger = false)
                MediaPlaybackController.openSourceApp(context)
            }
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
            // Top row: source app icon (left) + M3 tonal output device pill (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (media.sourceAppIcon != null) {
                    Image(
                        bitmap = media.sourceAppIcon.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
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
                }

                val thisDeviceStr = stringResource(R.string.this_device)
                val thisPhoneStr = stringResource(R.string.this_phone)
                val isPhoneOutput = deviceLabel.isBlank() || deviceLabel.equals(thisDeviceStr, ignoreCase = true) ||
                    deviceLabel.equals(thisPhoneStr, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accent)
                        .clickable { performSystemHaptic(context, mediaView); onOpenOutputSwitcher() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isPhoneOutput) Icons.Rounded.Smartphone else Icons.Rounded.Headphones,
                        contentDescription = stringResource(R.string.audio_device),
                        tint = onAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = deviceLabel,
                        color = onAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 136.dp)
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

                val playRadius by animateDpAsState(
                    targetValue = if (media.isPlaying) 15.dp else 24.dp,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                    label = "m3PlayMorph"
                )
                val playShape = RoundedCornerShape(playRadius)
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(46.dp)
                        .clip(playShape)
                        .background(accent)
                        .clickable { performSystemHaptic(context, mediaView, stronger = false); MediaPlaybackController.togglePlayPause(context) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (media.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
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
                    onClick = { performSystemHaptic(context, mediaView, stronger = false); MediaPlaybackController.skipPrevious(context) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_prev_track),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(Modifier.width(8.dp))

                var dragFraction by remember { mutableStateOf<Float?>(null) }
                val shownProgress = dragFraction ?: progress
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .onSizeChanged { if (it.width > 0) barWidthPx = it.width.toFloat() }
                        .pointerInput(durationMs) {
                            detectTapGestures { offset ->
                                if (durationMs > 0L) {
                                    val f = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                    performSystemHaptic(context, mediaView, stronger = false)
                                    MediaPlaybackController.seekTo(context, (durationMs * f).toLong())
                                }
                            }
                        }
                        .pointerInput(durationMs) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    if (durationMs > 0L) {
                                        dragFraction = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    if (durationMs > 0L) {
                                        change.consume()
                                        dragFraction = (change.position.x / barWidthPx).coerceIn(0f, 1f)
                                    }
                                },
                                onDragEnd = {
                                    val finalF = dragFraction
                                    dragFraction = null
                                    if (finalF != null && durationMs > 0L) {
                                        performSystemHaptic(context, mediaView, stronger = false)
                                        MediaPlaybackController.seekTo(context, (durationMs * finalF).toLong())
                                    }
                                },
                                onDragCancel = { dragFraction = null }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cy = size.height / 2f
                        val thumbX = (size.width * shownProgress).coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())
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
                    onClick = { performSystemHaptic(context, mediaView, stronger = false); MediaPlaybackController.skipNext(context) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next_track),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                media.customActions.take(2).forEach { action ->
                    Spacer(Modifier.width(6.dp))
                    MediaCustomActionButton(
                        action = action,
                        tint = Color.White,
                        containerColor = Color.Transparent,
                        buttonSize = 34.dp,
                        iconSize = 22.dp,
                        onClick = {
                            performSystemHaptic(context, mediaView, stronger = false)
                            MediaPlaybackController.sendCustomAction(action)
                        }
                    )
                }
            }

            if (!media.hasNotificationAccess) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.media_grant_notif_access),
                    color = accent,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        performSystemHaptic(context, mediaView, stronger = false)
                        onOpenNotifPermissionGuide()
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
    progress: Float,
    onOpenNotifPermissionGuide: () -> Unit,
    onOpenOutputSwitcher: () -> Unit
) {
    val mediaView = LocalView.current
    val accent = Color(0xFF009CDE)
    val titleText = media.title.ifBlank { if (media.isPlaying) stringResource(R.string.media_playing_audio) else stringResource(R.string.media_title_default) }
    val artistText = media.artist.ifBlank {
        if (media.hasNotificationAccess) (if (media.isPlaying) stringResource(R.string.media_system_playback) else stringResource(R.string.media_paused))
        else stringResource(R.string.media_control_active)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "sennAcousticRibbon")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sennWavePhase"
    )
    val breath by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sennBreath"
    )

    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF101215))
            .border(1.dp, Color(0xFF232830), shape)
    ) {
        val waveC1 = remember(media.artworkColors) {
            media.artworkColors.getOrNull(0)?.let { Color(it) } ?: accent
        }
        val waveC2 = remember(media.artworkColors) {
            media.artworkColors.getOrNull(1)?.let { Color(it) } ?: waveC1
        }

        // Signature Sennheiser acoustic ribbon: pure OLED background, ONLY the wave lines carry dynamic artwork colors
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val baseY = h * 0.57f
            val activeAmp = if (media.isPlaying) h * 0.155f * breath else h * 0.085f
            val phase = if (media.isPlaying) wavePhase else 0.65f
            val shiftFrac = if (media.isPlaying) (wavePhase / (2f * PI.toFloat())) else 0.25f

            val lineCount = 6
            val steps = 56
            for (line in 0 until lineCount) {
                val spread = (line - (lineCount - 1) / 2f) / ((lineCount - 1) / 2f) // -1..1
                val baseAlpha = (0.82f - kotlin.math.abs(spread) * 0.34f) * (if (media.isPlaying) 1f else 0.52f)
                val path = Path()
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = w * t
                    // Sculptural Sennheiser standing wave envelope: fuller on left (visible beside right-aligned buttons)
                    val envelope = sin(t * PI.toFloat()) * (1.15f - 0.32f * t)
                    val primaryWave = sin(t * 2.3f * PI.toFloat() - phase + spread * 0.52f)
                    val idleSculpt = sin(t * 1.5f * PI.toFloat() + spread * 0.7f)
                    val offsetY = if (media.isPlaying) {
                        spread * activeAmp * (0.42f + 0.58f * envelope) +
                            primaryWave * activeAmp * 0.56f * envelope
                    } else {
                        // Calm sculptural acoustic curve on pause (never a flat straight line)
                        spread * activeAmp * (0.40f + 0.60f * envelope) +
                            idleSculpt * activeAmp * 0.48f * envelope
                    }
                    val y = baseY + offsetY
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                val a = baseAlpha.coerceIn(0.14f, 0.85f)
                val gradShift = w * shiftFrac
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            waveC1.copy(alpha = a),
                            waveC2.copy(alpha = a),
                            waveC1.copy(alpha = a),
                            waveC2.copy(alpha = a)
                        ),
                        startX = -w + gradShift,
                        endX = w + gradShift
                    ),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Top row: album art + title/artist + Cast audio output switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1A1E24))
                        .border(1.dp, Color(0xFF2B313B), RoundedCornerShape(10.dp))
                        .clickable {
                            performSystemHaptic(context, mediaView, stronger = false)
                            MediaPlaybackController.openSourceApp(context)
                        },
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
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    if (media.sourceAppIcon != null) {
                        Image(
                            bitmap = media.sourceAppIcon.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .size(17.dp)
                                .clip(CircleShape)
                                .border(1.dp, Color(0xFF101215), CircleShape)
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
                        color = Color(0xFF9BA1AC),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        performSystemHaptic(context, mediaView)
                        onOpenOutputSwitcher()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cast,
                        contentDescription = stringResource(R.string.audio_device),
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Middle row: optional custom actions on the far left, Sennheiser transport controls on the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    media.customActions.take(2).forEach { action ->
                        MediaCustomActionButton(
                            action = action,
                            tint = Color(0xFFD5DCE6),
                            containerColor = Color(0xFF1A1E26),
                            buttonSize = 36.dp,
                            iconSize = 19.dp,
                            onClick = {
                                performSystemHaptic(context, mediaView, stronger = false)
                                MediaPlaybackController.sendCustomAction(action)
                            }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            performSystemHaptic(context, mediaView, stronger = false)
                            MediaPlaybackController.skipPrevious(context)
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_prev_track),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent)
                            .clickable {
                                performSystemHaptic(context, mediaView, stronger = false)
                                MediaPlaybackController.togglePlayPause(context)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (media.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            performSystemHaptic(context, mediaView, stronger = false)
                            MediaPlaybackController.skipNext(context)
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next_track),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Bottom row: precision thin Sennheiser seekbar (tap + drag scrubbing) + timestamps
            var barWidthPx by remember { mutableStateOf(1f) }
            var dragFraction by remember { mutableStateOf<Float?>(null) }
            val shownProgress = dragFraction ?: progress
            val shownPosMs = if (dragFraction != null && durationMs > 0L) (durationMs * dragFraction!!).toLong() else currentPosMs
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (durationMs > 0L) formatMediaTime(shownPosMs) else "--:--",
                    color = Color(0xFF9298A3),
                    fontSize = 11.sp
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp)
                        .onSizeChanged { if (it.width > 0) barWidthPx = it.width.toFloat() }
                        .pointerInput(durationMs) {
                            detectTapGestures { offset ->
                                if (durationMs > 0L) {
                                    val f = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                    performSystemHaptic(context, mediaView, stronger = false)
                                    MediaPlaybackController.seekTo(context, (durationMs * f).toLong())
                                }
                            }
                        }
                        .pointerInput(durationMs) {
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    if (durationMs > 0L) {
                                        dragFraction = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    if (durationMs > 0L) {
                                        change.consume()
                                        dragFraction = (change.position.x / barWidthPx).coerceIn(0f, 1f)
                                    }
                                },
                                onDragEnd = {
                                    val finalF = dragFraction
                                    dragFraction = null
                                    if (finalF != null && durationMs > 0L) {
                                        performSystemHaptic(context, mediaView, stronger = false)
                                        MediaPlaybackController.seekTo(context, (durationMs * finalF).toLong())
                                    }
                                },
                                onDragCancel = { dragFraction = null }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cy = size.height / 2f
                        val r = 5.5.dp.toPx()
                        val usable = (size.width - r * 2f).coerceAtLeast(1f)
                        val cx = r + usable * shownProgress
                        val stroke = 2.6.dp.toPx()
                        drawLine(
                            color = Color(0xFF3A3F47),
                            start = Offset(r, cy),
                            end = Offset(size.width - r, cy),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = accent,
                            start = Offset(r, cy),
                            end = Offset(cx, cy),
                            strokeWidth = stroke,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = accent.copy(alpha = 0.28f),
                            radius = r * 1.75f,
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = accent,
                            radius = r,
                            center = Offset(cx, cy)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (durationMs > 0L) formatMediaTime(durationMs) else "--:--",
                    color = Color(0xFF9298A3),
                    fontSize = 11.sp
                )
            }

            if (!media.hasNotificationAccess) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.media_grant_notif_access),
                    color = accent,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        performSystemHaptic(context, mediaView, stronger = false)
                        onOpenNotifPermissionGuide()
                    }
                )
            }
        }
    }
}

@Composable
private fun SennheiserNoiseControlCard(
    state: HeadphoneState,
    onApply: (SennheiserNoiseMode, Int) -> Unit,
    onRefresh: () -> Unit,
    onAntiWindChange: (SennheiserAntiWindMode) -> Unit,
    onSidetoneChange: (Int) -> Unit,
    onTransparencyAutoPauseChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val uiTheme = LocalAppUiTheme.current
    val isOneUi = uiTheme == AppUiTheme.ONE_UI
    val isScp = uiTheme == AppUiTheme.SMART_CONTROL
    val isM3E = uiTheme == AppUiTheme.MATERIAL_YOU
    val isHyperOs = !isOneUi && !isScp && !isM3E

    val accentColor = when {
        isScp -> Color(0xFF009CDE)
        isOneUi -> Color(0xFF3E91FF)
        isM3E -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primary
    }
    val onAccentColor = if (isM3E) MaterialTheme.colorScheme.onPrimary else Color.White

    var sliderFloat by remember { mutableFloatStateOf(state.sennheiserTransparencyLevel.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var lastActiveAntiWind by remember { mutableStateOf(SennheiserAntiWindMode.AUTO) }
    LaunchedEffect(state.sennheiserAntiWind) {
        if (state.sennheiserAntiWind != SennheiserAntiWindMode.OFF) {
            lastActiveAntiWind = state.sennheiserAntiWind
        }
    }
    var lastDetentBucket by remember { mutableIntStateOf(-1) }
    var sliderWidthPx by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(state.sennheiserTransparencyLevel, isDragging) {
        if (!isDragging) {
            sliderFloat = state.sennheiserTransparencyLevel.toFloat()
        }
    }

    val displayedMode = if (isDragging) SennheiserNoiseMode.CUSTOM else state.sennheiserNoiseMode
    val isOff = displayedMode == SennheiserNoiseMode.OFF
    val isCustom = displayedMode == SennheiserNoiseMode.CUSTOM
    val isAdaptive = displayedMode == SennheiserNoiseMode.ADAPTIVE

    val displayedLevel = sliderFloat.roundToInt().coerceIn(0, 100)
    val ancPercent = if (isOff) 0 else ((50 - displayedLevel).coerceAtLeast(0) * 2)
    val transparencyPercent = if (isOff) 0 else ((displayedLevel - 50).coerceAtLeast(0) * 2)
    val transparencyFrac = (sliderFloat / 100f).coerceIn(0f, 1f)

    // Smoothly animate right-side wave opening (ANC 100% -> flat beam; 100% Transp -> wide wave)
    val targetRightSpread = when (displayedMode) {
        SennheiserNoiseMode.OFF -> 0.72f
        SennheiserNoiseMode.ADAPTIVE -> 0.56f
        SennheiserNoiseMode.CUSTOM -> 0.06f + 0.76f * transparencyFrac
    }
    val rightSpread by animateFloatAsState(
        targetValue = targetRightSpread,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "sennRightSpread"
    )

    val targetOffBlend = if (isOff) 1f else 0f
    val offBlend by animateFloatAsState(
        targetValue = targetOffBlend,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "sennOffBlend"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "sennWaveAnim")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sennWavePhase"
    )

    // Theme-harmonized acoustic ribbon colors
    val cyanBright = when {
        isM3E -> accentColor
        isScp -> Color(0xFF00B4FF)
        else -> lerp(Color(0xFF00B4FF), accentColor, 0.35f)
    }
    val cyanDeep = when {
        isM3E -> lerp(accentColor, Color.Black, 0.45f)
        isScp -> Color(0xFF005C99)
        else -> lerp(Color(0xFF005C99), accentColor, 0.35f)
    }
    val offBright = Color(0xFFB8BEC8)
    val offDeep = Color(0xFF454B54)

    val activeBright = lerp(cyanBright, offBright, offBlend)
    val activeDeep = lerp(cyanDeep, offDeep, offBlend)

    ClickableHeaderSectionCard(
        title = stringResource(R.string.section_noise_control),
        subtitle = stringResource(R.string.label_ambient_sound_control),
        icon = Icons.Rounded.GraphicEq,
        iconTint = if (isOff) MaterialTheme.colorScheme.onSurfaceVariant else accentColor,
        onHeaderClick = {
            performSystemHaptic(context, view, stronger = false)
            showDetailsDialog = true
        },
        onRefresh = if (state.isConnected) {
            {
                performSystemHaptic(context, view, stronger = false)
                onRefresh()
            }
        } else null
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {

            // 3-way mode selector adapted to each UI theme:
            // - HyperOS: 14dp rounded outline chip with tinted blue fill + 1.5dp accent border
            // - One UI: fully rounded pill (CircleShape) with soft fill / solid blue active fill
            // - Smart Control Plus (SCP): original 8dp solid blue active button, borderless inactive
            // - M3 Expressive: morphing corner pill (20dp active / 12dp inactive) with M3E dynamic primary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SennheiserNoiseMode.entries.forEach { mode ->
                    val selected = displayedMode == mode
                    val cornerDp by animateDpAsState(
                        targetValue = when {
                            isOneUi -> 22.dp
                            isScp -> 8.dp
                            isM3E -> if (selected) 20.dp else 12.dp
                            else -> 14.dp // HyperOS
                        },
                        animationSpec = tween(200),
                        label = "sennSegCorner"
                    )
                    val targetBg = when {
                        isHyperOs -> if (selected) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.03f)
                        isOneUi -> if (selected) accentColor else Color.White.copy(alpha = 0.08f)
                        isScp -> if (selected) accentColor else Color.Transparent
                        else -> if (selected) accentColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    }
                    val targetBorder = when {
                        isHyperOs -> if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
                        else -> Color.Transparent
                    }
                    val targetBorderWidth = if (isHyperOs) (if (selected) 1.5.dp else 1.dp) else 0.dp
                    val targetText = when {
                        isHyperOs -> if (selected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                        isOneUi -> if (selected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f)
                        isScp -> if (selected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f)
                        else -> if (selected) onAccentColor else MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    val bgColor by animateColorAsState(targetValue = targetBg, animationSpec = tween(200), label = "sennSegBg")
                    val borderColor by animateColorAsState(targetValue = targetBorder, animationSpec = tween(200), label = "sennSegBorder")
                    val textColor by animateColorAsState(targetValue = targetText, animationSpec = tween(200), label = "sennSegText")
                    val segShape = RoundedCornerShape(cornerDp)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(segShape)
                            .background(bgColor)
                            .then(
                                if (targetBorderWidth > 0.dp) Modifier.border(targetBorderWidth, borderColor, segShape)
                                else Modifier
                            )
                            .clickable {
                                performSystemHaptic(context, view, stronger = false)
                                onApply(mode, displayedLevel)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(mode.labelRes),
                            color = textColor,
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Smart Control Plus style acoustic wave ribbon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cy = h / 2f

                    // Subtle vertical center axis
                    drawLine(
                        color = Color.White.copy(alpha = 0.16f),
                        start = Offset(w / 2f, 2.dp.toPx()),
                        end = Offset(w / 2f, h - 2.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )

                    val maxHalfHeight = h * 0.40f
                    val strandCount = 13
                    val halfCount = strandCount / 2
                    val steps = 64

                    for (idx in -halfCount..halfCount) {
                        val u = idx.toFloat() / halfCount.toFloat()
                        val absU = abs(u)
                        val strandColor = lerp(activeDeep, activeBright, absU)
                            .copy(alpha = 0.26f + 0.70f * absU)
                        val strokeW = (0.85f + 0.65f * absU).dp.toPx()

                        val path = Path()
                        for (s in 0..steps) {
                            val t = s.toFloat() / steps.toFloat()
                            val x = t * w

                            val centerDist = (t - 0.50f) / 0.18f
                            val pinch = 1f - 0.88f * exp((-centerDist * centerDist).toDouble()).toFloat()
                            val leftEnv = (0.78f + 0.22f * sin(t * 2.0 * PI * 1.4).toFloat()) * pinch
                            val rightEnv = if (t >= 0.50f) {
                                val rightT = ((t - 0.50f) / 0.50f).coerceIn(0f, 1f)
                                val smoothOpen = rightT * rightT * (3f - 2f * rightT)
                                0.08f + rightSpread * smoothOpen
                            } else {
                                leftEnv
                            }
                            val activeEnv = if (t < 0.50f) leftEnv else rightEnv

                            val offCrest1 = exp(-(((t - 0.14f) / 0.16f) * ((t - 0.14f) / 0.16f)).toDouble()).toFloat()
                            val offCrest2 = exp(-(((t - 0.51f) / 0.14f) * ((t - 0.51f) / 0.14f)).toDouble()).toFloat()
                            val offCrest3 = exp(-(((t - 0.80f) / 0.18f) * ((t - 0.80f) / 0.18f)).toDouble()).toFloat()
                            val offEnv = (0.14f + 0.72f * offCrest1 + 0.86f * offCrest2 + 0.52f * offCrest3).coerceAtMost(1.0f)

                            val env = activeEnv * (1f - offBlend) + offEnv * offBlend
                            val rippleAmp = when {
                                isOff -> 0.025f
                                isAdaptive -> 0.055f
                                else -> 0.035f
                            }
                            val ripple = rippleAmp * sin(
                                (t * 2.0 * PI * 1.5).toFloat() + wavePhase + u * 0.5f
                            )
                            val y = cy + u * maxHalfHeight * (env + ripple)
                            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = strandColor,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Bipolar readout: ANC 100% | 0% Прозорість <-> ANC 0% | 0% Прозорість <-> ANC 0% | 100% Прозорість
            val mutedText = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ANC $ancPercent%",
                    color = if (isCustom && ancPercent > 0) accentColor else mutedText,
                    fontSize = 12.5.sp,
                    fontWeight = if (isCustom && ancPercent > 0) FontWeight.SemiBold else FontWeight.Normal,
                    lineHeight = 16.sp
                )
                Text(
                    text = stringResource(R.string.trans_pct_prefix_fmt, transparencyPercent),
                    color = if (isCustom && transparencyPercent > 0) accentColor else mutedText,
                    fontSize = 12.5.sp,
                    fontWeight = if (isCustom && transparencyPercent > 0) FontWeight.SemiBold else FontWeight.Normal,
                    lineHeight = 16.sp
                )
            }

            Spacer(Modifier.height(4.dp))

            // Theme-adapted thin bipolar slider:
            // - Thin track across all themes, active accent fill from center dot outward
            // - HyperOS: crisp white circular thumb with accent ring
            // - One UI: soft large white thumb with outer halo
            // - SCP: original solid Sennheiser blue circular thumb
            // - M3E: expressive vertical pill thumb in M3 dynamic primary color
            val displayedSliderFrac = if (isOff) 0.5f else transparencyFrac
            val mutedThumb = Color(0xFF8C929E)
            val centerDotColor = if (isCustom) accentColor else mutedThumb

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .alpha(if (isOff) 0.50f else 1f)
                    .onSizeChanged { sz -> sliderWidthPx = sz.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(isCustom) {
                        if (!isCustom) return@pointerInput
                        detectTapGestures { offset ->
                            val padPx = 11.dp.toPx()
                            val usable = (sliderWidthPx - padPx * 2f).coerceAtLeast(1f)
                            val raw = (((offset.x - padPx) / usable).coerceIn(0f, 1f) * 100f)
                            val snapped = if (abs(raw - 50f) <= 4f) 50 else raw.roundToInt().coerceIn(0, 100)
                            sliderFloat = snapped.toFloat()
                            performSystemHaptic(context, view, stronger = false)
                            onApply(SennheiserNoiseMode.CUSTOM, snapped)
                        }
                    }
                    .pointerInput(isCustom) {
                        if (!isCustom) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val padPx = 11.dp.toPx()
                                val usable = (sliderWidthPx - padPx * 2f).coerceAtLeast(1f)
                                sliderFloat = (((offset.x - padPx) / usable).coerceIn(0f, 1f) * 100f)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val padPx = 11.dp.toPx()
                                val usable = (sliderWidthPx - padPx * 2f).coerceAtLeast(1f)
                                val raw = (((change.position.x - padPx) / usable).coerceIn(0f, 1f) * 100f)
                                sliderFloat = raw
                                val bucket = when {
                                    raw <= 2f -> 0
                                    abs(raw - 50f) <= 3.5f -> 1
                                    raw >= 98f -> 2
                                    else -> -1
                                }
                                if (bucket != -1 && bucket != lastDetentBucket) {
                                    performSystemHaptic(context, view, stronger = false)
                                }
                                lastDetentBucket = bucket
                            },
                            onDragEnd = {
                                isDragging = false
                                val snapped = if (abs(sliderFloat - 50f) <= 4f) {
                                    50
                                } else {
                                    sliderFloat.roundToInt().coerceIn(0, 100)
                                }
                                sliderFloat = snapped.toFloat()
                                lastDetentBucket = -1
                                performSystemHaptic(context, view, stronger = false)
                                onApply(SennheiserNoiseMode.CUSTOM, snapped)
                            },
                            onDragCancel = {
                                isDragging = false
                                lastDetentBucket = -1
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val padPx = 11.dp.toPx()
                    val leftX = padPx
                    val rightX = size.width - padPx
                    val centerX = (leftX + rightX) / 2f
                    val cy = size.height / 2f
                    val thumbX = leftX + (rightX - leftX) * displayedSliderFrac

                    // Thin base track
                    drawLine(
                        color = Color.White.copy(alpha = 0.20f),
                        start = Offset(leftX, cy),
                        end = Offset(rightX, cy),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Active accent fill from center dot outward toward thumb
                    if (isCustom && abs(thumbX - centerX) > 1f) {
                        drawLine(
                            color = accentColor,
                            start = Offset(centerX, cy),
                            end = Offset(thumbX, cy),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Center detent dot
                    drawCircle(
                        color = centerDotColor,
                        radius = 3.5.dp.toPx(),
                        center = Offset(centerX, cy)
                    )

                    // Theme-specific thumb
                    if (!isOff) {
                        when {
                            isM3E -> {
                                // M3 Expressive vertical rounded handle
                                val barW = 4.dp.toPx()
                                val barH = 22.dp.toPx()
                                drawRoundRect(
                                    color = if (isCustom) accentColor else mutedThumb,
                                    topLeft = Offset(thumbX - barW / 2f, cy - barH / 2f),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }
                            isOneUi -> {
                                // One UI soft halo + crisp white circular thumb
                                if (isCustom) {
                                    drawCircle(
                                        color = accentColor.copy(alpha = 0.26f),
                                        radius = 12.dp.toPx(),
                                        center = Offset(thumbX, cy)
                                    )
                                }
                                drawCircle(
                                    color = if (isCustom) Color.White else mutedThumb,
                                    radius = 8.5.dp.toPx(),
                                    center = Offset(thumbX, cy)
                                )
                            }
                            isHyperOs -> {
                                // HyperOS white circular thumb with thin accent border
                                drawCircle(
                                    color = if (isCustom) Color.White else mutedThumb,
                                    radius = 8.dp.toPx(),
                                    center = Offset(thumbX, cy)
                                )
                                if (isCustom) {
                                    drawCircle(
                                        color = accentColor,
                                        radius = 8.dp.toPx(),
                                        center = Offset(thumbX, cy),
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                }
                            }
                            else -> {
                                // Smart Control Plus original solid blue circular thumb
                                drawCircle(
                                    color = if (isCustom) accentColor else mutedThumb,
                                    radius = 8.5.dp.toPx(),
                                    center = Offset(thumbX, cy)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
            Spacer(Modifier.height(10.dp))

            // Compact Anti-wind toggle row (matches Smart Control Plus main card)
            val antiWindOn = state.sennheiserAntiWind != SennheiserAntiWindMode.OFF
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        performSystemHaptic(context, view, stronger = false)
                        showDetailsDialog = true
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Air,
                        contentDescription = null,
                        tint = if (antiWindOn) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.senn_anti_wind),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.senn_anti_wind_sub),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
                ThemedSwitch(
                    checked = antiWindOn,
                    onCheckedChange = { enabled ->
                        performSystemHaptic(context, view, stronger = false)
                        onAntiWindChange(if (enabled) lastActiveAntiWind else SennheiserAntiWindMode.OFF)
                    }
                )
            }
        }
    }

    if (showDetailsDialog) {
        SennheiserNoiseControlDialog(
            state = state,
            accentColor = accentColor,
            onAntiWindChange = onAntiWindChange,
            onSidetoneChange = onSidetoneChange,
            onTransparencyAutoPauseChange = onTransparencyAutoPauseChange,
            onDismiss = { showDetailsDialog = false }
        )
    }
}

/**
 * Fires gentle linear-motor haptic feedback synced with Android & Xiaomi HyperOS system settings:
 * - Respects Settings.System.HAPTIC_FEEDBACK_ENABLED (disabled -> silent).
 * - Scales amplitude by HyperOS `haptic_feedback_infinite_intensity` (or `haptic_feedback_intensity`).
 * - Uses PRIMITIVE_LOW_TICK / PRIMITIVE_TICK on Android 12+ linear motors instead of heavy KEYBOARD_TAP.
 */
private fun performSystemHaptic(context: Context, view: View, stronger: Boolean = false) {
    try {
        val cr = context.contentResolver
        val enabled = Settings.System.getInt(cr, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1)
        if (enabled == 0) return

        val infiniteIntensity = runCatching {
            Settings.System.getFloat(cr, "haptic_feedback_infinite_intensity", -1f)
        }.getOrDefault(-1f)

        val levelFactor = when {
            infiniteIntensity >= 0f -> (infiniteIntensity / 1.5f).coerceIn(0f, 1f)
            else -> {
                val intLevel = runCatching {
                    Settings.System.getInt(cr, "haptic_feedback_intensity", 2)
                }.getOrDefault(2)
                (intLevel / 3f).coerceIn(0f, 1f)
            }
        }
        if (levelFactor <= 0.01f) return

        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        val vibrator = vm?.defaultVibrator
        if (vibrator != null && vibrator.hasVibrator()) {
            val primitive = when {
                !stronger && vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK) ->
                    VibrationEffect.Composition.PRIMITIVE_LOW_TICK
                vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK) ->
                    VibrationEffect.Composition.PRIMITIVE_TICK
                else -> -1
            }
            if (primitive != -1) {
                val baseScale = if (stronger) 0.42f else 0.26f
                val finalScale = (baseScale * levelFactor).coerceIn(0.10f, 0.55f)
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(primitive, finalScale)
                    .compose()
                vibrator.vibrate(effect)
                return
            }
        }

        // Lightest built-in View fallback
        view.performHapticFeedback(HapticFeedbackConstants.TEXT_HANDLE_MOVE)
    } catch (_: Throwable) {
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                performSystemHaptic(context, view, stronger = false)
                onClick()
            }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                lineHeight = 19.sp
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun requestAddQuickSettingsTile(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val statusBarManager = context.getSystemService(StatusBarManager::class.java)
        if (statusBarManager != null) {
            runCatching {
                statusBarManager.requestAddTileService(
                    ComponentName(context, HeadphoneQuickTileService::class.java),
                    context.getString(R.string.qs_tile_label),
                    AndroidIcon.createWithResource(context, R.drawable.ic_accentum_plus),
                    context.mainExecutor
                ) { resultCode ->
                    when (resultCode) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> {
                            Toast.makeText(context, context.getString(R.string.qs_tile_added), Toast.LENGTH_SHORT).show()
                        }
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> {
                            Toast.makeText(context, context.getString(R.string.qs_tile_already), Toast.LENGTH_SHORT).show()
                        }
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> {
                            // User cancelled the system dialog
                        }
                        else -> {
                            Toast.makeText(
                                context,
                                context.getString(R.string.qs_tile_manual_hint),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
                return
            }
        }
    }
    Toast.makeText(
        context,
        context.getString(R.string.qs_tile_manual_hint),
        Toast.LENGTH_LONG
    ).show()
}


@Composable
private fun SennheiserSoundEqualizerCard(
    state: HeadphoneState,
    onSoundModeChange: (SennheiserSoundMode) -> Unit,
    onBassBoostChange: (Boolean) -> Unit,
    onEqBandChange: (bandIndex: Int, gainTenthsDb: Int) -> Unit,
    onEqPresetApply: (gainsTenthsDb: List<Int>) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { AppPreferences(context) }
    var customPresets by remember { mutableStateOf(prefs.getCustomEqPresets()) }

    val presetNeutral = stringResource(R.string.sound_mode_neutral)
    val presetPodcast = stringResource(R.string.sound_mode_podcast)
    val presetPersonalization = stringResource(R.string.sound_mode_personalization)
    val presetRock = stringResource(R.string.eq_preset_rock)
    val presetPop = stringResource(R.string.eq_preset_pop)
    val presetDance = stringResource(R.string.eq_preset_dance)
    val presetHipHop = stringResource(R.string.eq_preset_hiphop)
    val presetClassical = stringResource(R.string.eq_preset_classical)
    val presetMovie = stringResource(R.string.eq_preset_movie)
    val presetJazz = stringResource(R.string.eq_preset_jazz)
    val unsavedCustomLabel = stringResource(R.string.eq_unsaved_custom)

    data class SoundTile(
        val id: String,
        val title: String,
        val mode: SennheiserSoundMode,
        val gains: List<Int>?,
        val isCustomSaved: Boolean = false
    )

    // Exact official Sennheiser Smart Control Plus 5-band preset values (tenths of dB: 50Hz, 250Hz, 800Hz, 3kHz, 8kHz)
    val builtInTiles = listOf(
        SoundTile("neutral", presetNeutral, SennheiserSoundMode.EQUALIZER, listOf(0, 0, 0, 0, 0)),
        SoundTile("podcast", presetPodcast, SennheiserSoundMode.PODCAST, null),
        SoundTile("personalization", presetPersonalization, SennheiserSoundMode.SOUND_PERSONALIZATION, null),
        SoundTile("rock", presetRock, SennheiserSoundMode.EQUALIZER, listOf(0, 0, 30, 30, -10)),
        SoundTile("pop", presetPop, SennheiserSoundMode.EQUALIZER, listOf(0, -50, 0, 50, 0)),
        SoundTile("dance", presetDance, SennheiserSoundMode.EQUALIZER, listOf(20, -30, -30, 10, 10)),
        SoundTile("hiphop", presetHipHop, SennheiserSoundMode.EQUALIZER, listOf(30, -10, -40, 20, 0)),
        SoundTile("classical", presetClassical, SennheiserSoundMode.EQUALIZER, listOf(0, 0, 0, 10, 20)),
        SoundTile("movie", presetMovie, SennheiserSoundMode.EQUALIZER, listOf(0, 0, 20, 20, -10)),
        SoundTile("jazz", presetJazz, SennheiserSoundMode.EQUALIZER, listOf(-30, 0, 20, 20, 0))
    )
    val customTiles = customPresets.map { cp ->
        SoundTile("custom_${cp.name}", cp.name, SennheiserSoundMode.EQUALIZER, cp.bands, isCustomSaved = true)
    }
    val tiles = builtInTiles + customTiles

    val currentBands = if (state.sennheiserEqBands.size == 5) state.sennheiserEqBands else listOf(0, 0, 0, 0, 0)
    var showGraphicEqDialog by remember { mutableStateOf(false) }

    fun matchesPreset(a: List<Int>, b: List<Int>): Boolean =
        a.size == 5 && b.size == 5 && (0..4).all { abs(a[it] - b[it]) <= 1 }

    val matchedTile = when (state.sennheiserSoundMode) {
        SennheiserSoundMode.PODCAST -> tiles.firstOrNull { it.id == "podcast" }
        SennheiserSoundMode.SOUND_PERSONALIZATION -> tiles.firstOrNull { it.id == "personalization" }
        else -> tiles.firstOrNull { it.gains != null && matchesPreset(it.gains, currentBands) }
    }
    val activeTileId = matchedTile?.id
    val activeTileTitle = matchedTile?.title ?: unsavedCustomLabel
    val activeCustomPresetName = if (matchedTile?.isCustomSaved == true) matchedTile.title else null

    SectionCard(title = stringResource(R.string.section_sound_eq)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Compact header row with codec + sample rate and quick '>' to Graphic EQ
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showGraphicEqDialog = true },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = state.effectiveCodecWithRateLabel.ifBlank { activeTileTitle },
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Smart Control Plus horizontal preset tiles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                tiles.forEach { tile ->
                    val selected = tile.id == activeTileId
                    val isEditableEq = tile.gains != null
                    val tileBg = if (selected) Color(0xFF009CDE) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    val tileBorder = if (selected) Color(0xFF009CDE) else Color(0x2AFFFFFF)
                    val contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface

                    Column(
                        modifier = Modifier
                            .width(114.dp)
                            .height(104.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(tileBg)
                            .border(1.dp, tileBorder, RoundedCornerShape(16.dp))
                            .clickable {
                                if (selected && isEditableEq) {
                                    showGraphicEqDialog = true
                                } else if (tile.gains != null) {
                                    onEqPresetApply(tile.gains)
                                } else {
                                    onSoundModeChange(tile.mode)
                                }
                            }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = tile.title,
                            color = contentColor,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().height(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            when {
                                tile.mode == SennheiserSoundMode.PODCAST -> Icon(
                                    painter = painterResource(R.drawable.ic_senn_podcast),
                                    contentDescription = null,
                                    tint = contentColor.copy(alpha = if (selected) 0.95f else 0.78f),
                                    modifier = Modifier.size(19.dp)
                                )
                                tile.mode == SennheiserSoundMode.SOUND_PERSONALIZATION -> Icon(
                                    painter = painterResource(R.drawable.ic_senn_sound_personalization),
                                    contentDescription = null,
                                    tint = contentColor.copy(alpha = if (selected) 0.95f else 0.78f),
                                    modifier = Modifier.size(19.dp)
                                )
                                selected && isEditableEq -> AnimatedPlayingEqBars(
                                    color = Color.White,
                                    modifier = Modifier.width(24.dp).height(16.dp)
                                )
                                else -> Spacer(Modifier.size(1.dp))
                            }
                            if (selected && isEditableEq) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Single clean Bass Boost toggle row (Smart Control Plus style)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.bass_boost_title),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                ThemedSwitch(
                    checked = state.sennheiserBassBoost,
                    enabled = state.sennheiserSoundMode == SennheiserSoundMode.EQUALIZER,
                    onCheckedChange = onBassBoostChange
                )
            }
        }
    }

    if (showGraphicEqDialog) {
        SennheiserGraphicEqDialog(
            presetName = activeTileTitle,
            initialBandsTenthsDb = currentBands,
            customPresetName = activeCustomPresetName,
            onBandCommit = onEqBandChange,
            onReset = { onEqPresetApply(listOf(0, 0, 0, 0, 0)) },
            onSavePreset = { name, savedBands ->
                customPresets = prefs.saveCustomEqPreset(name, savedBands)
                onEqPresetApply(savedBands)
            },
            onDeletePreset = { name ->
                customPresets = prefs.deleteCustomEqPreset(name)
            },
            onDismiss = { showGraphicEqDialog = false }
        )
    }
}

@Composable
private fun AnimatedPlayingEqBars(
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "playingEqBars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eqBarsPhase"
    )
    Canvas(modifier = modifier) {
        val barCount = 7
        val strokeW = 1.6.dp.toPx()
        val gap = (size.width - strokeW * barCount) / (barCount - 1).coerceAtLeast(1)
        val freqs = floatArrayOf(1f, 2f, 1f, 2f, 1f, 2f, 1f)
        val offsets = floatArrayOf(0.0f, 1.1f, 2.3f, 0.7f, 3.1f, 1.9f, 4.2f)
        val baseHeights = floatArrayOf(0.55f, 0.35f, 0.75f, 0.90f, 0.65f, 0.45f, 0.30f)
        for (i in 0 until barCount) {
            val wave = 0.5f + 0.5f * sin(phase * freqs[i] + offsets[i])
            val hFrac = (0.18f + (baseHeights[i] * 0.45f + wave * 0.55f) * 0.80f).coerceIn(0.18f, 1f)
            val barH = size.height * hFrac
            val x = i * (strokeW + gap) + strokeW / 2f
            drawLine(
                color = color,
                start = Offset(x, size.height),
                end = Offset(x, size.height - barH),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun SennheiserGraphicEqDialog(
    presetName: String,
    initialBandsTenthsDb: List<Int>,
    customPresetName: String? = null,
    onBandCommit: (bandIndex: Int, gainTenthsDb: Int) -> Unit,
    onReset: () -> Unit,
    onSavePreset: (String, List<Int>) -> Unit = { _, _ -> },
    onDeletePreset: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val freqLabels = remember { listOf("50Hz", "250Hz", "800Hz", "3kHz", "8kHz") }
    var bands by remember(initialBandsTenthsDb) {
        mutableStateOf(if (initialBandsTenthsDb.size == 5) initialBandsTenthsDb else listOf(0, 0, 0, 0, 0))
    }
    var showSaveDialog by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0A0D12))
                .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Graphic EQ",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = presetName,
                        color = Color(0xFF009CDE),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (customPresetName != null) {
                        IconButton(onClick = {
                            onDeletePreset(customPresetName)
                            onDismiss()
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = Color(0xFFEF4444))
                        }
                    }
                    IconButton(onClick = { showSaveDialog = true }) {
                        Icon(Icons.Rounded.Check, contentDescription = stringResource(R.string.eq_save_preset_btn), tint = Color(0xFF009CDE))
                    }
                    IconButton(onClick = {
                        bands = listOf(0, 0, 0, 0, 0)
                        onReset()
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color(0xFFCBD5E1))
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White)
                    }
                }
            }

            // Frequency headers + current dB values
            Row(modifier = Modifier.fillMaxWidth()) {
                freqLabels.forEachIndexed { idx, label ->
                    val gainTenths = bands.getOrElse(idx) { 0 }
                    val dbText = if (gainTenths == 0) "0" else String.format(java.util.Locale.US, "%+.1f", gainTenths / 10f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(label, color = Color(0xFF94A3B8), fontSize = 11.5.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(dbText, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // 5 Vertical Sennheiser-style tracks with connecting blue curve
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val colW = size.width / 5f
                    val padY = 18.dp.toPx()
                    val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                    val points = (0..4).map { idx ->
                        val g = bands.getOrElse(idx) { 0 }.coerceIn(-60, 60)
                        val norm = (60f - g) / 120f // +60 -> top (0), -60 -> bottom (1)
                        Offset(colW * idx + colW / 2f, padY + norm * usableH)
                    }
                    // Vertical rails
                    points.forEach { pt ->
                        drawLine(
                            color = Color(0x40FFFFFF),
                            start = Offset(pt.x, padY),
                            end = Offset(pt.x, size.height - padY),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    // Connecting Sennheiser blue line
                    for (i in 0 until 4) {
                        drawLine(
                            color = Color(0xFF009CDE),
                            start = points[i],
                            end = points[i + 1],
                            strokeWidth = 3.dp.toPx()
                        )
                    }
                    // Circular handles
                    points.forEach { pt ->
                        drawCircle(color = Color(0xFF3A414D), radius = 14.dp.toPx(), center = pt)
                        drawCircle(color = Color(0x55FFFFFF), radius = 14.dp.toPx(), center = pt, style = Stroke(width = 1.dp.toPx()))
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(pt.x - 4.dp.toPx(), pt.y - 2.dp.toPx()),
                            end = Offset(pt.x + 4.dp.toPx(), pt.y - 2.dp.toPx()),
                            strokeWidth = 1.5.dp.toPx()
                        )
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(pt.x - 4.dp.toPx(), pt.y + 2.dp.toPx()),
                            end = Offset(pt.x + 4.dp.toPx(), pt.y + 2.dp.toPx()),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                }

                // Touch targets for each vertical band
                Row(modifier = Modifier.fillMaxSize()) {
                    for (idx in 0..4) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .pointerInput(idx) {
                                    detectVerticalDragGestures(
                                        onDragEnd = { onBandCommit(idx, bands[idx]) },
                                        onDragCancel = { onBandCommit(idx, bands[idx]) },
                                        onVerticalDrag = { change, _ ->
                                            change.consume()
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            val norm = (change.position.y / h).coerceIn(0f, 1f)
                                            val rawTenths = (60f - norm * 120f)
                                            val snapped = ((rawTenths / 5f).roundToInt() * 5).coerceIn(-60, 60)
                                            bands = bands.toMutableList().apply { this[idx] = snapped }
                                        }
                                    )
                                }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Bass", color = Color(0xFF94A3B8), fontSize = 12.sp)
                Text("Mid", color = Color(0xFF94A3B8), fontSize = 12.sp)
                Text("Highs", color = Color(0xFF94A3B8), fontSize = 12.sp)
            }
        }
    }

    if (showSaveDialog) {
        var nameInput by remember { mutableStateOf(customPresetName ?: "") }
        val uiTheme = LocalAppUiTheme.current
        val isScp = uiTheme == AppUiTheme.SMART_CONTROL
        val isHyperSheet = uiTheme == AppUiTheme.HYPER_OS
        val accent = if (isScp) Color(0xFF009CDE) else MaterialTheme.colorScheme.primary
        val cardShape = if (isHyperSheet) RoundedCornerShape(32.dp) else if (isScp) RoundedCornerShape(20.dp) else RoundedCornerShape(28.dp)
        val cardBg = when (uiTheme) {
            AppUiTheme.HYPER_OS -> Color(0xE81E1F23)
            AppUiTheme.ONE_UI -> Color(0xEA1B1D24)
            AppUiTheme.SMART_CONTROL -> Color(0xF00E1014)
            else -> MaterialTheme.colorScheme.surface
        }
        val cardBorder = when (uiTheme) {
            AppUiTheme.HYPER_OS -> Color(0x18FFFFFF)
            AppUiTheme.ONE_UI -> Color(0x24FFFFFF)
            AppUiTheme.SMART_CONTROL -> Color(0xFF232830)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        }

        Dialog(
            onDismissRequest = { showSaveDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(cardBg)
                        .border(1.dp, cardBorder, cardShape)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.eq_save_preset_title),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 28) nameInput = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.eq_save_preset_hint), color = Color.White.copy(alpha = 0.45f)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = accent,
                            unfocusedBorderColor = Color(0x33FFFFFF),
                            cursorColor = accent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(if (isScp) 10.dp else 21.dp))
                                .background(Color(0xFF2E3037))
                                .clickable { showSaveDialog = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(stringResource(R.string.action_close), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(if (isScp) 10.dp else 21.dp))
                                .background(if (nameInput.isNotBlank()) accent else accent.copy(alpha = 0.35f))
                                .clickable(enabled = nameInput.isNotBlank()) {
                                    onSavePreset(nameInput.trim(), bands)
                                    showSaveDialog = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(stringResource(R.string.eq_save_preset_btn), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun ClickableHeaderSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onHeaderClick: () -> Unit,
    onRefresh: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val uiTheme = LocalAppUiTheme.current
    val headerContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onHeaderClick)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (onRefresh != null) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_sync_state),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.cd_open_details),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }

    if (uiTheme == AppUiTheme.ONE_UI) {
        OneUiCardGroup {
            Column(modifier = Modifier.padding(16.dp)) {
                headerContent()
                Spacer(Modifier.height(12.dp))
                content()
            }
        }
        return
    }
    val shape = if (uiTheme == AppUiTheme.MATERIAL_YOU) RoundedCornerShape(24.dp) else RoundedCornerShape(20.dp)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            headerContent()
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ThemedThinSlider(
    value: Int,
    minValue: Int,
    maxValue: Int,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    showTickDots: Boolean = true,
    onValueCommit: (Int) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val uiTheme = LocalAppUiTheme.current
    val isOneUi = uiTheme == AppUiTheme.ONE_UI
    val isScp = uiTheme == AppUiTheme.SMART_CONTROL
    val isM3E = uiTheme == AppUiTheme.MATERIAL_YOU
    val isHyperOs = !isOneUi && !isScp && !isM3E

    val span = (maxValue - minValue).coerceAtLeast(1)
    var dragVal by remember { mutableFloatStateOf(value.coerceIn(minValue, maxValue).toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var widthPx by remember { mutableFloatStateOf(1f) }
    var lastStep by remember { mutableIntStateOf(value) }

    LaunchedEffect(value, isDragging) {
        if (!isDragging) {
            dragVal = value.coerceIn(minValue, maxValue).toFloat()
            lastStep = value.coerceIn(minValue, maxValue)
        }
    }

    val frac = ((dragVal - minValue) / span.toFloat()).coerceIn(0f, 1f)
    val mutedThumb = Color(0xFF8C929E)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, minValue, maxValue) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val padPx = 11.dp.toPx()
                    val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
                    val norm = ((offset.x - padPx) / usable).coerceIn(0f, 1f)
                    val snapped = (minValue + (norm * span).roundToInt()).coerceIn(minValue, maxValue)
                    dragVal = snapped.toFloat()
                    lastStep = snapped
                    performSystemHaptic(context, view, stronger = false)
                    onValueCommit(snapped)
                }
            }
            .pointerInput(enabled, minValue, maxValue) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val padPx = 11.dp.toPx()
                        val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
                        val norm = ((offset.x - padPx) / usable).coerceIn(0f, 1f)
                        dragVal = minValue + norm * span
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val padPx = 11.dp.toPx()
                        val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
                        val norm = ((change.position.x - padPx) / usable).coerceIn(0f, 1f)
                        dragVal = minValue + norm * span
                        val stepNow = dragVal.roundToInt().coerceIn(minValue, maxValue)
                        if (stepNow != lastStep) {
                            lastStep = stepNow
                            performSystemHaptic(context, view, stronger = false)
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        val snapped = dragVal.roundToInt().coerceIn(minValue, maxValue)
                        dragVal = snapped.toFloat()
                        lastStep = snapped
                        performSystemHaptic(context, view, stronger = false)
                        onValueCommit(snapped)
                    },
                    onDragCancel = {
                        isDragging = false
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padPx = 11.dp.toPx()
            val leftX = padPx
            val rightX = size.width - padPx
            val cy = size.height / 2f
            val thumbX = leftX + (rightX - leftX) * frac

            // Base thin track
            drawLine(
                color = Color.White.copy(alpha = 0.20f),
                start = Offset(leftX, cy),
                end = Offset(rightX, cy),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Active accent track
            if (thumbX > leftX + 1f) {
                drawLine(
                    color = if (enabled) accentColor else mutedThumb,
                    start = Offset(leftX, cy),
                    end = Offset(thumbX, cy),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Optional subtle step tick dots (e.g. Sidetone 1..4 matching Smart Control Plus)
            if (showTickDots && span in 1..6) {
                for (i in 0..span) {
                    val tx = leftX + (rightX - leftX) * (i.toFloat() / span.toFloat())
                    val dotColor = if (tx <= thumbX && enabled) accentColor else Color.White.copy(alpha = 0.28f)
                    drawCircle(
                        color = dotColor,
                        radius = 3.dp.toPx(),
                        center = Offset(tx, cy)
                    )
                }
            }

            // Theme-matched thumb
            when {
                isM3E -> {
                    val barW = 4.dp.toPx()
                    val barH = 22.dp.toPx()
                    drawRoundRect(
                        color = if (enabled) accentColor else mutedThumb,
                        topLeft = Offset(thumbX - barW / 2f, cy - barH / 2f),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
                isOneUi -> {
                    if (enabled) {
                        drawCircle(
                            color = accentColor.copy(alpha = 0.26f),
                            radius = 12.dp.toPx(),
                            center = Offset(thumbX, cy)
                        )
                    }
                    drawCircle(
                        color = if (enabled) Color.White else mutedThumb,
                        radius = 8.5.dp.toPx(),
                        center = Offset(thumbX, cy)
                    )
                }
                isHyperOs -> {
                    drawCircle(
                        color = if (enabled) Color.White else mutedThumb,
                        radius = 8.dp.toPx(),
                        center = Offset(thumbX, cy)
                    )
                    if (enabled) {
                        drawCircle(
                            color = accentColor,
                            radius = 8.dp.toPx(),
                            center = Offset(thumbX, cy),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
                else -> {
                    drawCircle(
                        color = if (enabled) accentColor else mutedThumb,
                        radius = 8.5.dp.toPx(),
                        center = Offset(thumbX, cy)
                    )
                }
            }
        }
    }
}

@Composable
private fun SubScreenModalScaffold(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = title,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.size(48.dp))
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun SubScreenCard(
    content: @Composable ColumnScope.() -> Unit
) {
    val uiTheme = LocalAppUiTheme.current
    val shape = when (uiTheme) {
        AppUiTheme.ONE_UI -> RoundedCornerShape(24.dp)
        AppUiTheme.SMART_CONTROL -> RoundedCornerShape(16.dp)
        else -> RoundedCornerShape(20.dp)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (uiTheme == AppUiTheme.SMART_CONTROL) 0.50f else 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsEntryCard(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Rounded.Settings,
    onClick: () -> Unit
) {
    val uiTheme = LocalAppUiTheme.current
    val shape = when (uiTheme) {
        AppUiTheme.ONE_UI -> RoundedCornerShape(26.dp)
        AppUiTheme.SMART_CONTROL -> RoundedCornerShape(16.dp)
        else -> RoundedCornerShape(24.dp)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (uiTheme == AppUiTheme.SMART_CONTROL) 0.52f else 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SubScreenSwitchRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp).size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }
        ThemedSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SubScreenValueRow(
    title: String,
    valueText: String,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp).size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = valueText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun <T> SubScreenOptionPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val uiTheme = LocalAppUiTheme.current
    val isOneUi = uiTheme == AppUiTheme.ONE_UI
    val isScp = uiTheme == AppUiTheme.SMART_CONTROL
    val isM3E = uiTheme == AppUiTheme.MATERIAL_YOU
    val isHyperSheet = !isOneUi && !isScp && !isM3E

    val accent = when {
        isScp -> Color(0xFF009CDE)
        isOneUi -> Color(0xFF3E91FF)
        isM3E -> MaterialTheme.colorScheme.primary
        else -> Color(0xFF007BE5)
    }
    val cardShape = when {
        isHyperSheet -> RoundedCornerShape(32.dp)
        isScp -> RoundedCornerShape(20.dp)
        else -> RoundedCornerShape(28.dp)
    }
    val cardBg = when {
        isHyperSheet -> Color(0xE81E1F23)
        isOneUi -> Color(0xEA1B1D24)
        isScp -> Color(0xF00E1014)
        else -> MaterialTheme.colorScheme.surface
    }
    val cardBorder = when {
        isHyperSheet -> Color(0x18FFFFFF)
        isOneUi -> Color(0x24FFFFFF)
        isScp -> Color(0xFF232830)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    }
    val chipCorner = when {
        isOneUi -> 20.dp
        isScp -> 10.dp
        isM3E -> 16.dp
        else -> 14.dp
    }
    val tileBg = when {
        isHyperSheet -> Color(0xFF2B2C32)
        isOneUi -> Color(0x22FFFFFF)
        isScp -> Color(0xFF161A20)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val selectedLabel = options.firstOrNull { it.first == selected }?.second ?: ""

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isHyperSheet) 36.dp else 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = if (isHyperSheet) 360.dp else 400.dp)
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(cardBg)
                    .border(1.dp, cardBorder, cardShape)
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    )
                    if (selectedLabel.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.18f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = selectedLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { (value, label) ->
                        val isSelected = value == selected
                        val itemShape = RoundedCornerShape(chipCorner)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(itemShape)
                                .background(
                                    when {
                                        isSelected && (isOneUi || isScp || isM3E) -> accent
                                        isSelected -> accent.copy(alpha = 0.24f)
                                        else -> tileBg
                                    }
                                )
                                .then(
                                    if (isHyperSheet) {
                                        Modifier.border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) accent else Color(0x22FFFFFF),
                                            shape = itemShape
                                        )
                                    } else Modifier
                                )
                                .clickable {
                                    performSystemHaptic(context, view, stronger = false)
                                    onSelect(value)
                                }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.80f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(if (isScp) 10.dp else 21.dp))
                        .background(if (isHyperSheet) Color(0xFF2E3037) else accent)
                        .clickable {
                            performSystemHaptic(context, view, stronger = false)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.btn_done),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun SennheiserNoiseControlDialog(
    state: HeadphoneState,
    accentColor: Color,
    onAntiWindChange: (SennheiserAntiWindMode) -> Unit,
    onSidetoneChange: (Int) -> Unit,
    onTransparencyAutoPauseChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val maxSidetone = if (
        state.model == HeadphoneModel.ACCENTUM_PLUS ||
        state.model == HeadphoneModel.MOMENTUM_4 ||
        state.model == HeadphoneModel.MOMENTUM_5
    ) 4 else 2

    val sidetoneEnabled = state.sennheiserSidetoneLevel > 0
    var lastNonZeroSidetone by remember {
        mutableIntStateOf(
            if (state.sennheiserSidetoneLevel > 0) state.sennheiserSidetoneLevel
            else (maxSidetone / 2).coerceAtLeast(1)
        )
    }
    LaunchedEffect(state.sennheiserSidetoneLevel) {
        if (state.sennheiserSidetoneLevel > 0) {
            lastNonZeroSidetone = state.sennheiserSidetoneLevel
        }
    }

    SubScreenModalScaffold(
        title = stringResource(R.string.section_noise_control),
        onDismiss = onDismiss
    ) {
        // Card 1: Anti-wind settings (Auto | Max)
        SubScreenCard {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Air,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp).size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = stringResource(R.string.senn_anti_wind_settings),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.senn_anti_wind_sub),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.5.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val modes = listOf(
                    SennheiserAntiWindMode.AUTO to stringResource(R.string.senn_anti_wind_auto),
                    SennheiserAntiWindMode.MAX to stringResource(R.string.senn_anti_wind_max)
                )
                modes.forEach { (mode, label) ->
                    val selected = state.sennheiserAntiWind == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) accentColor
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                            )
                            .clickable { onAntiWindChange(mode) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Card 2: Phone calls (Sidetone toggle + custom thin themed Low..High slider)
        SubScreenCard {
            SubScreenSwitchRow(
                title = stringResource(R.string.senn_sidetone),
                subtitle = stringResource(R.string.senn_phone_calls_sub),
                icon = Icons.Rounded.PhoneInTalk,
                checked = sidetoneEnabled,
                onCheckedChange = { on ->
                    if (on) {
                        val target = lastNonZeroSidetone.coerceIn(1, maxSidetone)
                        onSidetoneChange(target)
                    } else {
                        onSidetoneChange(0)
                    }
                }
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.senn_low),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Text(
                        text = stringResource(R.string.senn_high),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                ThemedThinSlider(
                    value = if (sidetoneEnabled) state.sennheiserSidetoneLevel.coerceIn(1, maxSidetone) else lastNonZeroSidetone.coerceIn(1, maxSidetone),
                    minValue = 1,
                    maxValue = maxSidetone,
                    enabled = sidetoneEnabled,
                    accentColor = accentColor,
                    showTickDots = true,
                    onValueCommit = { lvl ->
                        lastNonZeroSidetone = lvl
                        onSidetoneChange(lvl)
                    }
                )
            }
        }

        // Card 3: Auto-pause (Transparency auto-pause)
        SubScreenCard {
            SubScreenSwitchRow(
                title = stringResource(R.string.senn_trans_autopause),
                subtitle = stringResource(R.string.senn_trans_autopause_sub),
                icon = Icons.Rounded.PauseCircleOutline,
                checked = state.sennheiserTransparencyAutoPause,
                onCheckedChange = onTransparencyAutoPauseChange
            )
        }
    }
}

@Composable
private fun SennheiserDeviceSettingsCard(
    state: HeadphoneState,
    onAutoPowerOffChange: (Int) -> Unit,
    onOnHeadDetectionChange: (Boolean) -> Unit,
    onSmartPauseChange: (Boolean) -> Unit,
    onAutoAnswerChange: (Boolean) -> Unit,
    onComfortCallsChange: (Boolean) -> Unit,
    onAudioPromptModeChange: (SennheiserAudioPromptMode) -> Unit,
    onTouchLockChange: (Boolean) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    SettingsEntryCard(
        title = stringResource(R.string.senn_device_settings_title),
        subtitle = stringResource(R.string.senn_device_settings_entry_sub),
        onClick = { showDialog = true }
    )

    if (showDialog) {
        SennheiserDeviceSettingsDialog(
            state = state,
            onAutoPowerOffChange = onAutoPowerOffChange,
            onOnHeadDetectionChange = onOnHeadDetectionChange,
            onSmartPauseChange = onSmartPauseChange,
            onAutoAnswerChange = onAutoAnswerChange,
            onComfortCallsChange = onComfortCallsChange,
            onAudioPromptModeChange = onAudioPromptModeChange,
            onTouchLockChange = onTouchLockChange,
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
private fun SennheiserDeviceSettingsDialog(
    state: HeadphoneState,
    onAutoPowerOffChange: (Int) -> Unit,
    onOnHeadDetectionChange: (Boolean) -> Unit,
    onSmartPauseChange: (Boolean) -> Unit,
    onAutoAnswerChange: (Boolean) -> Unit,
    onComfortCallsChange: (Boolean) -> Unit,
    onAudioPromptModeChange: (SennheiserAudioPromptMode) -> Unit,
    onTouchLockChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var showTimerPicker by remember { mutableStateOf(false) }
    var showPromptPicker by remember { mutableStateOf(false) }

    val timerOptions = listOf(
        0 to stringResource(R.string.senn_timer_never),
        900 to stringResource(R.string.senn_timer_15m),
        1800 to stringResource(R.string.senn_timer_30m),
        3600 to stringResource(R.string.senn_timer_60m)
    )
    val currentTimerLabel = timerOptions.firstOrNull { it.first == state.sennheiserAutoPowerOffSec }?.second
        ?: stringResource(R.string.senn_timer_never)

    val promptOptions = listOf(
        SennheiserAudioPromptMode.OFF to stringResource(R.string.senn_prompts_off),
        SennheiserAudioPromptMode.TONES to stringResource(R.string.senn_prompts_tones),
        SennheiserAudioPromptMode.TONES_AND_VOICE to stringResource(R.string.senn_prompts_both)
    )
    val currentPromptLabel = promptOptions.firstOrNull { it.first == state.sennheiserAudioPromptMode }?.second
        ?: stringResource(R.string.senn_prompts_both)

    SubScreenModalScaffold(
        title = stringResource(R.string.senn_device_settings_title),
        onDismiss = onDismiss
    ) {
        SubScreenCard {
            SubScreenSwitchRow(
                title = stringResource(R.string.senn_on_head),
                subtitle = stringResource(R.string.senn_on_head_sub),
                icon = Icons.Rounded.Hearing,
                checked = state.sennheiserOnHeadDetection,
                onCheckedChange = onOnHeadDetectionChange
            )
            SubScreenSwitchRow(
                title = stringResource(R.string.senn_smart_pause),
                subtitle = stringResource(R.string.senn_smart_pause_sub),
                icon = Icons.Rounded.PauseCircleOutline,
                checked = state.sennheiserSmartPause,
                onCheckedChange = onSmartPauseChange
            )
            SubScreenSwitchRow(
                title = stringResource(R.string.senn_auto_answer),
                subtitle = stringResource(R.string.senn_auto_answer_sub),
                icon = Icons.Rounded.PhoneInTalk,
                checked = state.sennheiserAutoAnswer,
                onCheckedChange = onAutoAnswerChange
            )
            SubScreenValueRow(
                title = stringResource(R.string.senn_auto_power_off),
                valueText = currentTimerLabel,
                icon = Icons.Rounded.PowerSettingsNew,
                onClick = { showTimerPicker = true }
            )
        }

        SubScreenCard {
            SubScreenSwitchRow(
                title = stringResource(R.string.senn_comfort_calls),
                subtitle = stringResource(R.string.senn_comfort_calls_sub),
                icon = Icons.Rounded.PhoneInTalk,
                checked = state.sennheiserComfortCalls,
                onCheckedChange = onComfortCallsChange
            )
        }

        SubScreenCard {
            SubScreenValueRow(
                title = stringResource(R.string.senn_prompts_title),
                valueText = currentPromptLabel,
                icon = Icons.Rounded.RecordVoiceOver,
                onClick = { showPromptPicker = true }
            )
        }

        SubScreenCard {
            SubScreenSwitchRow(
                title = stringResource(R.string.senn_touch_lock),
                icon = Icons.Rounded.TouchApp,
                checked = state.sennheiserTouchLock,
                onCheckedChange = onTouchLockChange
            )
        }
    }

    if (showTimerPicker) {
        SubScreenOptionPickerDialog(
            title = stringResource(R.string.senn_auto_power_off),
            options = timerOptions,
            selected = state.sennheiserAutoPowerOffSec,
            onSelect = onAutoPowerOffChange,
            onDismiss = { showTimerPicker = false }
        )
    }

    if (showPromptPicker) {
        SubScreenOptionPickerDialog(
            title = stringResource(R.string.senn_prompts_title),
            options = promptOptions,
            selected = state.sennheiserAudioPromptMode,
            onSelect = onAudioPromptModeChange,
            onDismiss = { showPromptPicker = false }
        )
    }
}

@Composable
private fun XiaomiDeviceSettingsDialog(
    state: HeadphoneState,
    onAncDepthChange: (Int) -> Unit,
    onTransparencySubModeChange: (Int) -> Unit,
    onEqPresetChange: (Int) -> Unit,
    onInEarChange: (Boolean) -> Unit,
    onLowLatencyChange: (Boolean) -> Unit,
    onDualDeviceChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    SubScreenModalScaffold(
        title = stringResource(R.string.senn_device_settings_title),
        onDismiss = onDismiss
    ) {
        if (state.model.supportsAnc) {
            SubScreenCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.brand_anc_depth),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val depthItems = listOf(
                            0 to stringResource(R.string.xiaomi_anc_balanced),
                            1 to stringResource(R.string.xiaomi_anc_light),
                            2 to stringResource(R.string.xiaomi_anc_deep),
                            4 to stringResource(R.string.xiaomi_anc_wind)
                        )
                        depthItems.forEach { (id, label) ->
                            ThemedChip(
                                selected = state.xiaomiAncDepth == id,
                                onClick = { onAncDepthChange(id) },
                                label = label,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.xiaomi_trans_sub),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val transItems = listOf(
                            0 to stringResource(R.string.xiaomi_trans_regular),
                            1 to stringResource(R.string.xiaomi_trans_voice),
                            2 to stringResource(R.string.xiaomi_trans_ambient)
                        )
                        transItems.forEach { (id, label) ->
                            ThemedChip(
                                selected = state.xiaomiTransparencySubMode == id,
                                onClick = { onTransparencySubModeChange(id) },
                                label = label,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        SubScreenCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.brand_eq_preset),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val eqItems = listOf(
                        0 to stringResource(R.string.xiaomi_anc_balanced),
                        1 to stringResource(R.string.xiaomi_trans_voice),
                        5 to stringResource(R.string.xiaomi_eq_bass),
                        6 to stringResource(R.string.xiaomi_eq_treble)
                    )
                    eqItems.forEach { (id, label) ->
                        ThemedChip(
                            selected = state.xiaomiEqPreset == id,
                            onClick = { onEqPresetChange(id) },
                            label = label,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        SubScreenCard {
            SubScreenSwitchRow(
                title = stringResource(R.string.xiaomi_in_ear),
                icon = Icons.Rounded.Hearing,
                checked = state.xiaomiInEarDetection,
                onCheckedChange = onInEarChange
            )
            SubScreenSwitchRow(
                title = stringResource(R.string.brand_low_latency),
                checked = state.xiaomiLowLatency,
                onCheckedChange = onLowLatencyChange
            )
            SubScreenSwitchRow(
                title = stringResource(R.string.brand_multipoint),
                checked = state.xiaomiDualDevice,
                onCheckedChange = onDualDeviceChange
            )
        }
    }
}

@Composable
private fun SonyDeviceSettingsDialog(
    state: HeadphoneState,
    onAmbientChange: (Int, Boolean) -> Unit,
    onSpeakToChatChange: (Boolean) -> Unit,
    onDseeChange: (Boolean) -> Unit,
    onWearPauseChange: (Boolean) -> Unit,
    onEqPresetChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val uiTheme = LocalAppUiTheme.current
    val accentColor = when (uiTheme) {
        AppUiTheme.SMART_CONTROL -> Color(0xFF009CDE)
        AppUiTheme.ONE_UI -> Color(0xFF3E91FF)
        else -> MaterialTheme.colorScheme.primary
    }

    SubScreenModalScaffold(
        title = stringResource(R.string.senn_device_settings_title),
        onDismiss = onDismiss
    ) {
        if (state.model.supportsAnc) {
            SubScreenCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.sony_ambient_level_fmt, state.sonyAmbientLevel),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    ThemedThinSlider(
                        value = state.sonyAmbientLevel,
                        minValue = 0,
                        maxValue = 20,
                        enabled = true,
                        accentColor = accentColor,
                        showTickDots = false,
                        onValueCommit = { lvl ->
                            onAmbientChange(lvl, state.sonyVoicePassthrough)
                        }
                    )
                }
                SubScreenSwitchRow(
                    title = stringResource(R.string.sony_voice_passthrough),
                    checked = state.sonyVoicePassthrough,
                    onCheckedChange = { voice -> onAmbientChange(state.sonyAmbientLevel, voice) }
                )
            }
        }

        SubScreenCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.brand_eq_preset),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val eqPresets = listOf(
                        0x00 to stringResource(R.string.sony_eq_off),
                        0x10 to stringResource(R.string.sony_eq_bright),
                        0x11 to stringResource(R.string.sony_eq_excited),
                        0x14 to stringResource(R.string.sony_eq_vocal),
                        0x16 to stringResource(R.string.sony_eq_bass)
                    )
                    eqPresets.forEach { (id, label) ->
                        ThemedChip(
                            selected = state.sonyEqPreset == id,
                            onClick = { onEqPresetChange(id) },
                            label = label
                        )
                    }
                }
            }
        }

        SubScreenCard {
            SubScreenSwitchRow(
                title = stringResource(R.string.sony_speak_to_chat),
                checked = state.sonySpeakToChat,
                onCheckedChange = onSpeakToChatChange
            )
            SubScreenSwitchRow(
                title = stringResource(R.string.sony_dsee),
                checked = state.sonyDsee,
                onCheckedChange = onDseeChange
            )
            SubScreenSwitchRow(
                title = stringResource(R.string.sony_wear_pause),
                icon = Icons.Rounded.Hearing,
                checked = state.sonyWearPause,
                onCheckedChange = onWearPauseChange
            )
        }
    }
}

@Composable
private fun SoundcoreDeviceSettingsDialog(
    state: HeadphoneState,
    onSoundModesChange: (Int, Int) -> Unit,
    onGameModeChange: (Boolean) -> Unit,
    onBassUpChange: (Boolean) -> Unit,
    onWearDetectionChange: (Boolean) -> Unit,
    onLdacChange: (Boolean) -> Unit,
    onMultipointChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    SubScreenModalScaffold(
        title = stringResource(R.string.senn_device_settings_title),
        onDismiss = onDismiss
    ) {
        if (state.model.supportsAnc) {
            SubScreenCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.sc_anc_scene),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val scenes = listOf(
                            0 to stringResource(R.string.sc_scene_transport),
                            1 to stringResource(R.string.sc_scene_outdoor),
                            2 to stringResource(R.string.sc_scene_indoor),
                            3 to stringResource(R.string.sc_scene_custom)
                        )
                        scenes.forEach { (id, label) ->
                            ThemedChip(
                                selected = state.soundcoreAncScene == id,
                                onClick = { onSoundModesChange(id, state.soundcoreTransparencyMode) },
                                label = label,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.xiaomi_trans_sub),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemedChip(
                            selected = state.soundcoreTransparencyMode == 0,
                            onClick = { onSoundModesChange(state.soundcoreAncScene, 0) },
                            label = stringResource(R.string.sc_trans_full),
                            modifier = Modifier.weight(1f)
                        )
                        ThemedChip(
                            selected = state.soundcoreTransparencyMode == 1,
                            onClick = { onSoundModesChange(state.soundcoreAncScene, 1) },
                            label = stringResource(R.string.sc_trans_vocal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        SubScreenCard {
            SubScreenSwitchRow(
                title = stringResource(R.string.sc_bassup),
                checked = state.soundcoreBassUp,
                onCheckedChange = onBassUpChange
            )
            SubScreenSwitchRow(
                title = stringResource(R.string.brand_low_latency),
                checked = state.soundcoreGameMode,
                onCheckedChange = onGameModeChange
            )
            SubScreenSwitchRow(
                title = stringResource(R.string.sc_wear_detection),
                icon = Icons.Rounded.Hearing,
                checked = state.soundcoreWearDetection,
                onCheckedChange = onWearDetectionChange
            )
            SubScreenSwitchRow(
                title = stringResource(R.string.sc_ldac),
                checked = state.soundcoreLdac,
                onCheckedChange = onLdacChange
            )
            SubScreenSwitchRow(
                title = stringResource(R.string.brand_multipoint),
                checked = state.soundcoreMultipoint,
                onCheckedChange = onMultipointChange
            )
        }
    }
}

private data class SoundcoreEqPresetDef(
    val id: Int,
    @StringRes val labelRes: Int,
    val bands: List<Int>
)

private val SOUNDCORE_EQ_PRESETS = listOf(
    SoundcoreEqPresetDef(0x0000, R.string.sc_eq_signature, listOf(0, 0, 0, 0, 0, 0, 0, 0)),
    SoundcoreEqPresetDef(0x0001, R.string.sc_eq_acoustic, listOf(40, 20, 10, 10, 30, 30, 30, 10)),
    SoundcoreEqPresetDef(0x0002, R.string.sc_eq_bass_booster, listOf(40, 30, 10, 0, 0, 0, 0, 0)),
    SoundcoreEqPresetDef(0x0003, R.string.sc_eq_bass_reducer, listOf(-40, -30, -10, 0, 0, 0, 0, 0)),
    SoundcoreEqPresetDef(0x0004, R.string.eq_preset_classical, listOf(30, 30, -20, -20, 0, 20, 30, 40)),
    SoundcoreEqPresetDef(0x0005, R.string.sound_mode_podcast, listOf(-30, 10, 40, 40, 30, 20, 0, -20)),
    SoundcoreEqPresetDef(0x000F, R.string.eq_preset_pop, listOf(-10, 10, 30, 30, 10, -10, -20, -20)),
    SoundcoreEqPresetDef(0x0011, R.string.eq_preset_rock, listOf(30, 20, -10, -10, 10, 30, 30, 30)),
    SoundcoreEqPresetDef(0x0014, R.string.sc_eq_treble_booster, listOf(-20, -20, -20, -10, 10, 20, 30, 40))
)

private const val SOUNDCORE_EQ_CUSTOM_ID = 0xFEFE
private val SOUNDCORE_CYAN = Color(0xFF2EB5F0)
private val SOUNDCORE_GRADIENT_START = Color(0xFF3A6DF0)
private val SOUNDCORE_GRADIENT_END = Color(0xFF47C7F0)

@Composable
private fun SoundcoreAmbientSoundCard(
    state: HeadphoneState,
    onAncModeChange: (AncMode) -> Unit,
    onSoundModesChange: (Int, Int) -> Unit,
    onGameModeChange: (Boolean) -> Unit,
    onBassUpChange: (Boolean) -> Unit,
    onWearDetectionChange: (Boolean) -> Unit,
    onLdacChange: (Boolean) -> Unit,
    onMultipointChange: (Boolean) -> Unit
) {
    val view = LocalView.current
    var showDeviceSettings by remember { mutableStateOf(false) }
    var showAncScenePicker by remember { mutableStateOf(false) }
    var showTransSubPicker by remember { mutableStateOf(false) }

    val sceneOptions = listOf(
        0 to stringResource(R.string.sc_scene_transport),
        1 to stringResource(R.string.sc_scene_outdoor),
        2 to stringResource(R.string.sc_scene_indoor),
        3 to stringResource(R.string.sc_scene_custom)
    )
    val transOptions = listOf(
        0 to stringResource(R.string.sc_trans_full),
        1 to stringResource(R.string.sc_trans_vocal)
    )

    ClickableHeaderSectionCard(
        title = stringResource(R.string.sc_ambient_sound),
        subtitle = stringResource(R.string.sc_device_settings_entry_sub),
        icon = Icons.Rounded.GraphicEq,
        iconTint = SOUNDCORE_CYAN,
        onHeaderClick = { showDeviceSettings = true }
    ) {
        if (!state.model.supportsAnc) {
            Text(
                text = stringResource(R.string.anc_not_supported_fmt, state.model.displayName),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val modes = listOf(
                    Triple(AncMode.ANC, R.drawable.ic_hyperos_anc_on, stringResource(R.string.anc_full)),
                    Triple(AncMode.OFF, R.drawable.ic_hyperos_anc_off, stringResource(R.string.sc_normal)),
                    Triple(AncMode.TRANSPARENCY, R.drawable.ic_hyperos_anc_transparency, stringResource(R.string.trans_full))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    modes.forEach { (mode, iconRes, label) ->
                        val selected = state.ancMode == mode
                        val circleBg by animateColorAsState(
                            targetValue = if (selected) SOUNDCORE_CYAN
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            label = "scAncBg"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) Color.White
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            label = "scAncTint"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onAncModeChange(mode)
                                }
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(circleBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(iconRes),
                                    contentDescription = label,
                                    tint = iconTint,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = label,
                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                if (state.ancMode == AncMode.ANC) {
                    val activeSceneLabel = sceneOptions.firstOrNull { it.first == state.soundcoreAncScene }?.second
                        ?: sceneOptions.first().second
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                showAncScenePicker = true
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.sc_mode_label),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = activeSceneLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else if (state.ancMode == AncMode.TRANSPARENCY) {
                    val activeTransLabel = transOptions.firstOrNull { it.first == state.soundcoreTransparencyMode }?.second
                        ?: transOptions.first().second
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f))
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                showTransSubPicker = true
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.xiaomi_trans_sub),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = activeTransLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAncScenePicker) {
        SubScreenOptionPickerDialog(
            title = stringResource(R.string.sc_anc_scene),
            options = sceneOptions,
            selected = state.soundcoreAncScene,
            onSelect = { scene ->
                onSoundModesChange(scene, state.soundcoreTransparencyMode)
                showAncScenePicker = false
            },
            onDismiss = { showAncScenePicker = false }
        )
    }

    if (showTransSubPicker) {
        SubScreenOptionPickerDialog(
            title = stringResource(R.string.xiaomi_trans_sub),
            options = transOptions,
            selected = state.soundcoreTransparencyMode,
            onSelect = { trans ->
                onSoundModesChange(state.soundcoreAncScene, trans)
                showTransSubPicker = false
            },
            onDismiss = { showTransSubPicker = false }
        )
    }

    if (showDeviceSettings) {
        SoundcoreDeviceSettingsDialog(
            state = state,
            onSoundModesChange = onSoundModesChange,
            onGameModeChange = onGameModeChange,
            onBassUpChange = onBassUpChange,
            onWearDetectionChange = onWearDetectionChange,
            onLdacChange = onLdacChange,
            onMultipointChange = onMultipointChange,
            onDismiss = { showDeviceSettings = false }
        )
    }
}

@Composable
private fun SoundcoreSoundEffectsEntryCard(
    state: HeadphoneState,
    onBassUpChange: (Boolean) -> Unit,
    onEqApply: (Int, List<Int>) -> Unit
) {
    var showSoundEffectsDialog by remember { mutableStateOf(false) }

    val activePresetLabel = if (state.soundcoreEqPresetId == SOUNDCORE_EQ_CUSTOM_ID) {
        stringResource(R.string.sc_eq_custom)
    } else {
        val matched = SOUNDCORE_EQ_PRESETS.firstOrNull { it.id == state.soundcoreEqPresetId }
        stringResource(matched?.labelRes ?: R.string.sc_eq_signature)
    }

    SettingsEntryCard(
        title = stringResource(R.string.sc_sound_effects),
        subtitle = activePresetLabel,
        icon = Icons.Rounded.GraphicEq,
        onClick = { showSoundEffectsDialog = true }
    )

    if (showSoundEffectsDialog) {
        SoundcoreSoundEffectsDialog(
            state = state,
            onBassUpChange = onBassUpChange,
            onEqApply = onEqApply,
            onDismiss = { showSoundEffectsDialog = false }
        )
    }
}

@Composable
private fun SoundcoreSoundEffectsDialog(
    state: HeadphoneState,
    onBassUpChange: (Boolean) -> Unit,
    onEqApply: (Int, List<Int>) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    var showCustomEqDialog by remember { mutableStateOf(false) }
    val isCustomActive = state.soundcoreEqPresetId == SOUNDCORE_EQ_CUSTOM_ID

    SubScreenModalScaffold(
        title = stringResource(R.string.sc_sound_effects),
        onDismiss = onDismiss
    ) {
        SubScreenCard {
            SubScreenSwitchRow(
                title = stringResource(R.string.sc_bassup),
                checked = state.soundcoreBassUp,
                onCheckedChange = onBassUpChange
            )
        }

        // Custom EQ hero card (Soundcore blue-cyan gradient when selected)
        val customBgModifier = if (isCustomActive) {
            Modifier.background(
                Brush.horizontalGradient(
                    colors = listOf(SOUNDCORE_GRADIENT_START, SOUNDCORE_GRADIENT_END)
                )
            )
        } else {
            Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .then(customBgModifier)
                .border(
                    width = if (isCustomActive) 0.dp else 1.dp,
                    color = if (isCustomActive) Color.Transparent
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(18.dp)
                )
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    showCustomEqDialog = true
                }
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = if (isCustomActive) Color.White else SOUNDCORE_CYAN,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.sc_eq_custom),
                        color = if (isCustomActive) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "8-Band (100Hz – 12.8kHz)",
                        color = if (isCustomActive) Color.White.copy(alpha = 0.85f)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                if (isCustomActive) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Built-in Soundcore EQ Presets
        SubScreenCard {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SOUNDCORE_EQ_PRESETS.forEachIndexed { idx, preset ->
                    val selected = state.soundcoreEqPresetId == preset.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) SOUNDCORE_CYAN.copy(alpha = 0.14f)
                                else Color.Transparent
                            )
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onEqApply(preset.id, preset.bands)
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(preset.labelRes),
                            color = if (selected) SOUNDCORE_CYAN else MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SOUNDCORE_CYAN,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                    if (idx < SOUNDCORE_EQ_PRESETS.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                        )
                    }
                }
            }
        }
    }

    if (showCustomEqDialog) {
        SoundcoreCustomEqDialog(
            initialBands = state.soundcoreEqBands,
            onApply = { bands -> onEqApply(SOUNDCORE_EQ_CUSTOM_ID, bands) },
            onDismiss = { showCustomEqDialog = false }
        )
    }
}

@Composable
private fun SoundcoreCustomEqDialog(
    initialBands: List<Int>,
    onApply: (List<Int>) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val freqLabels = listOf("100", "200", "400", "800", "1.6k", "3.2k", "6.4k", "12.8kHz")
    var bands by remember(initialBands) {
        mutableStateOf(List(8) { idx -> initialBands.getOrElse(idx) { 0 }.coerceIn(-60, 60) })
    }
    var activeBandIndex by remember { mutableIntStateOf(-1) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0A0C10)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                    Text(
                        text = stringResource(R.string.sc_eq_custom),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            val flat = List(8) { 0 }
                            bands = flat
                            onApply(flat)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.eq_reset),
                            tint = Color.White
                        )
                    }
                }

                // Live dB readout row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 26.dp, end = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    bands.forEachIndexed { idx, tenths ->
                        val dbVal = tenths / 10f
                        val label = if (tenths == 0) "0"
                        else if (tenths % 10 == 0) "${if (tenths > 0) "+" else ""}${tenths / 10}"
                        else String.format(java.util.Locale.US, "%+.1f", dbVal)
                        Text(
                            text = label,
                            color = if (activeBandIndex == idx) SOUNDCORE_CYAN else Color(0xFF8B95A5),
                            fontSize = 10.5.sp,
                            fontWeight = if (activeBandIndex == idx) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 8-band interactive graphic EQ canvas
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left dB axis labels
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(26.dp)
                            .padding(vertical = 20.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.Start
                    ) {
                        Column {
                            Text("dB", color = Color(0xFF6B7280), fontSize = 10.sp)
                            Text("+6", color = Color(0xFF8B95A5), fontSize = 10.5.sp)
                        }
                        Text("0", color = Color(0xFF8B95A5), fontSize = 10.5.sp)
                        Text("-6", color = Color(0xFF8B95A5), fontSize = 10.5.sp)
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        val currentBands by rememberUpdatedState(bands)
                        val currentOnApply by rememberUpdatedState(onApply)

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val padY = 24.dp.toPx()
                                        val usableH = (h - padY * 2f).coerceAtLeast(1f)

                                        fun xToBand(x: Float): Int {
                                            val colW = w / 8f
                                            return (x / colW).toInt().coerceIn(0, 7)
                                        }

                                        fun yToTenths(y: Float): Int {
                                            val norm = ((y - padY) / usableH).coerceIn(0f, 1f)
                                            val raw = ((1f - norm) * 120f - 60f)
                                            // Snap to 0.5 dB (5 tenths)
                                            return (raw / 5f).roundToInt() * 5
                                        }

                                        val bandIdx = xToBand(down.position.x)
                                        activeBandIndex = bandIdx
                                        var updated = currentBands.toMutableList()
                                        val firstVal = yToTenths(down.position.y).coerceIn(-60, 60)
                                        if (updated[bandIdx] != firstVal) {
                                            updated[bandIdx] = firstVal
                                            bands = updated.toList()
                                        }

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull() ?: break
                                            if (!change.pressed) break
                                            change.consume()
                                            val newVal = yToTenths(change.position.y).coerceIn(-60, 60)
                                            if (updated[bandIdx] != newVal) {
                                                updated[bandIdx] = newVal
                                                bands = updated.toList()
                                            }
                                        }
                                        activeBandIndex = -1
                                        currentOnApply(updated.toList())
                                    }
                                }
                        ) {
                            val padY = 24.dp.toPx()
                            val usableH = (size.height - padY * 2f).coerceAtLeast(1f)
                            val colW = size.width / 8f
                            val midY = padY + usableH * 0.5f

                            // Subtle horizontal 0 dB guide line
                            drawLine(
                                color = Color(0xFF1D222D),
                                start = Offset(0f, midY),
                                end = Offset(size.width, midY),
                                strokeWidth = 1.dp.toPx()
                            )

                            val points = List(8) { i ->
                                val x = colW * (i + 0.5f)
                                val norm = (60f - bands[i].toFloat()) / 120f
                                val y = padY + norm * usableH
                                Offset(x, y)
                            }

                            // Vertical rails
                            points.forEachIndexed { i, pt ->
                                drawLine(
                                    color = if (activeBandIndex == i) SOUNDCORE_CYAN.copy(alpha = 0.45f)
                                    else Color(0xFF1F2430),
                                    start = Offset(pt.x, padY),
                                    end = Offset(pt.x, size.height - padY),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            // Smooth white/silver curve connecting the 8 points
                            val curvePath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 0 until points.lastIndex) {
                                    val p0 = points[i]
                                    val p1 = points[i + 1]
                                    val midX = (p0.x + p1.x) * 0.5f
                                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                }
                            }
                            drawPath(
                                path = curvePath,
                                color = Color(0xFFD0D7E2),
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Hollow white ring handles
                            val ringRadius = 8.5.dp.toPx()
                            points.forEachIndexed { i, pt ->
                                val isActive = activeBandIndex == i
                                if (isActive) {
                                    drawCircle(
                                        color = SOUNDCORE_CYAN.copy(alpha = 0.25f),
                                        radius = ringRadius * 1.9f,
                                        center = pt
                                    )
                                }
                                drawCircle(
                                    color = Color(0xFF0A0C10),
                                    radius = ringRadius,
                                    center = pt
                                )
                                drawCircle(
                                    color = if (isActive) SOUNDCORE_CYAN else Color.White,
                                    radius = ringRadius,
                                    center = pt,
                                    style = Stroke(width = 2.5.dp.toPx())
                                )
                            }
                        }
                    }
                }

                // Frequency labels row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 26.dp, end = 4.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    freqLabels.forEachIndexed { idx, freq ->
                        Text(
                            text = freq,
                            color = if (activeBandIndex == idx) Color.White else Color(0xFF7B8494),
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Bottom gradient Done button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(SOUNDCORE_GRADIENT_START, SOUNDCORE_GRADIENT_END)
                            )
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onApply(bands)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.btn_done),
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private val XIAOMI_BLUE = Color(0xFF1F75FE)

@Composable
private fun XiaomiNoiseControlCard(
    state: HeadphoneState,
    onAncModeChange: (AncMode) -> Unit,
    onAncDepthChange: (Int) -> Unit,
    onTransparencySubModeChange: (Int) -> Unit,
    onEqPresetChange: (Int) -> Unit,
    onInEarChange: (Boolean) -> Unit,
    onLowLatencyChange: (Boolean) -> Unit,
    onDualDeviceChange: (Boolean) -> Unit
) {
    val view = LocalView.current
    var showDeviceSettings by remember { mutableStateOf(false) }

    val transOptions = listOf(
        0 to stringResource(R.string.xiaomi_trans_regular),
        1 to stringResource(R.string.xiaomi_trans_voice),
        2 to stringResource(R.string.xiaomi_trans_ambient)
    )
    val depthOptions = listOf(
        1 to stringResource(R.string.xiaomi_anc_light),
        0 to stringResource(R.string.xiaomi_anc_balanced),
        2 to stringResource(R.string.xiaomi_anc_deep),
        4 to stringResource(R.string.xiaomi_anc_wind)
    )

    ClickableHeaderSectionCard(
        title = stringResource(R.string.section_anc_control),
        subtitle = stringResource(R.string.xiaomi_device_settings_entry_sub),
        icon = Icons.Rounded.GraphicEq,
        iconTint = XIAOMI_BLUE,
        onHeaderClick = { showDeviceSettings = true }
    ) {
        if (!state.model.supportsAnc) {
            Text(
                text = stringResource(R.string.anc_not_supported_fmt, state.model.displayName),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Exact Xiaomi Earbuds order: Transparency, Noise Cancellation, Off
                val modes = listOf(
                    Triple(AncMode.TRANSPARENCY, R.drawable.ic_hyperos_anc_transparency, stringResource(R.string.trans_label)),
                    Triple(AncMode.ANC, R.drawable.ic_hyperos_anc_on, stringResource(R.string.anc_full)),
                    Triple(AncMode.OFF, R.drawable.ic_hyperos_anc_off, stringResource(R.string.off_short))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    modes.forEach { (mode, iconRes, label) ->
                        val selected = state.ancMode == mode
                        val circleBg by animateColorAsState(
                            targetValue = if (selected) XIAOMI_BLUE else Color(0xFFE2E4E9),
                            label = "xiaomiAncBg"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) Color.White else Color(0xFF52565E),
                            label = "xiaomiAncTint"
                        )
                        val ringColor by animateColorAsState(
                            targetValue = if (selected) XIAOMI_BLUE else Color.Transparent,
                            label = "xiaomiAncRing"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onAncModeChange(mode)
                                }
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .border(width = 2.dp, color = ringColor, shape = CircleShape)
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(circleBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(iconRes),
                                        contentDescription = label,
                                        tint = iconTint,
                                        modifier = Modifier.size(25.dp)
                                    )
                                }
                            }
                            Text(
                                text = label,
                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }

                // Contextual Xiaomi Earbuds segmented dot-slider
                AnimatedVisibility(
                    visible = state.ancMode == AncMode.TRANSPARENCY || state.ancMode == AncMode.ANC
                ) {
                    val isTransparency = state.ancMode == AncMode.TRANSPARENCY
                    val options = if (isTransparency) transOptions else depthOptions
                    val selectedValue = if (isTransparency) state.xiaomiTransparencySubMode else state.xiaomiAncDepth
                    val selectedIndex = options.indexOfFirst { it.first == selectedValue }.coerceAtLeast(0)
                    val activeTitle = options[selectedIndex].second

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                        )
                        Text(
                            text = activeTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        XiaomiSegmentedDotSlider(
                            stopCount = options.size,
                            selectedIndex = selectedIndex,
                            onSelectIndex = { idx ->
                                val chosen = options[idx.coerceIn(0, options.lastIndex)].first
                                if (isTransparency) {
                                    onTransparencySubModeChange(chosen)
                                } else {
                                    onAncDepthChange(chosen)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showDeviceSettings) {
        XiaomiDeviceSettingsDialog(
            state = state,
            onAncDepthChange = onAncDepthChange,
            onTransparencySubModeChange = onTransparencySubModeChange,
            onEqPresetChange = onEqPresetChange,
            onInEarChange = onInEarChange,
            onLowLatencyChange = onLowLatencyChange,
            onDualDeviceChange = onDualDeviceChange,
            onDismiss = { showDeviceSettings = false }
        )
    }
}

@Composable
private fun XiaomiSegmentedDotSlider(
    stopCount: Int,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    val view = LocalView.current
    val count = stopCount.coerceAtLeast(2)
    val clampedIdx = selectedIndex.coerceIn(0, count - 1)
    val currentOnSelect by rememberUpdatedState(onSelectIndex)
    var lastReportedIdx by remember(clampedIdx) { mutableIntStateOf(clampedIdx) }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
    val dotColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Hearing,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier.size(18.dp)
        )

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .pointerInput(count) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        fun xToIndex(x: Float): Int {
                            val pad = 14.dp.toPx()
                            val usable = (size.width.toFloat() - pad * 2f).coerceAtLeast(1f)
                            val frac = ((x - pad) / usable).coerceIn(0f, 1f)
                            return (frac * (count - 1)).roundToInt().coerceIn(0, count - 1)
                        }
                        val firstIdx = xToIndex(down.position.x)
                        if (firstIdx != lastReportedIdx) {
                            lastReportedIdx = firstIdx
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            currentOnSelect(firstIdx)
                        }
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) break
                            change.consume()
                            val idx = xToIndex(change.position.x)
                            if (idx != lastReportedIdx) {
                                lastReportedIdx = idx
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                currentOnSelect(idx)
                            }
                        }
                    }
                }
        ) {
            val trackHeight = 24.dp.toPx()
            val trackTop = (size.height - trackHeight) / 2f
            val corner = trackHeight / 2f

            // Pill track
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(corner, corner)
            )

            val padX = corner
            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
            val centerY = size.height / 2f

            for (i in 0 until count) {
                val cx = padX + (usableW * i / (count - 1).toFloat())
                if (i == clampedIdx) {
                    // Active Xiaomi blue thumb with crisp white center dot
                    drawCircle(
                        color = XIAOMI_BLUE,
                        radius = 10.dp.toPx(),
                        center = Offset(cx, centerY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 4.dp.toPx(),
                        center = Offset(cx, centerY)
                    )
                } else {
                    drawCircle(
                        color = dotColor,
                        radius = 3.2.dp.toPx(),
                        center = Offset(cx, centerY)
                    )
                }
            }
        }

        Icon(
            imageVector = Icons.Rounded.Hearing,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun XiaomiQuickMenuCard(
    state: HeadphoneState,
    onAncDepthChange: (Int) -> Unit,
    onTransparencySubModeChange: (Int) -> Unit,
    onEqPresetChange: (Int) -> Unit,
    onInEarChange: (Boolean) -> Unit,
    onLowLatencyChange: (Boolean) -> Unit,
    onDualDeviceChange: (Boolean) -> Unit
) {
    val view = LocalView.current
    val uiTheme = LocalAppUiTheme.current
    var showSoundEffects by remember { mutableStateOf(false) }
    var showDeviceSettings by remember { mutableStateOf(false) }

    val eqOptions = listOf(
        0 to stringResource(R.string.xiaomi_anc_balanced),
        1 to stringResource(R.string.xiaomi_trans_voice),
        5 to stringResource(R.string.xiaomi_eq_bass),
        6 to stringResource(R.string.xiaomi_eq_treble)
    )
    val activeEqLabel = eqOptions.firstOrNull { it.first == state.xiaomiEqPreset }?.second
        ?: eqOptions.first().second

    val shape = when (uiTheme) {
        AppUiTheme.ONE_UI -> RoundedCornerShape(26.dp)
        AppUiTheme.SMART_CONTROL -> RoundedCornerShape(16.dp)
        else -> RoundedCornerShape(22.dp)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Row 1: Sound Effects (EQ)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        showSoundEffects = true
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(XIAOMI_BLUE),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.sc_sound_effects),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = activeEqLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.5.sp
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f)
            )

            // Row 2: Device Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        showDeviceSettings = true
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(XIAOMI_BLUE),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.senn_device_settings_title),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(R.string.xiaomi_device_settings_entry_sub),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showSoundEffects) {
        XiaomiSoundEffectsDialog(
            selectedPreset = state.xiaomiEqPreset,
            options = eqOptions,
            onSelect = { preset ->
                onEqPresetChange(preset)
            },
            onDismiss = { showSoundEffects = false }
        )
    }

    if (showDeviceSettings) {
        XiaomiDeviceSettingsDialog(
            state = state,
            onAncDepthChange = onAncDepthChange,
            onTransparencySubModeChange = onTransparencySubModeChange,
            onEqPresetChange = onEqPresetChange,
            onInEarChange = onInEarChange,
            onLowLatencyChange = onLowLatencyChange,
            onDualDeviceChange = onDualDeviceChange,
            onDismiss = { showDeviceSettings = false }
        )
    }
}

@Composable
private fun XiaomiSoundEffectsDialog(
    selectedPreset: Int,
    options: List<Pair<Int, String>>,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    SubScreenModalScaffold(
        title = stringResource(R.string.sc_sound_effects),
        onDismiss = onDismiss
    ) {
        SubScreenCard {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEachIndexed { idx, (id, label) ->
                    val selected = selectedPreset == id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) XIAOMI_BLUE.copy(alpha = 0.14f)
                                else Color.Transparent
                            )
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelect(id)
                            }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            color = if (selected) XIAOMI_BLUE else MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = XIAOMI_BLUE,
                                modifier = Modifier.size(21.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(21.dp)
                                    .border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                    if (idx < options.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                        )
                    }
                }
            }
        }
    }
}
