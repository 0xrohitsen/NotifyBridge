package com.notifybridge.app.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.notifybridge.app.data.local.AppRuleDao
import com.notifybridge.app.data.local.AppRuleEntity
import com.notifybridge.app.model.AppRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AppRuleRepository(
    private val context: Context,
    private val dao: AppRuleDao
) {
    fun observeAll(): Flow<List<AppRule>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeEnabledCount(): Flow<Int> = dao.observeEnabledCount()

    suspend fun getByPackage(packageName: String): AppRule? =
        dao.getByPackage(packageName)?.toDomain()

    suspend fun ensureDiscovered(packageName: String, fallbackName: String? = null): AppRule {
        val existing = dao.getByPackage(packageName)
        if (existing != null) return existing.toDomain()

        val resolvedName = fallbackName?.takeIf { it.isNotBlank() }
            ?: resolveAppLabel(packageName)
        val isSystem = isSystemPackage(packageName)
        val entity = AppRuleEntity(
            packageName = packageName,
            appName = resolvedName,
            isEnabled = false,
            strictSensitiveFilter = true,
            isSystemApp = isSystem
        )
        dao.insertAllIgnore(listOf(entity))
        return entity.toDomain()
    }

    suspend fun syncInstalledApps() = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolvedActivities = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        val discovered = LinkedHashMap<String, AppRuleEntity>()

        for (resolveInfo in resolvedActivities) {
            val pkg = resolveInfo.activityInfo?.packageName ?: continue
            if (pkg == context.packageName) continue
            val label = resolveInfo.loadLabel(pm).toString().takeIf { it.isNotBlank() } ?: pkg
            val appInfo = resolveInfo.activityInfo?.applicationInfo
            val isSys = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            discovered.putIfAbsent(
                pkg,
                AppRuleEntity(
                    packageName = pkg,
                    appName = label,
                    isEnabled = false,
                    strictSensitiveFilter = true,
                    isSystemApp = isSys
                )
            )
        }

        // Always include System Notifications entries for OS alerts
        discovered.putIfAbsent(
            "android",
            AppRuleEntity(
                packageName = "android",
                appName = "Android System",
                isEnabled = false,
                strictSensitiveFilter = true,
                isSystemApp = true
            )
        )
        discovered.putIfAbsent(
            "com.android.systemui",
            AppRuleEntity(
                packageName = "com.android.systemui",
                appName = "System UI",
                isEnabled = false,
                strictSensitiveFilter = true,
                isSystemApp = true
            )
        )

        if (discovered.isNotEmpty()) {
            dao.insertAllIgnore(discovered.values.toList())
        }
    }

    suspend fun setEnabled(packageName: String, enabled: Boolean) {
        val consentAt = if (enabled) System.currentTimeMillis() else null
        dao.setEnabled(packageName, enabled, consentAt)
    }

    suspend fun setAllEnabled(enabled: Boolean) {
        val consentAt = if (enabled) System.currentTimeMillis() else null
        dao.setAllEnabled(enabled, consentAt)
    }

    suspend fun updateRule(rule: AppRule) {
        dao.upsert(rule.toEntity())
    }

    suspend fun resetAll() {
        dao.deleteAll()
    }

    private fun resolveAppLabel(packageName: String): String {
        if (packageName == "android") return "Android System"
        if (packageName == "com.android.systemui") return "System UI"
        return runCatching {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrElse { packageName }
    }

    private fun isSystemPackage(packageName: String): Boolean {
        if (packageName == "android" || packageName == "com.android.systemui") return true
        return runCatching {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        }.getOrDefault(false)
    }

    private fun AppRuleEntity.toDomain() = AppRule(
        packageName = packageName,
        appName = appName,
        isEnabled = isEnabled,
        includePreviewOverride = includePreviewOverride,
        strictSensitiveFilter = strictSensitiveFilter,
        excludedKeywords = excludedKeywords,
        isSystemApp = isSystemApp,
        consentGrantedAt = consentGrantedAt
    )

    private fun AppRule.toEntity() = AppRuleEntity(
        packageName = packageName,
        appName = appName,
        isEnabled = isEnabled,
        includePreviewOverride = includePreviewOverride,
        strictSensitiveFilter = strictSensitiveFilter,
        excludedKeywords = excludedKeywords,
        isSystemApp = isSystemApp,
        consentGrantedAt = consentGrantedAt
    )
}
