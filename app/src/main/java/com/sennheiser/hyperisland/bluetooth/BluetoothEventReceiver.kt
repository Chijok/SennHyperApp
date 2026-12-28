package com.sennheiser.hyperisland.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothCodecStatus
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sennheiser.hyperisland.prefs.AppPreferences

class BluetoothEventReceiver : BroadcastReceiver() {

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return

        if (action == Intent.ACTION_BOOT_COMPLETED) {
            HeadphoneMonitorService.startService(context)
            return
        }

        if (action == BluetoothAdapter.ACTION_STATE_CHANGED) {
            val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
            if (state == BluetoothAdapter.STATE_OFF || state == BluetoothAdapter.STATE_TURNING_OFF) {
                HeadphoneMonitorService.notifyDisconnected(context)
            }
            return
        }

        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

        if (device == null) return
        val prefs = AppPreferences(context)
        if (!prefs.matchesBluetoothDevice(device)) return

        when (action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                HeadphoneMonitorService.notifyConnected(context, device)
            }

            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                HeadphoneMonitorService.notifyDisconnected(context)
            }

            BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
            BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
                val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
                if (state == BluetoothProfile.STATE_CONNECTED) {
                    HeadphoneMonitorService.notifyConnected(context, device)
                } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                    HeadphoneMonitorService.notifyDisconnected(context)
                }
            }

            ACTION_BATTERY_LEVEL_CHANGED -> {
                val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
                if (level in 0..100) {
                    HeadphoneMonitorService.notifyBatteryChanged(context, device, level)
                }
            }

            BluetoothCodecReader.ACTION_CODEC_CONFIG_CHANGED -> {
                val status = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(BluetoothCodecStatus.EXTRA_CODEC_STATUS, BluetoothCodecStatus::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(BluetoothCodecReader.EXTRA_CODEC_STATUS)
                }
                val codec = BluetoothCodecReader.mapCodecName(status?.codecConfig)
                if (codec.isNotBlank()) {
                    HeadphoneMonitorService.notifyCodecChanged(context, device.address, codec)
                }
            }
        }
    }

    companion object {
        const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
    }
}
