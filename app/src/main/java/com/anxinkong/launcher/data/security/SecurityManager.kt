package com.anxinkong.launcher.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Handles Android Keystore AES-256-GCM encryption for API keys & sensitive settings,
 * plus PIN / stealth code verification backed by [PinHasher].
 */
class SecurityManager(
    private val preferencesStore: PreferencesStore
) {
    val pinLockoutTracker = LockoutTracker(maxFailures = 5, lockoutDurationMs = 30_000L)

    fun hasMasterPin(): Boolean = !preferencesStore.getPinHash().isNullOrBlank()

    fun setMasterPin(pin: String) {
        require(pin.length >= 4) { "PIN 至少需要 4 位数字" }
        preferencesStore.setPinHash(PinHasher.hashSecret(pin))
        pinLockoutTracker.recordSuccess()
    }

    fun verifyMasterPin(pin: String): PinVerifyResult {
        if (pinLockoutTracker.isLockedOut()) {
            return PinVerifyResult.LockedOut(pinLockoutTracker.remainingLockoutSeconds())
        }
        val stored = preferencesStore.getPinHash() ?: return PinVerifyResult.NotConfigured
        return if (PinHasher.verifySecret(pin, stored)) {
            pinLockoutTracker.recordSuccess()
            PinVerifyResult.Success
        } else {
            val lockoutSec = pinLockoutTracker.recordFailure()
            if (lockoutSec > 0) {
                PinVerifyResult.LockedOut(lockoutSec)
            } else {
                PinVerifyResult.Failure(attemptsRemaining = (5 - pinLockoutTracker.attemptsUsed()).coerceAtLeast(1))
            }
        }
    }

    fun hasStealthCode(): Boolean = !preferencesStore.getStealthCodeHash().isNullOrBlank()

    fun setStealthCode(rawDigits: String) {
        val cleaned = rawDigits.filter { it.isDigit() }
        require(cleaned.length >= 4) { "暗码至少需要 4 位数字" }
        preferencesStore.setStealthCodeHash(PinHasher.hashSecret(cleaned))
    }

    fun matchesStealthCode(candidate: String): Boolean {
        val stored = preferencesStore.getStealthCodeHash() ?: return false
        val normalized = candidate.trim().removePrefix("#").removeSuffix("#")
        if (normalized.length < 4 || !normalized.all { it.isDigit() }) return false
        return PinHasher.verifySecret(normalized, stored)
    }

    fun encryptString(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return runCatching {
            val cipher = Cipher.getInstance(AES_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(1 + iv.size + encrypted.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrDefault("")
    }

    fun decryptString(encoded: String): String {
        if (encoded.isEmpty()) return ""
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            val ivLen = combined[0].toInt() and 0xFF
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(AES_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        }.getOrDefault("")
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "anxinkong_master_aes_key"
        private const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data object NotConfigured : PinVerifyResult
    data class Failure(val attemptsRemaining: Int) : PinVerifyResult
    data class LockedOut(val secondsRemaining: Int) : PinVerifyResult
}
