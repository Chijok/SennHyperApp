package com.sennheiser.hyperisland.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.sennheiser.hyperisland.model.AncMode
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Controls ANC / Transparency / Off on Sennheiser ACCENTUM, ACCENTUM Plus, MOMENTUM 4/5
 * using the confirmed Sennheiser/Qualcomm GAIA v3 Bluetooth Classic RFCOMM protocol:
 * - SDP Service UUID: a2129ff3-081b-4c45-8afe-469d9c4842ec
 * - Vendor ID: 0x0495 (Sennheiser)
 * - Frame: [0xFF, 0x03, 0x00, payloadLen, 0x04, 0x95, cmdHi, cmdLo, ...payload]
 * - Commands:
 *   - 0x1A05: Set Noise Control Master (0x00 = OFF, 0x01 = ON)
 *   - 0x1A03: Set Transparency Mix (0x00 = 100% ANC, 0x64 = 100% Transparency)
 */
object SennheiserAncController {

    private const val TAG = "SennheiserAncCtrl"
    private val SENNHEISER_GAIA_UUID: UUID = UUID.fromString("a2129ff3-081b-4c45-8afe-469d9c4842ec")
    private const val VENDOR_SENNHEISER = 0x0495
    private const val CMD_SET_NOISE_MODE = 0x1A00           // [0x03, 0x00] = Adaptive OFF
    private const val CMD_SET_TRANSPARENCY_LEVEL = 0x1A02   // 0x00 = full ANC, 0x64 = 100% Transparency
    private const val CMD_SET_NOISE_CONTROL_ENABLED = 0x1A04 // 0x00 = OFF, 0x01 = ON

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    @SuppressLint("MissingPermission")
    fun applyAncMode(
        context: Context,
        deviceAddress: String,
        mode: AncMode,
        onResult: (success: Boolean, statusMessage: String) -> Unit
    ) {
        if (deviceAddress.isBlank() || deviceAddress.contains("XX")) {
            onResult(false, "Тестовий режим (немає реального Bluetooth)")
            return
        }

        executor.execute {
            var socket: BluetoothSocket? = null
            // Watchdog to unblock connect() after 4.5s
            val watchdog = Runnable {
                try {
                    socket?.close()
                } catch (_: Throwable) {
                }
            }
            mainHandler.postDelayed(watchdog, 4500L)

            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val device = btManager.adapter?.getRemoteDevice(deviceAddress)
                if (device == null) {
                    mainHandler.removeCallbacks(watchdog)
                    mainHandler.post { onResult(false, "Пристрій не знайдено") }
                    return@execute
                }

                socket = device.createInsecureRfcommSocketToServiceRecord(SENNHEISER_GAIA_UUID)
                socket.connect()
                mainHandler.removeCallbacks(watchdog)

                val out = socket.outputStream
                when (mode) {
                    AncMode.OFF -> {
                        out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_CONTROL_ENABLED, byteArrayOf(0x00)))
                        out.flush()
                    }
                    AncMode.ANC -> {
                        // 1) Master ON -> 2) Adaptive OFF (switch to Custom) -> 3) Transparency 0% (Full ANC)
                        out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_CONTROL_ENABLED, byteArrayOf(0x01)))
                        out.flush()
                        Thread.sleep(100L)
                        out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_MODE, byteArrayOf(0x03, 0x00)))
                        out.flush()
                        Thread.sleep(100L)
                        out.write(buildSennheiserGaiaV3(CMD_SET_TRANSPARENCY_LEVEL, byteArrayOf(0x00)))
                        out.flush()
                    }
                    AncMode.TRANSPARENCY -> {
                        // 1) Master ON -> 2) Adaptive OFF (switch to Custom) -> 3) Transparency 100%
                        out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_CONTROL_ENABLED, byteArrayOf(0x01)))
                        out.flush()
                        Thread.sleep(100L)
                        out.write(buildSennheiserGaiaV3(CMD_SET_NOISE_MODE, byteArrayOf(0x03, 0x00)))
                        out.flush()
                        Thread.sleep(100L)
                        out.write(buildSennheiserGaiaV3(CMD_SET_TRANSPARENCY_LEVEL, byteArrayOf(0x64)))
                        out.flush()
                    }
                }
                Thread.sleep(140L)
                socket.close()
                Log.d(TAG, "Sent Sennheiser GAIA v3 ($mode) to $deviceAddress")
                mainHandler.post { onResult(true, "Застосовано: ${mode.fullLabel}") }
            } catch (t: Throwable) {
                mainHandler.removeCallbacks(watchdog)
                try {
                    socket?.close()
                } catch (_: Throwable) {
                }
                Log.w(TAG, "Sennheiser GAIA v3 failed: ${t.message}")
                mainHandler.post {
                    onResult(false, "Не вдалося надіслати (закрийте Smart Control у фоні)")
                }
            }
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
}
