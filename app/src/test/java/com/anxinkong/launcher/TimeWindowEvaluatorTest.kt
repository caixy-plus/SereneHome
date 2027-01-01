package com.anxinkong.launcher

import com.anxinkong.launcher.data.model.AppScheduleRule
import com.anxinkong.launcher.data.model.ScheduleMode
import com.anxinkong.launcher.data.model.TimeWindow
import com.anxinkong.launcher.domain.TimeWindowEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TimeWindowEvaluatorTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): ZonedDateTime =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone)

    @Test
    fun disabledOrEmptyRuleAllowsAllDay() {
        val now = at(2026, 12, 31, 14, 0)
        assertTrue(TimeWindowEvaluator.evaluate(null, now).isAllowed)
        assertTrue(
            TimeWindowEvaluator.evaluate(
                AppScheduleRule("pkg", enabled = false, windows = listOf(TimeWindow(9 * 60, 10 * 60))),
                now
            ).isAllowed
        )
        assertTrue(
            TimeWindowEvaluator.evaluate(
                AppScheduleRule("pkg", enabled = true, windows = emptyList()),
                now
            ).isAllowed
        )
    }

    @Test
    fun normalAllowOnlyWindowEvaluatesInsideAndOutside() {
        val rule = AppScheduleRule(
            packageName = "com.demo.game",
            mode = ScheduleMode.ALLOW_ONLY_IN_WINDOWS,
            windows = listOf(TimeWindow(19 * 60, 21 * 60, TimeWindow.ALL_DAYS))
        )
        val inside = TimeWindowEvaluator.evaluate(rule, at(2026, 12, 31, 19, 30))
        assertTrue(inside.isAllowed)
        assertEquals(90, inside.remainingMinutes)

        val outside = TimeWindowEvaluator.evaluate(rule, at(2026, 12, 31, 15, 0))
        assertFalse(outside.isAllowed)
        assertTrue(outside.nextTransitionText.contains("19:00"))
    }

    @Test
    fun crossMidnightBlockWindowCatchesSameNightAndNextMorningSpillover() {
        // Friday (day 5) 23:00 -> Saturday (day 6) 07:00 blocked
        val rule = AppScheduleRule(
            packageName = "com.demo.video",
            mode = ScheduleMode.BLOCK_IN_WINDOWS,
            windows = listOf(TimeWindow(23 * 60, 7 * 60, setOf(5)))
        )
        // 2026-12-25 is Friday
        val fridayLate = TimeWindowEvaluator.evaluate(rule, at(2026, 12, 25, 23, 30))
        assertFalse(fridayLate.isAllowed)
        assertTrue(fridayLate.nextTransitionText.contains("次日 07:00"))

        // 2026-12-26 is Saturday morning (spillover from Friday)
        val saturdayEarly = TimeWindowEvaluator.evaluate(rule, at(2026, 12, 26, 6, 15))
        assertFalse(saturdayEarly.isAllowed)
        assertEquals(45, saturdayEarly.remainingMinutes)

        // Saturday 07:05 is allowed again
        val saturdayAfter = TimeWindowEvaluator.evaluate(rule, at(2026, 12, 26, 7, 5))
        assertTrue(saturdayAfter.isAllowed)
    }

    @Test
    fun emergencyTempOverrideBypassesBlockTemporarily() {
        val rule = AppScheduleRule(
            packageName = "com.demo.game",
            mode = ScheduleMode.BLOCK_IN_WINDOWS,
            windows = listOf(TimeWindow(0, 23 * 60 + 59, TimeWindow.ALL_DAYS))
        )
        val now = at(2026, 12, 31, 10, 0)
        val overrideUntil = now.plusMinutes(5).toInstant().toEpochMilli()
        val eval = TimeWindowEvaluator.evaluate(rule, now, overrideUntil)
        assertTrue(eval.isAllowed)
        assertTrue(eval.isEmergencyOverridden)
        assertEquals(5, eval.remainingMinutes)
    }

    @Test
    fun multipleWindowsPickActiveOrNearestNextStart() {
        val rule = AppScheduleRule(
            packageName = "com.demo.social",
            mode = ScheduleMode.ALLOW_ONLY_IN_WINDOWS,
            windows = listOf(
                TimeWindow(12 * 60, 13 * 60, TimeWindow.WEEKDAYS),
                TimeWindow(19 * 60, 22 * 60, TimeWindow.WEEKDAYS)
            )
        )
        // 2026-12-31 is Thursday
        val between = TimeWindowEvaluator.evaluate(rule, at(2026, 12, 31, 15, 0))
        assertFalse(between.isAllowed)
        assertTrue(between.nextTransitionText.contains("19:00"))

        val lunch = TimeWindowEvaluator.evaluate(rule, at(2026, 12, 31, 12, 15))
        assertTrue(lunch.isAllowed)
        assertEquals(45, lunch.remainingMinutes)
    }
}
