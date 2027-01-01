package com.anxinkong.launcher

import com.anxinkong.launcher.data.model.RelockPolicy
import com.anxinkong.launcher.data.security.LockoutTracker
import com.anxinkong.launcher.data.security.PinHasher
import com.anxinkong.launcher.data.security.SessionUnlockManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherAndSessionTest {

    @Test
    fun hashUsesUniqueSaltAndVerifiesCorrectly() {
        val h1 = PinHasher.hashSecret("2580")
        val h2 = PinHasher.hashSecret("2580")
        assertNotEquals(h1, h2)
        assertTrue(PinHasher.verifySecret("2580", h1))
        assertTrue(PinHasher.verifySecret("2580", h2))
        assertFalse(PinHasher.verifySecret("2581", h1))
        assertFalse(PinHasher.verifySecret("2580", "invalid"))
    }

    @Test
    fun lockoutTrackerTriggersAfterFiveFailuresAndResetsAfterCooldown() {
        var fakeNow = 10_000L
        val tracker = LockoutTracker(maxFailures = 5, lockoutDurationMs = 30_000L, clockMs = { fakeNow })

        repeat(4) {
            assertEquals(0, tracker.recordFailure())
            assertFalse(tracker.isLockedOut())
        }
        val lockSec = tracker.recordFailure()
        assertEquals(30, lockSec)
        assertTrue(tracker.isLockedOut())

        fakeNow += 20_000L
        assertEquals(10, tracker.remainingLockoutSeconds())
        assertTrue(tracker.isLockedOut())

        fakeNow += 11_000L
        assertFalse(tracker.isLockedOut())
        assertEquals(0, tracker.attemptsUsed())
    }

    @Test
    fun sessionUnlockRespectsRelockPoliciesAndOverrides() {
        var fakeNow = 1_000L
        val manager = SessionUnlockManager(clockMs = { fakeNow })

        manager.markUnlocked("com.app.a")
        assertFalse(manager.isUnlocked("com.app.a", RelockPolicy.IMMEDIATE))
        assertTrue(manager.isUnlocked("com.app.a", RelockPolicy.ONE_MIN))
        assertTrue(manager.isUnlocked("com.app.a", RelockPolicy.SCREEN_OFF))

        fakeNow += 61_000L
        assertFalse(manager.isUnlocked("com.app.a", RelockPolicy.ONE_MIN))

        manager.markUnlocked("com.app.b")
        manager.clearOnScreenOff(RelockPolicy.SCREEN_OFF)
        assertFalse(manager.isUnlocked("com.app.b", RelockPolicy.SCREEN_OFF))

        manager.grantTemporaryOverride("com.app.c", 5_000L)
        assertTrue(manager.getTempOverrideUntilMs("com.app.c") > fakeNow)
        fakeNow += 6_000L
        assertEquals(0L, manager.getTempOverrideUntilMs("com.app.c"))
    }
}
