package com.notifybridge.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_rules")
data class AppRuleEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isEnabled: Boolean = false,
    val includePreviewOverride: Boolean? = null,
    val strictSensitiveFilter: Boolean = true,
    val excludedKeywords: String = "",
    val isSystemApp: Boolean = false,
    val consentGrantedAt: Long? = null
)
