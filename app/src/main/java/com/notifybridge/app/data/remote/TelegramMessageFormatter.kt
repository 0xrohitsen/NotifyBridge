package com.notifybridge.app.data.remote

import com.notifybridge.app.model.AppRule
import com.notifybridge.app.model.AppSettings
import com.notifybridge.app.model.NotificationRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TelegramMessageFormatter {

    private const val MAX_TELEGRAM_LENGTH = 4096

    fun formatNotification(
        record: NotificationRecord,
        settings: AppSettings,
        appRule: AppRule?
    ): String {
        val showPreview = appRule?.includePreviewOverride ?: settings.includeMessagePreview
        val dateStr = SimpleDateFormat("dd MMMM yyyy", Locale.ENGLISH).format(Date(record.receivedAt))
        val timeStr = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date(record.receivedAt))

        val lines = buildList {
            add("🔔 New notification")
            add("📱 App: ${record.appName}")
            if (showPreview) {
                val safeTitle = record.title.ifBlank { "(No title)" }
                val safeMessage = record.message.ifBlank { "(No message content)" }
                add("👤 Title: $safeTitle")
                add("💬 Message: $safeMessage")
            } else {
                add("👤 Title: [Hidden by privacy settings]")
                add("💬 Message: [Preview disabled]")
            }
            add("📅 Date: $dateStr")
            add("🕒 Time: $timeStr")
            if (settings.includeDeviceName && settings.deviceName.isNotBlank()) {
                add("📲 Device: ${settings.deviceName}")
            }
        }

        val fullText = lines.joinToString("\n")
        return if (fullText.length <= MAX_TELEGRAM_LENGTH) {
            fullText
        } else {
            fullText.take(MAX_TELEGRAM_LENGTH - 3) + "..."
        }
    }

    fun formatTestMessage(deviceName: String): String {
        val now = System.currentTimeMillis()
        val dateStr = SimpleDateFormat("dd MMMM yyyy", Locale.ENGLISH).format(Date(now))
        val timeStr = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date(now))
        return buildString {
            appendLine("🔔 NotifyBridge Test Notification")
            appendLine("📱 App: NotifyBridge")
            appendLine("👤 Title: Telegram Bridge Connected")
            appendLine("💬 Message: Your private Telegram notification forwarder is configured and ready.")
            appendLine("📅 Date: $dateStr")
            appendLine("🕒 Time: $timeStr")
            if (deviceName.isNotBlank()) {
                append("📲 Device: $deviceName")
            }
        }.trimEnd()
    }
}
