package com.notifybridge.app.data.repository

import com.notifybridge.app.data.remote.SendMessageRequest
import com.notifybridge.app.data.remote.TelegramApiService
import com.notifybridge.app.data.remote.TelegramMessageFormatter
import com.notifybridge.app.data.remote.TelegramResponse
import com.notifybridge.app.model.AppRule
import com.notifybridge.app.model.AppSettings
import com.notifybridge.app.model.NotificationRecord
import com.notifybridge.app.model.TelegramConfig
import com.notifybridge.app.security.CredentialStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.IOException
import retrofit2.Response

sealed interface TelegramValidationResult {
    data class Success(val config: TelegramConfig) : TelegramValidationResult
    data class Failure(val errorMessage: String) : TelegramValidationResult
}

sealed interface SendOutcome {
    data object Success : SendOutcome
    data class RateLimited(val retryAfterSeconds: Int) : SendOutcome
    data class TransientFailure(val reason: String) : SendOutcome
    data class PermanentFailure(val reason: String) : SendOutcome
}

class TelegramRepository(
    private val api: TelegramApiService,
    private val credentialStore: CredentialStore,
    private val moshi: Moshi
) {
    val configFlow = credentialStore.configFlow

    fun getConfig(): TelegramConfig = credentialStore.getConfig()

    suspend fun validateAndSave(
        rawBotToken: String,
        rawChatId: String,
        rawTopicId: String
    ): TelegramValidationResult {
        val token = rawBotToken.trim()
        val chatId = rawChatId.trim()
        val topicId = rawTopicId.trim()

        if (!BOT_TOKEN_REGEX.matches(token)) {
            val msg = "Invalid bot token format. Expected format: 123456789:ABCdef..."
            saveErrorStateIfUnverified(token, chatId, topicId, msg)
            return TelegramValidationResult.Failure(msg)
        }
        if (!CHAT_ID_REGEX.matches(chatId)) {
            val msg = "Enter a valid Telegram group/supergroup chat ID (e.g. -1001234567890)."
            saveErrorStateIfUnverified(token, chatId, topicId, msg)
            return TelegramValidationResult.Failure(msg)
        }
        val parsedTopicId = topicId.toIntOrNull()
        if (topicId.isNotEmpty() && (parsedTopicId == null || parsedTopicId <= 0)) {
            val msg = "Topic ID must be a positive numeric message_thread_id."
            saveErrorStateIfUnverified(token, chatId, topicId, msg)
            return TelegramValidationResult.Failure(msg)
        }

        return try {
            val meResponse = api.getMe(token)
            val meBody = meResponse.body()
            if (!meResponse.isSuccessful || meBody == null || !meBody.ok || meBody.result == null) {
                val desc = parseErrorDescription(meResponse) ?: "Bot token rejected by Telegram (${meResponse.code()})"
                saveErrorStateIfUnverified(token, chatId, topicId, desc)
                return TelegramValidationResult.Failure(desc)
            }

            val chatResponse = api.getChat(token, chatId)
            val chatBody = chatResponse.body()
            if (!chatResponse.isSuccessful || chatBody == null || !chatBody.ok || chatBody.result == null) {
                val desc = parseErrorDescription(chatResponse)
                    ?: "Group chat not reachable (${chatResponse.code()}). Ensure the bot is added to the group."
                saveErrorStateIfUnverified(token, chatId, topicId, desc)
                return TelegramValidationResult.Failure(desc)
            }

            val botUsername = meBody.result.username?.let { "@$it" } ?: meBody.result.firstName
            val chatTitle = chatBody.result.title
                ?: chatBody.result.username?.let { "@$it" }
                ?: chatBody.result.firstName
                ?: chatId

            val verifiedConfig = TelegramConfig(
                botToken = token,
                groupChatId = chatId,
                topicId = topicId,
                isVerified = true,
                botUsername = botUsername,
                chatTitle = chatTitle,
                lastCheckedAt = System.currentTimeMillis(),
                lastError = null
            )
            credentialStore.saveConfig(verifiedConfig)
            TelegramValidationResult.Success(verifiedConfig)
        } catch (e: IOException) {
            val safeMsg = sanitizeError(e.message, token) ?: "Unable to reach api.telegram.org"
            val msg = "Network unavailable: $safeMsg"
            saveErrorStateIfUnverified(token, chatId, topicId, msg)
            TelegramValidationResult.Failure(msg)
        } catch (e: Exception) {
            val safeMsg = sanitizeError(e.message, token) ?: "Unexpected error"
            val msg = "Verification failed: $safeMsg"
            saveErrorStateIfUnverified(token, chatId, topicId, msg)
            TelegramValidationResult.Failure(msg)
        }
    }

    suspend fun sendTestNotification(deviceName: String): Result<Unit> {
        val config = credentialStore.getConfig()
        if (config.botToken.isBlank() || config.groupChatId.isBlank()) {
            return Result.failure(IllegalStateException("Configure bot token and group chat ID first."))
        }
        val text = TelegramMessageFormatter.formatTestMessage(deviceName)
        return when (val outcome = postMessage(config, text)) {
            is SendOutcome.Success -> Result.success(Unit)
            is SendOutcome.RateLimited -> Result.failure(
                IllegalStateException("Telegram rate limit active. Retry after ${outcome.retryAfterSeconds}s.")
            )
            is SendOutcome.TransientFailure -> Result.failure(IllegalStateException(outcome.reason))
            is SendOutcome.PermanentFailure -> Result.failure(IllegalStateException(outcome.reason))
        }
    }

    suspend fun sendNotification(
        record: NotificationRecord,
        settings: AppSettings,
        appRule: AppRule?
    ): SendOutcome {
        val config = credentialStore.getConfig()
        if (config.botToken.isBlank() || config.groupChatId.isBlank()) {
            return SendOutcome.PermanentFailure("Telegram bot is not configured")
        }
        val text = TelegramMessageFormatter.formatNotification(record, settings, appRule)
        return postMessage(config, text)
    }

    private suspend fun postMessage(config: TelegramConfig, text: String): SendOutcome {
        return try {
            val threadId = config.topicId.toIntOrNull()
            val response = api.sendMessage(
                token = config.botToken,
                request = SendMessageRequest(
                    chatId = config.groupChatId,
                    text = text,
                    messageThreadId = threadId,
                    disableWebPagePreview = true
                )
            )
            val body = response.body()
            if (response.isSuccessful && body != null && body.ok) {
                SendOutcome.Success
            } else {
                val parsedError = parseErrorBody(response)
                val code = response.code()
                val description = parsedError?.description ?: "Telegram API error ($code)"
                when {
                    code == 429 -> {
                        val retryAfter = parsedError?.parameters?.retryAfter ?: 15
                        SendOutcome.RateLimited(retryAfter)
                    }
                    code == 408 || code >= 500 -> SendOutcome.TransientFailure(description)
                    code in 400..499 -> SendOutcome.PermanentFailure(description)
                    else -> SendOutcome.TransientFailure(description)
                }
            }
        } catch (e: IOException) {
            val safeMsg = sanitizeError(e.message, config.botToken) ?: "Connection failed"
            SendOutcome.TransientFailure("Network error: $safeMsg")
        } catch (e: Exception) {
            val safeMsg = sanitizeError(e.message, config.botToken) ?: "Unexpected failure"
            SendOutcome.TransientFailure("Error: $safeMsg")
        }
    }

    private fun saveErrorStateIfUnverified(token: String, chatId: String, topicId: String, error: String) {
        val existing = credentialStore.getConfig()
        if (existing.isVerified) {
            credentialStore.saveConfig(existing.copy(lastCheckedAt = System.currentTimeMillis(), lastError = error))
            return
        }
        credentialStore.saveConfig(
            TelegramConfig(
                botToken = token,
                groupChatId = chatId,
                topicId = topicId,
                isVerified = false,
                botUsername = "",
                chatTitle = "",
                lastCheckedAt = System.currentTimeMillis(),
                lastError = error
            )
        )
    }

    private fun sanitizeError(message: String?, token: String): String? {
        if (message.isNullOrBlank()) return null
        return if (token.isNotBlank()) message.replace(token, "[REDACTED]") else message
    }

    private fun <T> parseErrorDescription(response: Response<TelegramResponse<T>>): String? {
        return parseErrorBody(response)?.description
    }

    private fun <T> parseErrorBody(response: Response<TelegramResponse<T>>): TelegramResponse<Any>? {
        val raw = response.errorBody()?.string() ?: return null
        return runCatching {
            val type = Types.newParameterizedType(TelegramResponse::class.java, Any::class.java)
            val adapter = moshi.adapter<TelegramResponse<Any>>(type)
            adapter.fromJson(raw)
        }.getOrNull()
    }

    companion object {
        private val BOT_TOKEN_REGEX = Regex("""^\d{6,12}:[A-Za-z0-9_-]{20,}$""")
        private val CHAT_ID_REGEX = Regex("""^(?:-\d{5,}|@[A-Za-z0-9_]{5,}|\d{5,})$""")
    }
}
