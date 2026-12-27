package com.sennheiser.hyperisland.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.HeadphoneBrand
import com.sennheiser.hyperisland.model.HeadphoneModel
import com.sennheiser.hyperisland.model.SennheiserNoiseMode
import com.sennheiser.hyperisland.model.SennheiserSoundMode
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import com.sennheiser.hyperisland.R

object SennheiserAncController {

    private const val TAG = "SennheiserAncCtrl"
    private val SENNHEISER_GAIA_UUID: UUID = UUID.fromString("a2129ff3-081b-4c45-8afe-469d9c4842ec")
    private const val SOUNDCORE_RFCOMM_PREFIX = "0cf12d31-fac3-4553-bd80-d6832e7"
    private val SOUNDCORE_DEFAULT_UUID: UUID = UUID.fromString("0cf12d31-fac3-4553-bd80-d6832e7b3158")
    private val SOUNDCORE_LIBERTY_4_NC_UUID: UUID = UUID.fromString("0cf12d31-fac3-4553-bd80-d6832e7b3947")
    private val SPP_FALLBACK_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")
    private const val SONY_MDR_V2_PREFIX = "956c7b26-"
    private const val SONY_MDR_V1_PREFIX = "96cc203e-"
    private val SONY_MDR_V2_UUID: UUID = UUID.fromString("956c7b26-d49a-4ba8-b03f-b17d393cb6e2")
    private val SONY_MDR_V2_ALT_UUID: UUID = UUID.fromString("956c7b26-b496-4447-ad7b-3a47900d8c86")
    private val SONY_MDR_V1_UUID: UUID = UUID.fromString("96cc203e-5068-46ad-b32d-e316f5e069ba")
    private val SONY_MDR_V1_ALT_UUID: UUID = UUID.fromString("96cc203e-50f8-4944-9c22-edcb48f6216f")
    private const val VENDOR_SENNHEISER = 0x0495
    private const val CMD_REGISTER_NOTIFICATION = 0x0007
    private const val FEATURE_AUDIO = 0x04
    private const val FEATURE_EQ = 0x08
    private const val FEATURE_NOISE_CONTROL = 0x0D
    private const val CMD_GET_CODEC = 0x0800
    private const val CMD_SET_SOUND_MODE = 0x0803
    private const val CMD_GET_SOUND_MODE = 0x0804
    private const val CMD_SAMPLE_RATE_BASE = 0x081A // 0x089A notification (u32 BE Hz)
    private const val CMD_GET_EQ_CONFIG = 0x1000
    private const val CMD_SET_EQ_BAND = 0x1001
    private const val CMD_GET_EQ_BAND = 0x1002
    private const val CMD_SET_BASS_BOOST = 0x1008
    private const val CMD_GET_BASS_BOOST = 0x1009
    private const val CMD_SET_NOISE_MODE = 0x1A00
    private const val CMD_GET_NOISE_MODE = 0x1A01
    private const val CMD_SET_TRANSPARENCY_LEVEL = 0x1A02
    private const val CMD_GET_TRANSPARENCY_LEVEL = 0x1A03
    private const val CMD_SET_NOISE_CONTROL_ENABLED = 0x1A04
    private const val CMD_GET_NOISE_CONTROL_ENABLED = 0x1A05

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    // Foreground-only live GAIA v3 RFCOMM session (closed immediately on onPause to avoid blocking SCP)
    private val liveWriteLock = Any()
    private val liveSessionRunning = AtomicBoolean(false)
    @Volatile private var liveSessionToken: Long = 0L
    @Volatile private var liveSocket: BluetoothSocket? = null
    @Volatile private var liveDeviceAddress: String = ""
    @Volatile private var liveThread: Thread? = null
    @Volatile private var lastPushRequeryMs: Long = 0L

    fun isLiveSessionActiveFor(deviceAddress: String): Boolean {
        val sock = liveSocket
        return liveSessionRunning.get() &&
            sock != null &&
            sock.isConnected &&
            liveDeviceAddress.equals(deviceAddress, ignoreCase = true)
    }

    fun isLiveSessionActiveOrConnectingFor(deviceAddress: String): Boolean {
        return liveSessionRunning.get() &&
            liveDeviceAddress.equals(deviceAddress, ignoreCase = true)
    }

    @SuppressLint("MissingPermission")
    fun startLiveSession(
        context: Context,
        deviceAddress: String,
        model: HeadphoneModel,
        initialMode: SennheiserNoiseMode,
        initialLevel: Int,
        onNoiseState: (snapshot: SennheiserNoiseControlSnapshot, statusMessage: String) -> Unit,
        onCodecUpdate: (codecName: String, note: String) -> Unit,
        onSampleRateUpdate: (sampleRateHz: Int) -> Unit = {},
        onAudioStateUpdate: (
            soundMode: SennheiserSoundMode?,
            bassBoost: Boolean?,
            bandIndex: Int?,
            bandGainTenthsDb: Int?
        ) -> Unit = { _, _, _, _ -> },
        onDebugStatus: (statusMessage: String) -> Unit = {}
    ) {
        if (model.brand != HeadphoneBrand.SENNHEISER || !model.supportsAnc) return
        if (deviceAddress.isBlank() || deviceAddress.contains("XX")) return

        if (isLiveSessionActiveOrConnectingFor(deviceAddress)) return
        stopLiveSession()

        val myToken = ++liveSessionToken
        liveSessionRunning.set(true)
        liveDeviceAddress = deviceAddress

        val thread = Thread({
            var socket: BluetoothSocket? = null
            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val device = btManager.adapter?.getRemoteDevice(deviceAddress)
                if (device == null || !liveSessionRunning.get() || liveSessionToken != myToken) {
                    return@Thread
                }

                // Single non-intrusive connect attempt so we never interfere with Smart Control Plus
                socket = device.createInsecureRfcommSocketToServiceRecord(SENNHEISER_GAIA_UUID)
                liveSocket = socket
                socket.connect()
                if (!liveSessionRunning.get() || liveSessionToken != myToken) {
                    try { socket.close() } catch (_: Throwable) {}
                    return@Thread
                }
                Log.d(TAG, "Live GAIA v3 session connected to $deviceAddress")
                mainHandler.post { onDebugStatus(context.getString(R.string.status_active_gaia)) }

                // Subscribe to Noise Control (feature 13) and Audio/Codec (feature 4) push notifications,
                // then request initial state snapshot.
                synchronized(liveWriteLock) {
                    val out = socket.outputStream
                    out.write(buildSennheiserGaiaV3(CMD_REGISTER_NOTIFICATION, byteArrayOf(FEATURE_NOISE_CONTROL.toByte())))
                    out.flush()
                    Thread.sleep(60L)
                    out.write(buildSennheiserGaiaV3(CMD_REGISTER_NOTIFICATION, byteArrayOf(FEATURE_AUDIO.toByte())))
                    out.flush()
                    Thread.sleep(60L)
                    out.write(buildSennheiserGaiaV3(CMD_GET_NOISE_CONTROL_ENABLED, ByteArray(0)))
                    out.flush()
                    Thread.sleep(50L)
                    out.write(buildSennheiserGaiaV3(CMD_GET_NOISE_MODE, ByteArray(0)))
                    out.flush()
                    Thread.sleep(50L)
                    out.write(buildSennheiserGaiaV3(CMD_GET_TRANSPARENCY_LEVEL, ByteArray(0)))
                    out.flush()
                    Thread.sleep(50L)
                    out.write(buildSennheiserGaiaV3(CMD_GET_CODEC, ByteArray(0)))
                    out.flush()
                    Thread.sleep(50L)
                    out.write(buildSennheiserGaiaV3(CMD_REGISTER_NOTIFICATION, byteArrayOf(FEATURE_EQ.toByte())))
                    out.flush()
                    Thread.sleep(50L)
                    out.write(buildSennheiserGaiaV3(CMD_GET_SOUND_MODE, ByteArray(0)))
                    out.flush()
                    Thread.sleep(50L)
                    out.write(buildSennheiserGaiaV3(CMD_GET_BASS_BOOST, ByteArray(0)))
                    out.flush()
                    Thread.sleep(50L)
                    for (band in 0..4) {
                        out.write(buildSennheiserGaiaV3(CMD_GET_EQ_BAND, byteArrayOf(band.toByte())))
                        out.flush()
                        Thread.sleep(35L)
                    }
                }

                val input = socket.inputStream
                val readBuf = ByteArray(256)
                val acc = ByteArrayOutputStream()

                var curEnabled: Boolean = (initialMode != SennheiserNoiseMode.OFF)
                var curAdaptive: Boolean = (initialMode == SennheiserNoiseMode.ADAPTIVE)
                var curLevel: Int = initialLevel.coerceIn(0, 100)
                val recentRx = ArrayDeque<String>()

                while (liveSessionRunning.get() && liveSessionToken == myToken && socket.isConnected) {
                    val n = input.read(readBuf)
                    if (n <= 0) break
                    acc.write(readBuf, 0, n)

                    val bytes = acc.toByteArray()
                    val consumed = consumeLiveGaiaFrames(
                        data = bytes,
                        onFrameTrace = { trace ->
                            recentRx.addLast(trace)
                            while (recentRx.size > 4) recentRx.removeFirst()
                            // Raw hex trace stays in Log.d only
                        },
                        onEnabled = { en -> curEnabled = en },
                        onAdaptive = { ad -> curAdaptive = ad },
                        onLevel = { lv -> curLevel = lv },
                        onCodec = { code ->
                            val (label, note) = mapGaiaCodecByte(context, code)
                            if (label.isNotBlank() || note.isNotBlank()) {
                                mainHandler.post { onCodecUpdate(label, note) }
                            }
                        },
                        onSampleRate = { hz ->
                            mainHandler.post { onSampleRateUpdate(hz) }
                        },
                        onSoundMode = { sm ->
                            mainHandler.post { onAudioStateUpdate(sm, null, null, null) }
                        },
                        onBassBoost = { bb ->
                            mainHandler.post { onAudioStateUpdate(null, bb, null, null) }
                        },
                        onEqBand = { idx, gainTenths ->
                            mainHandler.post { onAudioStateUpdate(null, null, idx, gainTenths) }
                        },
                        onOtherNoiseFeaturePush = {
                            val now = System.currentTimeMillis()
                            if (now - lastPushRequeryMs >= 450L) {
                                lastPushRequeryMs = now
                                try {
                                    synchronized(liveWriteLock) {
                                        val out = socket.outputStream
                                        out.write(buildSennheiserGaiaV3(CMD_GET_NOISE_CONTROL_ENABLED, ByteArray(0)))
                                        out.flush()
                                        out.write(buildSennheiserGaiaV3(CMD_GET_NOISE_MODE, ByteArray(0)))
                                        out.flush()
                                        out.write(buildSennheiserGaiaV3(CMD_GET_TRANSPARENCY_LEVEL, ByteArray(0)))
                                        out.flush()
                                    }
                                } catch (_: Throwable) {
                                }
                            }
                        },
                        onNoiseChanged = {
                            val resolvedLevel = curLevel.coerceIn(0, 100)
                            val resolvedMode = when {
                                !curEnabled -> SennheiserNoiseMode.OFF
                                curAdaptive -> SennheiserNoiseMode.ADAPTIVE
                                else -> SennheiserNoiseMode.CUSTOM
                            }
                            val summary = context.getString(R.string.status_live_synced)
                            mainHandler.post {
                                onNoiseState(
                                    SennheiserNoiseControlSnapshot(resolvedMode, resolvedLevel),
                                    summary
                                )
                            }
                        }
                    )
                    if (consumed > 0) {
                        acc.reset()
                        if (consumed < bytes.size) {
                            acc.write(bytes, consumed, bytes.size - consumed)
                        }
                    } else if (bytes.size > 4096) {
                        acc.reset()
                    }
                }
            } catch (t: Throwable) {
                if (liveSessionRunning.get() && liveSessionToken == myToken) {
                    Log.w(TAG, "Live GAIA v3 session ended: ${t.message}")
                    mainHandler.post { onDebugStatus(context.getString(R.string.status_busy_scp)) }
                }
            } finally {
                try { socket?.close() } catch (_: Throwable) {}
                if (liveSessionToken == myToken) {
                    if (liveSocket === socket) {
                        liveSocket = null
                    }
                    liveSessionRunning.set(false)
                }
                Log.d(TAG, "Live GAIA v3 session closed")
            }
        }, "SennGaiaLive")
        thread.isDaemon = true
        liveThread = thread
        thread.start()
    }

    fun stopLiveSession() {
        liveSessionToken++
        liveSessionRunning.set(false)
        val sock = liveSocket
        liveSocket = null
        liveDeviceAddress = ""
        try { sock?.close() } catch (_: Throwable) {}
        try { liveThread?.interrupt() } catch (_: Throwable) {}
        liveThread = null
    }

    private fun consumeLiveGaiaFrames(
        data: ByteArray,
        onFrameTrace: (String) -> Unit,
        onEnabled: (Boolean) -> Unit,
        onAdaptive: (Boolean) -> Unit,
        onLevel: (Int) -> Unit,
        onCodec: (Int) -> Unit,
        onSampleRate: (Int) -> Unit = {},
        onSoundMode: (SennheiserSoundMode) -> Unit = {},
        onBassBoost: (Boolean) -> Unit = {},
        onEqBand: (Int, Int) -> Unit = { _, _ -> },
        onOtherNoiseFeaturePush: () -> Unit,
        onNoiseChanged: () -> Unit
    ): Int {
        var i = 0
        var noiseUpdated = false
        var unknownNoisePush = false

        while (i + 8 <= data.size) {
            if ((data[i].toInt() and 0xFF) == 0xFF && (data[i + 1].toInt() and 0xFF) == 0x03) {
                val payloadLen = data[i + 3].toInt() and 0xFF
                if (i + 8 + payloadLen > data.size) break
                val vendor = ((data[i + 4].toInt() and 0xFF) shl 8) or (data[i + 5].toInt() and 0xFF)
                val cmdId = ((data[i + 6].toInt() and 0xFF) shl 8) or (data[i + 7].toInt() and 0xFF)
                val payloadStart = i + 8
                val pduType = (cmdId shr 7) and 0x03 // 0=cmd, 1=notif, 2=resp, 3=error

                val hexPayload = (0 until payloadLen.coerceAtMost(6)).joinToString("") { off ->
                    "%02X".format(data[payloadStart + off].toInt() and 0xFF)
                }
                val cmdHex = "%04X".format(cmdId)
                val tag = if (pduType == 3) "ERR:$cmdHex:$hexPayload" else "$cmdHex:$hexPayload"
                Log.d(TAG, "GAIA RX vendor=%04X pduType=%d %s".format(vendor, pduType, tag))
                onFrameTrace(tag)

                // CRITICAL: Never parse GAIA v3 Error frames (pduType == 3) as valid state!
                if (vendor == VENDOR_SENNHEISER && pduType != 3 && payloadLen >= 1) {
                    val baseCmd = cmdId and 0xFE7F
                    val feature = cmdId shr 9
                    val isNotification = (pduType == 1)
                    val lastByte = data[payloadStart + payloadLen - 1].toInt() and 0xFF

                    when (baseCmd) {
                        CMD_GET_CODEC -> {
                            onCodec(lastByte)
                        }
                        CMD_SAMPLE_RATE_BASE -> {
                            if (payloadLen >= 4) {
                                val off = payloadStart + payloadLen - 4
                                val hz = ((data[off].toInt() and 0xFF) shl 24) or
                                    ((data[off + 1].toInt() and 0xFF) shl 16) or
                                    ((data[off + 2].toInt() and 0xFF) shl 8) or
                                    (data[off + 3].toInt() and 0xFF)
                                if (hz in 8000..384000) {
                                    onSampleRate(hz)
                                }
                            }
                        }
                        CMD_GET_SOUND_MODE, CMD_SET_SOUND_MODE -> {
                            SennheiserSoundMode.fromGaiaByte(lastByte)?.let(onSoundMode)
                        }
                        CMD_GET_BASS_BOOST, CMD_SET_BASS_BOOST -> {
                            onBassBoost(lastByte != 0)
                        }
                        CMD_GET_EQ_BAND, CMD_SET_EQ_BAND -> {
                            if (payloadLen >= 2) {
                                val bandIdx = data[payloadStart + payloadLen - 2].toInt() and 0xFF
                                val gainSigned = data[payloadStart + payloadLen - 1].toInt() // signed 8-bit tenths dB
                                if (bandIdx in 0..4 && gainSigned in -60..60) {
                                    onEqBand(bandIdx, gainSigned)
                                }
                            }
                        }
                        CMD_GET_NOISE_CONTROL_ENABLED, CMD_SET_NOISE_CONTROL_ENABLED -> {
                            onEnabled(lastByte != 0)
                            noiseUpdated = true
                        }
                        CMD_GET_TRANSPARENCY_LEVEL, CMD_SET_TRANSPARENCY_LEVEL -> {
                            if (lastByte in 0..100) {
                                onLevel(lastByte)
                                noiseUpdated = true
                            }
                        }
                        CMD_GET_NOISE_MODE, CMD_SET_NOISE_MODE -> {
                            val startOffset = if (payloadLen % 2 == 1 && (data[payloadStart].toInt() and 0xFF) == 0x00) 1 else 0
                            var p = startOffset
                            while (p + 1 < payloadLen) {
                                val key = data[payloadStart + p].toInt() and 0xFF
                                val value = data[payloadStart + p + 1].toInt() and 0xFF
                                if (key == 0x03 && (value == 0x00 || value == 0x01)) {
                                    onAdaptive(value == 0x01)
                                    noiseUpdated = true
                                    break
                                }
                                p += 2
                            }
                        }
                        else -> {
                            if (feature == FEATURE_NOISE_CONTROL && isNotification) {
                                unknownNoisePush = true
                            }
                        }
                    }
                }
                i += 8 + payloadLen
            } else {
                i++
            }
        }

        if (noiseUpdated) onNoiseChanged()
        if (unknownNoisePush) onOtherNoiseFeaturePush()
        return i
    }

    @SuppressLint("MissingPermission")
    fun applyAncMode(
        context: Context,
        deviceAddress: String,
        mode: AncMode,
        model: HeadphoneModel = HeadphoneModel.ACCENTUM_PLUS,
        onResult: (success: Boolean, statusMessage: String) -> Unit
    ) {
        if (!model.supportsAnc) {
            onResult(false, context.getString(R.string.msg_no_anc_support_fmt, model.displayName))
            return
        }
        if (deviceAddress.isBlank() || deviceAddress.contains("XX")) {
            onResult(false, context.getString(R.string.msg_no_real_bt))
            return
        }

        when (model.brand) {
            HeadphoneBrand.SOUNDCORE -> {
                applySoundcoreAncMode(context, deviceAddress, mode, onResult)
                return
            }
            HeadphoneBrand.SONY -> {
                applySonyAncMode(context, deviceAddress, mode, model.usesSonyMdrV1, onResult)
                return
            }
            HeadphoneBrand.JBL -> {
                onResult(false, context.getString(R.string.msg_use_jbl_app))
                return
            }
            HeadphoneBrand.HOCO -> {
                onResult(false, context.getString(R.string.msg_no_anc_hoco))
                return
            }
            HeadphoneBrand.SENNHEISER -> {
                val mappedMode = if (mode == AncMode.OFF) SennheiserNoiseMode.OFF else SennheiserNoiseMode.CUSTOM
                val mappedLevel = if (mode == AncMode.TRANSPARENCY) 100 else 0
                applySennheiserNoiseControl(context, deviceAddress, mappedMode, mappedLevel, model, onResult)
                return
            }
            HeadphoneBrand.XIAOMI -> {
                executor.execute {
                    val (ok, msg) = XiaomiBudsController.applyAncModeSync(context, deviceAddress, mode)
                    mainHandler.post { onResult(ok, msg) }
                }
                return
            }
            HeadphoneBrand.GENERIC -> {
                onResult(false, context.getString(R.string.msg_no_anc_model))
                return
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun applySennheiserNoiseControl(
        context: Context,
        deviceAddress: String,
        noiseMode: SennheiserNoiseMode,
        transparencyLevel: Int,
        model: HeadphoneModel = HeadphoneModel.ACCENTUM_PLUS,
        onResult: (success: Boolean, statusMessage: String) -> Unit
    ) {
        if (model.brand != HeadphoneBrand.SENNHEISER || !model.supportsAnc) {
            onResult(false, context.getString(R.string.msg_no_senn_noise_fmt, model.displayName))
            return
        }
        if (deviceAddress.isBlank() || deviceAddress.contains("XX")) {
            onResult(false, context.getString(R.string.msg_no_real_bt))
            return
        }

        val clampedLevel = transparencyLevel.coerceIn(0, 100)

        executor.execute {
            val fastStatusText = when (noiseMode) {
                SennheiserNoiseMode.OFF -> context.getString(R.string.msg_applied_anc_off)
                SennheiserNoiseMode.ADAPTIVE -> context.getString(R.string.msg_applied_fmt, context.getString(R.string.senn_adaptive_full))
                SennheiserNoiseMode.CUSTOM -> {
                    val ancPct = ((50 - clampedLevel).coerceAtLeast(0) * 2)
                    val trPct = ((clampedLevel - 50).coerceAtLeast(0) * 2)
                    context.getString(R.string.msg_applied_fmt, context.getString(R.string.senn_anc_trans_fmt, ancPct, trPct))
                }
            }

            // Fast path: reuse open foreground live GAIA socket (instant response, zero RFCOMM collision)
            val existingLive = liveSocket
            if (isLiveSessionActiveFor(deviceAddress) && existingLive != null) {
                try {
                    synchronized(liveWriteLock) {
                        val out = existingLive.outputStream
                        when (noiseMode) {
                            SennheiserNoiseMode.OFF -> {
                                out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_CONTROL_ENABLED, byteArrayOf(0x00)))
                                out.flush()
                            }
                            SennheiserNoiseMode.ADAPTIVE -> {
                                out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_CONTROL_ENABLED, byteArrayOf(0x01)))
                                out.flush()
                                Thread.sleep(80L)
                                out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_MODE, byteArrayOf(0x03, 0x01)))
                                out.flush()
                            }
                            SennheiserNoiseMode.CUSTOM -> {
                                out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_CONTROL_ENABLED, byteArrayOf(0x01)))
                                out.flush()
                                Thread.sleep(80L)
                                out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_MODE, byteArrayOf(0x03, 0x00)))
                                out.flush()
                                Thread.sleep(80L)
                                out.write(buildSennheiserGaiaV3(CMD_SET_TRANSPARENCY_LEVEL, byteArrayOf(clampedLevel.toByte())))
                                out.flush()
                            }
                        }
                    }
                    Log.d(TAG, "Sent Sennheiser GAIA v3 ($noiseMode, level=$clampedLevel) via live socket")
                    mainHandler.post { onResult(true, fastStatusText) }
                    return@execute
                } catch (t: Throwable) {
                    Log.w(TAG, "Live socket write failed, falling back to one-shot socket: ${t.message}")
                    stopLiveSession()
                }
            }

            var socket: BluetoothSocket? = null
            val watchdog = Runnable {
                try {
                    socket?.close()
                } catch (_: Throwable) {
                }
            }
            mainHandler.postDelayed(watchdog, 6000L)

            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val device = btManager.adapter?.getRemoteDevice(deviceAddress)
                if (device == null) {
                    mainHandler.removeCallbacks(watchdog)
                    mainHandler.post { onResult(false, context.getString(R.string.msg_device_not_found)) }
                    return@execute
                }

                socket = device.createInsecureRfcommSocketToServiceRecord(SENNHEISER_GAIA_UUID)
                socket.connect()
                mainHandler.removeCallbacks(watchdog)

                val out = socket.outputStream
                when (noiseMode) {
                    SennheiserNoiseMode.OFF -> {
                        out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_CONTROL_ENABLED, byteArrayOf(0x00)))
                        out.flush()
                    }
                    SennheiserNoiseMode.ADAPTIVE -> {
                        out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_CONTROL_ENABLED, byteArrayOf(0x01)))
                        out.flush()
                        Thread.sleep(100L)
                        out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_MODE, byteArrayOf(0x03, 0x01)))
                        out.flush()
                    }
                    SennheiserNoiseMode.CUSTOM -> {
                        out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_CONTROL_ENABLED, byteArrayOf(0x01)))
                        out.flush()
                        Thread.sleep(100L)
                        out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_MODE, byteArrayOf(0x03, 0x00)))
                        out.flush()
                        Thread.sleep(100L)
                        out.write(buildSennheiserGaiaV3(CMD_SET_TRANSPARENCY_LEVEL, byteArrayOf(clampedLevel.toByte())))
                        out.flush()
                    }
                }
                Thread.sleep(140L)
                socket.close()

                val statusText = when (noiseMode) {
                    SennheiserNoiseMode.OFF -> context.getString(R.string.msg_applied_anc_off)
                    SennheiserNoiseMode.ADAPTIVE -> context.getString(R.string.msg_applied_fmt, context.getString(R.string.senn_adaptive_full))
                    SennheiserNoiseMode.CUSTOM -> {
                        val ancPct = ((50 - clampedLevel).coerceAtLeast(0) * 2)
                        val trPct = ((clampedLevel - 50).coerceAtLeast(0) * 2)
                        context.getString(R.string.msg_applied_fmt, context.getString(R.string.senn_anc_trans_fmt, ancPct, trPct))
                    }
                }
                Log.d(TAG, "Sent Sennheiser GAIA v3 noise control ($noiseMode, level=$clampedLevel) to $deviceAddress")
                mainHandler.post { onResult(true, statusText) }
            } catch (t: Throwable) {
                mainHandler.removeCallbacks(watchdog)
                try {
                    socket?.close()
                } catch (_: Throwable) {
                }
                Log.w(TAG, "Sennheiser GAIA v3 noise control failed: ${t.message}")
                mainHandler.post {
                    onResult(false, context.getString(R.string.msg_send_failed_close_sc))
                }
            }
        }
    }

    data class SennheiserNoiseControlSnapshot(
        val noiseMode: SennheiserNoiseMode,
        val transparencyLevel: Int
    )

    /**
     * Reads current noise-control state (enabled, Adaptive vs Custom, transparency/ANC level)
     * directly from Sennheiser headphones via GAIA v3 GET commands 0x1A05, 0x1A01, 0x1A03.
     */
    @SuppressLint("MissingPermission")
    fun querySennheiserNoiseControl(
        context: Context,
        deviceAddress: String,
        model: HeadphoneModel = HeadphoneModel.ACCENTUM_PLUS,
        onResult: (snapshot: SennheiserNoiseControlSnapshot?, statusMessage: String) -> Unit
    ) {
        if (model.brand != HeadphoneBrand.SENNHEISER || !model.supportsAnc) {
            onResult(null, "")
            return
        }
        if (deviceAddress.isBlank() || deviceAddress.contains("XX")) {
            onResult(null, "")
            return
        }

        executor.execute {
            // If foreground live session is open, just nudge GET frames on it — reader loop will deliver the update
            val existingLive = liveSocket
            if (isLiveSessionActiveFor(deviceAddress) && existingLive != null) {
                try {
                    synchronized(liveWriteLock) {
                        val out = existingLive.outputStream
                        out.write(buildSennheiserGaiaV3(CMD_GET_NOISE_CONTROL_ENABLED, ByteArray(0)))
                        out.flush()
                        Thread.sleep(50L)
                        out.write(buildSennheiserGaiaV3(CMD_GET_NOISE_MODE, ByteArray(0)))
                        out.flush()
                        Thread.sleep(50L)
                        out.write(buildSennheiserGaiaV3(CMD_GET_TRANSPARENCY_LEVEL, ByteArray(0)))
                        out.flush()
                    }
                    return@execute
                } catch (_: Throwable) {
                    stopLiveSession()
                }
            }

            var socket: BluetoothSocket? = null
            val watchdog = Runnable {
                try {
                    socket?.close()
                } catch (_: Throwable) {
                }
            }
            mainHandler.postDelayed(watchdog, 4000L)

            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val device = btManager.adapter?.getRemoteDevice(deviceAddress)
                if (device == null) {
                    mainHandler.removeCallbacks(watchdog)
                    mainHandler.post { onResult(null, "") }
                    return@execute
                }

                socket = device.createInsecureRfcommSocketToServiceRecord(SENNHEISER_GAIA_UUID)
                socket.connect()

                val out = socket.outputStream
                out.write(buildSennheiserGaiaV3(CMD_GET_NOISE_CONTROL_ENABLED, ByteArray(0)))
                out.flush()
                Thread.sleep(60L)
                out.write(buildSennheiserGaiaV3(CMD_GET_NOISE_MODE, ByteArray(0)))
                out.flush()
                Thread.sleep(60L)
                out.write(buildSennheiserGaiaV3(CMD_GET_TRANSPARENCY_LEVEL, ByteArray(0)))
                out.flush()

                val input = socket.inputStream
                val acc = ByteArrayOutputStream()
                val buf = ByteArray(256)
                val deadline = System.currentTimeMillis() + 1800L

                var enabledState: Boolean? = null
                var adaptiveState: Boolean? = null
                var levelState: Int? = null

                while (System.currentTimeMillis() < deadline &&
                    (enabledState == null || adaptiveState == null || levelState == null)
                ) {
                    if (input.available() > 0) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        acc.write(buf, 0, n)
                        val parsed = parseNoiseControlFrames(acc.toByteArray())
                        if (parsed.enabled != null) enabledState = parsed.enabled
                        if (parsed.adaptive != null) adaptiveState = parsed.adaptive
                        if (parsed.level != null) levelState = parsed.level
                    } else {
                        Thread.sleep(40L)
                    }
                }

                mainHandler.removeCallbacks(watchdog)
                try {
                    socket.close()
                } catch (_: Throwable) {
                }

                if (enabledState != null || adaptiveState != null || levelState != null) {
                    val resolvedLevel = (levelState ?: com.sennheiser.hyperisland.model.HeadphoneStateStore.state.value.sennheiserTransparencyLevel).coerceIn(0, 100)
                    val resolvedMode = when {
                        enabledState == false -> SennheiserNoiseMode.OFF
                        adaptiveState == true -> SennheiserNoiseMode.ADAPTIVE
                        else -> SennheiserNoiseMode.CUSTOM
                    }
                    Log.d(
                        TAG,
                        "GAIA v3 noise query -> enabled=$enabledState adaptive=$adaptiveState level=$levelState => $resolvedMode ($resolvedLevel)"
                    )
                    mainHandler.post {
                        onResult(
                            SennheiserNoiseControlSnapshot(resolvedMode, resolvedLevel),
                            context.getString(R.string.status_synced_headphones)
                        )
                    }
                } else {
                    mainHandler.post { onResult(null, "") }
                }
            } catch (t: Throwable) {
                mainHandler.removeCallbacks(watchdog)
                try {
                    socket?.close()
                } catch (_: Throwable) {
                }
                Log.w(TAG, "GAIA v3 noise query failed: ${t.message}")
                mainHandler.post { onResult(null, "") }
            }
        }
    }

    private data class ParsedNoiseControl(
        val enabled: Boolean? = null,
        val adaptive: Boolean? = null,
        val level: Int? = null
    )

    private fun parseNoiseControlFrames(data: ByteArray): ParsedNoiseControl {
        var enabled: Boolean? = null
        var adaptive: Boolean? = null
        var level: Int? = null
        var i = 0
        while (i + 8 <= data.size) {
            if ((data[i].toInt() and 0xFF) == 0xFF && (data[i + 1].toInt() and 0xFF) == 0x03) {
                val payloadLen = data[i + 3].toInt() and 0xFF
                if (i + 8 + payloadLen > data.size) break
                val vendor = ((data[i + 4].toInt() and 0xFF) shl 8) or (data[i + 5].toInt() and 0xFF)
                val cmdId = ((data[i + 6].toInt() and 0xFF) shl 8) or (data[i + 7].toInt() and 0xFF)
                val pduType = (cmdId shr 7) and 0x03
                if (vendor == VENDOR_SENNHEISER && pduType != 3 && payloadLen >= 1) {
                    val baseCmd = cmdId and 0xFE7F
                    val payloadStart = i + 8
                    val lastByte = data[payloadStart + payloadLen - 1].toInt() and 0xFF
                    when (baseCmd) {
                        CMD_GET_NOISE_CONTROL_ENABLED, CMD_SET_NOISE_CONTROL_ENABLED -> {
                            enabled = (lastByte != 0)
                        }
                        CMD_GET_TRANSPARENCY_LEVEL, CMD_SET_TRANSPARENCY_LEVEL -> {
                            if (lastByte in 0..100) {
                                level = lastByte
                            }
                        }
                        CMD_GET_NOISE_MODE, CMD_SET_NOISE_MODE -> {
                            // Payload can be [id, val, ...] or [status(0x00), id, val, ...]
                            val startOffset = if (payloadLen % 2 == 1 && (data[payloadStart].toInt() and 0xFF) == 0x00) 1 else 0
                            var p = startOffset
                            while (p + 1 < payloadLen) {
                                val key = data[payloadStart + p].toInt() and 0xFF
                                val value = data[payloadStart + p + 1].toInt() and 0xFF
                                if (key == 0x03 && (value == 0x00 || value == 0x01)) {
                                    adaptive = (value == 0x01)
                                    break
                                }
                                p += 2
                            }
                        }
                    }
                }
                i += 8 + payloadLen
            } else {
                i++
            }
        }
        return ParsedNoiseControl(enabled = enabled, adaptive = adaptive, level = level)
    }

    /**
     * Queries the active Bluetooth audio codec directly from Sennheiser headphones
     * via GAIA v3 RFCOMM command 0x0800 (vendor 0x0495) — the same protocol Smart Control uses,
     * requiring no root, Shizuku, or privileged Android System APIs.
     */
    @SuppressLint("MissingPermission")
    fun queryActiveCodec(
        context: Context,
        deviceAddress: String,
        onResult: (codecName: String, note: String) -> Unit
    ) {
        if (deviceAddress.isBlank() || deviceAddress.contains("XX")) {
            return
        }

        executor.execute {
            var socket: BluetoothSocket? = null
            val watchdog = Runnable {
                try {
                    socket?.close()
                } catch (_: Throwable) {
                }
            }
            mainHandler.postDelayed(watchdog, 3500L)

            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val device = btManager.adapter?.getRemoteDevice(deviceAddress)
                if (device == null) {
                    mainHandler.removeCallbacks(watchdog)
                    return@execute
                }

                socket = device.createInsecureRfcommSocketToServiceRecord(SENNHEISER_GAIA_UUID)
                socket.connect()

                val out = socket.outputStream
                out.write(buildSennheiserGaiaV3(CMD_GET_CODEC, ByteArray(0)))
                out.flush()

                val input = socket.inputStream
                val acc = ByteArrayOutputStream()
                val buf = ByteArray(128)
                val deadline = System.currentTimeMillis() + 1800L
                var parsedCode: Int? = null

                while (System.currentTimeMillis() < deadline && parsedCode == null) {
                    if (input.available() > 0) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        acc.write(buf, 0, n)
                        parsedCode = parseCodecFromGaiaBuffer(acc.toByteArray())
                    } else {
                        Thread.sleep(40L)
                    }
                }

                mainHandler.removeCallbacks(watchdog)
                try {
                    socket.close()
                } catch (_: Throwable) {
                }

                if (parsedCode != null) {
                    val (label, note) = mapGaiaCodecByte(context, parsedCode)
                    Log.d(TAG, "GAIA v3 0x0800 codec byte=0x${parsedCode.toString(16)} -> $label ($note)")
                    mainHandler.post { onResult(label, note) }
                } else {
                    mainHandler.post { onResult("", "") }
                }
            } catch (t: Throwable) {
                mainHandler.removeCallbacks(watchdog)
                try {
                    socket?.close()
                } catch (_: Throwable) {
                }
                Log.w(TAG, "GAIA v3 codec query failed: ${t.message}")
                mainHandler.post { onResult("", "") }
            }
        }
    }

    private fun parseCodecFromGaiaBuffer(data: ByteArray): Int? {
        var i = 0
        while (i + 8 <= data.size) {
            if ((data[i].toInt() and 0xFF) == 0xFF && (data[i + 1].toInt() and 0xFF) == 0x03) {
                val payloadLen = data[i + 3].toInt() and 0xFF
                if (i + 8 + payloadLen > data.size) return null
                val vendor = ((data[i + 4].toInt() and 0xFF) shl 8) or (data[i + 5].toInt() and 0xFF)
                val cmdId = ((data[i + 6].toInt() and 0xFF) shl 8) or (data[i + 7].toInt() and 0xFF)
                val pduType = (cmdId shr 7) and 0x03 // 0=cmd, 1=notif, 2=resp, 3=error
                // Match non-error response/notification for 0x0800
                if (vendor == VENDOR_SENNHEISER && pduType != 3 && (cmdId and 0xFE7F) == CMD_GET_CODEC && payloadLen >= 1) {
                    return data[i + 8 + payloadLen - 1].toInt() and 0xFF
                }
                i += 8 + payloadLen
            } else {
                i++
            }
        }
        return null
    }

    private fun mapGaiaCodecByte(context: Context, code: Int): Pair<String, String> {
        return when (code) {
            0x00 -> "SBC" to ""
            0x01 -> "AAC" to ""
            0x02 -> "aptX" to ""
            0x03 -> "aptX LL" to ""
            0x05 -> "aptX HD" to ""
            0x08 -> "aptX Adaptive" to ""
            0x09 -> "aptX Lossless" to ""
            0x0A -> "LC3" to ""
            0xF0 -> "HFP" to ""
            0xFF -> "" to context.getString(R.string.status_idle_audio)
            else -> context.getString(R.string.codec_unknown_fmt, code) to ""
        }
    }

    private fun buildSennheiserGaiaV3(commandId: Int, payload: ByteArray): ByteArray {
        return byteArrayOf(
            0xFF.toByte(),
            0x03,
            0x00,
            payload.size.toByte(),
            ((VENDOR_SENNHEISER shr 8) and 0xFF).toByte(),
            (VENDOR_SENNHEISER and 0xFF).toByte(),
            ((commandId shr 8) and 0xFF).toByte(),
            (commandId and 0xFF).toByte()
        ) + payload
    }

    @SuppressLint("MissingPermission")
    private fun applySoundcoreAncMode(
        context: Context,
        deviceAddress: String,
        mode: AncMode,
        onResult: (success: Boolean, statusMessage: String) -> Unit
    ) {
        executor.execute {
            var socket: BluetoothSocket? = null
            val watchdog = Runnable { try { socket?.close() } catch (_: Throwable) {} }
            mainHandler.postDelayed(watchdog, 6000L)
            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val device = btManager.adapter?.getRemoteDevice(deviceAddress)
                if (device == null) {
                    mainHandler.removeCallbacks(watchdog)
                    mainHandler.post { onResult(false, context.getString(R.string.msg_device_not_found)) }
                    return@execute
                }

                // Prefer the device's advertised Soundcore vendor UUID (0cf12d31-fac3-4553-bd80-d6832e7xxxxx)
                val advertisedUuid = runCatching {
                    device.uuids?.firstOrNull {
                        it.uuid.toString().lowercase().startsWith(SOUNDCORE_RFCOMM_PREFIX)
                    }?.uuid
                }.getOrNull()

                val candidates = listOfNotNull(advertisedUuid, SOUNDCORE_LIBERTY_4_NC_UUID, SOUNDCORE_DEFAULT_UUID, SPP_FALLBACK_UUID).distinct()
                var connected = false
                for (uuid in candidates) {
                    try {
                        val s = device.createInsecureRfcommSocketToServiceRecord(uuid)
                        s.connect()
                        socket = s
                        connected = true
                        break
                    } catch (_: Throwable) {
                        try { socket?.close() } catch (_: Throwable) {}
                    }
                }
                if (!connected || socket == null) {
                    throw IllegalStateException("Soundcore RFCOMM unavailable")
                }

                // Soundcore RFCOMM command 0x06 0x81 (Set Sound Modes):
                // 0x00 = ANC, 0x01 = Transparency, 0x02 = Normal (Off)
                val modeByte: Byte = when (mode) {
                    AncMode.ANC -> 0x00
                    AncMode.TRANSPARENCY -> 0x01
                    AncMode.OFF -> 0x02
                }
                val packet = buildSoundcorePacket(
                    command = byteArrayOf(0x06, 0x81.toByte()),
                    payload = byteArrayOf(modeByte, 0x00, 0x00, 0x00)
                )
                socket!!.outputStream.apply {
                    write(packet)
                    flush()
                }
                Thread.sleep(160L)
                socket!!.close()
                mainHandler.removeCallbacks(watchdog)
                Log.d(TAG, "Sent Soundcore RFCOMM ($mode) to $deviceAddress")
                mainHandler.post { onResult(true, context.getString(R.string.msg_applied_fmt, mode.fullLabel(context))) }
            } catch (t: Throwable) {
                mainHandler.removeCallbacks(watchdog)
                try { socket?.close() } catch (_: Throwable) {}
                Log.w(TAG, "Soundcore RFCOMM failed: ${t.message}")
                mainHandler.post {
                    onResult(false, context.getString(R.string.msg_send_failed_close_soundcore))
                }
            }
        }
    }

    private fun buildSoundcorePacket(command: ByteArray, payload: ByteArray): ByteArray {
        val totalLen = 9 + payload.size + 1
        val raw = ByteArray(totalLen)
        raw[0] = 0x08
        raw[1] = 0xEE.toByte()
        raw[2] = 0x00
        raw[3] = 0x00
        raw[4] = 0x00
        raw[5] = command[0]
        raw[6] = command[1]
        raw[7] = (totalLen and 0xFF).toByte()
        raw[8] = ((totalLen shr 8) and 0xFF).toByte()
        payload.copyInto(raw, destinationOffset = 9)
        var sum = 0
        for (i in 0 until totalLen - 1) {
            sum = (sum + (raw[i].toInt() and 0xFF)) and 0xFF
        }
        raw[totalLen - 1] = sum.toByte()
        return raw
    }

    @SuppressLint("MissingPermission")
    private fun applySonyAncMode(
        context: Context,
        deviceAddress: String,
        mode: AncMode,
        preferV1: Boolean,
        onResult: (success: Boolean, statusMessage: String) -> Unit
    ) {
        executor.execute {
            var socket: BluetoothSocket? = null
            val watchdog = Runnable { try { socket?.close() } catch (_: Throwable) {} }
            mainHandler.postDelayed(watchdog, 6000L)
            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val device = btManager.adapter?.getRemoteDevice(deviceAddress)
                if (device == null) {
                    mainHandler.removeCallbacks(watchdog)
                    mainHandler.post { onResult(false, context.getString(R.string.msg_device_not_found)) }
                    return@execute
                }

                val uuids = resolveSonyMdrUuids(device, preferV1)

                var connectedUuid: UUID? = null
                for (uuid in uuids) {
                    try {
                        val s = device.createInsecureRfcommSocketToServiceRecord(uuid)
                        s.connect()
                        socket = s
                        connectedUuid = uuid
                        break
                    } catch (_: Throwable) {
                        try { socket?.close() } catch (_: Throwable) {}
                    }
                }
                if (connectedUuid == null || socket == null) {
                    throw IllegalStateException("Sony MDR RFCOMM unavailable")
                }

                val payload = if (connectedUuid.toString().lowercase().startsWith(SONY_MDR_V1_PREFIX)) {
                    when (mode) {
                        AncMode.ANC -> byteArrayOf(0x68, 0x02, 0x11, 0x02, 0x02, 0x01, 0x00, 0x00)
                        AncMode.TRANSPARENCY -> byteArrayOf(0x68, 0x02, 0x11, 0x02, 0x00, 0x01, 0x00, 0x14)
                        AncMode.OFF -> byteArrayOf(0x68, 0x02, 0x00, 0x02, 0x00, 0x01, 0x00, 0x00)
                    }
                } else {
                    when (mode) {
                        AncMode.ANC -> byteArrayOf(0x68, 0x17, 0x01, 0x01, 0x00, 0x00, 0x00)
                        AncMode.TRANSPARENCY -> byteArrayOf(0x68, 0x17, 0x01, 0x02, 0x01, 0x00, 0x14)
                        AncMode.OFF -> byteArrayOf(0x68, 0x17, 0x00, 0x00, 0x00, 0x00, 0x00)
                    }
                }

                val frame = buildSonyMdrFrame(dataType = 0x0C, seqNum = 0x00, payload = payload)
                socket!!.outputStream.apply {
                    write(frame)
                    flush()
                }
                Thread.sleep(160L)
                socket!!.close()
                mainHandler.removeCallbacks(watchdog)
                Log.d(TAG, "Sent Sony MDR ($mode, v1=${connectedUuid.toString().lowercase().startsWith(SONY_MDR_V1_PREFIX)}) to $deviceAddress")
                mainHandler.post { onResult(true, context.getString(R.string.msg_applied_fmt, mode.fullLabel(context))) }
            } catch (t: Throwable) {
                mainHandler.removeCallbacks(watchdog)
                try { socket?.close() } catch (_: Throwable) {}
                Log.w(TAG, "Sony MDR RFCOMM failed: ${t.message}")
                mainHandler.post {
                    onResult(false, context.getString(R.string.msg_send_failed_close_sony))
                }
            }
        }
    }

    private fun buildSonyMdrFrame(dataType: Byte, seqNum: Byte, payload: ByteArray): ByteArray {
        val len = payload.size
        val body = ByteArray(2 + 4 + len)
        body[0] = dataType
        body[1] = seqNum
        body[2] = ((len shr 24) and 0xFF).toByte()
        body[3] = ((len shr 16) and 0xFF).toByte()
        body[4] = ((len shr 8) and 0xFF).toByte()
        body[5] = (len and 0xFF).toByte()
        payload.copyInto(body, destinationOffset = 6)

        var checksum = 0
        for (b in body) checksum = (checksum + (b.toInt() and 0xFF)) and 0xFF

        val out = ByteArrayOutputStream()
        out.write(0x3E)
        fun writeEscaped(b: Int) {
            when (b and 0xFF) {
                0x3C, 0x3D, 0x3E -> {
                    out.write(0x3D)
                    out.write((b and 0xFF) and 0xEF)
                }
                else -> out.write(b and 0xFF)
            }
        }
        for (b in body) writeEscaped(b.toInt())
        writeEscaped(checksum)
        out.write(0x3C)
        return out.toByteArray()
    }

    @SuppressLint("MissingPermission")
    private fun resolveSonyMdrUuids(device: android.bluetooth.BluetoothDevice, preferV1: Boolean): List<UUID> {
        val advertised = runCatching {
            device.uuids?.map { it.uuid }.orEmpty()
        }.getOrDefault(emptyList())
        val advV2 = advertised.filter { it.toString().lowercase().startsWith(SONY_MDR_V2_PREFIX) }
        val advV1 = advertised.filter { it.toString().lowercase().startsWith(SONY_MDR_V1_PREFIX) }
        val defaultsV2 = listOf(SONY_MDR_V2_UUID, SONY_MDR_V2_ALT_UUID)
        val defaultsV1 = listOf(SONY_MDR_V1_UUID, SONY_MDR_V1_ALT_UUID)
        val adv = if (preferV1) (advV1 + advV2) else (advV2 + advV1)
        if (adv.isNotEmpty()) return adv.distinct()
        return if (preferV1) {
            listOf(SONY_MDR_V1_UUID, SONY_MDR_V1_ALT_UUID)
        } else {
            listOf(SONY_MDR_V2_UUID, SONY_MDR_V2_ALT_UUID)
        }
    }

    /**
     * Queries the active Bluetooth audio codec directly from Sony headphones
     * via Sony MDR RFCOMM Table 1 (0x0C) COMMON_GET_STATUS (0x12, inquiredType = 0x02 CODEC_INDICATOR).
     * Parses both COMMON_RET_STATUS (0x13 0x02 <codec>) and unsolicited COMMON_NTFY_STATUS (0x15 0x02 <codec>).
     */
    @SuppressLint("MissingPermission")
    fun querySonyActiveCodec(
        context: Context,
        deviceAddress: String,
        preferV1: Boolean = false,
        onResult: (codecName: String, note: String) -> Unit
    ) {
        if (deviceAddress.isBlank() || deviceAddress.contains("XX")) {
            return
        }

        executor.execute {
            var socket: BluetoothSocket? = null
            val watchdog = Runnable { try { socket?.close() } catch (_: Throwable) {} }
            mainHandler.postDelayed(watchdog, 6000L)

            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val device = btManager.adapter?.getRemoteDevice(deviceAddress)
                if (device == null) {
                    mainHandler.removeCallbacks(watchdog)
                    return@execute
                }

                val candidates = resolveSonyMdrUuids(device, preferV1)
                var connected = false
                for (uuid in candidates) {
                    try {
                        val s = device.createInsecureRfcommSocketToServiceRecord(uuid)
                        s.connect()
                        socket = s
                        connected = true
                        break
                    } catch (_: Throwable) {
                        try { socket?.close() } catch (_: Throwable) {}
                    }
                }
                if (!connected || socket == null) {
                    mainHandler.removeCallbacks(watchdog)
                    mainHandler.post { onResult("", "") }
                    return@execute
                }

                val out = socket!!.outputStream
                // Send COMMON_GET_STATUS (0x12) for CODEC_INDICATOR (0x02) on Table 1 (0x0C)
                out.write(buildSonyMdrFrame(dataType = 0x0C, seqNum = 0x00, payload = byteArrayOf(0x12, 0x02)))
                out.flush()

                val input = socket!!.inputStream
                val acc = ByteArrayOutputStream()
                val buf = ByteArray(256)
                val deadline = System.currentTimeMillis() + 2200L
                var parsedCodecByte: Int? = null
                var sentRetry = false

                while (System.currentTimeMillis() < deadline && parsedCodecByte == null) {
                    if (input.available() > 0) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        acc.write(buf, 0, n)
                        val bytes = acc.toByteArray()
                        val frames = parseSonyMdrFrames(bytes)
                        for ((dataType, seq, payload) in frames) {
                            // ACK incoming DATA frames so newer Sony MDR V2 devices continue replying cleanly
                            if (dataType == 0x0C || dataType == 0x0E) {
                                runCatching {
                                    out.write(buildSonyMdrFrame(dataType = 0x01, seqNum = (seq xor 1).toByte(), payload = ByteArray(0)))
                                    out.flush()
                                }
                            }
                            if (dataType == 0x0C && payload.size >= 3) {
                                val cmd = payload[0].toInt() and 0xFF
                                val inquired = payload[1].toInt() and 0xFF
                                // 0x13 = COMMON_RET_STATUS, 0x15 = COMMON_NTFY_STATUS, 0x02 = CODEC_INDICATOR
                                if ((cmd == 0x13 || cmd == 0x15) && inquired == 0x02) {
                                    parsedCodecByte = payload[2].toInt() and 0xFF
                                    break
                                }
                            }
                        }
                    } else {
                        if (!sentRetry && System.currentTimeMillis() > deadline - 1200L) {
                            sentRetry = true
                            runCatching {
                                out.write(buildSonyMdrFrame(dataType = 0x0C, seqNum = 0x01, payload = byteArrayOf(0x12, 0x02)))
                                out.flush()
                            }
                        }
                        Thread.sleep(45L)
                    }
                }

                mainHandler.removeCallbacks(watchdog)
                try { socket?.close() } catch (_: Throwable) {}

                if (parsedCodecByte != null) {
                    val (label, note) = mapSonyCodecByte(context, parsedCodecByte!!)
                    Log.d(TAG, "Sony MDR codec byte=0x${parsedCodecByte!!.toString(16)} -> $label ($note)")
                    mainHandler.post { onResult(label, note) }
                } else {
                    mainHandler.post { onResult("", "") }
                }
            } catch (t: Throwable) {
                mainHandler.removeCallbacks(watchdog)
                try { socket?.close() } catch (_: Throwable) {}
                Log.w(TAG, "Sony MDR codec query failed: ${t.message}")
                mainHandler.post { onResult("", "") }
            }
        }
    }

    private fun parseSonyMdrFrames(raw: ByteArray): List<Triple<Int, Int, ByteArray>> {
        val result = mutableListOf<Triple<Int, Int, ByteArray>>()
        var i = 0
        while (i < raw.size) {
            if ((raw[i].toInt() and 0xFF) != 0x3E) {
                i++
                continue
            }
            var j = i + 1
            val unescaped = ByteArrayOutputStream()
            var closed = false
            while (j < raw.size) {
                val b = raw[j].toInt() and 0xFF
                if (b == 0x3C) {
                    closed = true
                    break
                }
                if (b == 0x3D && j + 1 < raw.size) {
                    val next = raw[j + 1].toInt() and 0xFF
                    unescaped.write(next or 0x10)
                    j += 2
                } else {
                    unescaped.write(b)
                    j++
                }
            }
            if (!closed) break
            val body = unescaped.toByteArray()
            if (body.size >= 7) {
                val dataType = body[0].toInt() and 0xFF
                val seq = body[1].toInt() and 0xFF
                val len = ((body[2].toInt() and 0xFF) shl 24) or
                    ((body[3].toInt() and 0xFF) shl 16) or
                    ((body[4].toInt() and 0xFF) shl 8) or
                    (body[5].toInt() and 0xFF)
                if (len >= 0 && 6 + len + 1 <= body.size) {
                    val payload = body.copyOfRange(6, 6 + len)
                    result += Triple(dataType, seq, payload)
                }
            }
            i = j + 1
        }
        return result
    }

    private fun mapSonyCodecByte(context: Context, code: Int): Pair<String, String> {
        return when (code) {
            0x00 -> "" to context.getString(R.string.status_idle_audio)
            0x01 -> "SBC" to ""
            0x02 -> "AAC" to ""
            0x10 -> "LDAC" to ""
            0x20 -> "aptX" to ""
            0x21 -> "aptX HD" to ""
            0x30 -> "LC3" to ""
            else -> "Sony #0x${code.toString(16).uppercase()}" to ""
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendSennheiserGaiaCommands(
        context: Context,
        deviceAddress: String,
        model: HeadphoneModel,
        frames: List<ByteArray>,
        onResult: (success: Boolean, statusMessage: String) -> Unit
    ) {
        if (model.brand != HeadphoneBrand.SENNHEISER || deviceAddress.isBlank() || deviceAddress.contains("XX")) {
            onResult(false, context.getString(R.string.msg_no_real_bt))
            return
        }
        executor.execute {
            val existingLive = liveSocket
            if (isLiveSessionActiveFor(deviceAddress) && existingLive != null) {
                try {
                    synchronized(liveWriteLock) {
                        val out = existingLive.outputStream
                        frames.forEachIndexed { idx, frame ->
                            out.write(frame)
                            out.flush()
                            if (idx < frames.lastIndex) Thread.sleep(45L)
                        }
                    }
                    mainHandler.post { onResult(true, context.getString(R.string.status_live_synced)) }
                    return@execute
                } catch (t: Throwable) {
                    Log.w(TAG, "Live GAIA write failed for audio command: ${t.message}")
                    stopLiveSession()
                }
            }
            var socket: BluetoothSocket? = null
            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val device = btManager.adapter?.getRemoteDevice(deviceAddress)
                if (device == null) {
                    mainHandler.post { onResult(false, context.getString(R.string.msg_device_not_found)) }
                    return@execute
                }
                socket = device.createInsecureRfcommSocketToServiceRecord(SENNHEISER_GAIA_UUID)
                socket.connect()
                val out = socket.outputStream
                frames.forEachIndexed { idx, frame ->
                    out.write(frame)
                    out.flush()
                    if (idx < frames.lastIndex) Thread.sleep(50L)
                }
                Thread.sleep(100L)
                mainHandler.post { onResult(true, context.getString(R.string.status_live_synced)) }
            } catch (t: Throwable) {
                Log.w(TAG, "One-shot GAIA audio write failed: ${t.message}")
                mainHandler.post { onResult(false, context.getString(R.string.status_busy_scp)) }
            } finally {
                try { socket?.close() } catch (_: Throwable) {}
            }
        }
    }

    fun applySennheiserSoundMode(
        context: Context,
        deviceAddress: String,
        soundMode: SennheiserSoundMode,
        model: HeadphoneModel = HeadphoneModel.ACCENTUM_PLUS,
        onResult: (success: Boolean, statusMessage: String) -> Unit = { _, _ -> }
    ) {
        val frame = buildSennheiserGaiaV3(CMD_SET_SOUND_MODE, byteArrayOf(soundMode.gaiaByte.toByte()))
        sendSennheiserGaiaCommands(context, deviceAddress, model, listOf(frame), onResult)
    }

    fun applySennheiserBassBoost(
        context: Context,
        deviceAddress: String,
        enabled: Boolean,
        model: HeadphoneModel = HeadphoneModel.ACCENTUM_PLUS,
        onResult: (success: Boolean, statusMessage: String) -> Unit = { _, _ -> }
    ) {
        val frame = buildSennheiserGaiaV3(CMD_SET_BASS_BOOST, byteArrayOf(if (enabled) 0x01 else 0x00))
        sendSennheiserGaiaCommands(context, deviceAddress, model, listOf(frame), onResult)
    }

    fun applySennheiserEqBand(
        context: Context,
        deviceAddress: String,
        bandIndex: Int,
        gainTenthsDb: Int,
        model: HeadphoneModel = HeadphoneModel.ACCENTUM_PLUS,
        onResult: (success: Boolean, statusMessage: String) -> Unit = { _, _ -> }
    ) {
        val idx = bandIndex.coerceIn(0, 4)
        val clamped = gainTenthsDb.coerceIn(-60, 60)
        val frame = buildSennheiserGaiaV3(CMD_SET_EQ_BAND, byteArrayOf(idx.toByte(), clamped.toByte()))
        sendSennheiserGaiaCommands(context, deviceAddress, model, listOf(frame), onResult)
    }

    fun applySennheiserEqPreset(
        context: Context,
        deviceAddress: String,
        gainsTenthsDb: List<Int>,
        model: HeadphoneModel = HeadphoneModel.ACCENTUM_PLUS,
        onResult: (success: Boolean, statusMessage: String) -> Unit = { _, _ -> }
    ) {
        val frames = buildList {
            add(buildSennheiserGaiaV3(CMD_SET_SOUND_MODE, byteArrayOf(SennheiserSoundMode.EQUALIZER.gaiaByte.toByte())))
            for (i in 0 until minOf(5, gainsTenthsDb.size)) {
                val clamped = gainsTenthsDb[i].coerceIn(-60, 60)
                add(buildSennheiserGaiaV3(CMD_SET_EQ_BAND, byteArrayOf(i.toByte(), clamped.toByte())))
            }
        }
        sendSennheiserGaiaCommands(context, deviceAddress, model, frames, onResult)
    }
}
