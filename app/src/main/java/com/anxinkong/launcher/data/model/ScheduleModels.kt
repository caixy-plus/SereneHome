package com.anxinkong.launcher.data.model

enum class ScheduleMode(val label: String, val description: String) {
    ALLOW_ONLY_IN_WINDOWS("仅在时段内可用", "未在设定时段内时自动暂停使用"),
    BLOCK_IN_WINDOWS("在时段内禁用", "到达设定时段时自动拦截进入")
}

/**
 * Single time window using minutes from midnight [0, 1439] and ISO day-of-week values [1=Mon .. 7=Sun].
 * When [endMinuteOfDay] <= [startMinuteOfDay], the window wraps across midnight into the next day.
 */
data class TimeWindow(
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val daysOfWeek: Set<Int> = ALL_DAYS
) {
    val isCrossMidnight: Boolean
        get() = endMinuteOfDay <= startMinuteOfDay

    fun formatRange(): String = "${formatMinute(startMinuteOfDay)}–${formatMinute(endMinuteOfDay)}" +
        if (isCrossMidnight) " (次日)" else ""

    fun formatDays(): String {
        return when {
            daysOfWeek.size == 7 -> "每天"
            daysOfWeek == WEEKDAYS -> "工作日"
            daysOfWeek == WEEKENDS -> "周末"
            else -> daysOfWeek.sorted().joinToString("、") { DAY_LABELS[it] ?: "$it" }
        }
    }

    companion object {
        val WEEKDAYS = setOf(1, 2, 3, 4, 5)
        val WEEKENDS = setOf(6, 7)
        val ALL_DAYS = setOf(1, 2, 3, 4, 5, 6, 7)

        val DAY_LABELS = mapOf(
            1 to "一",
            2 to "二",
            3 to "三",
            4 to "四",
            5 to "五",
            6 to "六",
            7 to "日"
        )

        fun formatMinute(minuteOfDay: Int): String {
            val normalized = ((minuteOfDay % 1440) + 1440) % 1440
            val hour = normalized / 60
            val minute = normalized % 60
            return "%02d:%02d".format(hour, minute)
        }
    }
}

data class AppScheduleRule(
    val packageName: String,
    val enabled: Boolean = true,
    val mode: ScheduleMode = ScheduleMode.ALLOW_ONLY_IN_WINDOWS,
    val windows: List<TimeWindow> = emptyList(),
    val allowEmergencyOverride: Boolean = true
)

data class ScheduleEvaluation(
    val isAllowed: Boolean,
    val statusText: String,
    val nextTransitionText: String,
    val remainingMinutes: Int? = null,
    val isEmergencyOverridden: Boolean = false
)

enum class SchedulePreset(
    val title: String,
    val subtitle: String,
    val mode: ScheduleMode,
    val windows: List<TimeWindow>
) {
    WORKDAY_REST(
        title = "工作日午休晚间",
        subtitle = "工作日 12:00–13:30 / 19:00–22:00 可用",
        mode = ScheduleMode.ALLOW_ONLY_IN_WINDOWS,
        windows = listOf(
            TimeWindow(12 * 60, 13 * 60 + 30, TimeWindow.WEEKDAYS),
            TimeWindow(19 * 60, 22 * 60, TimeWindow.WEEKDAYS),
            TimeWindow(9 * 60, 22 * 60, TimeWindow.WEEKENDS)
        )
    ),
    WEEKEND_ONLY(
        title = "仅周末畅玩",
        subtitle = "周六日 09:00–21:30 可用，工作日禁用",
        mode = ScheduleMode.ALLOW_ONLY_IN_WINDOWS,
        windows = listOf(
            TimeWindow(9 * 60, 21 * 60 + 30, TimeWindow.WEEKENDS)
        )
    ),
    FOCUS_WORK(
        title = "工作专注禁娱",
        subtitle = "工作日 09:00–12:00 / 14:00–18:00 禁用",
        mode = ScheduleMode.BLOCK_IN_WINDOWS,
        windows = listOf(
            TimeWindow(9 * 60, 12 * 60, TimeWindow.WEEKDAYS),
            TimeWindow(14 * 60, 18 * 60, TimeWindow.WEEKDAYS)
        )
    ),
    NIGHT_GUARD(
        title = "夜间防沉迷",
        subtitle = "每天 23:00–次日 07:00 自动禁用",
        mode = ScheduleMode.BLOCK_IN_WINDOWS,
        windows = listOf(
            TimeWindow(23 * 60, 7 * 60, TimeWindow.ALL_DAYS)
        )
    )
}
