package com.notifybridge.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.notifybridge.app.NotifyBridgeApp
import com.notifybridge.app.service.NotificationListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val app = context.applicationContext as? NotifyBridgeApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = app.container.settingsStore.getCurrentSettings()
                if (settings.autoStartOnBoot && settings.masterForwardingEnabled) {
                    NotificationListener.requestRebindService(context)
                    app.container.syncManager.schedulePeriodicMaintenance()
                    if (settings.offlineSyncEnabled &&
                        app.container.notificationRepository.getPendingCount() > 0
                    ) {
                        app.container.syncManager.enqueueSync(requireNetwork = true)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
