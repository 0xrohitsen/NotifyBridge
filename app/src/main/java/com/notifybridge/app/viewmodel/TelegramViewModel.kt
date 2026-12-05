package com.notifybridge.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.notifybridge.app.data.local.SettingsStore
import com.notifybridge.app.data.repository.TelegramRepository
import com.notifybridge.app.data.repository.TelegramValidationResult
import com.notifybridge.app.di.AppContainer
import com.notifybridge.app.model.TelegramConfig
import com.notifybridge.app.security.CredentialStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TelegramUiState(
    val botTokenInput: String = "",
    val groupChatIdInput: String = "",
    val topicIdInput: String = "",
    val deviceNameInput: String = "",
    val includeDeviceName: Boolean = true,
    val includeMessagePreview: Boolean = true,
    val savedConfig: TelegramConfig = TelegramConfig(),
    val isValidating: Boolean = false,
    val isSendingTest: Boolean = false,
    val feedbackMessage: String? = null,
    val isFeedbackError: Boolean = false
)

class TelegramViewModel(
    private val telegramRepository: TelegramRepository,
    private val credentialStore: CredentialStore,
    private val settingsStore: SettingsStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(TelegramUiState())
    val uiState: StateFlow<TelegramUiState> = _uiState.asStateFlow()

    private var hasInitializedDeviceName = false

    init {
        val initialConfig = telegramRepository.getConfig()
        _uiState.update {
            it.copy(
                botTokenInput = initialConfig.botToken,
                groupChatIdInput = initialConfig.groupChatId,
                topicIdInput = initialConfig.topicId,
                savedConfig = initialConfig
            )
        }
        viewModelScope.launch {
            telegramRepository.configFlow.collect { config ->
                _uiState.update { state ->
                    val clearedExternally = config.botToken.isEmpty() &&
                        config.groupChatId.isEmpty() &&
                        config.topicId.isEmpty() &&
                        state.savedConfig.botToken.isNotEmpty()
                    if (clearedExternally) {
                        state.copy(
                            botTokenInput = "",
                            groupChatIdInput = "",
                            topicIdInput = "",
                            savedConfig = config
                        )
                    } else {
                        state.copy(savedConfig = config)
                    }
                }
            }
        }
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { settings ->
                _uiState.update { state ->
                    val nextDeviceName = if (!hasInitializedDeviceName) {
                        hasInitializedDeviceName = true
                        settings.deviceName
                    } else {
                        state.deviceNameInput
                    }
                    state.copy(
                        deviceNameInput = nextDeviceName,
                        includeDeviceName = settings.includeDeviceName,
                        includeMessagePreview = settings.includeMessagePreview
                    )
                }
            }
        }
    }

    fun onBotTokenChanged(value: String) {
        _uiState.update { it.copy(botTokenInput = value, feedbackMessage = null) }
    }

    fun onGroupChatIdChanged(value: String) {
        _uiState.update { it.copy(groupChatIdInput = value, feedbackMessage = null) }
    }

    fun onTopicIdChanged(value: String) {
        _uiState.update { it.copy(topicIdInput = value, feedbackMessage = null) }
    }

    fun onDeviceNameChanged(value: String) {
        _uiState.update { it.copy(deviceNameInput = value) }
        viewModelScope.launch {
            settingsStore.update { it.copy(deviceName = value) }
        }
    }

    fun onIncludeDeviceNameChanged(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.update { it.copy(includeDeviceName = enabled) }
        }
    }

    fun onIncludePreviewChanged(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.update { it.copy(includeMessagePreview = enabled) }
        }
    }

    fun validateAndConnect() {
        val current = _uiState.value
        if (current.isValidating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isValidating = true, feedbackMessage = null) }
            when (
                val result = telegramRepository.validateAndSave(
                    rawBotToken = current.botTokenInput,
                    rawChatId = current.groupChatIdInput,
                    rawTopicId = current.topicIdInput
                )
            ) {
                is TelegramValidationResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isValidating = false,
                            savedConfig = result.config,
                            feedbackMessage = "Connected ${result.config.botUsername} to ${result.config.chatTitle}",
                            isFeedbackError = false
                        )
                    }
                }
                is TelegramValidationResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isValidating = false,
                            feedbackMessage = result.errorMessage,
                            isFeedbackError = true
                        )
                    }
                }
            }
        }
    }

    fun sendTestNotification() {
        val current = _uiState.value
        if (current.isSendingTest) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingTest = true, feedbackMessage = null) }
            val result = telegramRepository.sendTestNotification(
                deviceName = if (current.includeDeviceName) current.deviceNameInput else ""
            )
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(
                        isSendingTest = false,
                        feedbackMessage = "Test notification delivered to Telegram!",
                        isFeedbackError = false
                    )
                } else {
                    it.copy(
                        isSendingTest = false,
                        feedbackMessage = result.exceptionOrNull()?.message ?: "Failed to send test message",
                        isFeedbackError = true
                    )
                }
            }
        }
    }

    fun clearCredentials() {
        credentialStore.clear()
        _uiState.update {
            it.copy(
                botTokenInput = "",
                groupChatIdInput = "",
                topicIdInput = "",
                feedbackMessage = "Telegram credentials cleared from encrypted storage.",
                isFeedbackError = false
            )
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TelegramViewModel(
                telegramRepository = container.telegramRepository,
                credentialStore = container.credentialStore,
                settingsStore = container.settingsStore
            ) as T
        }
    }
}
