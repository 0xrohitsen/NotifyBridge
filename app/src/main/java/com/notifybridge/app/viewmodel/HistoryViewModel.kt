package com.notifybridge.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.notifybridge.app.data.repository.NotificationRepository
import com.notifybridge.app.di.AppContainer
import com.notifybridge.app.model.DeliveryStatus
import com.notifybridge.app.model.NotificationRecord
import com.notifybridge.app.worker.TelegramSyncManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DateFilter(val label: String) {
    ALL("All time"),
    TODAY("Today"),
    LAST_7_DAYS("Last 7 days"),
    LAST_30_DAYS("Last 30 days")
}

data class HistoryUiState(
    val records: List<NotificationRecord> = emptyList(),
    val totalRecordCount: Int = 0,
    val failedCount: Int = 0,
    val searchQuery: String = "",
    val selectedStatus: DeliveryStatus? = null,
    val selectedDateFilter: DateFilter = DateFilter.ALL
)

class HistoryViewModel(
    private val notificationRepository: NotificationRepository,
    private val syncManager: TelegramSyncManager
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedStatus = MutableStateFlow<DeliveryStatus?>(null)
    private val selectedDateFilter = MutableStateFlow(DateFilter.ALL)

    val uiState: StateFlow<HistoryUiState> = combine(
        notificationRepository.observeAll(),
        searchQuery,
        selectedStatus,
        selectedDateFilter
    ) { allRecords, query, status, dateFilter ->
        val now = System.currentTimeMillis()
        val cutoff = when (dateFilter) {
            DateFilter.ALL -> 0L
            DateFilter.TODAY -> now - 24L * 60L * 60L * 1000L
            DateFilter.LAST_7_DAYS -> now - 7L * 24L * 60L * 60L * 1000L
            DateFilter.LAST_30_DAYS -> now - 30L * 24L * 60L * 60L * 1000L
        }

        val filtered = allRecords.filter { rec ->
            val matchesStatus = status == null || rec.status == status
            val matchesDate = rec.receivedAt >= cutoff
            val matchesQuery = query.isBlank() ||
                rec.appName.contains(query, ignoreCase = true) ||
                rec.title.contains(query, ignoreCase = true) ||
                rec.message.contains(query, ignoreCase = true)
            matchesStatus && matchesDate && matchesQuery
        }

        HistoryUiState(
            records = filtered,
            totalRecordCount = allRecords.size,
            failedCount = allRecords.count { it.status == DeliveryStatus.FAILED },
            searchQuery = query,
            selectedStatus = status,
            selectedDateFilter = dateFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState()
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onStatusFilterSelected(status: DeliveryStatus?) {
        selectedStatus.value = status
    }

    fun onDateFilterSelected(filter: DateFilter) {
        selectedDateFilter.value = filter
    }

    fun retryRecord(id: Long) {
        viewModelScope.launch {
            notificationRepository.requeueById(id)
            syncManager.enqueueSync(requireNetwork = true, replaceExisting = true)
        }
    }

    fun retryAllFailed() {
        viewModelScope.launch {
            notificationRepository.requeueAllFailed()
            syncManager.enqueueSync(requireNetwork = true, replaceExisting = true)
        }
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch {
            notificationRepository.deleteById(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            notificationRepository.deleteAll()
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(
                notificationRepository = container.notificationRepository,
                syncManager = container.syncManager
            ) as T
        }
    }
}
