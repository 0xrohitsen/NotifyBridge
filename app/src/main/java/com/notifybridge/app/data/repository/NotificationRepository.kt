package com.notifybridge.app.data.repository

import com.notifybridge.app.data.local.NotificationDao
import com.notifybridge.app.data.local.NotificationEntity
import com.notifybridge.app.model.DashboardMetrics
import com.notifybridge.app.model.DeliveryStatus
import com.notifybridge.app.model.NotificationRecord
import com.notifybridge.app.security.CryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class NotificationRepository(
    private val dao: NotificationDao,
    private val cryptoManager: CryptoManager
) {
    fun observeAll(): Flow<List<NotificationRecord>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeRecent(limit: Int = 8): Flow<List<NotificationRecord>> =
        dao.observeRecent(limit).map { list -> list.map { it.toDomain() } }

    fun observeMetrics(): Flow<DashboardMetrics> = combine(
        dao.observeTotalCount(),
        dao.observeCountByStatus(DeliveryStatus.DELIVERED.name),
        dao.observeCountByStatus(DeliveryStatus.PENDING.name),
        dao.observeCountByStatus(DeliveryStatus.SENDING.name),
        dao.observeCountByStatus(DeliveryStatus.FAILED.name),
        dao.observeCountByStatus(DeliveryStatus.FILTERED.name)
    ) { values ->
        DashboardMetrics(
            totalCount = values[0],
            forwardedCount = values[1],
            pendingCount = values[2] + values[3],
            failedCount = values[4],
            filteredCount = values[5]
        )
    }

    fun computeDedupHash(packageName: String, title: String, message: String): String {
        val normalized = "${packageName.trim()}|${title.trim()}|${message.trim()}"
        return cryptoManager.sha256(normalized)
    }

    suspend fun isDuplicate(dedupHash: String, receivedAt: Long, windowSeconds: Int): Boolean {
        val since = receivedAt - (windowSeconds * 1000L)
        return dao.countRecentByHash(dedupHash, since) > 0
    }

    suspend fun saveRecord(
        packageName: String,
        appName: String,
        title: String,
        message: String,
        receivedAt: Long,
        status: DeliveryStatus,
        filterReason: String? = null,
        dedupHash: String
    ): Long {
        val total = dao.getTotalCount()
        if (total >= MAX_OFFLINE_RECORDS) {
            dao.deleteOldest((total - MAX_OFFLINE_RECORDS) + 1)
        }
        val entity = NotificationEntity(
            packageName = packageName,
            appName = appName,
            encryptedTitle = cryptoManager.encrypt(title),
            encryptedMessage = cryptoManager.encrypt(message),
            receivedAt = receivedAt,
            status = status.name,
            filterReason = filterReason,
            dedupHash = dedupHash
        )
        return dao.insert(entity)
    }

    suspend fun getPendingBatch(limit: Int = 50): List<NotificationRecord> {
        dao.resetStuckSending()
        return dao.getPendingBatch(limit).map { it.toDomain() }
    }

    suspend fun getPendingCount(): Int = dao.getPendingCount()

    suspend fun markSending(id: Long) {
        dao.updateStatus(id, DeliveryStatus.SENDING.name, null)
    }

    suspend fun markDelivered(id: Long, forwardedAt: Long = System.currentTimeMillis()) {
        dao.markDelivered(id, forwardedAt)
    }

    suspend fun markAttemptFailed(id: Long, permanent: Boolean, reason: String) {
        val nextStatus = if (permanent) DeliveryStatus.FAILED.name else DeliveryStatus.PENDING.name
        dao.markAttemptFailed(id, nextStatus, reason)
    }

    suspend fun requeueById(id: Long) {
        dao.requeueById(id)
    }

    suspend fun requeueAllFailed() {
        dao.requeueAllFailed()
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun deleteAll() {
        dao.deleteAll()
    }

    suspend fun pruneExpired(retentionDays: Int) {
        if (retentionDays <= 0) return
        val cutoff = System.currentTimeMillis() - (retentionDays.toLong() * MILLIS_PER_DAY)
        dao.deleteOlderThan(cutoff)
    }

    private fun NotificationEntity.toDomain(): NotificationRecord {
        val parsedStatus = runCatching { DeliveryStatus.valueOf(status) }
            .getOrDefault(DeliveryStatus.PENDING)
        return NotificationRecord(
            id = id,
            packageName = packageName,
            appName = appName,
            title = cryptoManager.decrypt(encryptedTitle),
            message = cryptoManager.decrypt(encryptedMessage),
            receivedAt = receivedAt,
            forwardedAt = forwardedAt,
            status = parsedStatus,
            filterReason = filterReason,
            errorReason = errorReason,
            retryCount = retryCount,
            dedupHash = dedupHash
        )
    }

    companion object {
        const val MAX_OFFLINE_RECORDS = 10_000
        private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
    }
}
