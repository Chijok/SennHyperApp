package com.sennheiser.hyperisland.qs

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.sennheiser.hyperisland.MainActivity
import com.sennheiser.hyperisland.island.HyperIslandNotifier
import com.sennheiser.hyperisland.model.HeadphoneStateStore
import com.sennheiser.hyperisland.prefs.AppPreferences

/**
 * Launched automatically by Android when the user long-presses the Quick Settings tile
 * (ACTION_QS_TILE_PREFERENCES). Opens the official headphone companion app directly,
 * or falls back to MainActivity for brands without a companion app (e.g. Hoco).
 */
class CompanionLaunchActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = AppPreferences(this)
        val state = HeadphoneStateStore.state.value
        val model = if (state.isConnected && !state.isTestMode) {
            prefs.resolveModel(state.deviceName)
        } else {
            if (prefs.enableTestMode) prefs.resolveModel("ACCENTUM Plus") else prefs.resolveLastConnectedModel()
        }

        if (model.brand.companionPackages.isNotEmpty()) {
            HyperIslandNotifier.openCompanionApp(this, model)
        } else {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(intent)
        }
        finish()
    }
}
