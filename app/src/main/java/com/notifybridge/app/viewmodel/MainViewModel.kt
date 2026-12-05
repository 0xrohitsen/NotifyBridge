package com.notifybridge.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.notifybridge.app.data.local.SettingsStore
import com.notifybridge.app.di.AppContainer
import com.notifybridge.app.model.AppSettings
import com.notifybridge.app.security.PinLockManager
import com.notifybridge.app.security.PinLockState
import com.notifybridge.app.security.PinVerifyResult
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val settingsStore: SettingsStore,
    private val pinLockManager: PinLockManager
) : ViewModel() {

    val settings: StateFlow<AppSettings?> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val pinState: StateFlow<PinLockState> = pinLockManager.stateFlow

    fun verifyPin(pin: String): PinVerifyResult = pinLockManager.verifyPin(pin)

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsStore.update { it.copy(onboardingCompleted = true) }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                settingsStore = container.settingsStore,
                pinLockManager = container.pinLockManager
            ) as T
        }
    }
}
