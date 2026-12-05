package com.notifybridge.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.notifybridge.app.NotifyBridgeApp
import com.notifybridge.app.R
import com.notifybridge.app.data.repository.SendOutcome
import kotlinx.coroutines.delay

class TelegramSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? NotifyBridgeApp ?: return Result.failure()
        val container = app.container

        val settings = container.settingsStore.getCurrentSettings()
        // Always enforce history retention cleanup
        container.notificationRepository.pruneExpired(settings.historyRetentionDays)

        if (!settings.masterForwardingEnabled) {
            return Result.success()
        }

        val config = container.telegramRepository.getConfig()
        if (config.botToken.isBlank() || config.groupChatId.isBlank()) {
            return Result.success()
        }

        var hasTransientOrRateLimit = false
        while (true) {
            val batch = container.notificationRepository.getPendingBatch(limit = 30)
            if (batch.isEmpty()) break

            for (record in batch) {
                // Re-check master switch before every message for immediate stop control
                val latestSettings = container.settingsStore.getCurrentSettings()
                if (!latestSettings.masterForwardingEnabled) {
                    return Result.success()
                }

                container.notificationRepository.markSending(record.id)
                val appRule = container.appRuleRepository.getByPackage(record.packageName)

                when (val outcome = container.telegramRepository.sendNotification(record, latestSettings, appRule)) {
                    is SendOutcome.Success -> {
                        container.notificationRepository.markDelivered(record.id)
                        // Gentle pacing to avoid Telegram flood-control limits
                        delay(350L)
                    }
                    is SendOutcome.RateLimited -> {
                        container.notificationRepository.markAttemptFailed(
                            id = record.id,
                            permanent = false,
                            reason = "Rate limited by Telegram (retry in ${outcome.retryAfterSeconds}s)"
                        )
                        hasTransientOrRateLimit = true
                        delay((outcome.retryAfterSeconds.coerceIn(1, 30)) * 1000L)
                    }
                    is SendOutcome.TransientFailure -> {
                        val tooManyRetries = record.retryCount >= MAX_RETRIES
                        container.notificationRepository.markAttemptFailed(
                            id = record.id,
                            permanent = tooManyRetries,
                            reason = outcome.reason
                        )
                        if (!tooManyRetries) {
                            hasTransientOrRateLimit = true
                            return Result.retry()
                        }
                    }
                    is SendOutcome.PermanentFailure -> {
                        container.notificationRepository.markAttemptFailed(
                            id = record.id,
                            permanent = true,
                            reason = outcome.reason
                        )
                        if (latestSettings.statusAlertsEnabled) {
                            postFailureAlert(outcome.reason)
                        }
                    }
                }
            }
        }

        return if (hasTransientOrRateLimit) Result.retry() else Result.success()
    }

    private fun postFailureAlert(reason: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                STATUS_CHANNEL_ID,
                "Delivery Alerts",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Optional alerts when Telegram forwarding fails"
            }
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, STATUS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("NotifyBridge sync failed")
            .setContentText(reason)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(ALERT_NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val MAX_RETRIES = 10
        private const val STATUS_CHANNEL_ID = "notifybridge_status_alerts"
        private const val ALERT_NOTIFICATION_ID = 4091
    }
}
