package com.sennheiser.hyperisland.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.util.Log
import com.sennheiser.hyperisland.model.AncMode
import java.util.UUID
import java.util.concurrent.Executors

object SennheiserAncController {

    private const val TAG = "SennheiserAncCtrl"
    private val GAIA_RFCOMM_UUID: UUID = UUID.fromString("00001107-d102-11e1-9b23-00025b00a5a5")
    private val executor = Executors.newSingleThreadExecutor()

    @SuppressLint("MissingPermission")
    fun applyAncMode(context: Context, deviceAddress: String, mode: AncMode) {
        if (deviceAddress.isBlank() || deviceAddress.contains("XX")) return

        executor.execute {
            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val device = btManager.adapter?.getRemoteDevice(deviceAddress) ?: return@execute
                val socket = device.createInsecureRfcommSocketToServiceRecord(GAIA_RFCOMM_UUID)
                socket.use { sock ->
                    sock.connect()
                    val out = sock.outputStream
                    val statePayload = when (mode) {
                        AncMode.OFF -> byteArrayOf(0x00)
                        AncMode.ANC -> byteArrayOf(0x01)
                        AncMode.TRANSPARENCY -> byteArrayOf(0x01)
                    }
                    out.write(buildGaiaV3Packet(featureId = 0x06, commandId = 0x02, payload = statePayload))
                    if (mode != AncMode.OFF) {
                        val modeValue: Byte = if (mode == AncMode.ANC) 0x01 else 0x02
                        out.write(buildGaiaV3Packet(featureId = 0x06, commandId = 0x04, payload = byteArrayOf(modeValue)))
                    }
                    out.flush()
                    Log.d(TAG, "Sent GAIA v3 ANC command ($mode) to $deviceAddress")
                }
            } catch (t: Throwable) {
                Log.w(TAG, "GAIA RFCOMM ANC send skipped/unavailable: ${t.message}")
            }
        }
    }

    private fun buildGaiaV3Packet(featureId: Int, commandId: Int, payload: ByteArray): ByteArray {
        val vendorHi: Byte = 0x00
        val vendorLo: Byte = 0x0A
        val featureByte = ((featureId and 0x7F) shl 1).toByte()
        val header = byteArrayOf(
            0xFF.toByte(),
            0x03,
            0x00,
            payload.size.toByte(),
            vendorHi,
            vendorLo,
            featureByte,
            (commandId and 0xFF).toByte()
        )
        return header + payload
    }
}
