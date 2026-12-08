package com.sennheiser.hyperisland.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.sennheiser.hyperisland.model.BatterySource
import java.util.UUID

object BluetoothBatteryReader {

    private const val TAG = "BtBatteryReader"
    private const val GATT_COOLDOWN_MS = 10_000L
    private var lastGattAttemptMs = 0L
    private var lastGattMac = ""
    private val BATTERY_SERVICE_UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
    private val BATTERY_LEVEL_CHAR_UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")

    fun readHfpBatteryLevel(device: BluetoothDevice): Int {
        return try {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val level = method.invoke(device) as? Int ?: -1
            if (level in 0..100) level else -1
        } catch (t: Throwable) {
            Log.w(TAG, "getBatteryLevel reflection unavailable: ${t.message}")
            -1
        }
    }

    @SuppressLint("MissingPermission")
    fun readBatteryWithFallback(
        context: Context,
        device: BluetoothDevice,
        onResult: (level: Int, source: BatterySource) -> Unit
    ) {
        val hfpLevel = readHfpBatteryLevel(device)
        if (hfpLevel in 0..100) {
            onResult(hfpLevel, BatterySource.HFP)
            return
        }
        val mac = device.address.orEmpty()
        val now = System.currentTimeMillis()
        if (mac.isNotBlank() && mac == lastGattMac && (now - lastGattAttemptMs) < GATT_COOLDOWN_MS) {
            onResult(-1, BatterySource.UNKNOWN)
            return
        }
        lastGattMac = mac
        lastGattAttemptMs = now

        var completed = false
        val mainHandler = Handler(Looper.getMainLooper())
        var gattRef: BluetoothGatt? = null

        val timeoutRunnable = Runnable {
            if (!completed) {
                completed = true
                runCatching { gattRef?.disconnect() }
                runCatching { gattRef?.close() }
                onResult(-1, BatterySource.UNKNOWN)
            }
        }
        mainHandler.postDelayed(timeoutRunnable, 6000L)

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                    gatt.discoverServices()
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    if (!completed) {
                        completed = true
                        mainHandler.removeCallbacks(timeoutRunnable)
                        gatt.close()
                        onResult(-1, BatterySource.UNKNOWN)
                    }
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                val service = gatt.getService(BATTERY_SERVICE_UUID)
                val char = service?.getCharacteristic(BATTERY_LEVEL_CHAR_UUID)
                if (status == BluetoothGatt.GATT_SUCCESS && char != null) {
                    gatt.readCharacteristic(char)
                } else if (!completed) {
                    completed = true
                    mainHandler.removeCallbacks(timeoutRunnable)
                    gatt.close()
                    onResult(-1, BatterySource.UNKNOWN)
                }
            }

            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
                status: Int
            ) {
                if (!completed) {
                    completed = true
                    mainHandler.removeCallbacks(timeoutRunnable)
                    val level = if (status == BluetoothGatt.GATT_SUCCESS && value.isNotEmpty()) {
                        value[0].toInt() and 0xFF
                    } else {
                        -1
                    }
                    gatt.close()
                    onResult(
                        if (level in 0..100) level else -1,
                        if (level in 0..100) BatterySource.BLE_GATT else BatterySource.UNKNOWN
                    )
                }
            }

            @Deprecated("Deprecated in Android 13")
            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && !completed) {
                    completed = true
                    mainHandler.removeCallbacks(timeoutRunnable)
                    @Suppress("DEPRECATION")
                    val raw = characteristic.value
                    val level = if (status == BluetoothGatt.GATT_SUCCESS && raw != null && raw.isNotEmpty()) {
                        raw[0].toInt() and 0xFF
                    } else {
                        -1
                    }
                    gatt.close()
                    onResult(
                        if (level in 0..100) level else -1,
                        if (level in 0..100) BatterySource.BLE_GATT else BatterySource.UNKNOWN
                    )
                }
            }
        }

        try {
            gattRef = device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
        } catch (t: Throwable) {
            Log.w(TAG, "BLE GATT read failed: ${t.message}")
            mainHandler.removeCallbacks(timeoutRunnable)
            if (!completed) {
                completed = true
                onResult(-1, BatterySource.UNKNOWN)
            }
        }
    }
}
