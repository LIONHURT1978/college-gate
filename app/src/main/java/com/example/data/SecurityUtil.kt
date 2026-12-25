package com.example.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityUtil {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val SALT_BYTES = 16
    private const val KEY_LENGTH_BITS = 256
    private const val ITERATIONS_STANDARD = 4096
    private val secureRandom = SecureRandom()
    private val passwordAlphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789@#!"

    fun hashPassword(plainPassword: String, iterations: Int = ITERATIONS_STANDARD): String {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val hash = pbkdf2(plainPassword.toCharArray(), salt, iterations)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(hash, Base64.NO_WRAP)
        return "v1:$iterations:$saltB64:$hashB64"
    }

    fun verifyPassword(plainPassword: String, storedHash: String): Boolean {
        return try {
            val parts = storedHash.split(":")
            if (parts.size != 4 || parts[0] != "v1") return false
            val iterations = parts[1].toIntOrNull() ?: return false
            if (iterations !in 500..200_000) return false
            val salt = Base64.decode(parts[2], Base64.NO_WRAP)
            val expectedHash = Base64.decode(parts[3], Base64.NO_WRAP)
            val candidateHash = pbkdf2(plainPassword.toCharArray(), salt, iterations)
            MessageDigest.isEqual(expectedHash, candidateHash)
        } catch (_: Exception) {
            false
        }
    }

    private fun pbkdf2(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun generateSecurePassword(length: Int = 10): String {
        val safeLen = length.coerceIn(8, 24)
        val sb = StringBuilder(safeLen)
        repeat(safeLen) {
            sb.append(passwordAlphabet[secureRandom.nextInt(passwordAlphabet.length)])
        }
        return sb.toString()
    }

    fun sanitizeUsername(raw: String): String {
        return raw.trim().lowercase()
            .replace(Regex("\\s+"), "_")
            .replace(Regex("[^a-z0-9._-]"), "")
    }

    fun isSafeExternalUrl(url: String): Boolean {
        val trimmed = url.trim().lowercase()
        return trimmed.startsWith("https://") ||
            trimmed.startsWith("http://") ||
            trimmed.startsWith("mailto:") ||
            trimmed.startsWith("tel:")
    }

    fun escapeCsvCell(value: String): String {
        val trimmed = value.replace("\r", " ").replace("\n", " ")
        val neutralized = if (trimmed.isNotEmpty() && trimmed[0] in listOf('=', '+', '-', '@', '\t')) {
            "'$trimmed"
        } else {
            trimmed
        }
        val escaped = neutralized.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
