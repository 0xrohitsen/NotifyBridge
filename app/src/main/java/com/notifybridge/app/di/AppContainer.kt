package com.notifybridge.app.di

import android.content.Context
import com.notifybridge.app.data.local.NotifyBridgeDatabase
import com.notifybridge.app.data.local.SettingsStore
import com.notifybridge.app.data.remote.TelegramApiService
import com.notifybridge.app.data.repository.AppRuleRepository
import com.notifybridge.app.data.repository.NotificationRepository
import com.notifybridge.app.data.repository.TelegramRepository
import com.notifybridge.app.security.CredentialStore
import com.notifybridge.app.security.CryptoManager
import com.notifybridge.app.security.PinLockManager
import com.notifybridge.app.security.PrivacyFilter
import com.notifybridge.app.worker.TelegramSyncManager
import com.squareup.moshi.Moshi
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val cryptoManager: CryptoManager by lazy { CryptoManager() }
    val credentialStore: CredentialStore by lazy { CredentialStore(appContext, cryptoManager) }
    val pinLockManager: PinLockManager by lazy { PinLockManager(appContext, cryptoManager) }
    val privacyFilter: PrivacyFilter by lazy { PrivacyFilter() }
    val settingsStore: SettingsStore by lazy { SettingsStore(appContext) }

    val database: NotifyBridgeDatabase by lazy { NotifyBridgeDatabase.create(appContext) }

    val moshi: Moshi by lazy { Moshi.Builder().build() }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            // Intentionally no HTTP body/URL logging to prevent leaking Telegram Bot Token in logs
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.telegram.org/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    val telegramApiService: TelegramApiService by lazy {
        retrofit.create(TelegramApiService::class.java)
    }

    val notificationRepository: NotificationRepository by lazy {
        NotificationRepository(database.notificationDao(), cryptoManager)
    }

    val appRuleRepository: AppRuleRepository by lazy {
        AppRuleRepository(appContext, database.appRuleDao())
    }

    val telegramRepository: TelegramRepository by lazy {
        TelegramRepository(telegramApiService, credentialStore, moshi)
    }

    val syncManager: TelegramSyncManager by lazy {
        TelegramSyncManager(appContext)
    }
}
