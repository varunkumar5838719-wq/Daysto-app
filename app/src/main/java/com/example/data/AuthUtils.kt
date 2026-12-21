package com.example.data

import android.os.Build
import android.util.Base64
import android.util.Patterns
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object AuthUtils {
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    private const val DEFAULT_ITERATIONS = 40_000

    private val preferredAlgorithm: String
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            "PBKDF2WithHmacSHA256"
        } else {
            "PBKDF2WithHmacSHA1"
        }

    fun hashPassword(password: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val algo = preferredAlgorithm
        val derived = deriveKey(password, salt, DEFAULT_ITERATIONS, algo)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        return "$algo$$DEFAULT_ITERATIONS$$saltB64$$hashB64"
    }

    fun verifyPassword(password: String, stored: String): Boolean {
        return try {
            val parts = stored.split("$")
            if (parts.size != 4) return false
            val algo = parts[0]
            val iterations = parts[1].toIntOrNull() ?: return false
            val salt = Base64.decode(parts[2], Base64.NO_WRAP)
            val expectedHash = Base64.decode(parts[3], Base64.NO_WRAP)
            val actualHash = deriveKey(password, salt, iterations, algo)
            MessageDigest.isEqual(actualHash, expectedHash)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(
        password: String,
        salt: ByteArray,
        iterations: Int,
        algorithm: String
    ): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    fun isValidEmail(raw: String): Boolean {
        val cleaned = normalizeEmail(raw)
        return cleaned.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(cleaned).matches()
    }

    fun normalizePhone(countryCode: String, rawNumber: String): String {
        val code = countryCode.filter { it.isDigit() }
        val digits = rawNumber.filter { it.isDigit() }
        return "+$code$digits"
    }

    fun isValidPhone(rawNumber: String): Boolean {
        val digits = rawNumber.filter { it.isDigit() }
        return digits.length in 7..15
    }

    fun sanitizeHandle(raw: String): String =
        raw.trim().removePrefix("@").filter { it.isLetterOrDigit() || it == '_' || it == '.' }.take(24)

    fun formatIdentifierForDisplay(identifier: String, method: AuthMethod): String {
        if (method == AuthMethod.PHONE) return identifier
        return identifier
    }
}

val COUNTRY_DIAL_CODES: List<Pair<String, String>> = listOf(
    "US" to "+1",
    "IN" to "+91",
    "UK" to "+44",
    "AU" to "+61",
    "CA" to "+1",
    "DE" to "+49",
    "JP" to "+81"
)
