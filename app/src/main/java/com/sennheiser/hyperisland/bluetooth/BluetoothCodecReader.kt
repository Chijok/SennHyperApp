package com.sennheiser.hyperisland.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothCodecConfig
import android.bluetooth.BluetoothCodecStatus
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.util.Log

object BluetoothCodecReader {

    private const val TAG = "BtCodecReader"
    const val ACTION_CODEC_CONFIG_CHANGED = "android.bluetooth.a2dp.profile.action.CODEC_CONFIG_CHANGED"
    const val EXTRA_CODEC_STATUS = "android.bluetooth.extra.CODEC_STATUS"

    @SuppressLint("MissingPermission")
    fun readActiveCodec(
        context: Context,
        device: BluetoothDevice,
        onResult: (codecName: String, diagnosticNote: String) -> Unit
    ) {
        try {
            val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val adapter = btManager.adapter ?: return
            adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    var codecLabel = ""
                    var diagNote = ""
                    try {
                        val a2dp = proxy as? BluetoothA2dp
                        if (a2dp != null) {
                            val status = invokeGetCodecStatus(a2dp, device)
                            val config = status?.codecConfig
                            codecLabel = mapCodecName(config)
                            if (codecLabel.isBlank() && status == null) {
                                diagNote = "Обмежено Android (System API)"
                            }
                        }
                    } catch (se: SecurityException) {
                        Log.w(TAG, "Codec read blocked by SecurityException: ${se.message}")
                        diagNote = "Обмежено Android (System API)"
                    } catch (t: Throwable) {
                        val cause = t.cause ?: t
                        Log.w(TAG, "Codec read unavailable: ${cause.javaClass.simpleName}: ${cause.message}")
                        diagNote = if (cause is SecurityException || cause is NoSuchMethodException) {
                            "Обмежено Android (System API)"
                        } else {
                            ""
                        }
                    } finally {
                        try {
                            adapter.closeProfileProxy(BluetoothProfile.A2DP, proxy)
                        } catch (_: Throwable) {
                        }
                    }
                    onResult(codecLabel, diagNote)
                }

                override fun onServiceDisconnected(profile: Int) {}
            }, BluetoothProfile.A2DP)
        } catch (t: Throwable) {
            Log.w(TAG, "A2DP proxy error: ${t.message}")
        }
    }

    private fun invokeGetCodecStatus(a2dp: BluetoothA2dp, device: BluetoothDevice): BluetoothCodecStatus? {
        // 1. Try 1-arg getCodecStatus(BluetoothDevice)
        val oneArg = runCatching {
            val m = a2dp.javaClass.getMethod("getCodecStatus", BluetoothDevice::class.java)
            m.invoke(a2dp, device) as? BluetoothCodecStatus
        }
        if (oneArg.isSuccess && oneArg.getOrNull() != null) {
            return oneArg.getOrNull()
        }

        // 2. Try 0-arg getCodecStatus() (legacy / some vendor stacks)
        val zeroArg = runCatching {
            val m = a2dp.javaClass.getMethod("getCodecStatus")
            m.invoke(a2dp) as? BluetoothCodecStatus
        }
        if (zeroArg.isSuccess && zeroArg.getOrNull() != null) {
            return zeroArg.getOrNull()
        }

        // Re-throw the first meaningful error (e.g. SecurityException / InvocationTargetException)
        oneArg.exceptionOrNull()?.let { throw it }
        zeroArg.exceptionOrNull()?.let { throw it }
        return null
    }

    fun mapCodecName(config: BluetoothCodecConfig?): String {
        if (config == null) return ""

        // 1. Android 15+ getExtendedCodecType().getCodecName()
        try {
            val getType = config.javaClass.getMethod("getExtendedCodecType")
            val codecTypeObj = getType.invoke(config)
            if (codecTypeObj != null) {
                val rawName = codecTypeObj.javaClass.getMethod("getCodecName").invoke(codecTypeObj) as? String
                val normalized = normalizeCodecString(rawName)
                if (normalized.isNotBlank()) return normalized
            }
        } catch (_: Throwable) {
        }

        // 2. Inspect config.toString() (Qualcomm / Xiaomi vendor stacks often expose APTX_LOSSLESS, APTX_ADAPTIVE, LDAC, LHDC)
        val fromToString = normalizeCodecString(config.toString())
        if (fromToString.isNotBlank()) return fromToString

        // 3. Fallback to standard AOSP integer codecType constants
        @Suppress("DEPRECATION")
        return when (config.codecType) {
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_SBC -> "SBC"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_AAC -> "AAC"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_APTX -> "aptX"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_APTX_HD -> "aptX HD"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_LDAC -> "LDAC"
            5 -> "LC3"
            6 -> "Opus"
            else -> ""
        }
    }

    private fun normalizeCodecString(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val upper = raw.uppercase()
        return when {
            upper.contains("LOSSLESS") -> "aptX Lossless"
            upper.contains("APTX_ADAPTIVE") || upper.contains("APTX ADAPTIVE") -> "aptX Adaptive"
            upper.contains("APTX_HD") || upper.contains("APTX HD") -> "aptX HD"
            upper.contains("APTX_TWSP") -> "aptX TWS+"
            upper.contains("APTX") -> "aptX"
            upper.contains("LDAC") -> "LDAC"
            upper.contains("LHDCV5") || upper.contains("LHDC_V5") || upper.contains("LHDC V5") -> "LHDC V5"
            upper.contains("LHDC") -> "LHDC"
            upper.contains("LC3") -> "LC3"
            upper.contains("OPUS") -> "Opus"
            upper.contains("AAC") -> "AAC"
            upper.contains("SBC") -> "SBC"
            else -> ""
        }
    }
}
