package com.sennheiser.hyperisland.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.util.Log
import com.sennheiser.hyperisland.model.AncMode
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Sends Qualcomm GAIA v3 ANC mode control packets over RFCOMM to Sennheiser headphones
 * (ACCENTUM, ACCENTUM Plus, MOMENTUM 4, MOMENTUM 5) in a background thread.
 *
 * Note: Sennheiser Smart Control uses Qualcomm GAIA v3 over RFCOMM/BLE. If the official
 * Smart Control app currently holds the GAIA channel, the socket connect may be declined
 * gracefully without crashing while the Hyper Island UI still reflects the chosen mode.
 */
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
                    // GAIA v3 frame: SOF(0xFF), Version(0x03), Flags(0x00), Length, Vendor(0x000A Qualcomm),
                    // Feature Audio Curation (0x06), Command Set State (0x02) / Set Mode (0x04)
                    val statePayload = when (mode) {
                        AncMode.OFF -> byteArrayOf(0x00) // Disable ANC/Transparency
                        AncMode.ANC -> byteArrayOf(0x01) // Enable ANC
                        AncMode.TRANSPARENCY -> byteArrayOf(0x01) // Enable Audio Curation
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
        // Qualcomm GAIA v3 header: [0xFF, 0x03, 0x00, payloadLen, vendorHi, vendorLo, feature|pduType, cmdId, ...payload]
        val vendorHi: Byte = 0x00
        val vendorLo: Byte = 0x0A
        val featureByte = ((featureId and 0x7F) shl 1).toByte() // PDU type 0 = Command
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
