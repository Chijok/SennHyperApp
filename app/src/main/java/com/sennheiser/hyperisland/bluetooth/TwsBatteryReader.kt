package com.sennheiser.hyperisland.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.util.Log
import com.sennheiser.hyperisland.model.BatterySource
import java.util.concurrent.atomic.AtomicBoolean

data class TwsBatteryReading(
    val leftBattery: Int = -1,
    val rightBattery: Int = -1,
    val caseBattery: Int = -1,
    val leftCharging: Boolean = false,
    val rightCharging: Boolean = false,
    val caseCharging: Boolean = false,
    val source: BatterySource = BatterySource.UNKNOWN
) {
    val hasAnyBud: Boolean get() = leftBattery in 0..100 || rightBattery in 0..100

    val summaryBattery: Int
        get() {
            val buds = listOf(leftBattery, rightBattery).filter { it in 0..100 }
            return buds.minOrNull() ?: if (caseBattery in 0..100) caseBattery else -1
        }
}

/**
 * Reads Left / Right / Case battery levels for TWS earbuds without disturbing system RFCOMM channels.
 *
 * Priority order (HyperOS-safe):
 * 1. Android BluetoothDevice.getMetadata() (keys 10/11/12/13/14/15 — instant if OS / Fast Pair populated it)
 * 2. Passive 4-second BLE scan:
 *    - Google Fast Pair Service Data (0xFE2C, LTV battery packets 0x33 / 0x34)
 *    - Xiaomi / Redmi Buds Manufacturer Data (0x038F) & Service Data (0xFE95 / 0xFD2D)
 */
object TwsBatteryReader {

    private const val TAG = "TwsBatteryReader"
    private const val SCAN_WINDOW_MS = 4_000L
    private const val SCAN_COOLDOWN_MS = 12_000L

    private val FAST_PAIR_UUID = ParcelUuid.fromString("0000fe2c-0000-1000-8000-00805f9b34fb")
    private const val XIAOMI_MANUFACTURER_ID = 0x038F

    // Android @SystemApi BluetoothDevice metadata keys for untethered TWS headsets
    private const val META_LEFT_BATTERY = 10
    private const val META_RIGHT_BATTERY = 11
    private const val META_CASE_BATTERY = 12
    private const val META_LEFT_CHARGING = 13
    private const val META_RIGHT_CHARGING = 14
    private const val META_CASE_CHARGING = 15

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastScanMs = 0L
    private var lastScanMac = ""

    /**
     * Step 1: Try Android BluetoothDevice.getMetadata() via reflection.
     * Works immediately on ROMs / Fast Pair / Mi Buds where metadata is cached on the bonded device.
     */
    fun readSystemMetadata(device: BluetoothDevice): TwsBatteryReading? {
        return try {
            val method = device.javaClass.getMethod("getMetadata", Int::class.javaPrimitiveType)
            fun getIntMeta(key: Int): Int {
                val bytes = method.invoke(device, key) as? ByteArray ?: return -1
                val str = bytes.toString(Charsets.UTF_8).trim()
                return str.toIntOrNull()?.takeIf { it in 0..100 } ?: -1
            }
            fun getBoolMeta(key: Int): Boolean {
                val bytes = method.invoke(device, key) as? ByteArray ?: return false
                return bytes.toString(Charsets.UTF_8).trim().equals("true", ignoreCase = true)
            }

            val left = getIntMeta(META_LEFT_BATTERY)
            val right = getIntMeta(META_RIGHT_BATTERY)
            val caseLvl = getIntMeta(META_CASE_BATTERY)
            if (left !in 0..100 && right !in 0..100 && caseLvl !in 0..100) return null

            TwsBatteryReading(
                leftBattery = left,
                rightBattery = right,
                caseBattery = caseLvl,
                leftCharging = getBoolMeta(META_LEFT_CHARGING),
                rightCharging = getBoolMeta(META_RIGHT_CHARGING),
                caseCharging = getBoolMeta(META_CASE_CHARGING),
                source = BatterySource.SYSTEM_METADATA
            )
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Step 2: Passive short BLE scan for Google Fast Pair (0xFE2C) and Xiaomi/Redmi Buds (0x038F).
     * Never opens a GATT/RFCOMM socket, so it never collides with HyperOS Mi Buds / Fast Pair daemons.
     */
    @SuppressLint("MissingPermission")
    fun readTwsBattery(
        context: Context,
        device: BluetoothDevice,
        forceScan: Boolean = false,
        onResult: (TwsBatteryReading?) -> Unit
    ) {
        val meta = readSystemMetadata(device)
        if (meta != null && meta.hasAnyBud) {
            Log.d(TAG, "System metadata TWS battery: L=${meta.leftBattery} R=${meta.rightBattery} C=${meta.caseBattery}")
            onResult(meta)
            return
        }

        val mac = device.address.orEmpty()
        val now = System.currentTimeMillis()
        if (!forceScan && mac == lastScanMac && (now - lastScanMs) < SCAN_COOLDOWN_MS) {
            onResult(meta)
            return
        }

        val adapter: BluetoothAdapter? = runCatching {
            (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        }.getOrNull()
        val scanner = runCatching { adapter?.bluetoothLeScanner }.getOrNull()
        if (scanner == null || adapter?.isEnabled != true) {
            onResult(meta)
            return
        }

        lastScanMs = now
        lastScanMac = mac
        val finished = AtomicBoolean(false)
        val targetName = runCatching { device.name }.getOrNull().orEmpty().lowercase()
        val targetMacTail = mac.replace(":", "").takeLast(6).uppercase()
        var bestReading: TwsBatteryReading? = meta

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                if (finished.get()) return
                val parsed = parseScanResult(result, mac, targetMacTail, targetName) ?: return
                if (parsed.hasAnyBud) {
                    bestReading = parsed
                    if (finished.compareAndSet(false, true)) {
                        runCatching { scanner.stopScan(this) }
                        Log.d(TAG, "BLE TWS battery (${parsed.source}): L=${parsed.leftBattery} R=${parsed.rightBattery} C=${parsed.caseBattery}")
                        onResult(parsed)
                    }
                }
            }

            override fun onScanFailed(errorCode: Int) {
                if (finished.compareAndSet(false, true)) {
                    onResult(bestReading)
                }
            }
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        runCatching {
            scanner.startScan(null, settings, callback)
        }.onFailure {
            if (finished.compareAndSet(false, true)) {
                onResult(bestReading)
            }
            return
        }

        mainHandler.postDelayed({
            if (finished.compareAndSet(false, true)) {
                runCatching { scanner.stopScan(callback) }
                onResult(bestReading)
            }
        }, SCAN_WINDOW_MS)
    }

    @SuppressLint("MissingPermission")
    private fun parseScanResult(
        result: ScanResult,
        targetMac: String,
        targetMacTail: String,
        targetNameLower: String
    ): TwsBatteryReading? {
        val record = result.scanRecord ?: return null
        val advMac = result.device?.address.orEmpty()
        val advName = (record.deviceName ?: runCatching { result.device?.name }.getOrNull()).orEmpty().lowercase()
        val macMatches = advMac.equals(targetMac, ignoreCase = true) ||
            (targetMacTail.length == 6 && advMac.replace(":", "").uppercase().endsWith(targetMacTail))
        val nameMatches = targetNameLower.isNotBlank() && advName.isNotBlank() &&
            (advName.contains(targetNameLower) || targetNameLower.contains(advName))

        // 1. Google Fast Pair (Service Data 0xFE2C)
        val fpData = record.getServiceData(FAST_PAIR_UUID)
        if (fpData != null && fpData.size >= 5) {
            val fpReading = parseFastPairServiceData(fpData)
            if (fpReading != null && (macMatches || nameMatches || result.rssi >= -62)) {
                return fpReading
            }
        }

        // 2. Xiaomi / Redmi Buds Manufacturer Data (0x038F)
        val xiaomiData = record.getManufacturerSpecificData(XIAOMI_MANUFACTURER_ID)
        if (xiaomiData != null && xiaomiData.size >= 8) {
            val isXiaomiTarget = targetNameLower.contains("redmi") || targetNameLower.contains("xiaomi") ||
                targetNameLower.contains("buds") || macMatches || nameMatches
            if (isXiaomiTarget && (macMatches || nameMatches || result.rssi >= -62)) {
                val xmReading = parseXiaomiManufacturerData(xiaomiData)
                if (xmReading != null) return xmReading
            }
        }

        return null
    }

    /**
     * Parses Google Fast Pair BLE Account Key Filter advertisement (0xFE2C) for battery LTVs.
     * Type 0x3 (show UI) or 0x4 (hide UI) with length 3 carries [Left, Right, Case]:
     * bit 7 = charging, bits 0..6 = percentage (0..100, or 127 = unknown).
     */
    private fun parseFastPairServiceData(data: ByteArray): TwsBatteryReading? {
        if (data.size < 5) return null
        // Skip flags byte (version 0: bits 7..4 == 0)
        var idx = 1
        // Walk LTV fields inside the Fast Pair advertisement
        while (idx < data.size) {
            val header = data[idx].toInt() and 0xFF
            val len = (header shr 4) and 0x0F
            val type = header and 0x0F
            idx += 1
            if (idx + len > data.size) break
            // Type 0x3 (show battery) or 0x4 (hide battery), length 3 = [L, R, Case]
            if ((type == 0x03 || type == 0x04) && len == 3) {
                val rawL = data[idx].toInt() and 0xFF
                val rawR = data[idx + 1].toInt() and 0xFF
                val rawC = data[idx + 2].toInt() and 0xFF
                val lPct = (rawL and 0x7F).takeIf { it in 0..100 } ?: -1
                val rPct = (rawR and 0x7F).takeIf { it in 0..100 } ?: -1
                val cPct = (rawC and 0x7F).takeIf { it in 0..100 } ?: -1
                if (lPct in 0..100 || rPct in 0..100) {
                    return TwsBatteryReading(
                        leftBattery = lPct,
                        rightBattery = rPct,
                        caseBattery = cPct,
                        leftCharging = (rawL and 0x80) != 0,
                        rightCharging = (rawR and 0x80) != 0,
                        caseCharging = (rawC and 0x80) != 0,
                        source = BatterySource.FAST_PAIR
                    )
                }
            }
            idx += len
        }
        return null
    }

    /**
     * Parses Xiaomi / Redmi Buds BLE beacon (Company ID 0x038F).
     * Standard Xiaomi Earbuds proximity payload encodes 3 consecutive bytes for [Left, Right, Case]
     * where bit 7 = charging and bits 0..6 = battery percentage (0..100, 0x7F = unknown/in-case).
     */
    private fun parseXiaomiManufacturerData(data: ByteArray): TwsBatteryReading? {
        // Known Redmi/Xiaomi Buds v2 proximity frame (>= 16 bytes): battery triplet typically at offsets 12..14 or 13..15
        val candidateOffsets = listOf(12, 13, 14, 9, 10)
        for (off in candidateOffsets) {
            if (off + 2 >= data.size) continue
            val b0 = data[off].toInt() and 0xFF
            val b1 = data[off + 1].toInt() and 0xFF
            val b2 = data[off + 2].toInt() and 0xFF
            val p0 = b0 and 0x7F
            val p1 = b1 and 0x7F
            val p2 = b2 and 0x7F
            val v0 = p0 in 1..100
            val v1 = p1 in 1..100
            val v2 = p2 in 0..100 || p2 == 0x7F
            // Require at least two plausible bud percentages (usually multiples of 5 or 10 on Redmi Buds)
            if (v0 && v1 && v2 && (p0 % 5 == 0 || p1 % 5 == 0)) {
                return TwsBatteryReading(
                    leftBattery = p0,
                    rightBattery = p1,
                    caseBattery = if (p2 in 0..100) p2 else -1,
                    leftCharging = (b0 and 0x80) != 0,
                    rightCharging = (b1 and 0x80) != 0,
                    caseCharging = (b2 and 0x80) != 0 && p2 in 0..100,
                    source = BatterySource.XIAOMI_BLE
                )
            }
        }
        return null
    }
}
