package com.anxinkong.launcher.domain

import com.anxinkong.launcher.data.model.AppScheduleRule
import com.anxinkong.launcher.data.model.ScheduleEvaluation
import com.anxinkong.launcher.data.model.ScheduleMode
import com.anxinkong.launcher.data.model.TimeWindow
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Pure JVM evaluator for per-app availability time windows, including cross-midnight intervals.
 */
object TimeWindowEvaluator {
    private const val MINUTES_PER_DAY = 1440
    private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun evaluate(
        rule: AppScheduleRule?,
        now: ZonedDateTime,
        tempUnlockUntilMs: Long = 0L
    ): ScheduleEvaluation {
        if (rule == null || !rule.enabled || rule.windows.isEmpty()) {
            return ScheduleEvaluation(
                isAllowed = true,
                statusText = "全天可用",
                nextTransitionText = "无时段限制"
            )
        }

        val nowMs = now.toInstant().toEpochMilli()
        if (tempUnlockUntilMs > nowMs) {
            val remainingMin = (((tempUnlockUntilMs - nowMs) + 59_999L) / 60_000L).toInt()
            val untilStr = Instant.ofEpochMilli(tempUnlockUntilMs).atZone(now.zone).format(TIME_FMT)
            return ScheduleEvaluation(
                isAllowed = true,
                statusText = "临时放行中",
                nextTransitionText = "$untilStr 后恢复限制",
                remainingMinutes = remainingMin,
                isEmergencyOverridden = true
            )
        }

        val currentDayIso = now.dayOfWeek.value
        val currentMinute = now.hour * 60 + now.minute
        val matchedWindowEndRemaining = findActiveWindowRemainingMinutes(rule.windows, currentDayIso, currentMinute)
        val inAnyWindow = matchedWindowEndRemaining != null

        return when (rule.mode) {
            ScheduleMode.ALLOW_ONLY_IN_WINDOWS -> {
                if (inAnyWindow) {
                    val endTimeStr = formatRemainingTarget(now, matchedWindowEndRemaining!!)
                    ScheduleEvaluation(
                        isAllowed = true,
                        statusText = "当前可用",
                        nextTransitionText = "将于 $endTimeStr 暂停",
                        remainingMinutes = matchedWindowEndRemaining
                    )
                } else {
                    val nextStart = findMinutesUntilNextWindowStart(rule.windows, currentDayIso, currentMinute)
                    val nextStr = nextStart?.let { formatFutureLabel(now, it) + " 恢复可用" } ?: "暂无可用时段"
                    ScheduleEvaluation(
                        isAllowed = false,
                        statusText = "不在可用时段",
                        nextTransitionText = nextStr,
                        remainingMinutes = nextStart
                    )
                }
            }

            ScheduleMode.BLOCK_IN_WINDOWS -> {
                if (inAnyWindow) {
                    val resumeStr = formatRemainingTarget(now, matchedWindowEndRemaining!!)
                    ScheduleEvaluation(
                        isAllowed = false,
                        statusText = "专注禁娱时段",
                        nextTransitionText = "将于 $resumeStr 解除限制",
                        remainingMinutes = matchedWindowEndRemaining
                    )
                } else {
                    val nextBlock = findMinutesUntilNextWindowStart(rule.windows, currentDayIso, currentMinute)
                    val nextStr = nextBlock?.let { formatFutureLabel(now, it) + " 进入禁用" } ?: "全天可用"
                    ScheduleEvaluation(
                        isAllowed = true,
                        statusText = "当前可用",
                        nextTransitionText = nextStr,
                        remainingMinutes = nextBlock
                    )
                }
            }
        }
    }

    private fun findActiveWindowRemainingMinutes(
        windows: List<TimeWindow>,
        dayIso: Int,
        minuteOfDay: Int
    ): Int? {
        val yesterdayIso = previousDay(dayIso)
        var maxRemaining: Int? = null
        for (window in windows) {
            if (window.daysOfWeek.isEmpty()) continue
            val remaining = if (!window.isCrossMidnight) {
                // Normal same-day window: [start, end)
                if (dayIso in window.daysOfWeek && minuteOfDay >= window.startMinuteOfDay && minuteOfDay < window.endMinuteOfDay) {
                    window.endMinuteOfDay - minuteOfDay
                } else {
                    null
                }
            } else {
                // Cross-midnight window: either started today [start, 1440) or started yesterday [0, end)
                when {
                    dayIso in window.daysOfWeek && minuteOfDay >= window.startMinuteOfDay -> {
                        (MINUTES_PER_DAY - minuteOfDay) + window.endMinuteOfDay
                    }
                    yesterdayIso in window.daysOfWeek && minuteOfDay < window.endMinuteOfDay -> {
                        window.endMinuteOfDay - minuteOfDay
                    }
                    else -> null
                }
            }
            if (remaining != null && (maxRemaining == null || remaining > maxRemaining)) {
                maxRemaining = remaining
            }
        }
        return maxRemaining
    }

    private fun findMinutesUntilNextWindowStart(
        windows: List<TimeWindow>,
        dayIso: Int,
        minuteOfDay: Int
    ): Int? {
        var best: Int? = null
        for (dayOffset in 0..7) {
            val targetDay = ((dayIso - 1 + dayOffset) % 7) + 1
            for (window in windows) {
                if (targetDay !in window.daysOfWeek) continue
                val delta = dayOffset * MINUTES_PER_DAY + (window.startMinuteOfDay - minuteOfDay)
                if (delta > 0 && (best == null || delta < best)) {
                    best = delta
                }
            }
            if (best != null) break
        }
        return best
    }

    private fun formatRemainingTarget(now: ZonedDateTime, minutesAhead: Int): String {
        val target = now.plusMinutes(minutesAhead.toLong())
        return if (target.toLocalDate() == now.toLocalDate()) {
            target.format(TIME_FMT)
        } else {
            "次日 ${target.format(TIME_FMT)}"
        }
    }

    private fun formatFutureLabel(now: ZonedDateTime, minutesAhead: Int): String {
        val target = now.plusMinutes(minutesAhead.toLong())
        val dayDiff = target.toLocalDate().toEpochDay() - now.toLocalDate().toEpochDay()
        val timeText = target.format(TIME_FMT)
        return when (dayDiff) {
            0L -> "今日 $timeText"
            1L -> "明日 $timeText"
            else -> "周${TimeWindow.DAY_LABELS[target.dayOfWeek.value] ?: ""} $timeText"
        }
    }

    private fun previousDay(dayIso: Int): Int = if (dayIso == 1) 7 else dayIso - 1
}
