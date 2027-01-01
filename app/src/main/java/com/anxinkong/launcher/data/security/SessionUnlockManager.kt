package com.anxinkong.launcher.data.security

import com.anxinkong.launcher.data.model.RelockPolicy
import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks unlocked app sessions and temporary emergency schedule overrides in memory.
 */
class SessionUnlockManager(
    private val clockMs: () -> Long = System::currentTimeMillis
) {
    private val unlockedAtMs = ConcurrentHashMap<String, Long>()
    private val tempOverrideUntilMs = ConcurrentHashMap<String, Long>()

    fun markUnlocked(packageName: String) {
        unlockedAtMs[packageName] = clockMs()
    }

    fun isUnlocked(packageName: String, policy: RelockPolicy): Boolean {
        val unlockedTime = unlockedAtMs[packageName] ?: return false
        return when (policy) {
            RelockPolicy.IMMEDIATE -> false
            RelockPolicy.SCREEN_OFF -> true
            RelockPolicy.ONE_MIN, RelockPolicy.FIVE_MIN -> {
                val timeout = policy.timeoutMs ?: return true
                val valid = (clockMs() - unlockedTime) <= timeout
                if (!valid) unlockedAtMs.remove(packageName)
                valid
            }
        }
    }

    fun consumeIfImmediate(packageName: String, policy: RelockPolicy) {
        if (policy == RelockPolicy.IMMEDIATE) {
            unlockedAtMs.remove(packageName)
        }
    }

    fun grantTemporaryOverride(packageName: String, durationMs: Long = 5 * 60_000L) {
        tempOverrideUntilMs[packageName] = clockMs() + durationMs
    }

    fun getTempOverrideUntilMs(packageName: String): Long {
        val until = tempOverrideUntilMs[packageName] ?: return 0L
        if (until <= clockMs()) {
            tempOverrideUntilMs.remove(packageName)
            return 0L
        }
        return until
    }

    fun clearAllLocks() {
        unlockedAtMs.clear()
    }

    fun clearOnScreenOff(policy: RelockPolicy) {
        if (policy == RelockPolicy.SCREEN_OFF || policy == RelockPolicy.IMMEDIATE) {
            unlockedAtMs.clear()
        }
    }
}
