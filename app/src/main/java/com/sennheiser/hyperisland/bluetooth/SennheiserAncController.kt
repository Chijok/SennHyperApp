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
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.Executors

object SennheiserAncController {

    private const val TAG = "SennheiserAncCtrl"
    private val SENNHEISER_GAIA_UUID: UUID = UUID.fromString("a2129ff3-081b-4c45-8afe-469d9c4842ec")
    private const val SOUNDCORE_RFCOMM_PREFIX = "0cf12d31-fac3-4553-bd80-d6832e7"
    private val SOUNDCORE_DEFAULT_UUID: UUID = UUID.fromString("0cf12d31-fac3-4553-bd80-d6832e7b3158")
    private val SPP_FALLBACK_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")
    private val SONY_MDR_V2_UUID: UUID = UUID.fromString("956c7b26-d49a-4ba8-b03f-b17d393cb6e2")
    private val SONY_MDR_V1_UUID: UUID = UUID.fromString("96cc203e-5068-46ad-b32d-e316f5e069ba")
    private const val VENDOR_SENNHEISER = 0x0495
    private const val CMD_GET_CODEC = 0x0800
    private const val CMD_SET_NOISE_MODE = 0x1A00
    private const val CMD_SET_TRANSPARENCY_LEVEL = 0x1A02
    private const val CMD_SET_NOISE_CONTROL_ENABLED = 0x1A04

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    @SuppressLint("MissingPermission")
    fun applyAncMode(
        context: Context,
        deviceAddress: String,
        mode: AncMode,
        model: HeadphoneModel = HeadphoneModel.ACCENTUM_PLUS,
        onResult: (success: Boolean, statusMessage: String) -> Unit
    ) {
        if (!model.supportsAnc) {
            onResult(false, "${model.displayName} не підтримує ANC")
            return
        }
        if (deviceAddress.isBlank() || deviceAddress.contains("XX")) {
            onResult(false, "Тестовий режим (немає реального Bluetooth)")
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
            HeadphoneBrand.SENNHEISER -> Unit
        }

        executor.execute {
            var socket: BluetoothSocket? = null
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
                    val (label, note) = mapGaiaCodecByte(parsedCode)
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
                // Match response/notification for 0x0800 (command 0x0800, notif 0x0880, response 0x0900/0x0800)
                if (vendor == VENDOR_SENNHEISER && (cmdId and 0xFE7F) == CMD_GET_CODEC && payloadLen >= 1) {
                    return data[i + 8 + payloadLen - 1].toInt() and 0xFF
                }
                i += 8 + payloadLen
            } else {
                i++
            }
        }
        return null
    }

    private fun mapGaiaCodecByte(code: Int): Pair<String, String> {
        return when (code) {
            0x00 -> "SBC" to ""
            0x01 -> "AAC" to ""
            0x02 -> "aptX" to ""
            0x03 -> "aptX LL" to ""
            0x05 -> "aptX HD" to ""
            0x08 -> "aptX Adaptive" to ""
            0x09 -> "aptX Lossless" to ""
            0x0A -> "LC3" to ""
            0xFF -> "" to "Очікування аудіо (idle)"
            else -> "Кодек #$code" to ""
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
            mainHandler.postDelayed(watchdog, 4500L)
            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val device = btManager.adapter?.getRemoteDevice(deviceAddress)
                if (device == null) {
                    mainHandler.removeCallbacks(watchdog)
                    mainHandler.post { onResult(false, "Пристрій не знайдено") }
                    return@execute
                }

                // Prefer the device's advertised Soundcore vendor UUID (0cf12d31-fac3-4553-bd80-d6832e7xxxxx)
                val advertisedUuid = runCatching {
                    device.uuids?.firstOrNull {
                        it.uuid.toString().lowercase().startsWith(SOUNDCORE_RFCOMM_PREFIX)
                    }?.uuid
                }.getOrNull()

                val candidates = listOfNotNull(advertisedUuid, SOUNDCORE_DEFAULT_UUID, SPP_FALLBACK_UUID).distinct()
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
                mainHandler.post { onResult(true, "Застосовано: ${mode.fullLabel}") }
            } catch (t: Throwable) {
                mainHandler.removeCallbacks(watchdog)
                try { socket?.close() } catch (_: Throwable) {}
                Log.w(TAG, "Soundcore RFCOMM failed: ${t.message}")
                mainHandler.post {
                    onResult(false, "Не вдалося надіслати (закрийте soundcore у фоні)")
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
            mainHandler.postDelayed(watchdog, 4500L)
            try {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val device = btManager.adapter?.getRemoteDevice(deviceAddress)
                if (device == null) {
                    mainHandler.removeCallbacks(watchdog)
                    mainHandler.post { onResult(false, "Пристрій не знайдено") }
                    return@execute
                }

                val uuids = if (preferV1) {
                    listOf(SONY_MDR_V1_UUID, SONY_MDR_V2_UUID)
                } else {
                    listOf(SONY_MDR_V2_UUID, SONY_MDR_V1_UUID)
                }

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

                val payload = if (connectedUuid == SONY_MDR_V1_UUID) {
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
                Log.d(TAG, "Sent Sony MDR ($mode, v1=${connectedUuid == SONY_MDR_V1_UUID}) to $deviceAddress")
                mainHandler.post { onResult(true, "Застосовано: ${mode.fullLabel}") }
            } catch (t: Throwable) {
                mainHandler.removeCallbacks(watchdog)
                try { socket?.close() } catch (_: Throwable) {}
                Log.w(TAG, "Sony MDR RFCOMM failed: ${t.message}")
                mainHandler.post {
                    onResult(false, "Не вдалося надіслати (закрийте Sound Connect у фоні)")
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
}
