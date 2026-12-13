package com.motorcycletracker.domain.schedule

data class OtherComponentStatusSummary(
    val overdueCount: Int,
    val needAttentionCount: Int
) {
    companion object {
        fun from(statuses: Iterable<ScheduleStatus>) = OtherComponentStatusSummary(
            overdueCount = statuses.count { it == ScheduleStatus.OVERDUE },
            needAttentionCount = statuses.count { it == ScheduleStatus.NEED_ATTENTION }
        )
    }
}
