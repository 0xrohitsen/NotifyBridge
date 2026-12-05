package com.notifybridge.app.security

import android.content.Context
import android.content.SharedPreferences
import com.notifybridge.app.model.TelegramConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CredentialStore(
    context: Context,
    private val cryptoManager: CryptoManager
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _configFlow = MutableStateFlow(loadConfig())
    val configFlow: StateFlow<TelegramConfig> = _configFlow.asStateFlow()

    fun getConfig(): TelegramConfig = _configFlow.value

    fun saveConfig(config: TelegramConfig) {
        prefs.edit()
            .putString(KEY_BOT_TOKEN, cryptoManager.encrypt(config.botToken.trim()))
            .putString(KEY_CHAT_ID, cryptoManager.encrypt(config.groupChatId.trim()))
            .putString(KEY_TOPIC_ID, cryptoManager.encrypt(config.topicId.trim()))
            .putBoolean(KEY_IS_VERIFIED, config.isVerified)
            .putString(KEY_BOT_USERNAME, cryptoManager.encrypt(config.botUsername.trim()))
            .putString(KEY_CHAT_TITLE, cryptoManager.encrypt(config.chatTitle.trim()))
            .apply {
                if (config.lastCheckedAt != null) {
                    putLong(KEY_LAST_CHECKED_AT, config.lastCheckedAt)
                } else {
                    remove(KEY_LAST_CHECKED_AT)
                }
                if (config.lastError != null) {
                    putString(KEY_LAST_ERROR, config.lastError)
                } else {
                    remove(KEY_LAST_ERROR)
                }
            }
            .apply()
        _configFlow.value = config
    }

    fun clear() {
        prefs.edit().clear().apply()
        _configFlow.value = TelegramConfig()
    }

    private fun loadConfig(): TelegramConfig {
        val lastChecked = if (prefs.contains(KEY_LAST_CHECKED_AT)) {
            prefs.getLong(KEY_LAST_CHECKED_AT, 0L)
        } else {
            null
        }
        return TelegramConfig(
            botToken = cryptoManager.decrypt(prefs.getString(KEY_BOT_TOKEN, "").orEmpty()),
            groupChatId = cryptoManager.decrypt(prefs.getString(KEY_CHAT_ID, "").orEmpty()),
            topicId = cryptoManager.decrypt(prefs.getString(KEY_TOPIC_ID, "").orEmpty()),
            isVerified = prefs.getBoolean(KEY_IS_VERIFIED, false),
            botUsername = cryptoManager.decrypt(prefs.getString(KEY_BOT_USERNAME, "").orEmpty()),
            chatTitle = cryptoManager.decrypt(prefs.getString(KEY_CHAT_TITLE, "").orEmpty()),
            lastCheckedAt = lastChecked,
            lastError = prefs.getString(KEY_LAST_ERROR, null)
        )
    }

    companion object {
        private const val PREFS_NAME = "notifybridge_secure_prefs"
        private const val KEY_BOT_TOKEN = "enc_bot_token"
        private const val KEY_CHAT_ID = "enc_chat_id"
        private const val KEY_TOPIC_ID = "enc_topic_id"
        private const val KEY_IS_VERIFIED = "is_verified"
        private const val KEY_BOT_USERNAME = "enc_bot_username"
        private const val KEY_CHAT_TITLE = "enc_chat_title"
        private const val KEY_LAST_CHECKED_AT = "last_checked_at"
        private const val KEY_LAST_ERROR = "last_error"
    }
}
