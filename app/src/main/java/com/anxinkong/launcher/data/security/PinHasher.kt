package com.anxinkong.launcher.data.security

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Pure JVM PBKDF2WithHmacSHA256 PIN / stealth-code hasher and lockout tracker.
 */
object PinHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val SEPARATOR = "$"

    fun hashSecret(secret: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = derive(secret, salt, ITERATIONS, KEY_LENGTH_BITS)
        val encoder = Base64.getEncoder()
        return listOf(
            "pbkdf2",
            ITERATIONS.toString(),
            encoder.encodeToString(salt),
            encoder.encodeToString(derived)
        ).joinToString(SEPARATOR)
    }

    fun verifySecret(secret: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return false
        val parts = storedHash.split(SEPARATOR)
        if (parts.size != 4 || parts[0] != "pbkdf2") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val decoder = Base64.getDecoder()
        val salt = runCatching { decoder.decode(parts[2]) }.getOrNull() ?: return false
        val expected = runCatching { decoder.decode(parts[3]) }.getOrNull() ?: return false
        val actual = derive(secret, salt, iterations, expected.size * 8)
        return constantTimeEquals(expected, actual)
    }

    private fun derive(secret: String, salt: ByteArray, iterations: Int, keyBits: Int): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, iterations, keyBits)
        return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
    }

    internal fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.size != b.size) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].toInt() xor b[i].toInt())
        }
        return diff == 0
    }
}

class LockoutTracker(
    private val maxFailures: Int = 5,
    private val lockoutDurationMs: Long = 30_000L,
    private val clockMs: () -> Long = System::currentTimeMillis
) {
    private var failedAttempts: Int = 0
    private var lockedUntilMs: Long = 0L

    @Synchronized
    fun isLockedOut(): Boolean {
        val now = clockMs()
        if (lockedUntilMs > now) return true
        if (lockedUntilMs != 0L && now >= lockedUntilMs) {
            lockedUntilMs = 0L
            failedAttempts = 0
        }
        return false
    }

    @Synchronized
    fun remainingLockoutSeconds(): Int {
        val remainingMs = lockedUntilMs - clockMs()
        if (remainingMs <= 0L) return 0
        return ((remainingMs + 999L) / 1000L).toInt()
    }

    @Synchronized
    fun recordFailure(): Int {
        val now = clockMs()
        if (lockedUntilMs > now) return remainingLockoutSeconds()
        failedAttempts += 1
        return if (failedAttempts >= maxFailures) {
            lockedUntilMs = now + lockoutDurationMs
            remainingLockoutSeconds()
        } else {
            0
        }
    }

    @Synchronized
    fun recordSuccess() {
        failedAttempts = 0
        lockedUntilMs = 0L
    }

    @Synchronized
    fun attemptsUsed(): Int = failedAttempts
}
