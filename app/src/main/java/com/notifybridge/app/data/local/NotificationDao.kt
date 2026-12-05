package com.notifybridge.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Query("SELECT * FROM notifications ORDER BY receivedAt DESC")
    fun observeAll(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications ORDER BY receivedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notifications WHERE status = :status")
    fun observeCountByStatus(status: String): Flow<Int>

    @Query("SELECT * FROM notifications WHERE status IN ('PENDING', 'SENDING') ORDER BY receivedAt ASC LIMIT :limit")
    suspend fun getPendingBatch(limit: Int = 50): List<NotificationEntity>

    @Query("SELECT COUNT(*) FROM notifications WHERE status = 'PENDING'")
    suspend fun getPendingCount(): Int

    @Query("SELECT COUNT(*) FROM notifications")
    suspend fun getTotalCount(): Int

    @Query("SELECT COUNT(*) FROM notifications WHERE dedupHash = :hash AND receivedAt >= :sinceEpochMs")
    suspend fun countRecentByHash(hash: String, sinceEpochMs: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NotificationEntity): Long

    @Query("UPDATE notifications SET status = :status, errorReason = :errorReason WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, errorReason: String? = null)

    @Query("UPDATE notifications SET status = 'DELIVERED', forwardedAt = :forwardedAt, errorReason = NULL WHERE id = :id")
    suspend fun markDelivered(id: Long, forwardedAt: Long)

    @Query("UPDATE notifications SET status = :status, errorReason = :errorReason, retryCount = retryCount + 1 WHERE id = :id")
    suspend fun markAttemptFailed(id: Long, status: String, errorReason: String?)

    @Query("UPDATE notifications SET status = 'PENDING', errorReason = NULL WHERE id = :id")
    suspend fun requeueById(id: Long)

    @Query("UPDATE notifications SET status = 'PENDING', errorReason = NULL WHERE status = 'FAILED'")
    suspend fun requeueAllFailed()

    @Query("UPDATE notifications SET status = 'PENDING' WHERE status = 'SENDING'")
    suspend fun resetStuckSending()

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM notifications")
    suspend fun deleteAll()

    @Query("DELETE FROM notifications WHERE receivedAt < :cutoffEpochMs AND status != 'PENDING'")
    suspend fun deleteOlderThan(cutoffEpochMs: Long)

    @Query(
        "DELETE FROM notifications WHERE id IN (" +
            "SELECT id FROM notifications ORDER BY receivedAt ASC LIMIT :count" +
            ")"
    )
    suspend fun deleteOldest(count: Int)
}
