package com.notifybridge.app.security

import com.notifybridge.app.model.AppRule
import com.notifybridge.app.model.AppSettings

sealed interface FilterResult {
    data object Allowed : FilterResult
    data class Blocked(val reason: String) : FilterResult
}

class PrivacyFilter {

    fun evaluate(
        packageName: String,
        title: String,
        message: String,
        isAndroidProtectedSensitive: Boolean,
        settings: AppSettings,
        appRule: AppRule?
    ): FilterResult {
        val combined = "$title\n$message"

        // 1. Prevent Telegram forwarding loops (never forward NotifyBridge's own formatted bot messages)
        if (isForwardingLoop(combined)) {
            return FilterResult.Blocked("Loop prevention: NotifyBridge bot message")
        }

        // 2. Respect Android OS-protected / sensitive notification flags (Android 15+ & VISIBILITY_SECRET)
        if (settings.respectProtectedNotifications && isAndroidProtectedSensitive) {
            return FilterResult.Blocked("Android-protected sensitive notification")
        }

        val strictMode = settings.filterOtpEnabled || (appRule?.strictSensitiveFilter == true)

        // 3. OTP & verification code filtering
        if (strictMode && containsOtpOrAuthCode(combined)) {
            return FilterResult.Blocked("Filtered: OTP or verification code detected")
        }

        // 4. Passwords, recovery phrases, and financial credentials
        if (settings.filterCredentialsEnabled && containsSensitiveCredentials(combined)) {
            return FilterResult.Blocked("Filtered: Sensitive credential or recovery phrase")
        }

        // 5. Global and per-app custom blocked keywords
        val blockedKeywords = buildSet {
            settings.customBlockedKeywords.split(",")
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .forEach { add(it) }
            appRule?.excludedKeywords.orEmpty().split(",")
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .forEach { add(it) }
        }
        val lowerCombined = combined.lowercase()
        val matchedKeyword = blockedKeywords.firstOrNull { lowerCombined.contains(it) }
        if (matchedKeyword != null) {
            return FilterResult.Blocked("Filtered: Blocked keyword \"$matchedKeyword\"")
        }

        return FilterResult.Allowed
    }

    private fun isForwardingLoop(text: String): Boolean {
        val hasHeader = text.contains("🔔 New notification") && text.contains("📱 App:")
        val hasBotTag = text.contains("NotifyBridge Bot")
        return hasHeader || hasBotTag
    }

    private fun containsOtpOrAuthCode(text: String): Boolean {
        if (OTP_CONTEXT_REGEX.containsMatchIn(text)) return true
        if (GOOGLE_CODE_REGEX.containsMatchIn(text)) return true
        if (CODE_BEFORE_KEYWORD_REGEX.containsMatchIn(text)) return true
        return false
    }

    private fun containsSensitiveCredentials(text: String): Boolean {
        if (CREDENTIAL_KEYWORD_REGEX.containsMatchIn(text)) return true
        if (SEED_PHRASE_HINT_REGEX.containsMatchIn(text)) return true
        return false
    }

    companion object {
        private val OTP_CONTEXT_REGEX = Regex(
            pattern = """\b(?:otp|one[- ]?time(?:[- ]?password|[- ]?passcode|[- ]?code)?|verification[- ]?code|verify[- ]?code|security[- ]?code|auth(?:entication)?[- ]?code|2fa|mfa|login[- ]?code|confirmation[- ]?code|passcode|pin[- ]?code)\b[\s:is#-]*\b[A-Z0-9]{4,8}\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val CODE_BEFORE_KEYWORD_REGEX = Regex(
            pattern = """\b\d{4,8}\b\s+(?:is\s+your\s+)?(?:otp|verification|security|login|auth(?:entication)?|confirmation|one[- ]?time)\s*(?:code|pin|password|passcode)?""",
            option = RegexOption.IGNORE_CASE
        )

        private val GOOGLE_CODE_REGEX = Regex(
            pattern = """\bG-\d{5,8}\b"""
        )

        private val CREDENTIAL_KEYWORD_REGEX = Regex(
            pattern = """\b(?:password|passphrase|recovery[- ]?phrase|seed[- ]?phrase|secret[- ]?phrase|mnemonic|private[- ]?key|secret[- ]?key|cvv|cvc|card[- ]?pin|atm[- ]?pin|bank[- ]?pin|security[- ]?answer)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val SEED_PHRASE_HINT_REGEX = Regex(
            pattern = """\b(?:12|24)[- ]?word\s+(?:phrase|seed|recovery|backup)\b""",
            option = RegexOption.IGNORE_CASE
        )
    }
}
