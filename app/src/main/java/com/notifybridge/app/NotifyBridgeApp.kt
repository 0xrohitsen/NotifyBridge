package com.notifybridge.app

import android.app.Application
import com.notifybridge.app.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotifyBridgeApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.syncManager.schedulePeriodicMaintenance()
        container.syncManager.registerNetworkCallback(
            scope = appScope,
            hasPendingWork = { container.notificationRepository.getPendingCount() > 0 },
            isOfflineSyncEnabled = { container.settingsStore.getCurrentSettings().offlineSyncEnabled }
        )
        appScope.launch {
            container.appRuleRepository.syncInstalledApps()
        }
    }
}
