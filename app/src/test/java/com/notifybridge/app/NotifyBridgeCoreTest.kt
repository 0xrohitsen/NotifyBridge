package com.notifybridge.app

import com.notifybridge.app.data.remote.TelegramMessageFormatter
import com.notifybridge.app.model.AppRule
import com.notifybridge.app.model.AppSettings
import com.notifybridge.app.model.DeliveryStatus
import com.notifybridge.app.model.NotificationRecord
import com.notifybridge.app.security.CryptoManager
import com.notifybridge.app.security.FilterResult
import com.notifybridge.app.security.PinLockManager
import com.notifybridge.app.security.PinStorage
import com.notifybridge.app.security.PinVerifyResult
import com.notifybridge.app.security.PrivacyFilter
import com.notifybridge.app.security.SecretKeyProvider
import com.notifybridge.app.security.SharedPrefsPinStorage
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotifyBridgeCoreTest {

    private val filter = PrivacyFilter()

    private class InMemoryAesKeyProvider : SecretKeyProvider {
        private val key: SecretKey by lazy {
            KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        }
        override fun getOrCreateSecretKey(): SecretKey = key
    }

    @Test
    fun `privacy filter blocks OTP and verification codes`() {
        val settings = AppSettings()
        val rule = AppRule(packageName = "com.whatsapp", appName = "WhatsApp", isEnabled = true)

        val otp1 = filter.evaluate("com.whatsapp", "Bank", "Your OTP is 482910", false, settings, rule)
        val otp2 = filter.evaluate("com.google.android.apps.messaging", "Google", "G-582914 is your verification code", false, settings, rule)
        val normal = filter.evaluate("com.whatsapp", "Alice", "Meeting tomorrow at 10 AM.", false, settings, rule)

        assertTrue(otp1 is FilterResult.Blocked)
        assertTrue(otp2 is FilterResult.Blocked)
        assertTrue(normal is FilterResult.Allowed)
    }

    @Test
    fun `privacy filter blocks credentials and recovery phrases`() {
        val settings = AppSettings()
        val rule = AppRule(packageName = "io.wallet", appName = "Wallet", isEnabled = true)

        val seed = filter.evaluate("io.wallet", "Backup", "Save your 12-word recovery phrase", false, settings, rule)
        val pwd = filter.evaluate("com.app", "Security", "Your temporary password is xyz", false, settings, rule)

        assertTrue(seed is FilterResult.Blocked)
        assertTrue(pwd is FilterResult.Blocked)
    }

    @Test
    fun `privacy filter prevents telegram forwarding loop`() {
        val settings = AppSettings()
        val rule = AppRule(packageName = "org.telegram.messenger", appName = "Telegram", isEnabled = true)

        val loop = filter.evaluate(
            "org.telegram.messenger",
            "NotifyBridge Bot",
            "🔔 New notification\n📱 App: WhatsApp",
            false,
            settings,
            rule
        )
        assertTrue(loop is FilterResult.Blocked)
    }

    @Test
    fun `crypto manager encrypts and decrypts cleanly with AES GCM`() {
        val crypto = CryptoManager(InMemoryAesKeyProvider())
        val original = "123456789:ABCdefGHIjklMNO_test_token"
        val encrypted = crypto.encrypt(original)

        assertNotEquals(original, encrypted)
        assertTrue(encrypted.startsWith("v1:"))
        assertEquals(original, crypto.decrypt(encrypted))
    }

    @Test
    fun `formatter respects privacy preview and device name toggles`() {
        val record = NotificationRecord(
            id = 1,
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            title = "Personal reminder",
            message = "Meeting tomorrow at 10 AM.",
            receivedAt = 1796436000000L,
            status = DeliveryStatus.PENDING,
            dedupHash = "abc"
        )
        val settings = AppSettings(
            includeMessagePreview = false,
            includeDeviceName = false,
            deviceName = "Pixel 9"
        )

        val formatted = TelegramMessageFormatter.formatNotification(record, settings, null)
        assertTrue(formatted.contains("📱 App: WhatsApp"))
        assertFalse(formatted.contains("Meeting tomorrow at 10 AM."))
        assertFalse(formatted.contains("Pixel 9"))
    }

    private class InMemoryPinStorage : PinStorage {
        private val map = mutableMapOf<String, Any?>()
        override fun getBoolean(key: String, default: Boolean) = map[key] as? Boolean ?: default
        override fun getInt(key: String, default: Int) = map[key] as? Int ?: default
        override fun getLong(key: String, default: Long) = map[key] as? Long ?: default
        override fun getString(key: String) = map[key] as? String
        override fun putValues(
            pinEnabled: Boolean,
            pinLength: Int,
            saltB64: String,
            encryptedHash: String,
            failedAttempts: Int,
            lockoutUntilMs: Long,
            lockOnBackground: Boolean
        ) {
            map[SharedPrefsPinStorage.KEY_PIN_ENABLED] = pinEnabled
            map[SharedPrefsPinStorage.KEY_PIN_LENGTH] = pinLength
            map[SharedPrefsPinStorage.KEY_PIN_SALT] = saltB64
            map[SharedPrefsPinStorage.KEY_PIN_HASH] = encryptedHash
            map[SharedPrefsPinStorage.KEY_FAILED_ATTEMPTS] = failedAttempts
            map[SharedPrefsPinStorage.KEY_LOCKOUT_UNTIL] = lockoutUntilMs
            map[SharedPrefsPinStorage.KEY_LOCK_ON_BACKGROUND] = lockOnBackground
        }
        override fun putLockState(failedAttempts: Int, lockoutUntilMs: Long) {
            map[SharedPrefsPinStorage.KEY_FAILED_ATTEMPTS] = failedAttempts
            map[SharedPrefsPinStorage.KEY_LOCKOUT_UNTIL] = lockoutUntilMs
        }
        override fun putLockOnBackground(enabled: Boolean) {
            map[SharedPrefsPinStorage.KEY_LOCK_ON_BACKGROUND] = enabled
        }
        override fun clear() { map.clear() }
    }

    @Test
    fun `pin lock supports 4 and 6 digit passcodes and locks out after 5 wrong attempts`() {
        var fakeTime = 1_000_000L
        val crypto = CryptoManager(InMemoryAesKeyProvider())
        val manager = PinLockManager(InMemoryPinStorage(), crypto) { fakeTime }

        manager.setPin("2580")
        assertTrue(manager.stateFlow.value.isPinEnabled)
        assertEquals(4, manager.stateFlow.value.pinLength)

        manager.lockNow()
        assertTrue(manager.stateFlow.value.isLocked)

        assertTrue(manager.verifyPin("1111") is PinVerifyResult.Incorrect)
        assertTrue(manager.verifyPin("2580") is PinVerifyResult.Success)
        assertFalse(manager.stateFlow.value.isLocked)

        manager.setPin("904217")
        assertEquals(6, manager.stateFlow.value.pinLength)
        manager.lockNow()

        repeat(4) {
            val res = manager.verifyPin("000000")
            assertTrue(res is PinVerifyResult.Incorrect)
        }
        val lockedOut = manager.verifyPin("000000")
        assertTrue(lockedOut is PinVerifyResult.LockedOut)

        // Even correct PIN is rejected during cooldown
        assertTrue(manager.verifyPin("904217") is PinVerifyResult.LockedOut)

        // Advance time past 30s lockout
        fakeTime += 31_000L
        assertTrue(manager.verifyPin("904217") is PinVerifyResult.Success)
        assertFalse(manager.stateFlow.value.isLocked)
    }
}
