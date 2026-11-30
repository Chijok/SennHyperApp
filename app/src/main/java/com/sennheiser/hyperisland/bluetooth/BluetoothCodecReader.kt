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

/**
 * Reads the active Bluetooth A2DP audio codec (SBC, AAC, aptX, aptX HD, aptX Adaptive, LDAC)
 * for the connected Sennheiser headphones.
 */
object BluetoothCodecReader {

    private const val TAG = "BtCodecReader"

    @SuppressLint("MissingPermission")
    fun readActiveCodec(
        context: Context,
        device: BluetoothDevice,
        onResult: (codecName: String) -> Unit
    ) {
        try {
            val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val adapter = btManager.adapter ?: return
            adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    var codecLabel = ""
                    try {
                        val a2dp = proxy as? BluetoothA2dp
                        if (a2dp != null) {
                            val method = a2dp.javaClass.getMethod("getCodecStatus", BluetoothDevice::class.java)
                            val status = method.invoke(a2dp, device) as? BluetoothCodecStatus
                            val config = status?.codecConfig
                            codecLabel = mapCodecName(config)
                        }
                    } catch (t: Throwable) {
                        Log.w(TAG, "Codec read unavailable: ${t.message}")
                    } finally {
                        try {
                            adapter.closeProfileProxy(BluetoothProfile.A2DP, proxy)
                        } catch (_: Throwable) {
                        }
                    }
                    if (codecLabel.isNotBlank()) {
                        onResult(codecLabel)
                    }
                }

                override fun onServiceDisconnected(profile: Int) {}
            }, BluetoothProfile.A2DP)
        } catch (t: Throwable) {
            Log.w(TAG, "A2DP proxy error: ${t.message}")
        }
    }

    private fun mapCodecName(config: BluetoothCodecConfig?): String {
        if (config == null) return ""
        // Try Android 14+ BluetoothCodecType.getCodecName() first if present
        try {
            val getType = config.javaClass.getMethod("getExtendedCodecType")
            val codecTypeObj = getType.invoke(config)
            if (codecTypeObj != null) {
                val name = codecTypeObj.javaClass.getMethod("getCodecName").invoke(codecTypeObj) as? String
                if (!name.isNullOrBlank()) return name
            }
        } catch (_: Throwable) {
        }

        @Suppress("DEPRECATION")
        return when (config.codecType) {
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_SBC -> "SBC"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_AAC -> "AAC"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_APTX -> "aptX"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_APTX_HD -> "aptX HD"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_LDAC -> "LDAC"
            5, 6, 7, 8, 9 -> "aptX Adaptive"
            else -> "Bluetooth"
        }
    }
}
