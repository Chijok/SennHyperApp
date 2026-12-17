package com.sennheiser.hyperisland.bluetooth

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sennheiser.hyperisland.model.AncMode

class AncActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_ANC_EXPAND_TOGGLE) {
            HeadphoneMonitorService.notifyAncPickerToggle(context)
            return
        }
        val mode = when (intent.action) {
            ACTION_ANC_ON -> AncMode.ANC
            ACTION_ANC_TRANSPARENCY -> AncMode.TRANSPARENCY
            ACTION_ANC_OFF -> AncMode.OFF
            else -> return
        }
        HeadphoneMonitorService.notifyAncModeChanged(context, mode)
    }

    companion object {
        const val ACTION_ANC_ON = "com.sennheiser.hyperisland.ACTION_ANC_ON"
        const val ACTION_ANC_TRANSPARENCY = "com.sennheiser.hyperisland.ACTION_ANC_TRANSPARENCY"
        const val ACTION_ANC_OFF = "com.sennheiser.hyperisland.ACTION_ANC_OFF"
        const val ACTION_ANC_EXPAND_TOGGLE = "com.sennheiser.hyperisland.ACTION_ANC_EXPAND_TOGGLE"
    }
}
