package com.notifybridge.app.service

import android.app.Notification
import android.content.ComponentName
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.notifybridge.app.NotifyBridgeApp
import com.notifybridge.app.model.DeliveryStatus
import com.notifybridge.app.security.FilterResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class NotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        val app = applicationContext as? NotifyBridgeApp ?: return
        serviceScope.launch {
            val settings = app.container.settingsStore.getCurrentSettings()
            if (settings.masterForwardingEnabled && settings.offlineSyncEnabled) {
                if (app.container.notificationRepository.getPendingCount() > 0) {
                    app.container.syncManager.enqueueSync(requireNetwork = true)
                }
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val notification = sbn.notification ?: return
        val flags = notification.flags
        // Skip ongoing media/download progress, foreground service persistent bars, and group summaries
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) return
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val bodyText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val message = bigText.ifBlank { bodyText }.ifBlank { subText }

        if (title.isBlank() && message.isBlank()) return

        val isSecretVisibility = notification.visibility == Notification.VISIBILITY_SECRET
        val isAndroid15Sensitive = if (Build.VERSION.SDK_INT >= 35) {
            runCatching {
                val ranking = Ranking()
                currentRanking?.getRanking(sbn.key, ranking) == true &&
                    ranking.isSuspended
            }.getOrDefault(false) || (flags and FLAG_SENSITIVE_CONTENT_COMPAT) != 0
        } else {
            false
        }
        val isProtectedSensitive = isSecretVisibility || isAndroid15Sensitive
        val receivedAt = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()

        val app = applicationContext as? NotifyBridgeApp ?: return
        val container = app.container

        serviceScope.launch {
            val settings = container.settingsStore.getCurrentSettings()
            if (!settings.masterForwardingEnabled) return@launch

            val appRule = container.appRuleRepository.ensureDiscovered(pkg)
            if (!appRule.isEnabled) return@launch

            val dedupHash = container.notificationRepository.computeDedupHash(pkg, title, message)
            if (settings.duplicatePreventionEnabled) {
                val isDup = container.notificationRepository.isDuplicate(
                    dedupHash = dedupHash,
                    receivedAt = receivedAt,
                    windowSeconds = settings.duplicateWindowSeconds
                )
                if (isDup) return@launch
            }

            when (val filterResult = container.privacyFilter.evaluate(
                packageName = pkg,
                title = title,
                message = message,
                isAndroidProtectedSensitive = isProtectedSensitive,
                settings = settings,
                appRule = appRule
            )) {
                is FilterResult.Blocked -> {
                    // Never store plaintext sensitive OTP/credential payloads
                    container.notificationRepository.saveRecord(
                        packageName = pkg,
                        appName = appRule.appName,
                        title = title.take(24).ifBlank { "Protected Notification" },
                        message = "[Redacted by Privacy Filter]",
                        receivedAt = receivedAt,
                        status = DeliveryStatus.FILTERED,
                        filterReason = filterResult.reason,
                        dedupHash = dedupHash
                    )
                }
                is FilterResult.Allowed -> {
                    container.notificationRepository.saveRecord(
                        packageName = pkg,
                        appName = appRule.appName,
                        title = title,
                        message = message,
                        receivedAt = receivedAt,
                        status = DeliveryStatus.PENDING,
                        filterReason = null,
                        dedupHash = dedupHash
                    )
                    container.syncManager.enqueueSync(
                        requireNetwork = settings.offlineSyncEnabled,
                        replaceExisting = false
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private const val FLAG_SENSITIVE_CONTENT_COMPAT = 0x00010000

        fun requestRebindService(context: android.content.Context) {
            runCatching {
                requestRebind(ComponentName(context, NotificationListener::class.java))
            }
        }
    }
}
