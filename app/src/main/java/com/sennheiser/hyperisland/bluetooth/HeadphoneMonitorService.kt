package com.sennheiser.hyperisland.bluetooth

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.usb.UsbManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.content.ContextCompat
import com.sennheiser.hyperisland.MainActivity
import com.sennheiser.hyperisland.R
import com.sennheiser.hyperisland.island.HyperIslandNotifier
import com.sennheiser.hyperisland.island.IslandOverlayManager
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.BatterySource
import com.sennheiser.hyperisland.model.HeadphoneBrand
import com.sennheiser.hyperisland.model.HeadphoneState
import com.sennheiser.hyperisland.model.HeadphoneStateStore
import com.sennheiser.hyperisland.model.SennheiserAntiWindMode
import com.sennheiser.hyperisland.model.SennheiserAudioPromptMode
import com.sennheiser.hyperisland.model.SennheiserNoiseMode
import com.sennheiser.hyperisland.model.SennheiserSoundMode
import com.sennheiser.hyperisland.prefs.AppPreferences
import com.sennheiser.hyperisland.qs.HeadphoneQuickTileService

class HeadphoneMonitorService : Service() {

    private lateinit var prefs: AppPreferences
    private lateinit var hyperIslandNotifier: HyperIslandNotifier
    private lateinit var overlayManager: IslandOverlayManager
    private var dynamicReceiver: BluetoothEventReceiver? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private var autoDismissRunnable: Runnable? = null
    private var autoDismissAtMs: Long = 0L
    private var lastRealConnectMs: Long = 0L
    private var lastConnectedMac: String = ""
    private var islandAncExpanded: Boolean = false
    private var ancCollapseRunnable: Runnable? = null
    private var pendingRepostRunnable: Runnable? = null
    private var postConnectRestoreRunnable: Runnable? = null
    private var lastGaiaCodecQueryMs: Long = 0L
    private var lastSennNoiseQueryMs: Long = 0L
    private var isAppInForeground: Boolean = false
    private var liveAttemptedThisForeground: Boolean = false
    private val triggeredLowBatteryThresholds = mutableSetOf<Int>()
    private var lowBatteryAlertDeviceMac: String = ""
    private var lastBroadcastCodecMac: String = ""
    private var lastBroadcastCodecName: String = ""
    private var pendingCodecQueryRunnable: Runnable? = null
    private var pendingBatteryFallbackRunnable: Runnable? = null
    private var audioManager: AudioManager? = null
    private var usbAudioCallback: AudioDeviceCallback? = null

    override fun onCreate() {
        super.onCreate()
        prefs = AppPreferences(this)
        hyperIslandNotifier = HyperIslandNotifier(this)
        overlayManager = IslandOverlayManager(this)

        startForegroundNotification()
        registerDynamicBatteryReceiver()
        registerUsbAudioCallback()
        syncConnectedDevices(showIsland = false, markDisconnectedIfNone = false)
        syncUsbHeadphoneState(showIsland = false)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DEVICE_CONNECTED -> {
                val device = getDeviceExtra(intent)
                if (device != null) {
                    handleDeviceConnected(device)
                }
            }

            ACTION_DEVICE_DISCONNECTED -> {
                // Verify via A2DP & HFP before disconnecting so a temporary BLE ACL drop
                // does not dismiss the island early or flip connected status to "Відключено".
                syncConnectedDevices(showIsland = false, markDisconnectedIfNone = true)
            }

            ACTION_SYNC_STATE -> {
                val current = HeadphoneStateStore.state.value
                if (!current.isTestMode) {
                    syncConnectedDevices(showIsland = false, markDisconnectedIfNone = true)
                    if (isAppInForeground) {
                        ensureSennheiserLiveSession()
                    }
                }
            }

            ACTION_QUERY_SENNHEISER_NOISE_CONTROL -> {
                querySennheiserNoiseControlIfNeeded(force = true)
            }

            ACTION_APP_FOREGROUND -> {
                val fg = intent.getBooleanExtra(EXTRA_APP_FOREGROUND, false)
                isAppInForeground = fg
                liveAttemptedThisForeground = false
                if (fg) {
                    ensureSennheiserLiveSession(force = false)
                } else {
                    SennheiserAncController.stopLiveSession()
                    HeadphoneStateStore.updateRfcommStatus(getString(R.string.status_inactive))
                }
            }

            ACTION_BATTERY_UPDATED -> {
                val device = getDeviceExtra(intent)
                val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
                if (device != null && level in 0..100) {
                    val withinConnectWindow = (System.currentTimeMillis() - lastRealConnectMs) < 3000L
                    handleBatteryUpdate(
                        device = device,
                        batteryLevel = level,
                        source = BatterySource.HFP,
                        showIsland = withinConnectWindow,
                        resetTimer = withinConnectWindow
                    )
                }
            }

            ACTION_CODEC_UPDATED -> {
                val codec = intent.getStringExtra(EXTRA_CODEC_NAME).orEmpty()
                val mac = intent.getStringExtra(EXTRA_CODEC_DEVICE_MAC).orEmpty()
                if (codec.isNotBlank()) {
                    lastBroadcastCodecMac = mac
                    lastBroadcastCodecName = codec
                    HeadphoneStateStore.updateCodec(codec, "")
                    val cur = HeadphoneStateStore.state.value
                    if (cur.isConnected && !cur.isTestMode && autoDismissRunnable != null) {
                        dispatchIsland(cur, expandIsland = false)
                    }
                }
            }

            ACTION_ANC_MODE_CHANGED -> {
                val modeName = intent.getStringExtra(EXTRA_ANC_MODE)
                val mode = AncMode.entries.firstOrNull { it.name == modeName } ?: return START_STICKY
                handleAncModeChange(mode)
            }

            ACTION_ANC_PICKER_TOGGLE -> {
                handleAncPickerToggle()
            }

            ACTION_SENNHEISER_NOISE_CONTROL -> {
                val modeName = intent.getStringExtra(EXTRA_SENNHEISER_NOISE_MODE)
                val mode = SennheiserNoiseMode.entries.firstOrNull { it.name == modeName } ?: return START_STICKY
                val level = intent.getIntExtra(EXTRA_SENNHEISER_TRANSPARENCY, 0).coerceIn(0, 100)
                handleSennheiserNoiseControlChange(mode, level)
            }

            ACTION_REFRESH_ISLAND -> {
                val current = HeadphoneStateStore.state.value
                if (current.isConnected) {
                    val resolved = if (current.isTestMode) prefs.resolveTestModel() else prefs.resolveModel(current.deviceName)
                    val testLvl = if (current.batteryLevel in 0..100) current.batteryLevel else 84
                    val updated = current.copy(
                        model = resolved,
                        deviceName = if (current.isTestMode) resolved.displayName else current.deviceName,
                        codecName = if (current.isTestMode) resolved.defaultPreviewCodec else current.codecName,
                        leftBattery = if (current.isTestMode) (if (resolved.isTws) (testLvl + 2).coerceAtMost(100) else -1) else current.leftBattery,
                        rightBattery = if (current.isTestMode) (if (resolved.isTws) testLvl else -1) else current.rightBattery,
                        caseBattery = if (current.isTestMode) (if (resolved.isTws) (testLvl - 14).coerceIn(10, 100) else -1) else current.caseBattery
                    )
                    HeadphoneStateStore.update(updated)
                    if (autoDismissRunnable != null || current.isTestMode) {
                        dispatchIsland(updated, expandIsland = false)
                    }
                }
            }

            ACTION_TEST_ISLAND -> {
                val current = HeadphoneStateStore.state.value
                if (current.isConnected && !current.isTestMode) {
                    // Real headphones are connected: show island with real battery, codec, and ANC
                    val resolved = prefs.resolveModel(current.deviceName)
                    val realState = current.copy(model = resolved)
                    dispatchIsland(realState, expandIsland = true)
                    scheduleAutoDismiss()
                } else if (prefs.enableTestMode) {
                    // Test Mode ON: show full simulated connected headphone state
                    val battery = intent.getIntExtra(EXTRA_BATTERY_LEVEL, 84)
                    val selectedModel = prefs.resolveTestModel()
                    val testState = HeadphoneState(
                        isConnected = true,
                        isTestMode = true,
                        deviceName = selectedModel.displayName,
                        deviceAddress = "00:1B:66:XX:XX:XX",
                        model = selectedModel,
                        batteryLevel = battery,
                        leftBattery = if (selectedModel.isTws) (battery + 2).coerceAtMost(100) else -1,
                        rightBattery = if (selectedModel.isTws) battery else -1,
                        caseBattery = if (selectedModel.isTws) (battery - 14).coerceIn(10, 100) else -1,
                        codecName = selectedModel.defaultPreviewCodec,
                        ancMode = current.ancMode,
                        sennheiserNoiseMode = current.sennheiserNoiseMode,
                        sennheiserTransparencyLevel = current.sennheiserTransparencyLevel,
                        source = BatterySource.SIMULATED,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                    HeadphoneStateStore.update(testState)
                    dispatchIsland(testState, expandIsland = true)
                    scheduleAutoDismiss()
                } else {
                    // Test Mode OFF & no headphones connected: show real disconnected state on island
                    val selectedModel = prefs.resolveTestModel()
                    val disconnectedPreview = HeadphoneState(
                        isConnected = false,
                        isTestMode = true,
                        deviceName = getString(R.string.status_disconnected),
                        deviceAddress = "",
                        model = selectedModel,
                        batteryLevel = -1,
                        codecName = "",
                        ancMode = current.ancMode,
                        source = BatterySource.UNKNOWN,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                    dispatchIsland(disconnectedPreview, expandIsland = true)
                    scheduleAutoDismiss()
                }
            }

            ACTION_DISMISS_TEST -> {
                cancelScheduledAutoDismiss()
                cancelPendingRepost()
                hyperIslandNotifier.dismiss()
                overlayManager.dismiss()
                // Restore real connected state if headphones are currently connected
                syncConnectedDevices(showIsland = false, markDisconnectedIfNone = true)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        cancelScheduledAutoDismiss()
        cancelPendingRepost()
        cancelPendingCodecQuery()
        cancelPendingBatteryFallback()
        usbAudioCallback?.let { cb ->
            try {
                audioManager?.unregisterAudioDeviceCallback(cb)
            } catch (_: Throwable) {
            }
        }
        usbAudioCallback = null
        dynamicReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Throwable) {
            }
        }
        cancelPostConnectRestore()
        overlayManager.dismiss()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun scheduleAutoDismiss(delayMsOverride: Long? = null) {
        cancelScheduledAutoDismiss()
        val delayMs = delayMsOverride ?: (prefs.islandAutoHideSeconds.coerceIn(3, 60) * 1000L)
        autoDismissAtMs = System.currentTimeMillis() + delayMs
        val runnable = Runnable {
            autoDismissRunnable = null
            autoDismissAtMs = 0L
            val current = HeadphoneStateStore.state.value
            hyperIslandNotifier.dismiss()
            overlayManager.dismiss()
            if (current.isTestMode) {
                syncConnectedDevices(showIsland = false, markDisconnectedIfNone = true)
            }
        }
        autoDismissRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun extendAutoDismiss(extraMs: Long = 10_000L) {
        val now = System.currentTimeMillis()
        val remainingMs = if (autoDismissRunnable != null && autoDismissAtMs > now) {
            autoDismissAtMs - now
        } else {
            0L
        }
        val extendedMs = (remainingMs + extraMs).coerceIn(extraMs, 120_000L)
        scheduleAutoDismiss(delayMsOverride = extendedMs)
    }

    private fun cancelScheduledAutoDismiss() {
        autoDismissRunnable?.let { mainHandler.removeCallbacks(it) }
        autoDismissRunnable = null
        autoDismissAtMs = 0L
    }

    private fun cancelPendingCodecQuery() {
        pendingCodecQueryRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingCodecQueryRunnable = null
    }

    private fun cancelPendingBatteryFallback() {
        pendingBatteryFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingBatteryFallbackRunnable = null
    }

    @SuppressLint("MissingPermission")
    private fun scheduleSafeCodecRead(device: BluetoothDevice, gaiaDelayMs: Long) {
        // 1. Always try passive Android A2DP codec read immediately (never touches RFCOMM socket)
        BluetoothCodecReader.readActiveCodec(this, device) { codec, note ->
            if (codec.isNotBlank()) {
                HeadphoneStateStore.updateCodec(codec, "")
                val cur = HeadphoneStateStore.state.value
                if (cur.isConnected && !cur.isTestMode && autoDismissRunnable != null) {
                    dispatchIsland(cur, expandIsland = false)
                }
            } else {
                // 2. Schedule a single throttled RFCOMM codec query AFTER Bluetooth handshake settles
                val addr = device.address ?: return@readActiveCodec
                val now = System.currentTimeMillis()
                if (now - lastGaiaCodecQueryMs < 15_000L) {
                    if (HeadphoneStateStore.state.value.codecName.isBlank()) {
                        HeadphoneStateStore.updateCodec("", note)
                    }
                    return@readActiveCodec
                }
                // Stamp immediately on schedule so rapid connect/resume broadcasts cannot queue duplicate RFCOMM sockets
                lastGaiaCodecQueryMs = now
                cancelPendingCodecQuery()
                val task = Runnable {
                    pendingCodecQueryRunnable = null
                    val curBefore = HeadphoneStateStore.state.value
                    if (!curBefore.isConnected || curBefore.isTestMode || curBefore.codecName.isNotBlank()) return@Runnable
                    val onProtocolCodec: (String, String) -> Unit = { protoCodec, protoNote ->
                        val finalNote = protoNote.ifBlank { note }
                        HeadphoneStateStore.updateCodec(protoCodec, finalNote)
                        val cur = HeadphoneStateStore.state.value
                        if (protoCodec.isNotBlank() && cur.isConnected && !cur.isTestMode && autoDismissRunnable != null) {
                            dispatchIsland(cur, expandIsland = false)
                        }
                    }
                    when (curBefore.model.brand) {
                        HeadphoneBrand.SENNHEISER -> {
                            lastGaiaCodecQueryMs = System.currentTimeMillis()
                            if (isAppInForeground) {
                                ensureSennheiserLiveSession()
                            } else {
                                SennheiserAncController.queryActiveCodec(this, addr, onProtocolCodec)
                            }
                        }
                        HeadphoneBrand.SONY -> {
                            lastGaiaCodecQueryMs = System.currentTimeMillis()
                            SennheiserAncController.querySonyActiveCodec(
                                context = this,
                                deviceAddress = addr,
                                preferV1 = curBefore.model.usesSonyMdrV1,
                                onResult = onProtocolCodec
                            )
                        }
                        else -> Unit
                    }
                }
                pendingCodecQueryRunnable = task
                mainHandler.postDelayed(task, gaiaDelayMs)
            }
        }
    }

    private fun startForegroundNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            SERVICE_CHANNEL_ID,
            getString(R.string.channel_service_name),
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = getString(R.string.channel_service_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)

        val openIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(this, SERVICE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_accentum_plus)
            .setContentTitle(getString(R.string.svc_notif_title))
            .setContentText(getString(R.string.svc_notif_text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                SERVICE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(SERVICE_NOTIFICATION_ID, notification)
        }
    }

    private fun registerUsbAudioCallback() {
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            audioManager = am
            val cb = object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                    val hasUsb = addedDevices.any {
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE
                    }
                    if (hasUsb) {
                        // Small delay so USB descriptors & AudioManager productName settle cleanly
                        mainHandler.postDelayed({ syncUsbHeadphoneState(showIsland = true) }, 350L)
                    }
                }

                override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                    val hadUsb = removedDevices.any {
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE
                    }
                    if (hadUsb) {
                        mainHandler.postDelayed({ handleUsbHeadphoneRemoved() }, 250L)
                    }
                }
            }
            am.registerAudioDeviceCallback(cb, mainHandler)
            usbAudioCallback = cb
        } catch (_: Throwable) {
        }
    }

    private fun matchesHeadphoneUsbName(name: String): Boolean {
        if (name.isBlank()) return false
        if (prefs.matchesDevice(name, null)) return true
        val curName = HeadphoneStateStore.state.value.deviceName
        if (curName.isNotBlank() && (name.contains(curName, ignoreCase = true) || curName.contains(name, ignoreCase = true))) {
            return true
        }
        val lastName = prefs.lastConnectedDeviceName
        if (lastName.isNotBlank() && (name.contains(lastName, ignoreCase = true) || lastName.contains(name, ignoreCase = true))) {
            return true
        }
        return false
    }

    private fun findConnectedUsbHeadphoneName(): String? {
        try {
            val am = audioManager ?: (getSystemService(Context.AUDIO_SERVICE) as? AudioManager)
            val usbOutputs = am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                ?.filter { it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE }
                .orEmpty()
            if (usbOutputs.isEmpty()) return null

            for (dev in usbOutputs) {
                val pName = dev.productName?.toString()?.trim().orEmpty()
                if (matchesHeadphoneUsbName(pName)) return pName
            }

            // Fallback: inspect UsbManager device descriptors (requires no USB permission)
            val usbManager = getSystemService(Context.USB_SERVICE) as? UsbManager
            usbManager?.deviceList?.values?.forEach { usbDev ->
                val pName = usbDev.productName?.trim().orEmpty()
                val mName = usbDev.manufacturerName?.trim().orEmpty()
                val combined = listOf(mName, pName).filter { it.isNotBlank() }.joinToString(" ")
                if (matchesHeadphoneUsbName(pName)) return pName
                if (matchesHeadphoneUsbName(combined)) return pName.ifBlank { combined }
            }
        } catch (_: Throwable) {
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private fun findMatchingBondedBluetoothDevice(usbName: String): BluetoothDevice? {
        return try {
            val btManager = getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return null
            val bonded = btManager.adapter?.bondedDevices.orEmpty()
            if (bonded.isEmpty()) return null

            val pinnedMac = prefs.targetDeviceMac.trim()
            if (pinnedMac.isNotEmpty()) {
                bonded.firstOrNull { it.address.equals(pinnedMac, ignoreCase = true) }?.let { return it }
            }
            bonded.firstOrNull { d ->
                val dn = d.name.orEmpty()
                dn.isNotBlank() && (dn.equals(usbName, ignoreCase = true) ||
                    dn.contains(usbName, ignoreCase = true) ||
                    usbName.contains(dn, ignoreCase = true))
            }?.let { return it }

            val lastName = prefs.lastConnectedDeviceName
            if (lastName.isNotBlank()) {
                bonded.firstOrNull { d -> d.name.equals(lastName, ignoreCase = true) }?.let { return it }
            }
            bonded.firstOrNull { d -> prefs.matchesBluetoothDevice(d) }
        } catch (_: Throwable) {
            null
        }
    }

    private fun syncUsbHeadphoneState(showIsland: Boolean) {
        val usbName = findConnectedUsbHeadphoneName()
        if (usbName != null) {
            handleUsbHeadphoneConnected(usbName, showIsland = showIsland)
        } else if (HeadphoneStateStore.state.value.isUsbAudio) {
            handleUsbHeadphoneRemoved()
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleUsbHeadphoneConnected(usbName: String, showIsland: Boolean) {
        if (prefs.enableTestMode) {
            prefs.enableTestMode = false
        }
        val cur = HeadphoneStateStore.state.value
        val wasUsb = cur.isUsbAudio

        if (cur.isConnected && !cur.isTestMode) {
            HeadphoneStateStore.updateUsbAudio(true)
            val updated = HeadphoneStateStore.state.value
            if (showIsland && !wasUsb) {
                dispatchIsland(updated, expandIsland = true)
                scheduleAutoDismiss()
            } else if (autoDismissRunnable != null) {
                dispatchIsland(updated, expandIsland = false)
            }
            HeadphoneQuickTileService.requestUpdate(this)
            if (isAppInForeground) {
                ensureSennheiserLiveSession(force = false)
            }
            return
        }

        val btDevice = findMatchingBondedBluetoothDevice(usbName)
        val displayName = btDevice?.name?.takeIf { it.isNotBlank() } ?: usbName
        val resolvedModel = prefs.resolveModel(displayName)
        prefs.rememberLastConnectedDevice(displayName, resolvedModel)

        val hfpLevel = btDevice?.let { BluetoothBatteryReader.readHfpBatteryLevel(it) } ?: -1
        val initialLevel = if (hfpLevel in 0..100) hfpLevel else -1
        val initialSource = if (hfpLevel in 0..100) BatterySource.HFP else BatterySource.UNKNOWN

        val newState = HeadphoneState(
            isConnected = true,
            isTestMode = false,
            deviceName = displayName,
            deviceAddress = btDevice?.address.orEmpty(),
            model = resolvedModel,
            batteryLevel = initialLevel,
            codecName = "",
            isUsbAudio = true,
            codecStatusNote = "",
            ancMode = cur.ancMode,
            sennheiserNoiseMode = cur.sennheiserNoiseMode,
            sennheiserTransparencyLevel = cur.sennheiserTransparencyLevel,
            lastAncStatus = cur.lastAncStatus,
            rfcommStatus = "",
            source = initialSource,
            lastUpdatedMs = System.currentTimeMillis()
        )
        HeadphoneStateStore.update(newState)
        HeadphoneQuickTileService.requestUpdate(this)
        if (showIsland) {
            dispatchIsland(newState, expandIsland = true)
            scheduleAutoDismiss()
        }

        if (btDevice != null) {
            if (initialLevel !in 0..100) {
                cancelPendingBatteryFallback()
                val batTask = Runnable {
                    pendingBatteryFallbackRunnable = null
                    BluetoothBatteryReader.readBatteryWithFallback(this, btDevice) { level, source ->
                        if (level in 0..100) {
                            handleBatteryUpdate(
                                device = btDevice,
                                batteryLevel = level,
                                source = source,
                                showIsland = (autoDismissRunnable != null),
                                resetTimer = false
                            )
                        }
                    }
                }
                pendingBatteryFallbackRunnable = batTask
                mainHandler.postDelayed(batTask, 1200L)
            }
            if (isAppInForeground) {
                mainHandler.postDelayed({ ensureSennheiserLiveSession(force = true) }, 1400L)
            }
        }
    }

    private fun handleUsbHeadphoneRemoved() {
        if (findConnectedUsbHeadphoneName() != null) return
        val cur = HeadphoneStateStore.state.value
        if (!cur.isUsbAudio) return
        HeadphoneStateStore.updateUsbAudio(false)
        syncConnectedDevices(showIsland = false, markDisconnectedIfNone = true)
    }

    private fun registerDynamicBatteryReceiver() {
        val receiver = BluetoothEventReceiver()
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothEventReceiver.ACTION_BATTERY_LEVEL_CHANGED)
            addAction(BluetoothCodecReader.ACTION_CODEC_CONFIG_CHANGED)
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        dynamicReceiver = receiver
    }

    @SuppressLint("MissingPermission")
    private fun syncConnectedDevices(showIsland: Boolean, markDisconnectedIfNone: Boolean) {
        try {
            val btManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val adapter = btManager.adapter ?: return

            checkProfileForConnectedDevice(adapter, BluetoothProfile.A2DP) { a2dpDevice ->
                if (a2dpDevice != null) {
                    applySyncedConnectedDevice(a2dpDevice, showIsland)
                } else {
                    checkProfileForConnectedDevice(adapter, BluetoothProfile.HEADSET) { hfpDevice ->
                        if (hfpDevice != null) {
                            applySyncedConnectedDevice(hfpDevice, showIsland)
                        } else {
                            val usbName = findConnectedUsbHeadphoneName()
                            if (usbName != null) {
                                handleUsbHeadphoneConnected(usbName, showIsland = showIsland)
                            } else if (markDisconnectedIfNone) {
                                handleDeviceDisconnected()
                            }
                        }
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    @SuppressLint("MissingPermission")
    private fun checkProfileForConnectedDevice(
        adapter: BluetoothAdapter,
        profileType: Int,
        onResult: (BluetoothDevice?) -> Unit
    ) {
        try {
            val ok = adapter.getProfileProxy(this, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    val matched = try {
                        proxy.connectedDevices.firstOrNull { d ->
                            prefs.matchesBluetoothDevice(d)
                        }
                    } catch (_: Throwable) {
                        null
                    } finally {
                        try {
                            adapter.closeProfileProxy(profileType, proxy)
                        } catch (_: Throwable) {
                        }
                    }
                    mainHandler.post { onResult(matched) }
                }

                override fun onServiceDisconnected(profile: Int) {}
            }, profileType)
            if (!ok) {
                mainHandler.post { onResult(null) }
            }
        } catch (_: Throwable) {
            mainHandler.post { onResult(null) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun applySyncedConnectedDevice(device: BluetoothDevice, showIsland: Boolean) {
        val prev = HeadphoneStateStore.state.value
        val hfpLevel = BluetoothBatteryReader.readHfpBatteryLevel(device)
        val level = if (hfpLevel in 0..100) hfpLevel else prev.batteryLevel
        val source = if (hfpLevel in 0..100) BatterySource.HFP else prev.source
        handleBatteryUpdate(
            device = device,
            batteryLevel = level,
            source = source,
            showIsland = showIsland,
            resetTimer = showIsland
        )
        if (HeadphoneStateStore.state.value.isTws) {
            scheduleTwsBatteryRead(device, forceScan = false)
        }
        if (HeadphoneStateStore.state.value.codecName.isBlank()) {
            scheduleSafeCodecRead(device, gaiaDelayMs = 1200L)
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleDeviceConnected(device: BluetoothDevice) {
        val now = System.currentTimeMillis()
        val mac = device.address.orEmpty()
        // Debounce duplicate ACL + A2DP + HFP connect broadcasts so we never hammer the headphones mid-handshake
        if (mac.isNotBlank() && mac == lastConnectedMac && (now - lastRealConnectMs) < 5_000L) {
            return
        }
        lastConnectedMac = mac
        lastRealConnectMs = now

        // Schedule HyperOS Super Island reclaim after the factory Bluetooth popup finishes (~4.2s)
        schedulePostConnectIslandRestore(delayMs = 4_200L)

        // First read HFP battery passively; only delay BLE GATT fallback if HFP has no reading yet
        val hfpNow = BluetoothBatteryReader.readHfpBatteryLevel(device)
        if (hfpNow in 0..100) {
            handleBatteryUpdate(
                device = device,
                batteryLevel = hfpNow,
                source = BatterySource.HFP,
                showIsland = true,
                resetTimer = true
            )
        } else {
            cancelPendingBatteryFallback()
            val batTask = Runnable {
                pendingBatteryFallbackRunnable = null
                BluetoothBatteryReader.readBatteryWithFallback(this, device) { level, source ->
                    handleBatteryUpdate(
                        device = device,
                        batteryLevel = level,
                        source = source,
                        showIsland = true,
                        resetTimer = true
                    )
                }
            }
            pendingBatteryFallbackRunnable = batTask
            mainHandler.postDelayed(batTask, 1800L)
        }

        val connectModel = prefs.resolveModel(runCatching { device.name }.getOrNull())
        if (connectModel.isTws) {
            scheduleTwsBatteryRead(device, forceScan = true)
        }

        // Wait 4.0s after initial Bluetooth connect before any RFCOMM codec query so A2DP/HFP & BLE settle cleanly
        scheduleSafeCodecRead(device, gaiaDelayMs = 4000L)
    }

    @SuppressLint("MissingPermission")
    private fun scheduleTwsBatteryRead(device: BluetoothDevice, forceScan: Boolean) {
        TwsBatteryReader.readTwsBattery(this, device, forceScan = forceScan) { reading ->
            if (reading != null && reading.hasAnyBud) {
                mainHandler.post {
                    val cur = HeadphoneStateStore.state.value
                    if (!cur.isConnected || cur.isTestMode) return@post
                    if (cur.deviceAddress.isNotBlank() && !cur.deviceAddress.equals(device.address, ignoreCase = true)) {
                        return@post
                    }
                    val mergedCase = if (reading.caseBattery in 0..100) reading.caseBattery else cur.caseBattery
                    val mergedCaseChg = if (reading.caseBattery in 0..100) reading.caseCharging else cur.caseCharging
                    val updated = cur.copy(
                        batteryLevel = if (reading.summaryBattery in 0..100) reading.summaryBattery else cur.batteryLevel,
                        leftBattery = if (reading.leftBattery in 0..100) reading.leftBattery else cur.leftBattery,
                        rightBattery = if (reading.rightBattery in 0..100) reading.rightBattery else cur.rightBattery,
                        caseBattery = mergedCase,
                        leftCharging = reading.leftCharging,
                        rightCharging = reading.rightCharging,
                        caseCharging = mergedCaseChg,
                        source = reading.source,
                        lastUpdatedMs = System.currentTimeMillis()
                    )
                    HeadphoneStateStore.update(updated)
                    if (autoDismissRunnable != null) {
                        dispatchIsland(updated, expandIsland = false)
                    }
                }
            }

            // For Xiaomi/Redmi Buds, if case battery is still unknown, query 0x02 GET_DEVICE_INFO (RFCOMM / BLE 0xAF00)
            val needsXiaomiCase = (reading == null || reading.caseBattery !in 0..100)
            val curState = HeadphoneStateStore.state.value
            if (needsXiaomiCase && curState.isConnected && !curState.isTestMode && curState.model.brand == HeadphoneBrand.XIAOMI) {
                val addr = device.address.orEmpty()
                if (addr.isNotBlank()) {
                    Thread {
                        val xi = XiaomiBudsController.readBatterySync(this, addr) ?: return@Thread
                        mainHandler.post {
                            val cur = HeadphoneStateStore.state.value
                            if (!cur.isConnected || cur.isTestMode) return@post
                            if (cur.deviceAddress.isNotBlank() && !cur.deviceAddress.equals(addr, ignoreCase = true)) {
                                return@post
                            }
                            val updated = cur.copy(
                                batteryLevel = if (xi.summaryBattery in 0..100) xi.summaryBattery else cur.batteryLevel,
                                leftBattery = if (xi.leftBattery in 0..100) xi.leftBattery else cur.leftBattery,
                                rightBattery = if (xi.rightBattery in 0..100) xi.rightBattery else cur.rightBattery,
                                caseBattery = if (xi.caseBattery in 0..100) xi.caseBattery else cur.caseBattery,
                                leftCharging = if (xi.leftBattery in 0..100) xi.leftCharging else cur.leftCharging,
                                rightCharging = if (xi.rightBattery in 0..100) xi.rightCharging else cur.rightCharging,
                                caseCharging = if (xi.caseBattery in 0..100) xi.caseCharging else cur.caseCharging,
                                source = xi.source,
                                lastUpdatedMs = System.currentTimeMillis()
                            )
                            HeadphoneStateStore.update(updated)
                            if (autoDismissRunnable != null) {
                                dispatchIsland(updated, expandIsland = false)
                            }
                        }
                    }.start()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleBatteryUpdate(
        device: BluetoothDevice,
        batteryLevel: Int,
        source: BatterySource,
        showIsland: Boolean,
        resetTimer: Boolean
    ) {
        if (prefs.enableTestMode) {
            prefs.enableTestMode = false
        }
        val name = device.name?.takeIf { it.isNotBlank() } ?: "ACCENTUM Plus"
        val resolvedModel = prefs.resolveModel(name)
        prefs.rememberLastConnectedDevice(name, resolvedModel)
        val prev = HeadphoneStateStore.state.value
        val sameRealDevice = !prev.isTestMode &&
            prev.deviceAddress.isNotBlank() &&
            prev.deviceAddress.equals(device.address, ignoreCase = true)
        val cachedBroadcastCodec = if (
            lastBroadcastCodecName.isNotBlank() &&
            (lastBroadcastCodecMac.isBlank() || lastBroadcastCodecMac.equals(device.address, ignoreCase = true))
        ) lastBroadcastCodecName else ""
        val preservedCodec = when {
            sameRealDevice && prev.codecName.isNotBlank() -> prev.codecName
            cachedBroadcastCodec.isNotBlank() -> cachedBroadcastCodec
            else -> ""
        }
        val preservedLeft = if (sameRealDevice && resolvedModel.isTws) prev.leftBattery else -1
        val preservedRight = if (sameRealDevice && resolvedModel.isTws) prev.rightBattery else -1
        val preservedCase = if (sameRealDevice && resolvedModel.isTws) prev.caseBattery else -1
        val preservedLeftChg = if (sameRealDevice && resolvedModel.isTws) prev.leftCharging else false
        val preservedRightChg = if (sameRealDevice && resolvedModel.isTws) prev.rightCharging else false
        val preservedCaseChg = if (sameRealDevice && resolvedModel.isTws) prev.caseCharging else false
        val newState = HeadphoneState(
            isConnected = true,
            isTestMode = false,
            deviceName = name,
            deviceAddress = device.address ?: "",
            model = resolvedModel,
            batteryLevel = batteryLevel,
            leftBattery = preservedLeft,
            rightBattery = preservedRight,
            caseBattery = preservedCase,
            leftCharging = preservedLeftChg,
            rightCharging = preservedRightChg,
            caseCharging = preservedCaseChg,
            codecName = preservedCodec,
            isUsbAudio = (findConnectedUsbHeadphoneName() != null),
            codecStatusNote = if (preservedCodec.isNotBlank()) "" else if (sameRealDevice) prev.codecStatusNote else "",
            ancMode = prev.ancMode,
            sennheiserNoiseMode = prev.sennheiserNoiseMode,
            sennheiserTransparencyLevel = prev.sennheiserTransparencyLevel,
            lastAncStatus = prev.lastAncStatus,
            rfcommStatus = if (sameRealDevice) prev.rfcommStatus else "",
            source = source,
            lastUpdatedMs = System.currentTimeMillis()
        )
        HeadphoneStateStore.update(newState)
        HeadphoneQuickTileService.requestUpdate(this)
        if (isAppInForeground) {
            ensureSennheiserLiveSession()
        }
        val lowBatteryAlert = shouldTriggerLowBatteryAlert(
            deviceAddress = device.address ?: "",
            model = resolvedModel,
            batteryLevel = batteryLevel,
            isInitialConnect = showIsland
        )
        if (showIsland || lowBatteryAlert) {
            dispatchIsland(newState, expandIsland = true)
            if (resetTimer || lowBatteryAlert) {
                val userDelayMs = prefs.islandAutoHideSeconds.coerceIn(3, 60) * 1000L
                val effectiveDelay = if (showIsland && prefs.enableNativeHyperIsland && postConnectRestoreRunnable != null) {
                    maxOf(userDelayMs, 5_500L)
                } else {
                    userDelayMs
                }
                scheduleAutoDismiss(delayMsOverride = effectiveDelay)
            }
        }
    }

    private fun shouldTriggerLowBatteryAlert(
        deviceAddress: String,
        model: com.sennheiser.hyperisland.model.HeadphoneModel,
        batteryLevel: Int,
        isInitialConnect: Boolean
    ): Boolean {
        if (!prefs.enableLowBatteryAlerts || batteryLevel !in 1..100) return false
        if (!lowBatteryAlertDeviceMac.equals(deviceAddress, ignoreCase = true)) {
            triggeredLowBatteryThresholds.clear()
            lowBatteryAlertDeviceMac = deviceAddress
        }
        val step = prefs.resolveLowBatteryStep(model)
        val thresholds = prefs.resolveLowBatteryThresholds(model)
        // Reset a threshold once battery is charged at least +step above it (prevents jitter spam)
        triggeredLowBatteryThresholds.removeAll { threshold -> batteryLevel >= threshold + step }

        val crossed = thresholds.filter { threshold ->
            batteryLevel <= threshold && threshold !in triggeredLowBatteryThresholds
        }
        if (crossed.isEmpty()) return false
        // Mark all crossed thresholds as triggered (e.g. jumping 20% -> 10% fires once)
        triggeredLowBatteryThresholds.addAll(crossed)
        // Avoid double-firing on top of the initial connection island
        return !isInitialConnect
    }

    private fun cancelPendingRepost() {
        pendingRepostRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingRepostRunnable = null
    }

    private fun cancelPostConnectRestore() {
        postConnectRestoreRunnable?.let { mainHandler.removeCallbacks(it) }
        postConnectRestoreRunnable = null
    }

    /**
     * On HyperOS, the stock Bluetooth / MiConnect Super Island banner fires ~0.5–1.5s after
     * headphone connect and immediately preempts third-party Focus islands. Re-posting cleanly
     * once the factory banner clears (~4.2s) restores our island with fresh battery/codec info
     * and grants the full configured auto-hide duration.
     */
    private fun schedulePostConnectIslandRestore(delayMs: Long = 4_200L) {
        cancelPostConnectRestore()
        if (!prefs.enableNativeHyperIsland) return
        val task = Runnable {
            postConnectRestoreRunnable = null
            val latest = HeadphoneStateStore.state.value
            if (!latest.isConnected || latest.isTestMode) return@Runnable
            if (!prefs.hasAnyNativeIslandMode) return@Runnable
            hyperIslandNotifier.repost(
                state = latest,
                expandIsland = true,
                ancPickerExpanded = islandAncExpanded
            )
            scheduleAutoDismiss()
        }
        postConnectRestoreRunnable = task
        mainHandler.postDelayed(task, delayMs)
    }

    private fun collapseAncPickerInPlace(state: HeadphoneState) {
        if (prefs.enableNativeHyperIsland && !prefs.enableCustomExpandedCard) {
            cancelPendingRepost()
            // Step 1 (in-place, no cancel): omit actions for one 60ms frame so HyperOS switches
            // Focus layout resource and re-measures iconTextInfo at full width without closing the island.
            hyperIslandNotifier.showOrUpdate(
                state = state,
                expandIsland = false,
                ancPickerExpanded = false,
                omitActionsForRelayout = true
            )
            // Step 2 (in-place, 60ms later): restore the single toggle button on the freshly measured layout.
            val task = Runnable {
                pendingRepostRunnable = null
                val latest = HeadphoneStateStore.state.value
                if (latest.isConnected && !islandAncExpanded) {
                    hyperIslandNotifier.showOrUpdate(
                        state = latest,
                        expandIsland = false,
                        ancPickerExpanded = false,
                        omitActionsForRelayout = false
                    )
                }
            }
            pendingRepostRunnable = task
            mainHandler.postDelayed(task, 60L)
        } else {
            dispatchIsland(state, expandIsland = false)
        }
    }

    private fun handleAncPickerToggle() {
        val current = HeadphoneStateStore.state.value
        if (!current.isConnected || !current.model.supportsAnc) return
        ancCollapseRunnable?.let { mainHandler.removeCallbacks(it) }
        ancCollapseRunnable = null
        val wasExpanded = islandAncExpanded
        islandAncExpanded = !islandAncExpanded
        if (islandAncExpanded) {
            val collapse = Runnable {
                islandAncExpanded = false
                ancCollapseRunnable = null
                val cur = HeadphoneStateStore.state.value
                if (cur.isConnected && (autoDismissRunnable != null || cur.isTestMode)) {
                    collapseAncPickerInPlace(cur)
                }
            }
            ancCollapseRunnable = collapse
            mainHandler.postDelayed(collapse, 8_000L)
            dispatchIsland(current, expandIsland = false)
        } else if (wasExpanded) {
            collapseAncPickerInPlace(current)
        }
        if (islandAncExpanded && (autoDismissRunnable != null || current.isTestMode)) {
            extendAutoDismiss(10_000L)
        }
    }

    private fun handleAncModeChange(mode: AncMode) {
        val wasExpanded = islandAncExpanded
        ancCollapseRunnable?.let { mainHandler.removeCallbacks(it) }
        ancCollapseRunnable = null
        islandAncExpanded = false
        HeadphoneStateStore.updateAncMode(mode, getString(R.string.status_switching))
        HeadphoneQuickTileService.requestUpdate(this)
        val current = HeadphoneStateStore.state.value
        if (!current.isTestMode && current.deviceAddress.isNotBlank()) {
            SennheiserAncController.applyAncMode(this, current.deviceAddress, mode, current.model) { _, message ->
                HeadphoneStateStore.updateAncStatus(message)
                if (current.model.brand == HeadphoneBrand.XIAOMI) {
                    HeadphoneStateStore.updateRfcommStatus(message)
                }
            }
        } else {
            HeadphoneStateStore.updateAncStatus(getString(R.string.msg_test_mode_prefix_fmt, mode.fullLabel(this)))
        }

        if (current.isConnected && (autoDismissRunnable != null || current.isTestMode)) {
            if (wasExpanded) {
                collapseAncPickerInPlace(HeadphoneStateStore.state.value)
                if (autoDismissRunnable == null) {
                    scheduleAutoDismiss()
                }
            } else {
                dispatchIsland(HeadphoneStateStore.state.value, expandIsland = false)
                extendAutoDismiss(10_000L)
            }
        }
    }

    private fun handleSennheiserNoiseControlChange(mode: SennheiserNoiseMode, transparencyLevel: Int) {
        val clampedLevel = transparencyLevel.coerceIn(0, 100)
        HeadphoneStateStore.updateSennheiserNoiseControl(mode, clampedLevel, getString(R.string.status_switching))
        HeadphoneQuickTileService.requestUpdate(this)
        val current = HeadphoneStateStore.state.value
        if (!current.isTestMode && current.deviceAddress.isNotBlank()) {
            SennheiserAncController.applySennheiserNoiseControl(
                context = this,
                deviceAddress = current.deviceAddress,
                noiseMode = mode,
                transparencyLevel = clampedLevel,
                model = current.model
            ) { _, message ->
                HeadphoneStateStore.updateAncStatus(message)
            }
        } else {
            val previewLabel = when (mode) {
                SennheiserNoiseMode.OFF -> getString(R.string.off_full)
                SennheiserNoiseMode.ADAPTIVE -> getString(R.string.senn_adaptive_full)
                SennheiserNoiseMode.CUSTOM -> {
                    val ancPct = ((50 - clampedLevel).coerceAtLeast(0) * 2)
                    val trPct = ((clampedLevel - 50).coerceAtLeast(0) * 2)
                    getString(R.string.senn_anc_trans_fmt, ancPct, trPct)
                }
            }
            HeadphoneStateStore.updateAncStatus(getString(R.string.msg_test_mode_prefix_fmt, previewLabel))
        }

        if (current.isConnected && (autoDismissRunnable != null || current.isTestMode)) {
            dispatchIsland(HeadphoneStateStore.state.value, expandIsland = false)
            scheduleAutoDismiss()
        }
    }

    private fun querySennheiserNoiseControlIfNeeded(force: Boolean) {
        val current = HeadphoneStateStore.state.value
        if (!current.isConnected || current.isTestMode || current.deviceAddress.isBlank()) return
        if (current.model.brand != HeadphoneBrand.SENNHEISER || !current.model.supportsAnc) return
        if (isAppInForeground && !SennheiserAncController.isLiveSessionActiveFor(current.deviceAddress)) {
            if (force) {
                HeadphoneStateStore.updateAncStatus(getString(R.string.msg_connecting_live_gaia))
            }
            ensureSennheiserLiveSession(force = force)
            return
        }
        val now = System.currentTimeMillis()
        if (!force && (now - lastSennNoiseQueryMs) < 4000L) return
        lastSennNoiseQueryMs = now
        if (force) {
            HeadphoneStateStore.updateAncStatus(getString(R.string.msg_reading_from_headphones))
        }
        SennheiserAncController.querySennheiserNoiseControl(
            context = this,
            deviceAddress = current.deviceAddress,
            model = current.model
        ) { snapshot, statusMessage ->
            if (snapshot != null) {
                HeadphoneStateStore.updateSennheiserNoiseControl(
                    noiseMode = snapshot.noiseMode,
                    transparencyLevel = snapshot.transparencyLevel,
                    statusText = statusMessage
                )
                HeadphoneStateStore.updateRfcommStatus(getString(R.string.status_active_gaia))
                val latest = HeadphoneStateStore.state.value
                if (latest.isConnected && (autoDismissRunnable != null || latest.isTestMode)) {
                    dispatchIsland(latest, expandIsland = false)
                }
            } else if (force) {
                HeadphoneStateStore.updateAncStatus(getString(R.string.msg_read_failed_close_sc))
            }
        }
    }

    private fun ensureSennheiserLiveSession(force: Boolean = false) {
        if (!isAppInForeground) return
        val current = HeadphoneStateStore.state.value
        if (!current.isConnected || current.isTestMode || current.deviceAddress.isBlank()) return
        if (current.model.brand != HeadphoneBrand.SENNHEISER || !current.model.supportsAnc) return
        if (SennheiserAncController.isLiveSessionActiveOrConnectingFor(current.deviceAddress)) return
        if (!force && liveAttemptedThisForeground) return
        liveAttemptedThisForeground = true
        HeadphoneStateStore.updateRfcommStatus(getString(R.string.status_connecting))
        SennheiserAncController.startLiveSession(
            context = this,
            deviceAddress = current.deviceAddress,
            model = current.model,
            initialMode = current.sennheiserNoiseMode,
            initialLevel = current.sennheiserTransparencyLevel,
            onNoiseState = { snapshot, statusMessage ->
                HeadphoneStateStore.updateSennheiserNoiseControl(
                    noiseMode = snapshot.noiseMode,
                    transparencyLevel = snapshot.transparencyLevel,
                    statusText = statusMessage
                )
                val latest = HeadphoneStateStore.state.value
                if (latest.isConnected && (autoDismissRunnable != null || latest.isTestMode)) {
                    dispatchIsland(latest, expandIsland = false)
                }
            },
            onCodecUpdate = { codec, note ->
                HeadphoneStateStore.updateCodec(codec, note)
                val latest = HeadphoneStateStore.state.value
                if (codec.isNotBlank() && latest.isConnected && !latest.isTestMode && autoDismissRunnable != null) {
                    dispatchIsland(latest, expandIsland = false)
                }
            },
            onSampleRateUpdate = { hz ->
                HeadphoneStateStore.updateSampleRate(hz)
                val latest = HeadphoneStateStore.state.value
                if (hz > 0 && latest.isConnected && !latest.isTestMode && autoDismissRunnable != null) {
                    dispatchIsland(latest, expandIsland = false)
                }
            },
            onAudioStateUpdate = { soundMode, bassBoost, bandIndex, bandGainTenthsDb ->
                HeadphoneStateStore.updateSennheiserAudioState(
                    soundMode = soundMode,
                    bassBoost = bassBoost,
                    bandIndex = bandIndex,
                    bandGainTenthsDb = bandGainTenthsDb
                )
            },
            onDeviceSettingsUpdate = { antiWind, autoPowerOffSec, sidetoneLevel, transparencyAutoPause, onHeadDetection, smartPause, autoAnswer, comfortCalls, audioPromptMode, touchLock ->
                HeadphoneStateStore.updateSennheiserDeviceSettings(
                    antiWind = antiWind,
                    autoPowerOffSec = autoPowerOffSec,
                    sidetoneLevel = sidetoneLevel,
                    transparencyAutoPause = transparencyAutoPause,
                    onHeadDetection = onHeadDetection,
                    smartPause = smartPause,
                    autoAnswer = autoAnswer,
                    comfortCalls = comfortCalls,
                    audioPromptMode = audioPromptMode,
                    touchLock = touchLock
                )
            },
            onDebugStatus = { debugMsg ->
                HeadphoneStateStore.updateRfcommStatus(debugMsg)
            }
        )
    }

    private fun handleDeviceDisconnected() {
        cancelPostConnectRestore()
        SennheiserAncController.stopLiveSession()
        cancelScheduledAutoDismiss()
        cancelPendingRepost()
        cancelPendingCodecQuery()
        cancelPendingBatteryFallback()
        ancCollapseRunnable?.let { mainHandler.removeCallbacks(it) }
        ancCollapseRunnable = null
        islandAncExpanded = false
        lastConnectedMac = ""
        triggeredLowBatteryThresholds.clear()
        lowBatteryAlertDeviceMac = ""
        lastBroadcastCodecMac = ""
        lastBroadcastCodecName = ""
        HeadphoneStateStore.markDisconnected()
        HeadphoneQuickTileService.requestUpdate(this)
        hyperIslandNotifier.dismiss()
        overlayManager.dismiss()
    }

    private fun dispatchIsland(state: HeadphoneState, expandIsland: Boolean) {
        cancelPendingRepost()
        if (prefs.hasAnyNativeIslandMode) {
            hyperIslandNotifier.showOrUpdate(
                state = state,
                expandIsland = expandIsland,
                ancPickerExpanded = islandAncExpanded
            )
        }
        if (prefs.enableOverlayFallback && expandIsland) {
            overlayManager.show(state)
        }
    }

    private fun getDeviceExtra(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    companion object {
        private const val SERVICE_CHANNEL_ID = "sennheiser_monitor_service_channel"
        private const val SERVICE_NOTIFICATION_ID = 4200

        private const val ACTION_DEVICE_CONNECTED = "com.sennheiser.hyperisland.ACTION_CONNECTED"
        private const val ACTION_DEVICE_DISCONNECTED = "com.sennheiser.hyperisland.ACTION_DISCONNECTED"
        private const val ACTION_BATTERY_UPDATED = "com.sennheiser.hyperisland.ACTION_BATTERY_UPDATED"
        private const val ACTION_CODEC_UPDATED = "com.sennheiser.hyperisland.ACTION_CODEC_UPDATED"
        private const val ACTION_ANC_MODE_CHANGED = "com.sennheiser.hyperisland.ACTION_ANC_MODE_CHANGED"
        private const val ACTION_ANC_PICKER_TOGGLE = "com.sennheiser.hyperisland.ACTION_ANC_PICKER_TOGGLE"
        private const val ACTION_SENNHEISER_NOISE_CONTROL = "com.sennheiser.hyperisland.ACTION_SENNHEISER_NOISE_CONTROL"
        private const val ACTION_QUERY_SENNHEISER_NOISE_CONTROL = "com.sennheiser.hyperisland.ACTION_QUERY_SENNHEISER_NOISE_CONTROL"
        private const val ACTION_APP_FOREGROUND = "com.sennheiser.hyperisland.ACTION_APP_FOREGROUND"
        private const val ACTION_REFRESH_ISLAND = "com.sennheiser.hyperisland.ACTION_REFRESH_ISLAND"
        private const val ACTION_SYNC_STATE = "com.sennheiser.hyperisland.ACTION_SYNC_STATE"
        private const val ACTION_TEST_ISLAND = "com.sennheiser.hyperisland.ACTION_TEST_ISLAND"
        private const val ACTION_DISMISS_TEST = "com.sennheiser.hyperisland.ACTION_DISMISS_TEST"

        private const val EXTRA_BATTERY_LEVEL = "extra_battery_level"
        private const val EXTRA_ANC_MODE = "extra_anc_mode"
        private const val EXTRA_SENNHEISER_NOISE_MODE = "extra_sennheiser_noise_mode"
        private const val EXTRA_SENNHEISER_TRANSPARENCY = "extra_sennheiser_transparency"
        private const val EXTRA_CODEC_NAME = "extra_codec_name"
        private const val EXTRA_CODEC_DEVICE_MAC = "extra_codec_device_mac"
        private const val EXTRA_APP_FOREGROUND = "extra_app_foreground"

        fun startService(context: Context) {
            val intent = Intent(context, HeadphoneMonitorService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun syncConnectedState(context: Context) {
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_SYNC_STATE
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun notifyConnected(context: Context, device: BluetoothDevice) {
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_DEVICE_CONNECTED
                putExtra(BluetoothDevice.EXTRA_DEVICE, device)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun notifyDisconnected(context: Context) {
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_DEVICE_DISCONNECTED
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun notifyBatteryChanged(context: Context, device: BluetoothDevice, level: Int) {
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_BATTERY_UPDATED
                putExtra(BluetoothDevice.EXTRA_DEVICE, device)
                putExtra(EXTRA_BATTERY_LEVEL, level)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun notifyCodecChanged(context: Context, deviceAddress: String?, codecName: String) {
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_CODEC_UPDATED
                putExtra(EXTRA_CODEC_DEVICE_MAC, deviceAddress.orEmpty())
                putExtra(EXTRA_CODEC_NAME, codecName)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun notifyAncModeChanged(context: Context, mode: AncMode) {
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_ANC_MODE_CHANGED
                putExtra(EXTRA_ANC_MODE, mode.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun notifyAncPickerToggle(context: Context) {
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_ANC_PICKER_TOGGLE
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun notifySennheiserNoiseControlChanged(
            context: Context,
            mode: SennheiserNoiseMode,
            transparencyLevel: Int
        ) {
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_SENNHEISER_NOISE_CONTROL
                putExtra(EXTRA_SENNHEISER_NOISE_MODE, mode.name)
                putExtra(EXTRA_SENNHEISER_TRANSPARENCY, transparencyLevel.coerceIn(0, 100))
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun applySennheiserSoundMode(context: Context, soundMode: SennheiserSoundMode) {
            HeadphoneStateStore.updateSennheiserAudioState(soundMode = soundMode)
            val current = HeadphoneStateStore.state.value
            if (current.isConnected && !current.isTestMode && current.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserSoundMode(
                    context = context,
                    deviceAddress = current.deviceAddress,
                    soundMode = soundMode,
                    model = current.model
                )
            }
        }

        fun applySennheiserBassBoost(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSennheiserAudioState(bassBoost = enabled)
            val current = HeadphoneStateStore.state.value
            if (current.isConnected && !current.isTestMode && current.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserBassBoost(
                    context = context,
                    deviceAddress = current.deviceAddress,
                    enabled = enabled,
                    model = current.model
                )
            }
        }

        fun applySennheiserEqBand(context: Context, bandIndex: Int, gainTenthsDb: Int) {
            HeadphoneStateStore.updateSennheiserAudioState(
                soundMode = SennheiserSoundMode.EQUALIZER,
                bandIndex = bandIndex,
                bandGainTenthsDb = gainTenthsDb
            )
            val current = HeadphoneStateStore.state.value
            if (current.isConnected && !current.isTestMode && current.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserEqBand(
                    context = context,
                    deviceAddress = current.deviceAddress,
                    bandIndex = bandIndex,
                    gainTenthsDb = gainTenthsDb,
                    model = current.model
                )
            }
        }

        fun applySennheiserEqPreset(context: Context, gainsTenthsDb: List<Int>) {
            HeadphoneStateStore.updateSennheiserAudioState(
                soundMode = SennheiserSoundMode.EQUALIZER,
                eqBands = gainsTenthsDb
            )
            val current = HeadphoneStateStore.state.value
            if (current.isConnected && !current.isTestMode && current.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserEqPreset(
                    context = context,
                    deviceAddress = current.deviceAddress,
                    gainsTenthsDb = gainsTenthsDb,
                    model = current.model
                )
            }
        }

        fun querySennheiserNoiseControl(context: Context) {
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_QUERY_SENNHEISER_NOISE_CONTROL
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun setAppForeground(context: Context, isForeground: Boolean) {
            if (!isForeground) {
                SennheiserAncController.stopLiveSession()
            }
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_APP_FOREGROUND
                putExtra(EXTRA_APP_FOREGROUND, isForeground)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun refreshIsland(context: Context) {
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_REFRESH_ISLAND
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun triggerTestIsland(context: Context, batteryLevel: Int = 84) {
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_TEST_ISLAND
                putExtra(EXTRA_BATTERY_LEVEL, batteryLevel)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun dismissTestIsland(context: Context) {
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                action = ACTION_DISMISS_TEST
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun applySennheiserAntiWind(context: Context, mode: SennheiserAntiWindMode) {
            HeadphoneStateStore.updateSennheiserDeviceSettings(antiWind = mode)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserAntiWind(
                    context = context,
                    deviceAddress = cur.deviceAddress,
                    mode = mode,
                    adaptiveActive = cur.sennheiserNoiseMode == SennheiserNoiseMode.ADAPTIVE,
                    model = cur.model
                )
            }
        }

        fun applySennheiserAutoPowerOff(context: Context, seconds: Int) {
            HeadphoneStateStore.updateSennheiserDeviceSettings(autoPowerOffSec = seconds)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserAutoPowerOff(context, cur.deviceAddress, seconds, cur.model)
            }
        }

        fun applySennheiserSidetone(context: Context, level: Int) {
            HeadphoneStateStore.updateSennheiserDeviceSettings(sidetoneLevel = level)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserSidetone(context, cur.deviceAddress, level, cur.model)
            }
        }

        fun applySennheiserTransparencyAutoPause(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSennheiserDeviceSettings(transparencyAutoPause = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserTransparencyAutoPause(context, cur.deviceAddress, enabled, cur.model)
            }
        }

        fun applySennheiserOnHeadDetection(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSennheiserDeviceSettings(onHeadDetection = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserOnHeadDetection(context, cur.deviceAddress, enabled, cur.model)
            }
        }

        fun applySennheiserSmartPause(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSennheiserDeviceSettings(smartPause = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserSmartPause(context, cur.deviceAddress, enabled, cur.model)
            }
        }

        fun applySennheiserAutoAnswer(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSennheiserDeviceSettings(autoAnswer = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserAutoAnswer(context, cur.deviceAddress, enabled, cur.model)
            }
        }

        fun applySennheiserComfortCalls(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSennheiserDeviceSettings(comfortCalls = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserComfortCalls(context, cur.deviceAddress, enabled, cur.model)
            }
        }

        fun applySennheiserAudioPromptMode(context: Context, mode: SennheiserAudioPromptMode) {
            HeadphoneStateStore.updateSennheiserDeviceSettings(audioPromptMode = mode)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserAudioPromptMode(context, cur.deviceAddress, mode, cur.model)
            }
        }

        fun applySennheiserTouchLock(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSennheiserDeviceSettings(touchLock = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySennheiserTouchLock(context, cur.deviceAddress, enabled, cur.model)
            }
        }

        // ─── Xiaomi / Redmi Buds RFCOMM helpers ───────────────────────────────────

        fun applyXiaomiAncDepth(context: Context, depth: Int) {
            HeadphoneStateStore.updateXiaomiSettings(ancDepth = depth)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.executeXiaomiAsync {
                    val (_, msg) = XiaomiBudsController.setDeviceConfigSync(
                        context, cur.deviceAddress, 11, byteArrayOf(0x01, depth.toByte())
                    )
                    HeadphoneStateStore.updateRfcommStatus(msg)
                }
            }
        }

        fun applyXiaomiTransparencySubMode(context: Context, subMode: Int) {
            HeadphoneStateStore.updateXiaomiSettings(transparencySubMode = subMode)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.executeXiaomiAsync {
                    val (_, msg) = XiaomiBudsController.setDeviceConfigSync(
                        context, cur.deviceAddress, 11, byteArrayOf(0x02, subMode.toByte())
                    )
                    HeadphoneStateStore.updateRfcommStatus(msg)
                }
            }
        }

        fun applyXiaomiEqPreset(context: Context, presetId: Int) {
            HeadphoneStateStore.updateXiaomiSettings(eqPreset = presetId)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.executeXiaomiAsync {
                    val (_, msg) = XiaomiBudsController.setDeviceConfigSync(
                        context, cur.deviceAddress, 7, byteArrayOf(presetId.toByte())
                    )
                    HeadphoneStateStore.updateRfcommStatus(msg)
                }
            }
        }

        fun applyXiaomiInEarDetection(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateXiaomiSettings(inEarDetection = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.executeXiaomiAsync {
                    // Xiaomi 0x08 TLV 02 06 is inverted: 0=On, 1=Off
                    val (_, msg) = XiaomiBudsController.setTargetInfoSync(
                        context, cur.deviceAddress, 0x06, if (enabled) 0x00 else 0x01
                    )
                    HeadphoneStateStore.updateRfcommStatus(msg)
                }
            }
        }

        fun applyXiaomiLowLatency(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateXiaomiSettings(lowLatency = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.executeXiaomiAsync {
                    val (_, msg) = XiaomiBudsController.setDeviceConfigSync(
                        context, cur.deviceAddress, 47, byteArrayOf(if (enabled) 0x01 else 0x00)
                    )
                    HeadphoneStateStore.updateRfcommStatus(msg)
                }
            }
        }

        fun applyXiaomiDualDevice(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateXiaomiSettings(dualDevice = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.executeXiaomiAsync {
                    val (_, msg) = XiaomiBudsController.setDeviceConfigSync(
                        context, cur.deviceAddress, 4, byteArrayOf(if (enabled) 0x01 else 0x00)
                    )
                    HeadphoneStateStore.updateRfcommStatus(msg)
                }
            }
        }

        // ─── Sony MDR v1/v2 RFCOMM helpers ────────────────────────────────────────

        fun applySonyAmbientSound(context: Context, level: Int, voicePassthrough: Boolean) {
            HeadphoneStateStore.updateSonySettings(ambientLevel = level, voicePassthrough = voicePassthrough)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySonyAmbientSound(context, cur.deviceAddress, level, voicePassthrough, cur.model)
            }
        }

        fun applySonySpeakToChat(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSonySettings(speakToChat = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySonySpeakToChat(context, cur.deviceAddress, enabled, cur.model)
            }
        }

        fun applySonyDsee(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSonySettings(dsee = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySonyDsee(context, cur.deviceAddress, enabled, cur.model)
            }
        }

        fun applySonyWearPause(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSonySettings(wearPause = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySonyWearPause(context, cur.deviceAddress, enabled, cur.model)
            }
        }

        fun applySonyEqPreset(context: Context, presetId: Int) {
            HeadphoneStateStore.updateSonySettings(eqPreset = presetId)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySonyEqPreset(context, cur.deviceAddress, presetId, cur.model)
            }
        }

        // ─── Soundcore RFCOMM helpers ─────────────────────────────────────────────

        fun applySoundcoreSoundModes(context: Context, ncScene: Int, transparencyMode: Int) {
            HeadphoneStateStore.updateSoundcoreSettings(ancScene = ncScene, transparencyMode = transparencyMode)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySoundcoreSoundModes(
                    context, cur.deviceAddress, cur.ancMode, ncScene, transparencyMode
                )
            }
        }

        fun applySoundcoreGameMode(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSoundcoreSettings(gameMode = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySoundcoreGameMode(context, cur.deviceAddress, enabled, cur.model)
            }
        }

        fun applySoundcoreBassUp(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSoundcoreSettings(bassUp = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySoundcoreBassUp(context, cur.deviceAddress, enabled)
            }
        }

        fun applySoundcoreWearDetection(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSoundcoreSettings(wearDetection = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySoundcoreWearDetection(context, cur.deviceAddress, enabled)
            }
        }

        fun applySoundcoreLdac(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSoundcoreSettings(ldac = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySoundcoreLdac(context, cur.deviceAddress, enabled)
            }
        }

        fun applySoundcoreEq(context: Context, presetId: Int, bandsTenthsDb: List<Int>) {
            val clamped = List(8) { idx -> bandsTenthsDb.getOrElse(idx) { 0 }.coerceIn(-60, 60) }
            HeadphoneStateStore.updateSoundcoreSettings(eqPresetId = presetId, eqBands = clamped)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySoundcoreEq(context, cur.deviceAddress, presetId, clamped)
            }
        }

        fun applySoundcoreMultipoint(context: Context, enabled: Boolean) {
            HeadphoneStateStore.updateSoundcoreSettings(multipoint = enabled)
            val cur = HeadphoneStateStore.state.value
            if (cur.isConnected && !cur.isTestMode && cur.deviceAddress.isNotBlank()) {
                SennheiserAncController.applySoundcoreMultipoint(context, cur.deviceAddress, enabled)
            }
        }
    }
}
