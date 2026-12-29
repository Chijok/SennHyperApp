package com.sennheiser.hyperisland.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Build
import android.util.Log
import com.sennheiser.hyperisland.R
import com.sennheiser.hyperisland.model.AncMode
import com.sennheiser.hyperisland.model.BatterySource
import java.io.InputStream
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Clean-room Xiaomi / Redmi Buds controller using MMA / MiWear framing (FE DC BA ... EF).
 *
 * Dual transport:
 * 1. Classic Bluetooth RFCOMM (MiWear / MMA SPP / FD2D)
 * 2. BLE GATT service 0xAF00 (characteristic 0xAF07 write / 0xAF08 notify)
 *
 * Supports:
 * - Unauthenticated battery read via opcode 0x02 (GET_DEVICE_INFO -> TLV 0x07 [L, R, Case])
 * - Authenticated ANC switching via SAFER+ (0x50/0x51) + opcode 0x08 (TLV 02 04 <0|1|2>)
 */
object XiaomiBudsController {

    private const val TAG = "XiaomiBudsCtrl"

    // Verified Xiaomi MiWear / MMA RFCOMM UUIDs (ordered: Xiaomi FastConnect FD2D -> Xiaomi MMA SPP -> Fast Pair FE2C fallback)
    private val UUID_MIWEAR_FD2D: UUID = UUID.fromString("0000fd2d-0000-1000-8000-00805f9b34fb")
    private val UUID_XIAOMI_MMA_SPP: UUID = UUID.fromString("00001101-0000-1000-8000-008584d01810")
    private val UUID_FASTPAIR_FE2C: UUID = UUID.fromString("df21fe2c-2515-4fdb-8886-f12c4d67927c")
    private val UUID_SPP_STANDARD: UUID = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")

    private val RFCOMM_CANDIDATES: List<Pair<String, UUID>> = listOf(
        "FD2D" to UUID_MIWEAR_FD2D,
        "MMA" to UUID_XIAOMI_MMA_SPP,
        "SPP" to UUID_SPP_STANDARD,
        "FE2C" to UUID_FASTPAIR_FE2C
    )

    // Verified Xiaomi MMA BLE GATT UUIDs (service 0xAF00, write 0xAF07, notify 0xAF08)
    private val UUID_GATT_SVC_AF00: UUID = UUID.fromString("0000af00-0000-1000-8000-00805f9b34fb")
    private val UUID_GATT_CHAR_AF07: UUID = UUID.fromString("0000af07-0000-1000-8000-00805f9b34fb")
    private val UUID_GATT_CHAR_AF08: UUID = UUID.fromString("0000af08-0000-1000-8000-00805f9b34fb")
    private val UUID_CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    private const val TYPE_HOST_REQ = 0xC4
    private const val TYPE_AUTH_REQ = 0xC1
    private const val TYPE_AUTH_RESP = 0x01
    private const val TYPE_DEV_REQ = 0xC0

    private const val OP_GET_DEVICE_INFO = 0x02
    private const val OP_SET_TARGET_INFO = 0x08
    private const val OP_SET_ANC = 0x08
    private const val OP_AUTH_CHALLENGE = 0x50
    private const val OP_AUTH_CONFIRM = 0x51
    private const val OP_SET_DEVICE_CONFIG = 0xF2

    private val random = SecureRandom()

    private data class MmaFrame(
        val type: Int,
        val opcode: Int,
        val body: ByteArray
    )

    private interface MmaTransport {
        val label: String
        fun write(data: ByteArray): Boolean
        fun readFrames(timeoutMs: Long): List<MmaFrame>
        fun close()
    }

    /**
     * Reads Left / Right / Case battery levels via opcode 0x02 (GET_DEVICE_INFO, no auth needed).
     * Tries RFCOMM first, then falls back to BLE GATT 0xAF00.
     */
    @SuppressLint("MissingPermission")
    fun readBatterySync(
        context: Context,
        deviceAddress: String
    ): TwsBatteryReading? {
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val device = btManager?.adapter?.getRemoteDevice(deviceAddress) ?: return null

        val transports = RFCOMM_CANDIDATES.map { (tag, uuid) ->
            { openRfcommTransport(device, tag, uuid) }
        } + listOf<() -> MmaTransport?>(
            { openBleGattTransport(context, device) }
        )

        for (opener in transports) {
            val transport = opener() ?: continue
            try {
                // 0x02 GET_DEVICE_INFO with mask FF FF FF FF (unauthenticated)
                val req = buildFrame(
                    type = TYPE_HOST_REQ,
                    opcode = OP_GET_DEVICE_INFO,
                    seq = 1,
                    payload = byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte())
                )
                if (!transport.write(req)) continue
                val frames = transport.readFrames(timeoutMs = 1000L)
                for (frame in frames) {
                    Log.d(TAG, "[${transport.label}] RX 0x02 type=0x%02X op=0x%02X body=${frame.body.toHex()}".format(frame.type, frame.opcode))
                    if (frame.opcode == OP_GET_DEVICE_INFO) {
                        val parsed = parseBatteryFromDeviceInfo(frame.body)
                        if (parsed != null) return parsed
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "[${transport.label}] readBatterySync error: ${t.message}")
            } finally {
                transport.close()
            }
        }
        return null
    }

    /**
     * Applies ANC mode via RFCOMM first, then BLE GATT 0xAF00 fallback.
     * Returns (success, diagnosticStatus) so the Status card shows exact transport feedback.
     */
    @SuppressLint("MissingPermission")
    fun applyAncModeSync(
        context: Context,
        deviceAddress: String,
        mode: AncMode
    ): Pair<Boolean, String> {
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val device = btManager?.adapter?.getRemoteDevice(deviceAddress)
            ?: return false to context.getString(R.string.msg_device_not_found)

        val notes = mutableListOf<String>()

        // 1. Try all RFCOMM UUIDs in priority order (FD2D -> MMA -> FE2C) until one responds
        var anyRfcommConnected = false
        for ((tag, uuid) in RFCOMM_CANDIDATES) {
            val rfcomm = openRfcommTransport(device, tag, uuid) ?: continue
            anyRfcommConnected = true
            try {
                val (ok, detail) = runAncSequence(context, rfcomm, mode)
                if (ok) return true to detail
                notes.add(detail)
            } finally {
                rfcomm.close()
            }
        }
        if (!anyRfcommConnected) {
            notes.add("RFCOMM: unavail")
        }

        // 2. Fallback to BLE GATT 0xAF00
        val gatt = openBleGattTransport(context, device)
        if (gatt != null) {
            try {
                val (ok, detail) = runAncSequence(context, gatt, mode)
                if (ok) return true to detail
                notes.add(detail)
            } finally {
                gatt.close()
            }
        } else {
            notes.add("BLE AF00: unavail")
        }

        return false to notes.joinToString(" · ")
    }

    /**
     * Sends an authenticated Xiaomi RCSP/MMA SET_DEVICE_CONFIG (opcode 0xF2) item:
     * payload = [len (= value.size + 2), itemIdHi, itemIdLo, ...value]
     */
    @SuppressLint("MissingPermission")
    fun setDeviceConfigSync(
        context: Context,
        deviceAddress: String,
        itemId: Int,
        value: ByteArray
    ): Pair<Boolean, String> {
        val tlv = ByteArray(3 + value.size).apply {
            this[0] = (value.size + 2).toByte()
            this[1] = ((itemId shr 8) and 0xFF).toByte()
            this[2] = (itemId and 0xFF).toByte()
            System.arraycopy(value, 0, this, 3, value.size)
        }
        return sendAuthenticatedCommandSync(context, deviceAddress, OP_SET_DEVICE_CONFIG, tlv)
    }

    /**
     * Sends an authenticated Xiaomi SET_TARGET_INFO (opcode 0x08) TLV, e.g. In-Ear Detection (02 06 <0=On, 1=Off>).
     */
    @SuppressLint("MissingPermission")
    fun setTargetInfoSync(
        context: Context,
        deviceAddress: String,
        attrType: Int,
        attrValue: Int
    ): Pair<Boolean, String> {
        val tlv = byteArrayOf(0x02, (attrType and 0xFF).toByte(), (attrValue and 0xFF).toByte())
        return sendAuthenticatedCommandSync(context, deviceAddress, OP_SET_TARGET_INFO, tlv)
    }

    @SuppressLint("MissingPermission")
    private fun sendAuthenticatedCommandSync(
        context: Context,
        deviceAddress: String,
        opcode: Int,
        payload: ByteArray
    ): Pair<Boolean, String> {
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val device = btManager?.adapter?.getRemoteDevice(deviceAddress)
            ?: return false to context.getString(R.string.msg_device_not_found)

        val transports = RFCOMM_CANDIDATES.map { (tag, uuid) ->
            { openRfcommTransport(device, tag, uuid) }
        } + listOf<() -> MmaTransport?>(
            { openBleGattTransport(context, device) }
        )

        for (opener in transports) {
            val transport = opener() ?: continue
            try {
                var seq = 1
                // Mutual SAFER+ auth
                for (authType in listOf(TYPE_AUTH_REQ, TYPE_HOST_REQ)) {
                    val hostChallenge = ByteArray(16).also { random.nextBytes(it) }
                    val authPayload = ByteArray(17).apply {
                        this[0] = 0x01
                        System.arraycopy(hostChallenge, 0, this, 1, 16)
                    }
                    val authFrame = buildFrame(authType, OP_AUTH_CHALLENGE, seq++, authPayload)
                    if (!transport.write(authFrame)) continue
                    val authFrames = transport.readFrames(timeoutMs = 700L)
                    if (authFrames.isEmpty()) continue
                    var sentConfirm = false
                    for (frame in authFrames) {
                        if (frame.opcode == OP_AUTH_CHALLENGE && frame.type == TYPE_DEV_REQ && frame.body.size >= 18) {
                            replyReverseChallenge(transport, frame)
                        } else if (frame.opcode == OP_AUTH_CHALLENGE && !sentConfirm) {
                            transport.write(buildFrame(authType, OP_AUTH_CONFIRM, seq++, byteArrayOf(0x01, 0x00)))
                            sentConfirm = true
                        }
                    }
                    if (sentConfirm) {
                        val postConfirm = transport.readFrames(timeoutMs = 400L)
                        for (frame in postConfirm) {
                            if (frame.opcode == OP_AUTH_CHALLENGE && frame.type == TYPE_DEV_REQ && frame.body.size >= 18) {
                                replyReverseChallenge(transport, frame)
                                Thread.sleep(80L)
                            }
                        }
                    }
                    break
                }

                val cmdFrame = buildFrame(TYPE_HOST_REQ, opcode, seq++, payload)
                if (!transport.write(cmdFrame)) continue
                val respFrames = transport.readFrames(timeoutMs = 800L)
                for (frame in respFrames) {
                    if (frame.opcode == opcode && frame.body.isNotEmpty()) {
                        val status = frame.body[0].toInt() and 0xFF
                        return if (status == 0x00) {
                            true to "${transport.label}: OK"
                        } else {
                            false to "${transport.label}: err=0x%02X".format(status)
                        }
                    }
                }
                return true to "${transport.label}: sent"
            } catch (t: Throwable) {
                Log.w(TAG, "[${transport.label}] cmd 0x%02X failed: ${t.message}".format(opcode))
            } finally {
                transport.close()
            }
        }
        return false to "RFCOMM/BLE unavail"
    }

    private fun runAncSequence(
        context: Context,
        transport: MmaTransport,
        mode: AncMode
    ): Pair<Boolean, String> {
        var seq = 1
        // Step 1: Mutual SAFER+ auth immediately on connect (try 0xC1 first, then 0xC4 if silent)
        var authResponded = false
        for (authType in listOf(TYPE_AUTH_REQ, TYPE_HOST_REQ)) {
            val hostChallenge = ByteArray(16).also { random.nextBytes(it) }
            val authPayload = ByteArray(17).apply {
                this[0] = 0x01
                System.arraycopy(hostChallenge, 0, this, 1, 16)
            }
            val authFrame = buildFrame(authType, OP_AUTH_CHALLENGE, seq++, authPayload)
            if (!transport.write(authFrame)) continue
            Log.d(TAG, "[${transport.label}] TX auth type=0x%02X: ${authFrame.toHex()}".format(authType))

            val authFrames = transport.readFrames(timeoutMs = 750L)
            if (authFrames.isEmpty()) continue
            authResponded = true

            var sentConfirm = false
            for (frame in authFrames) {
                Log.d(TAG, "[${transport.label}] RX auth type=0x%02X op=0x%02X body=${frame.body.toHex()}".format(frame.type, frame.opcode))
                if (frame.opcode == OP_AUTH_CHALLENGE && frame.type == TYPE_DEV_REQ && frame.body.size >= 18) {
                    replyReverseChallenge(transport, frame)
                } else if (frame.opcode == OP_AUTH_CHALLENGE && !sentConfirm) {
                    val confirmFrame = buildFrame(authType, OP_AUTH_CONFIRM, seq++, byteArrayOf(0x01, 0x00))
                    transport.write(confirmFrame)
                    sentConfirm = true
                }
            }
            if (sentConfirm) {
                val postConfirm = transport.readFrames(timeoutMs = 450L)
                for (frame in postConfirm) {
                    if (frame.opcode == OP_AUTH_CHALLENGE && frame.type == TYPE_DEV_REQ && frame.body.size >= 18) {
                        replyReverseChallenge(transport, frame)
                        Thread.sleep(100L)
                    }
                }
            }
            break
        }

        // Step 2: Send ANC command (opcode 0x08, TLV: len=0x02, attr=0x04, value=0/1/2)
        val modeByte: Byte = when (mode) {
            AncMode.OFF -> 0x00
            AncMode.ANC -> 0x01
            AncMode.TRANSPARENCY -> 0x02
        }
        val ancFrame = buildFrame(
            type = TYPE_HOST_REQ,
            opcode = OP_SET_ANC,
            seq = seq++,
            payload = byteArrayOf(0x02, 0x04, modeByte)
        )
        if (!transport.write(ancFrame)) {
            return false to "${transport.label}: write fail"
        }
        Log.d(TAG, "[${transport.label}] TX ANC 0x08: ${ancFrame.toHex()}")

        val respFrames = transport.readFrames(timeoutMs = 800L)
        for (frame in respFrames) {
            Log.d(TAG, "[${transport.label}] RX ANC type=0x%02X op=0x%02X body=${frame.body.toHex()}".format(frame.type, frame.opcode))
            if (frame.opcode == OP_SET_ANC && frame.body.isNotEmpty()) {
                val status = frame.body[0].toInt() and 0xFF
                return if (status == 0x00) {
                    true to "${transport.label}: ${mode.shortLabel(context)}"
                } else {
                    false to "${transport.label}: 0x08 err=0x%02X".format(status)
                }
            }
        }

        val authNote = if (authResponded) "auth=ok" else "auth=0"
        return false to "${transport.label}: no ack ($authNote)"
    }

    private fun replyReverseChallenge(transport: MmaTransport, frame: MmaFrame) {
        val devSeq = frame.body[0].toInt() and 0xFF
        val devChallenge = frame.body.copyOfRange(2, 18)
        val resp16 = SaferPlus.encrypt(devChallenge, ByteArray(16) { 0x99.toByte() })
        val respFrame = buildRawBodyFrame(TYPE_AUTH_RESP, OP_AUTH_CHALLENGE, ByteArray(19).apply {
            this[0] = 0x00
            this[1] = devSeq.toByte()
            this[2] = 0x01
            System.arraycopy(resp16, 0, this, 3, 16)
        })
        transport.write(respFrame)
        Log.d(TAG, "[${transport.label}] TX reverse-auth resp: ${respFrame.toHex()}")
    }

    /**
     * Parses TLV 0x07 = [left, right, case] from 0x02 GET_DEVICE_INFO response body.
     * Body layout: [status, seq, TLV...] where each TLV is [len, type, value...(len-1 bytes)].
     * Battery byte: bit7 = charging, bits0..6 = 0..100, 0xFF = unknown.
     */
    private fun parseBatteryFromDeviceInfo(body: ByteArray): TwsBatteryReading? {
        if (body.size < 7) return null
        // Skip [status, seq] -> start at index 2
        var i = 2
        while (i + 2 <= body.size) {
            val tlvLen = body[i].toInt() and 0xFF
            if (tlvLen < 1 || i + 1 + tlvLen > body.size) break
            val tlvType = body[i + 1].toInt() and 0xFF
            if (tlvType == 0x07 && tlvLen >= 4) {
                val bLeft = body[i + 2].toInt() and 0xFF
                val bRight = body[i + 3].toInt() and 0xFF
                val bCase = body[i + 4].toInt() and 0xFF

                fun decodePct(b: Int): Int = if (b == 0xFF) -1 else (b and 0x7F).takeIf { it in 0..100 } ?: -1
                fun decodeChg(b: Int): Boolean = b != 0xFF && (b and 0x80) != 0

                val left = decodePct(bLeft)
                val right = decodePct(bRight)
                val caseLvl = decodePct(bCase)
                if (left in 0..100 || right in 0..100 || caseLvl in 0..100) {
                    return TwsBatteryReading(
                        leftBattery = left,
                        rightBattery = right,
                        caseBattery = caseLvl,
                        leftCharging = decodeChg(bLeft),
                        rightCharging = decodeChg(bRight),
                        caseCharging = decodeChg(bCase),
                        source = BatterySource.XIAOMI_BLE
                    )
                }
            }
            i += 1 + tlvLen
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private fun openRfcommTransport(device: BluetoothDevice, tag: String, uuid: UUID): MmaTransport? {
        for (secure in listOf(false, true)) {
            var s: BluetoothSocket? = null
            try {
                s = if (secure) {
                    device.createRfcommSocketToServiceRecord(uuid)
                } else {
                    device.createInsecureRfcommSocketToServiceRecord(uuid)
                }
                s.connect()
                Log.d(TAG, "Connected RFCOMM [$tag] uuid=$uuid secure=$secure")
                return RfcommTransport(s, tag)
            } catch (_: Throwable) {
                try { s?.close() } catch (_: Throwable) {}
            }
        }
        return null
    }

    private class RfcommTransport(
        private val socket: BluetoothSocket,
        override val label: String
    ) : MmaTransport {
        private val out = socket.outputStream
        private val input: InputStream = socket.inputStream

        override fun write(data: ByteArray): Boolean = try {
            out.write(data)
            out.flush()
            true
        } catch (_: Throwable) {
            false
        }

        override fun readFrames(timeoutMs: Long): List<MmaFrame> {
            val deadline = System.currentTimeMillis() + timeoutMs
            val buf = ArrayList<Byte>()
            val tmp = ByteArray(256)
            while (System.currentTimeMillis() < deadline) {
                val avail = try { input.available() } catch (_: Throwable) { 0 }
                if (avail > 0) {
                    val n = try { input.read(tmp, 0, minOf(avail, tmp.size)) } catch (_: Throwable) { -1 }
                    if (n > 0) {
                        for (i in 0 until n) buf.add(tmp[i])
                        if (extractFrames(buf).isNotEmpty()) {
                            Thread.sleep(60L)
                            val more = try { input.available() } catch (_: Throwable) { 0 }
                            if (more > 0) {
                                val n2 = try { input.read(tmp, 0, minOf(more, tmp.size)) } catch (_: Throwable) { -1 }
                                if (n2 > 0) for (i in 0 until n2) buf.add(tmp[i])
                            }
                            break
                        }
                    }
                } else {
                    Thread.sleep(25L)
                }
            }
            return extractFrames(buf)
        }

        override fun close() {
            try { socket.close() } catch (_: Throwable) {}
        }
    }

    @SuppressLint("MissingPermission")
    private fun openBleGattTransport(context: Context, device: BluetoothDevice): MmaTransport? {
        val readyLatch = CountDownLatch(1)
        val rxQueue = LinkedBlockingQueue<ByteArray>()
        var writeChar: BluetoothGattCharacteristic? = null
        var gattRef: BluetoothGatt? = null
        var isReady = false

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED) {
                    gatt.discoverServices()
                } else {
                    readyLatch.countDown()
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    readyLatch.countDown()
                    return
                }
                val svc = gatt.getService(UUID_GATT_SVC_AF00)
                val wChar = svc?.getCharacteristic(UUID_GATT_CHAR_AF07)
                val nChar = svc?.getCharacteristic(UUID_GATT_CHAR_AF08)
                if (wChar == null || nChar == null) {
                    readyLatch.countDown()
                    return
                }
                writeChar = wChar
                gatt.setCharacteristicNotification(nChar, true)
                val cccd = nChar.getDescriptor(UUID_CCCD)
                if (cccd != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    } else {
                        @Suppress("DEPRECATION")
                        cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        gatt.writeDescriptor(cccd)
                    }
                } else {
                    isReady = true
                    readyLatch.countDown()
                }
            }

            override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
                isReady = (status == BluetoothGatt.GATT_SUCCESS)
                readyLatch.countDown()
            }

            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray
            ) {
                rxQueue.offer(value.copyOf())
            }

            @Suppress("DEPRECATION")
            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic
            ) {
                characteristic.value?.let { rxQueue.offer(it.copyOf()) }
            }
        }

        try {
            gattRef = device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
            readyLatch.await(3200L, TimeUnit.MILLISECONDS)
        } catch (_: Throwable) {
            try { gattRef?.close() } catch (_: Throwable) {}
            return null
        }

        val gatt = gattRef
        val wChar = writeChar
        if (!isReady || gatt == null || wChar == null) {
            try { gatt?.close() } catch (_: Throwable) {}
            return null
        }
        Log.d(TAG, "Connected BLE GATT 0xAF00")
        return BleGattTransport(gatt, wChar, rxQueue)
    }

    private class BleGattTransport(
        private val gatt: BluetoothGatt,
        private val writeChar: BluetoothGattCharacteristic,
        private val rxQueue: LinkedBlockingQueue<ByteArray>
    ) : MmaTransport {
        override val label: String = "BLE AF00"

        @SuppressLint("MissingPermission")
        override fun write(data: ByteArray): Boolean = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeCharacteristic(
                    writeChar,
                    data,
                    BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                ) == android.bluetooth.BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                writeChar.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                @Suppress("DEPRECATION")
                writeChar.value = data
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(writeChar)
            }
        } catch (_: Throwable) {
            false
        }

        override fun readFrames(timeoutMs: Long): List<MmaFrame> {
            val deadline = System.currentTimeMillis() + timeoutMs
            val buf = ArrayList<Byte>()
            while (System.currentTimeMillis() < deadline) {
                val remain = (deadline - System.currentTimeMillis()).coerceAtLeast(1L)
                val chunk = rxQueue.poll(minOf(remain, 80L), TimeUnit.MILLISECONDS)
                if (chunk != null) {
                    for (b in chunk) buf.add(b)
                    if (extractFrames(buf).isNotEmpty()) {
                        val extra = rxQueue.poll(60L, TimeUnit.MILLISECONDS)
                        if (extra != null) for (b in extra) buf.add(b)
                        break
                    }
                }
            }
            return extractFrames(buf)
        }

        @SuppressLint("MissingPermission")
        override fun close() {
            try { gatt.disconnect() } catch (_: Throwable) {}
            try { gatt.close() } catch (_: Throwable) {}
        }
    }

    private fun buildFrame(type: Int, opcode: Int, seq: Int, payload: ByteArray): ByteArray {
        val body = ByteArray(1 + payload.size).apply {
            this[0] = (seq and 0xFF).toByte()
            System.arraycopy(payload, 0, this, 1, payload.size)
        }
        return buildRawBodyFrame(type, opcode, body)
    }

    private fun buildRawBodyFrame(type: Int, opcode: Int, body: ByteArray): ByteArray {
        val len = body.size
        return ByteArray(8 + len).apply {
            this[0] = 0xFE.toByte()
            this[1] = 0xDC.toByte()
            this[2] = 0xBA.toByte()
            this[3] = (type and 0xFF).toByte()
            this[4] = (opcode and 0xFF).toByte()
            this[5] = ((len ushr 8) and 0xFF).toByte()
            this[6] = (len and 0xFF).toByte()
            System.arraycopy(body, 0, this, 7, len)
            this[7 + len] = 0xEF.toByte()
        }
    }

    private fun extractFrames(bytes: List<Byte>): List<MmaFrame> {
        val result = mutableListOf<MmaFrame>()
        var i = 0
        val size = bytes.size
        while (i + 8 <= size) {
            if ((bytes[i].toInt() and 0xFF) == 0xFE &&
                (bytes[i + 1].toInt() and 0xFF) == 0xDC &&
                (bytes[i + 2].toInt() and 0xFF) == 0xBA
            ) {
                val type = bytes[i + 3].toInt() and 0xFF
                val opcode = bytes[i + 4].toInt() and 0xFF
                val len = ((bytes[i + 5].toInt() and 0xFF) shl 8) or (bytes[i + 6].toInt() and 0xFF)
                val endIdx = i + 7 + len
                if (endIdx < size && (bytes[endIdx].toInt() and 0xFF) == 0xEF) {
                    val body = ByteArray(len) { k -> bytes[i + 7 + k] }
                    result.add(MmaFrame(type, opcode, body))
                    i = endIdx + 1
                    continue
                }
            }
            i++
        }
        return result
    }

    private fun ByteArray.toHex(): String = joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }

    /**
     * Standard Bluetooth Core Specification SAFER+ 128-bit 8-round block cipher (Ar').
     */
    private object SaferPlus {
        private val expTable = IntArray(256)
        private val logTable = IntArray(256)
        private val bias = Array(17) { IntArray(16) }

        init {
            var v = 1
            for (i in 0 until 256) {
                expTable[i] = v and 0xFF
                logTable[v and 0xFF] = i
                v = (v * 45) % 257
            }
            expTable[128] = 0
            logTable[0] = 128

            for (r in 1..16) {
                for (i in 0 until 16) {
                    val idx = (17 * r + i + 1) % 256
                    bias[r][i] = expTable[expTable[idx]]
                }
            }
        }

        private fun addMod(a: Int, b: Int): Int = (a + b) and 0xFF

        private fun phtLayer(s: IntArray) {
            for (i in 0 until 16 step 2) {
                val a = s[i]
                val b = s[i + 1]
                s[i] = (2 * a + b) and 0xFF
                s[i + 1] = (a + b) and 0xFF
            }
        }

        private fun armenianShuffle(s: IntArray) {
            val perm = intArrayOf(8, 11, 12, 15, 2, 1, 6, 5, 10, 9, 14, 13, 0, 7, 4, 3)
            val tmp = s.copyOf()
            for (i in 0 until 16) {
                s[i] = tmp[perm[i]]
            }
        }

        private fun expandKey(key16: ByteArray): Array<IntArray> {
            val reg = IntArray(17)
            var parity = 0
            for (i in 0 until 16) {
                val b = key16[i].toInt() and 0xFF
                reg[i] = b
                parity = parity xor b
            }
            reg[16] = parity

            val subkeys = Array(17) { IntArray(16) }
            for (i in 0 until 16) subkeys[0][i] = reg[i]

            for (r in 1..16) {
                for (i in 0 until 17) {
                    reg[i] = ((reg[i] shl 3) or (reg[i] ushr 5)) and 0xFF
                }
                for (i in 0 until 16) {
                    subkeys[r][i] = addMod(reg[(r + i) % 17], bias[r][i])
                }
            }
            return subkeys
        }

        fun encrypt(block16: ByteArray, key16: ByteArray): ByteArray {
            val k = expandKey(key16)
            val s = IntArray(16) { block16[it].toInt() and 0xFF }
            val addMask = booleanArrayOf(
                false, true, true, false, false, true, true, false,
                false, true, true, false, false, true, true, false
            )

            for (round in 0 until 8) {
                val k1 = k[2 * round]
                val k2 = k[2 * round + 1]
                for (i in 0 until 16) {
                    s[i] = if (addMask[i]) addMod(s[i], k1[i]) else (s[i] xor k1[i])
                }
                for (i in 0 until 16) {
                    s[i] = if (addMask[i]) logTable[s[i]] else expTable[s[i]]
                }
                for (i in 0 until 16) {
                    s[i] = if (addMask[i]) (s[i] xor k2[i]) else addMod(s[i], k2[i])
                }
                repeat(3) {
                    phtLayer(s)
                    armenianShuffle(s)
                }
                phtLayer(s)
            }

            val kFinal = k[16]
            for (i in 0 until 16) {
                s[i] = if (addMask[i]) addMod(s[i], kFinal[i]) else (s[i] xor kFinal[i])
            }
            return ByteArray(16) { s[it].toByte() }
        }
    }
}
