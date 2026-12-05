package com.notifybridge.app.security

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Base64 as AndroidBase64
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64 as JavaBase64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface PinStorage {
    fun getBoolean(key: String, default: Boolean): Boolean
    fun getInt(key: String, default: Int): Int
    fun getLong(key: String, default: Long): Long
    fun getString(key: String): String?
    fun putValues(
        pinEnabled: Boolean,
        pinLength: Int,
        saltB64: String,
        encryptedHash: String,
        failedAttempts: Int,
        lockoutUntilMs: Long,
        lockOnBackground: Boolean
    )
    fun putLockState(failedAttempts: Int, lockoutUntilMs: Long)
    fun putLockOnBackground(enabled: Boolean)
    fun clear()
}

class SharedPrefsPinStorage(context: Context) : PinStorage {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getBoolean(key: String, default: Boolean): Boolean = prefs.getBoolean(key, default)
    override fun getInt(key: String, default: Int): Int = prefs.getInt(key, default)
    override fun getLong(key: String, default: Long): Long = prefs.getLong(key, default)
    override fun getString(key: String): String? = prefs.getString(key, null)

    override fun putValues(
        pinEnabled: Boolean,
        pinLength: Int,
        saltB64: String,
        encryptedHash: String,
        failedAttempts: Int,
        lockoutUntilMs: Long,
        lockOnBackground: Boolean
    ) {
        prefs.edit()
            .putBoolean(KEY_PIN_ENABLED, pinEnabled)
            .putInt(KEY_PIN_LENGTH, pinLength)
            .putString(KEY_PIN_SALT, saltB64)
            .putString(KEY_PIN_HASH, encryptedHash)
            .putInt(KEY_FAILED_ATTEMPTS, failedAttempts)
            .putLong(KEY_LOCKOUT_UNTIL, lockoutUntilMs)
            .putBoolean(KEY_LOCK_ON_BACKGROUND, lockOnBackground)
            .apply()
    }

    override fun putLockState(failedAttempts: Int, lockoutUntilMs: Long) {
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, failedAttempts)
            .putLong(KEY_LOCKOUT_UNTIL, lockoutUntilMs)
            .apply()
    }

    override fun putLockOnBackground(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK_ON_BACKGROUND, enabled).apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        const val PREFS_NAME = "notifybridge_pin_prefs"
        const val KEY_PIN_ENABLED = "pin_enabled"
        const val KEY_PIN_LENGTH = "pin_length"
        const val KEY_PIN_SALT = "pin_salt"
        const val KEY_PIN_HASH = "pin_hash"
        const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        const val KEY_LOCKOUT_UNTIL = "lockout_until_ms"
        const val KEY_LOCK_ON_BACKGROUND = "lock_on_background"
    }
}

data class PinLockState(
    val isPinEnabled: Boolean = false,
    val pinLength: Int = 4,
    val lockOnBackground: Boolean = true,
    val isLocked: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutUntilMs: Long = 0L
)

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data class Incorrect(val remainingBeforeLockout: Int) : PinVerifyResult
    data class LockedOut(val remainingSeconds: Int) : PinVerifyResult
}

class PinLockManager(
    private val storage: PinStorage,
    private val cryptoManager: CryptoManager,
    private val timeProvider: () -> Long = { System.currentTimeMillis() }
) {
    constructor(context: Context, cryptoManager: CryptoManager) : this(
        storage = SharedPrefsPinStorage(context),
        cryptoManager = cryptoManager
    )

    private val _stateFlow = MutableStateFlow(loadInitialState())
    val stateFlow: StateFlow<PinLockState> = _stateFlow.asStateFlow()

    private fun loadInitialState(): PinLockState {
        val enabled = storage.getBoolean(SharedPrefsPinStorage.KEY_PIN_ENABLED, false)
        val length = storage.getInt(SharedPrefsPinStorage.KEY_PIN_LENGTH, 4).let {
            if (it == 6) 6 else 4
        }
        val lockOnBg = storage.getBoolean(SharedPrefsPinStorage.KEY_LOCK_ON_BACKGROUND, true)
        val failed = storage.getInt(SharedPrefsPinStorage.KEY_FAILED_ATTEMPTS, 0)
        val lockoutUntil = storage.getLong(SharedPrefsPinStorage.KEY_LOCKOUT_UNTIL, 0L)
        return PinLockState(
            isPinEnabled = enabled,
            pinLength = length,
            lockOnBackground = lockOnBg,
            isLocked = enabled,
            failedAttempts = failed,
            lockoutUntilMs = lockoutUntil
        )
    }

    fun setPin(pin: String) {
        require(pin.length == 4 || pin.length == 6) { "PIN must be 4 or 6 digits" }
        require(pin.all { it.isDigit() }) { "PIN must contain digits only" }

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = encodeBase64(salt)
        val derivedHashB64 = derivePinHash(pin, salt)
        val encryptedHash = cryptoManager.encrypt(derivedHashB64)
        val lockOnBg = _stateFlow.value.lockOnBackground

        storage.putValues(
            pinEnabled = true,
            pinLength = pin.length,
            saltB64 = saltB64,
            encryptedHash = encryptedHash,
            failedAttempts = 0,
            lockoutUntilMs = 0L,
            lockOnBackground = lockOnBg
        )
        _stateFlow.value = PinLockState(
            isPinEnabled = true,
            pinLength = pin.length,
            lockOnBackground = lockOnBg,
            isLocked = false,
            failedAttempts = 0,
            lockoutUntilMs = 0L
        )
    }

    fun verifyPin(pin: String): PinVerifyResult {
        val current = _stateFlow.value
        val now = timeProvider()
        if (current.lockoutUntilMs > now) {
            val remainingSec = (((current.lockoutUntilMs - now) + 999L) / 1000L).toInt().coerceAtLeast(1)
            return PinVerifyResult.LockedOut(remainingSec)
        }

        val saltB64 = storage.getString(SharedPrefsPinStorage.KEY_PIN_SALT).orEmpty()
        val encryptedHash = storage.getString(SharedPrefsPinStorage.KEY_PIN_HASH).orEmpty()
        if (saltB64.isBlank() || encryptedHash.isBlank()) {
            return PinVerifyResult.Incorrect(MAX_ATTEMPTS_BEFORE_LOCKOUT)
        }

        val expectedHashB64 = cryptoManager.decrypt(encryptedHash)
        val salt = runCatching { decodeBase64(saltB64) }.getOrNull()
        if (expectedHashB64.isBlank() || salt == null) {
            return PinVerifyResult.Incorrect(MAX_ATTEMPTS_BEFORE_LOCKOUT)
        }

        val candidateHashB64 = derivePinHash(pin, salt)
        val matches = MessageDigest.isEqual(
            expectedHashB64.toByteArray(Charsets.UTF_8),
            candidateHashB64.toByteArray(Charsets.UTF_8)
        )

        return if (matches) {
            storage.putLockState(failedAttempts = 0, lockoutUntilMs = 0L)
            _stateFlow.value = current.copy(
                isLocked = false,
                failedAttempts = 0,
                lockoutUntilMs = 0L
            )
            PinVerifyResult.Success
        } else {
            val nextFailed = current.failedAttempts + 1
            if (nextFailed >= MAX_ATTEMPTS_BEFORE_LOCKOUT) {
                val until = now + LOCKOUT_DURATION_MS
                storage.putLockState(failedAttempts = 0, lockoutUntilMs = until)
                _stateFlow.value = current.copy(
                    failedAttempts = 0,
                    lockoutUntilMs = until
                )
                PinVerifyResult.LockedOut((LOCKOUT_DURATION_MS / 1000L).toInt())
            } else {
                storage.putLockState(failedAttempts = nextFailed, lockoutUntilMs = 0L)
                _stateFlow.value = current.copy(
                    failedAttempts = nextFailed,
                    lockoutUntilMs = 0L
                )
                PinVerifyResult.Incorrect(MAX_ATTEMPTS_BEFORE_LOCKOUT - nextFailed)
            }
        }
    }

    fun disablePin() {
        val lockOnBg = _stateFlow.value.lockOnBackground
        storage.clear()
        storage.putLockOnBackground(lockOnBg)
        _stateFlow.value = PinLockState(
            isPinEnabled = false,
            pinLength = 4,
            lockOnBackground = lockOnBg,
            isLocked = false,
            failedAttempts = 0,
            lockoutUntilMs = 0L
        )
    }

    fun setLockOnBackground(enabled: Boolean) {
        storage.putLockOnBackground(enabled)
        _stateFlow.value = _stateFlow.value.copy(lockOnBackground = enabled)
    }

    fun lockNow() {
        if (_stateFlow.value.isPinEnabled) {
            _stateFlow.value = _stateFlow.value.copy(isLocked = true)
        }
    }

    fun onAppBackgrounded() {
        val current = _stateFlow.value
        if (current.isPinEnabled && current.lockOnBackground) {
            _stateFlow.value = current.copy(isLocked = true)
        }
    }

    fun clearAll() {
        storage.clear()
        _stateFlow.value = PinLockState()
    }

    private fun derivePinHash(pin: String, salt: ByteArray): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return encodeBase64(bytes)
    }

    @SuppressLint("NewApi")
    private fun encodeBase64(bytes: ByteArray): String {
        return if (Build.VERSION.SDK_INT == 0 || Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            JavaBase64.getEncoder().encodeToString(bytes)
        } else {
            AndroidBase64.encodeToString(bytes, AndroidBase64.NO_WRAP)
        }
    }

    @SuppressLint("NewApi")
    private fun decodeBase64(encoded: String): ByteArray {
        return if (Build.VERSION.SDK_INT == 0 || Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            JavaBase64.getDecoder().decode(encoded)
        } else {
            AndroidBase64.decode(encoded, AndroidBase64.NO_WRAP)
        }
    }

    companion object {
        const val MAX_ATTEMPTS_BEFORE_LOCKOUT = 5
        const val LOCKOUT_DURATION_MS = 30_000L
        private const val PBKDF2_ITERATIONS = 12_000
        private const val HASH_BITS = 256
    }
}
