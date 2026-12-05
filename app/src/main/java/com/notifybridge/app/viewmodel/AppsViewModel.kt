package com.notifybridge.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.notifybridge.app.data.local.SettingsStore
import com.notifybridge.app.data.repository.AppRuleRepository
import com.notifybridge.app.di.AppContainer
import com.notifybridge.app.model.AppRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PendingConsentAction {
    data class ToggleSingle(val packageName: String, val enabled: Boolean) : PendingConsentAction
    data class ToggleAll(val enabled: Boolean) : PendingConsentAction
}

data class AppsUiState(
    val apps: List<AppRule> = emptyList(),
    val enabledCount: Int = 0,
    val totalVisibleCount: Int = 0,
    val allEnabled: Boolean = false,
    val searchQuery: String = "",
    val showSystemApps: Boolean = false,
    val isRefreshing: Boolean = false,
    val pendingConsentAction: PendingConsentAction? = null,
    val editingRule: AppRule? = null
)

class AppsViewModel(
    private val appRuleRepository: AppRuleRepository,
    private val settingsStore: SettingsStore
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val showSystemApps = MutableStateFlow(false)
    private val isRefreshing = MutableStateFlow(false)
    private val pendingConsentAction = MutableStateFlow<PendingConsentAction?>(null)
    private val editingRule = MutableStateFlow<AppRule?>(null)

    private val filterControls = combine(
        searchQuery,
        showSystemApps,
        isRefreshing,
        pendingConsentAction,
        editingRule
    ) { query, sys, refreshing, consent, editing ->
        FilterControls(query, sys, refreshing, consent, editing)
    }

    val uiState: StateFlow<AppsUiState> = combine(
        appRuleRepository.observeAll(),
        appRuleRepository.observeEnabledCount(),
        settingsStore.settingsFlow,
        filterControls
    ) { allApps, enabledCount, _, controls ->
        val filtered = allApps.filter { rule ->
            val matchesSystem = controls.showSystemApps || !rule.isSystemApp || rule.isEnabled
            val matchesQuery = controls.searchQuery.isBlank() ||
                rule.appName.contains(controls.searchQuery, ignoreCase = true) ||
                rule.packageName.contains(controls.searchQuery, ignoreCase = true)
            matchesSystem && matchesQuery
        }
        val visibleApps = allApps.filter { controls.showSystemApps || !it.isSystemApp || it.isEnabled }
        val allVisibleEnabled = visibleApps.isNotEmpty() && visibleApps.all { it.isEnabled }

        AppsUiState(
            apps = filtered,
            enabledCount = enabledCount,
            totalVisibleCount = visibleApps.size,
            allEnabled = allVisibleEnabled,
            searchQuery = controls.searchQuery,
            showSystemApps = controls.showSystemApps,
            isRefreshing = controls.isRefreshing,
            pendingConsentAction = controls.pendingConsentAction,
            editingRule = controls.editingRule
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppsUiState()
    )

    init {
        refreshInstalledApps()
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onShowSystemAppsChanged(show: Boolean) {
        showSystemApps.value = show
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            isRefreshing.value = true
            try {
                appRuleRepository.syncInstalledApps()
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun requestToggleApp(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !settingsStore.getCurrentSettings().consentAcknowledged) {
                pendingConsentAction.value = PendingConsentAction.ToggleSingle(packageName, true)
            } else {
                appRuleRepository.setEnabled(packageName, enabled)
            }
        }
    }

    fun requestToggleAll(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !settingsStore.getCurrentSettings().consentAcknowledged) {
                pendingConsentAction.value = PendingConsentAction.ToggleAll(true)
            } else {
                appRuleRepository.setAllEnabled(enabled)
            }
        }
    }

    fun confirmConsent() {
        val action = pendingConsentAction.value ?: return
        pendingConsentAction.value = null
        viewModelScope.launch {
            settingsStore.update { it.copy(consentAcknowledged = true) }
            when (action) {
                is PendingConsentAction.ToggleSingle -> {
                    appRuleRepository.setEnabled(action.packageName, action.enabled)
                }
                is PendingConsentAction.ToggleAll -> {
                    appRuleRepository.setAllEnabled(action.enabled)
                }
            }
        }
    }

    fun dismissConsent() {
        pendingConsentAction.value = null
    }

    fun openRuleEditor(rule: AppRule) {
        editingRule.value = rule
    }

    fun closeRuleEditor() {
        editingRule.value = null
    }

    fun saveRule(updated: AppRule) {
        editingRule.value = null
        viewModelScope.launch {
            appRuleRepository.updateRule(updated)
        }
    }

    private data class FilterControls(
        val searchQuery: String,
        val showSystemApps: Boolean,
        val isRefreshing: Boolean,
        val pendingConsentAction: PendingConsentAction?,
        val editingRule: AppRule?
    )

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppsViewModel(
                appRuleRepository = container.appRuleRepository,
                settingsStore = container.settingsStore
            ) as T
        }
    }
}
