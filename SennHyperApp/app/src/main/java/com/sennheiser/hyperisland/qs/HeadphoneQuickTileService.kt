package com.sennheiser.hyperisland.qs

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.sennheiser.hyperisland.R
import androidx.core.content.ContextCompat
import com.sennheiser.hyperisland.bluetooth.HeadphoneMonitorService
import com.sennheiser.hyperisland.model.HeadphoneStateStore
import com.sennheiser.hyperisland.prefs.AppPreferences

class HeadphoneQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
            == PackageManager.PERMISSION_GRANTED
        ) {
            HeadphoneMonitorService.syncConnectedState(this)
        }
        updateTileUi()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, QuickControlPanelActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                301,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun updateTileUi() {
        val tile = qsTile ?: return
        val prefs = AppPreferences(this)
        val rawState = HeadphoneStateStore.state.value
        val connected = rawState.isConnected || prefs.enableTestMode
        val model = if (rawState.isConnected && !rawState.isTestMode) {
            prefs.resolveModel(rawState.deviceName)
        } else {
            if (prefs.enableTestMode) prefs.resolveModel("ACCENTUM Plus") else prefs.resolveLastConnectedModel()
        }

        tile.icon = Icon.createWithResource(this, R.drawable.ic_accentum_plus)
        if (connected) {
            tile.state = Tile.STATE_ACTIVE
            tile.label = model.displayName
            val batt = if (rawState.batteryLevel in 0..100) "${rawState.batteryLevel}%" else if (prefs.enableTestMode) "80%" else ""
            val anc = if (model.supportsAnc) rawState.ancDisplayShortLabel else ""
            tile.subtitle = listOf(batt, anc).filter { it.isNotBlank() }.joinToString(" · ")
                .ifBlank { getString(R.string.status_connected) }
        } else {
            tile.state = Tile.STATE_INACTIVE
            tile.label = getString(R.string.qs_tile_label)
            tile.subtitle = getString(R.string.status_disconnected)
        }
        tile.updateTile()
    }

    companion object {
        fun requestUpdate(context: Context) {
            runCatching {
                requestListeningState(
                    context,
                    ComponentName(context, HeadphoneQuickTileService::class.java)
                )
            }
        }
    }
}
