package com.notifybridge.app.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.notifybridge.app.data.local.SettingsStore
import com.notifybridge.app.data.repository.AppRuleRepository
import com.notifybridge.app.data.repository.NotificationRepository
import com.notifybridge.app.data.repository.TelegramRepository
import com.notifybridge.app.di.AppContainer
import com.notifybridge.app.model.AppSettings
import com.notifybridge.app.model.DashboardMetrics
import com.notifybridge.app.model.NotificationRecord
import com.notifybridge.app.model.TelegramConfig
import com.notifybridge.app.utils.PermissionUtils
import com.notifybridge.app.worker.TelegramSyncManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val metrics: DashboardMetrics = DashboardMetrics(),
    val recentNotifications: List<NotificationRecord> = emptyList(),
    val telegramConfig: TelegramConfig = TelegramConfig(),
    val settings: AppSettings = AppSettings(),
    val enabledAppsCount: Int = 0,
    val isListenerEnabled: Boolean = false,
    val isBatteryUnrestricted: Boolean = false,
    val isNetworkOnline: Boolean = true
)

class DashboardViewModel(
    private val notificationRepository: NotificationRepository,
    private val telegramRepository: TelegramRepository,
    private val appRuleRepository: AppRuleRepository,
    private val settingsStore: SettingsStore,
    private val syncManager: TelegramSyncManager
) : ViewModel() {

    private val systemStatusFlow = MutableStateFlow(SystemStatusSnapshot())

    val uiState: StateFlow<DashboardUiState> = combine(
        notificationRepository.observeMetrics(),
        notificationRepository.observeRecent(limit = 6),
        telegramRepository.configFlow,
        settingsStore.settingsFlow,
        appRuleRepository.observeEnabledCount(),
        systemStatusFlow
    ) { values ->
        val metrics = values[0] as DashboardMetrics
        @Suppress("UNCHECKED_CAST")
        val recent = values[1] as List<NotificationRecord>
        val telegram = values[2] as TelegramConfig
        val settings = values[3] as AppSettings
        val enabledApps = values[4] as Int
        val sys = values[5] as SystemStatusSnapshot

        DashboardUiState(
            metrics = metrics,
            recentNotifications = recent,
            telegramConfig = telegram,
            settings = settings,
            enabledAppsCount = enabledApps,
            isListenerEnabled = sys.listenerEnabled,
            isBatteryUnrestricted = sys.batteryUnrestricted,
            isNetworkOnline = sys.networkOnline
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    fun refreshSystemStatus(context: Context) {
        systemStatusFlow.value = SystemStatusSnapshot(
            listenerEnabled = PermissionUtils.isNotificationListenerEnabled(context),
            batteryUnrestricted = PermissionUtils.isIgnoringBatteryOptimizations(context),
            networkOnline = syncManager.isNetworkAvailable()
        )
    }

    fun toggleMasterForwarding(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.update { it.copy(masterForwardingEnabled = enabled) }
            if (enabled && notificationRepository.getPendingCount() > 0) {
                syncManager.enqueueSync(requireNetwork = true, replaceExisting = true)
            }
        }
    }

    fun syncPendingNow() {
        syncManager.enqueueSync(requireNetwork = true, replaceExisting = true)
    }

    private data class SystemStatusSnapshot(
        val listenerEnabled: Boolean = false,
        val batteryUnrestricted: Boolean = false,
        val networkOnline: Boolean = true
    )

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(
                notificationRepository = container.notificationRepository,
                telegramRepository = container.telegramRepository,
                appRuleRepository = container.appRuleRepository,
                settingsStore = container.settingsStore,
                syncManager = container.syncManager
            ) as T
        }
    }
}
