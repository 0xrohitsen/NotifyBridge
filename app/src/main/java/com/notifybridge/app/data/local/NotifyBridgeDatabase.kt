package com.notifybridge.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [NotificationEntity::class, AppRuleEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NotifyBridgeDatabase : RoomDatabase() {
    abstract fun notificationDao(): NotificationDao
    abstract fun appRuleDao(): AppRuleDao

    companion object {
        private const val DB_NAME = "notifybridge.db"

        fun create(context: Context): NotifyBridgeDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                NotifyBridgeDatabase::class.java,
                DB_NAME
            ).build()
        }
    }
}
