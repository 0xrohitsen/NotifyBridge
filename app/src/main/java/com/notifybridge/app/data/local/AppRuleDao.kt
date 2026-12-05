package com.notifybridge.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppRuleDao {

    @Query("SELECT * FROM app_rules ORDER BY isEnabled DESC, appName ASC")
    fun observeAll(): Flow<List<AppRuleEntity>>

    @Query("SELECT COUNT(*) FROM app_rules WHERE isEnabled = 1")
    fun observeEnabledCount(): Flow<Int>

    @Query("SELECT * FROM app_rules WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): AppRuleEntity?

    @Query("SELECT * FROM app_rules")
    suspend fun getAllOnce(): List<AppRuleEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(entities: List<AppRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppRuleEntity)

    @Update
    suspend fun update(entity: AppRuleEntity)

    @Query("UPDATE app_rules SET isEnabled = :enabled, consentGrantedAt = :consentAt WHERE packageName = :packageName")
    suspend fun setEnabled(packageName: String, enabled: Boolean, consentAt: Long?)

    @Query("UPDATE app_rules SET isEnabled = :enabled, consentGrantedAt = :consentAt")
    suspend fun setAllEnabled(enabled: Boolean, consentAt: Long?)

    @Query("DELETE FROM app_rules")
    suspend fun deleteAll()
}
