package com.notifybridge.app.data.local

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.notifybridge.app.model.AppSettings
import com.notifybridge.app.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "notifybridge_settings")

class SettingsStore(private val context: Context) {

    private val defaultDeviceName: String
        get() = listOfNotNull(
            Build.MANUFACTURER?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
            Build.MODEL?.takeIf { it.isNotBlank() }
        ).joinToString(" ").ifBlank { "Android Phone" }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        prefs.toAppSettings()
    }

    private fun Preferences.toAppSettings(): AppSettings {
        val themeName = this[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM)

        return AppSettings(
            masterForwardingEnabled = this[KEY_MASTER_ENABLED] ?: true,
            autoStartOnBoot = this[KEY_AUTO_START_BOOT] ?: true,
            offlineSyncEnabled = this[KEY_OFFLINE_SYNC] ?: true,
            duplicatePreventionEnabled = this[KEY_DUP_PREVENTION] ?: true,
            duplicateWindowSeconds = this[KEY_DUP_WINDOW_SEC] ?: 60,
            filterOtpEnabled = this[KEY_FILTER_OTP] ?: true,
            filterCredentialsEnabled = this[KEY_FILTER_CREDENTIALS] ?: true,
            respectProtectedNotifications = this[KEY_RESPECT_PROTECTED] ?: true,
            customBlockedKeywords = this[KEY_BLOCKED_KEYWORDS] ?: "",
            includeMessagePreview = this[KEY_INCLUDE_PREVIEW] ?: true,
            includeDeviceName = this[KEY_INCLUDE_DEVICE] ?: true,
            deviceName = this[KEY_DEVICE_NAME]?.takeIf { it.isNotBlank() } ?: defaultDeviceName,
            historyRetentionDays = this[KEY_RETENTION_DAYS] ?: 30,
            themeMode = theme,
            statusAlertsEnabled = this[KEY_STATUS_ALERTS] ?: false,
            consentAcknowledged = this[KEY_CONSENT_ACK] ?: false,
            onboardingCompleted = this[KEY_ONBOARDING_COMPLETED] ?: false
        )
    }

    suspend fun getCurrentSettings(): AppSettings = settingsFlow.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { prefs ->
            val updated = transform(prefs.toAppSettings())
            prefs[KEY_MASTER_ENABLED] = updated.masterForwardingEnabled
            prefs[KEY_AUTO_START_BOOT] = updated.autoStartOnBoot
            prefs[KEY_OFFLINE_SYNC] = updated.offlineSyncEnabled
            prefs[KEY_DUP_PREVENTION] = updated.duplicatePreventionEnabled
            prefs[KEY_DUP_WINDOW_SEC] = updated.duplicateWindowSeconds
            prefs[KEY_FILTER_OTP] = updated.filterOtpEnabled
            prefs[KEY_FILTER_CREDENTIALS] = updated.filterCredentialsEnabled
            prefs[KEY_RESPECT_PROTECTED] = updated.respectProtectedNotifications
            prefs[KEY_BLOCKED_KEYWORDS] = updated.customBlockedKeywords
            prefs[KEY_INCLUDE_PREVIEW] = updated.includeMessagePreview
            prefs[KEY_INCLUDE_DEVICE] = updated.includeDeviceName
            prefs[KEY_DEVICE_NAME] = updated.deviceName
            prefs[KEY_RETENTION_DAYS] = updated.historyRetentionDays
            prefs[KEY_THEME_MODE] = updated.themeMode.name
            prefs[KEY_STATUS_ALERTS] = updated.statusAlertsEnabled
            prefs[KEY_CONSENT_ACK] = updated.consentAcknowledged
            prefs[KEY_ONBOARDING_COMPLETED] = updated.onboardingCompleted
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }

    companion object {
        private val KEY_MASTER_ENABLED = booleanPreferencesKey("master_forwarding_enabled")
        private val KEY_AUTO_START_BOOT = booleanPreferencesKey("auto_start_on_boot")
        private val KEY_OFFLINE_SYNC = booleanPreferencesKey("offline_sync_enabled")
        private val KEY_DUP_PREVENTION = booleanPreferencesKey("duplicate_prevention_enabled")
        private val KEY_DUP_WINDOW_SEC = intPreferencesKey("duplicate_window_seconds")
        private val KEY_FILTER_OTP = booleanPreferencesKey("filter_otp_enabled")
        private val KEY_FILTER_CREDENTIALS = booleanPreferencesKey("filter_credentials_enabled")
        private val KEY_RESPECT_PROTECTED = booleanPreferencesKey("respect_protected_notifications")
        private val KEY_BLOCKED_KEYWORDS = stringPreferencesKey("custom_blocked_keywords")
        private val KEY_INCLUDE_PREVIEW = booleanPreferencesKey("include_message_preview")
        private val KEY_INCLUDE_DEVICE = booleanPreferencesKey("include_device_name")
        private val KEY_DEVICE_NAME = stringPreferencesKey("device_name")
        private val KEY_RETENTION_DAYS = intPreferencesKey("history_retention_days")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_STATUS_ALERTS = booleanPreferencesKey("status_alerts_enabled")
        private val KEY_CONSENT_ACK = booleanPreferencesKey("consent_acknowledged")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }
}
