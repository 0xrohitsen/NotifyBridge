package com.notifybridge.app.model

enum class DeliveryStatus(val label: String) {
    PENDING("Pending"),
    SENDING("Sending"),
    DELIVERED("Delivered"),
    FAILED("Failed"),
    FILTERED("Filtered")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark")
}

data class NotificationRecord(
    val id: Long = 0L,
    val packageName: String,
    val appName: String,
    val title: String,
    val message: String,
    val receivedAt: Long,
    val forwardedAt: Long? = null,
    val status: DeliveryStatus,
    val filterReason: String? = null,
    val errorReason: String? = null,
    val retryCount: Int = 0,
    val dedupHash: String
)

data class AppRule(
    val packageName: String,
    val appName: String,
    val isEnabled: Boolean = false,
    val includePreviewOverride: Boolean? = null, // null = inherit global setting
    val strictSensitiveFilter: Boolean = true,
    val excludedKeywords: String = "", // comma-separated per-app keywords
    val isSystemApp: Boolean = false,
    val consentGrantedAt: Long? = null
)

data class TelegramConfig(
    val botToken: String = "",
    val groupChatId: String = "",
    val topicId: String = "",
    val isVerified: Boolean = false,
    val botUsername: String = "",
    val chatTitle: String = "",
    val lastCheckedAt: Long? = null,
    val lastError: String? = null
)

data class AppSettings(
    val masterForwardingEnabled: Boolean = true,
    val autoStartOnBoot: Boolean = true,
    val offlineSyncEnabled: Boolean = true,
    val duplicatePreventionEnabled: Boolean = true,
    val duplicateWindowSeconds: Int = 60,
    val filterOtpEnabled: Boolean = true,
    val filterCredentialsEnabled: Boolean = true,
    val respectProtectedNotifications: Boolean = true,
    val customBlockedKeywords: String = "",
    val includeMessagePreview: Boolean = true,
    val includeDeviceName: Boolean = true,
    val deviceName: String = "",
    val historyRetentionDays: Int = 30,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val statusAlertsEnabled: Boolean = false,
    val consentAcknowledged: Boolean = false,
    val onboardingCompleted: Boolean = false
)

data class DashboardMetrics(
    val totalCount: Int = 0,
    val forwardedCount: Int = 0,
    val pendingCount: Int = 0,
    val failedCount: Int = 0,
    val filteredCount: Int = 0
)
