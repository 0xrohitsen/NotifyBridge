package com.notifybridge.app.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.notifybridge.app.data.local.SettingsStore
import com.notifybridge.app.data.repository.AppRuleRepository
import com.notifybridge.app.data.repository.NotificationRepository
import com.notifybridge.app.di.AppContainer
import com.notifybridge.app.model.AppSettings
import com.notifybridge.app.model.ManufacturerGuidance
import com.notifybridge.app.model.ManufacturerGuideProvider
import com.notifybridge.app.model.ThemeMode
import com.notifybridge.app.security.CredentialStore
import com.notifybridge.app.security.PinLockManager
import com.notifybridge.app.security.PinLockState
import com.notifybridge.app.security.PinVerifyResult
import com.notifybridge.app.utils.PermissionUtils
import com.notifybridge.app.worker.TelegramSyncManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val pinState: PinLockState = PinLockState(),
    val isListenerEnabled: Boolean = false,
    val isBatteryUnrestricted: Boolean = false,
    val hasPostNotifications: Boolean = true,
    val detectedGuide: ManufacturerGuidance? = ManufacturerGuideProvider.detectGuideForCurrentDevice(),
    val allGuides: List<ManufacturerGuidance> = ManufacturerGuideProvider.guides,
    val dataClearedToast: Boolean = false
)

class SettingsViewModel(
    private val settingsStore: SettingsStore,
    private val notificationRepository: NotificationRepository,
    private val appRuleRepository: AppRuleRepository,
    private val credentialStore: CredentialStore,
    private val pinLockManager: PinLockManager,
    private val syncManager: TelegramSyncManager
) : ViewModel() {

    private val systemPermissions = MutableStateFlow(SystemPermissionsSnapshot())
    private val dataClearedEvent = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsStore.settingsFlow,
        pinLockManager.stateFlow,
        systemPermissions,
        dataClearedEvent
    ) { settings, pinState, perms, cleared ->
        SettingsUiState(
            settings = settings,
            pinState = pinState,
            isListenerEnabled = perms.listenerEnabled,
            isBatteryUnrestricted = perms.batteryUnrestricted,
            hasPostNotifications = perms.postNotifications,
            dataClearedToast = cleared
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun refreshPermissions(context: Context) {
        systemPermissions.value = SystemPermissionsSnapshot(
            listenerEnabled = PermissionUtils.isNotificationListenerEnabled(context),
            batteryUnrestricted = PermissionUtils.isIgnoringBatteryOptimizations(context),
            postNotifications = PermissionUtils.hasPostNotificationsPermission(context)
        )
    }

    fun updateMasterForwarding(enabled: Boolean) = update { it.copy(masterForwardingEnabled = enabled) }
    fun updateAutoStartOnBoot(enabled: Boolean) = update { it.copy(autoStartOnBoot = enabled) }
    fun updateOfflineSync(enabled: Boolean) = update { it.copy(offlineSyncEnabled = enabled) }
    fun updateDuplicatePrevention(enabled: Boolean) = update { it.copy(duplicatePreventionEnabled = enabled) }
    fun updateDuplicateWindow(seconds: Int) = update { it.copy(duplicateWindowSeconds = seconds) }
    fun updateFilterOtp(enabled: Boolean) = update { it.copy(filterOtpEnabled = enabled) }
    fun updateFilterCredentials(enabled: Boolean) = update { it.copy(filterCredentialsEnabled = enabled) }
    fun updateRespectProtected(enabled: Boolean) = update { it.copy(respectProtectedNotifications = enabled) }
    fun updateBlockedKeywords(keywords: String) = update { it.copy(customBlockedKeywords = keywords) }
    fun updateIncludePreview(enabled: Boolean) = update { it.copy(includeMessagePreview = enabled) }
    fun updateIncludeDeviceName(enabled: Boolean) = update { it.copy(includeDeviceName = enabled) }
    fun updateRetentionDays(days: Int) = update { it.copy(historyRetentionDays = days) }
    fun updateThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }
    fun updateStatusAlerts(enabled: Boolean) = update { it.copy(statusAlertsEnabled = enabled) }

    fun verifyPin(pin: String): PinVerifyResult = pinLockManager.verifyPin(pin)
    fun setPin(pin: String) = pinLockManager.setPin(pin)
    fun disablePin() = pinLockManager.disablePin()
    fun updateLockOnBackground(enabled: Boolean) = pinLockManager.setLockOnBackground(enabled)
    fun lockAppNow() = pinLockManager.lockNow()

    fun deleteAllStoredData() {
        viewModelScope.launch {
            syncManager.cancelAllSyncWork()
            notificationRepository.deleteAll()
            appRuleRepository.resetAll()
            appRuleRepository.syncInstalledApps()
            credentialStore.clear()
            pinLockManager.clearAll()
            settingsStore.clearAll()
            dataClearedEvent.value = true
        }
    }

    fun consumeDataClearedToast() {
        dataClearedEvent.value = false
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsStore.update(transform)
        }
    }

    private data class SystemPermissionsSnapshot(
        val listenerEnabled: Boolean = false,
        val batteryUnrestricted: Boolean = false,
        val postNotifications: Boolean = true
    )

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                settingsStore = container.settingsStore,
                notificationRepository = container.notificationRepository,
                appRuleRepository = container.appRuleRepository,
                credentialStore = container.credentialStore,
                pinLockManager = container.pinLockManager,
                syncManager = container.syncManager
            ) as T
        }
    }
}
