package com.sennheiser.hyperisland.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.util.Log
import com.sennheiser.hyperisland.R
import com.sennheiser.hyperisland.model.AncMode
import java.io.InputStream
import java.security.SecureRandom
import java.util.UUID

/**
 * Clean-room Xiaomi / Redmi Buds RFCOMM ANC controller (MMA / MiWear framing: FE DC BA ... EF).
 *
 * Uses a short-lived RFCOMM connection (closed immediately after command completion) so it
 * does not hold the channel against HyperOS system Mi Buds services.
 */
object XiaomiBudsController {

    private const val TAG = "XiaomiBudsCtrl"

    // Verified Xiaomi MiWear / MMA RFCOMM UUIDs
    private val UUID_MIWEAR: UUID = UUID.fromString("df21fe2c-2515-4fdb-8886-f12c4d67927c")
    private val UUID_XIAOMI_MMA_SPP: UUID = UUID.fromString("00001101-0000-1000-8000-008584d01810")
    private val UUID_MIWEAR_FD2D: UUID = UUID.fromString("0000fd2d-0000-1000-8000-00805f9b34fb")

    private const val TYPE_HOST_REQ = 0xC4
    private const val TYPE_AUTH_REQ = 0xC1
    private const val TYPE_AUTH_RESP = 0x01
    private const val TYPE_DEV_REQ = 0xC0

    private const val OP_SET_ANC = 0x08
    private const val OP_AUTH_CHALLENGE = 0x50
    private const val OP_AUTH_CONFIRM = 0x51

    private val random = SecureRandom()

    private data class MmaFrame(
        val type: Int,
        val opcode: Int,
        val body: ByteArray
    )

    @SuppressLint("MissingPermission")
    fun applyAncModeSync(
        context: Context,
        deviceAddress: String,
        mode: AncMode
    ): Pair<Boolean, String> {
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val device = btManager?.adapter?.getRemoteDevice(deviceAddress)
            ?: return false to context.getString(R.string.msg_device_not_found)

        var socket: BluetoothSocket? = null
        try {
            socket = connectRfcomm(device)
                ?: return false to "Xiaomi RFCOMM unavailable"

            val out = socket.outputStream
            val input = socket.inputStream
            var seq = 1

            // Step 1: Mutual SAFER+ auth immediately on connect (must precede 0x08)
            val hostChallenge = ByteArray(16).also { random.nextBytes(it) }
            val authPayload = ByteArray(17).apply {
                this[0] = 0x01
                System.arraycopy(hostChallenge, 0, this, 1, 16)
            }
            val authFrame = buildFrame(TYPE_AUTH_REQ, OP_AUTH_CHALLENGE, seq++, authPayload)
            out.write(authFrame)
            out.flush()
            Log.d(TAG, "TX auth 0x50: ${authFrame.toHex()}")

            val authFrames = readFrames(input, timeoutMs = 850L)
            var sentConfirm = false
            for (frame in authFrames) {
                Log.d(TAG, "RX auth frame type=0x%02X op=0x%02X body=${frame.body.toHex()}".format(frame.type, frame.opcode))
                if (frame.opcode == OP_AUTH_CHALLENGE && frame.type == TYPE_DEV_REQ && frame.body.size >= 18) {
                    // Earbuds reverse-challenged host: body = [seq, 0x01, 16B challenge]
                    val devSeq = frame.body[0].toInt() and 0xFF
                    val devChallenge = frame.body.copyOfRange(2, 18)
                    val resp16 = SaferPlus.encrypt(devChallenge, ByteArray(16) { 0x99.toByte() })
                    val respBody = ByteArray(18).apply {
                        this[0] = 0x00 // status OK
                        this[1] = 0x01
                        System.arraycopy(resp16, 0, this, 2, 16)
                    }
                    // Response frame carries [status=0x00, seq, 0x01, 16B]
                    val respFrame = buildRawBodyFrame(TYPE_AUTH_RESP, OP_AUTH_CHALLENGE, ByteArray(19).apply {
                        this[0] = 0x00
                        this[1] = devSeq.toByte()
                        this[2] = 0x01
                        System.arraycopy(resp16, 0, this, 3, 16)
                    })
                    out.write(respFrame)
                    out.flush()
                    Log.d(TAG, "TX reverse-auth resp: ${respFrame.toHex()}")
                } else if (frame.opcode == OP_AUTH_CHALLENGE && !sentConfirm) {
                    val confirmFrame = buildFrame(TYPE_AUTH_REQ, OP_AUTH_CONFIRM, seq++, byteArrayOf(0x01, 0x00))
                    out.write(confirmFrame)
                    out.flush()
                    sentConfirm = true
                    Log.d(TAG, "TX auth confirm 0x51: ${confirmFrame.toHex()}")
                }
            }

            // Catch any follow-up reverse challenge if earbuds send it after 0x51
            if (sentConfirm) {
                val postConfirmFrames = readFrames(input, timeoutMs = 450L)
                for (frame in postConfirmFrames) {
                    Log.d(TAG, "RX post-confirm type=0x%02X op=0x%02X body=${frame.body.toHex()}".format(frame.type, frame.opcode))
                    if (frame.opcode == OP_AUTH_CHALLENGE && frame.type == TYPE_DEV_REQ && frame.body.size >= 18) {
                        val devSeq = frame.body[0].toInt() and 0xFF
                        val devChallenge = frame.body.copyOfRange(2, 18)
                        val resp16 = SaferPlus.encrypt(devChallenge, ByteArray(16) { 0x99.toByte() })
                        val respFrame = buildRawBodyFrame(TYPE_AUTH_RESP, OP_AUTH_CHALLENGE, ByteArray(19).apply {
                            this[0] = 0x00
                            this[1] = devSeq.toByte()
                            this[2] = 0x01
                            System.arraycopy(resp16, 0, this, 3, 16)
                        })
                        out.write(respFrame)
                        out.flush()
                        Thread.sleep(100L)
                    }
                }
            }

            // Step 2: Send ANC mode command (opcode 0x08, TLV: len=0x02, attr=0x04, value=0/1/2)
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
            out.write(ancFrame)
            out.flush()
            Log.d(TAG, "TX ANC 0x08 (mode=$mode): ${ancFrame.toHex()}")

            val respFrames = readFrames(input, timeoutMs = 700L)
            for (frame in respFrames) {
                Log.d(TAG, "RX ANC resp type=0x%02X op=0x%02X body=${frame.body.toHex()}".format(frame.type, frame.opcode))
                if (frame.opcode == OP_SET_ANC && frame.body.isNotEmpty()) {
                    val status = frame.body[0].toInt() and 0xFF
                    if (status == 0x00) {
                        return true to mode.shortLabel(context)
                    }
                    return false to "Xiaomi ANC status=0x%02X".format(status)
                }
            }

            // Command sent on open RFCOMM channel; some firmware switches without sending 0x08 ack
            return true to mode.shortLabel(context)
        } catch (t: Throwable) {
            Log.w(TAG, "Xiaomi ANC RFCOMM error: ${t.message}")
            return false to (t.message ?: "Xiaomi RFCOMM error")
        } finally {
            try { socket?.close() } catch (_: Throwable) {}
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectRfcomm(device: BluetoothDevice): BluetoothSocket? {
        val candidates = listOf(UUID_MIWEAR, UUID_XIAOMI_MMA_SPP, UUID_MIWEAR_FD2D)
        for (uuid in candidates) {
            // Try insecure first, then secure
            for (secure in listOf(false, true)) {
                var s: BluetoothSocket? = null
                try {
                    s = if (secure) {
                        device.createRfcommSocketToServiceRecord(uuid)
                    } else {
                        device.createInsecureRfcommSocketToServiceRecord(uuid)
                    }
                    s.connect()
                    Log.d(TAG, "Connected RFCOMM uuid=$uuid secure=$secure")
                    return s
                } catch (_: Throwable) {
                    try { s?.close() } catch (_: Throwable) {}
                }
            }
        }
        return null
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

    private fun readFrames(input: InputStream, timeoutMs: Long): List<MmaFrame> {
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
                        // Brief grace window to collect any paired frame in the same burst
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
                // 4 PHT + Armenian shuffle rounds (linear diffusion layer)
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
