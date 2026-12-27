package com.focusblock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.focusblock.data.BlockStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Restarts the website filter after a reboot if the user had it switched on. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val state = BlockStore.get(context).state.first()
                if (state.siteFilterEnabled && state.restartProtection) {
                    val service = Intent(context, SiteFilterVpnService::class.java)
                        .setAction(SiteFilterVpnService.ACTION_START)
                    ContextCompat.startForegroundService(context, service)
                }
            } catch (_: Exception) {
                // Nothing useful to do at boot; the user can toggle it in the app.
            } finally {
                pending.finish()
            }
        }
    }
}
