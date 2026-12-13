package com.motorcycletracker

import com.motorcycletracker.domain.schedule.OtherComponentStatusSummary
import com.motorcycletracker.domain.schedule.ScheduleStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class OtherComponentStatusSummaryTest {
    @Test
    fun countsOnlyOverdueAndNeedAttentionStatuses() {
        val summary = OtherComponentStatusSummary.from(
            listOf(
                ScheduleStatus.OVERDUE,
                ScheduleStatus.NEED_ATTENTION,
                ScheduleStatus.DUE_SOON,
                ScheduleStatus.OK,
                ScheduleStatus.UNKNOWN_BASELINE,
                ScheduleStatus.OVERDUE
            )
        )

        assertEquals(2, summary.overdueCount)
        assertEquals(1, summary.needAttentionCount)
    }

    @Test
    fun emptyStatusesHaveNoAlerts() {
        assertEquals(
            OtherComponentStatusSummary(overdueCount = 0, needAttentionCount = 0),
            OtherComponentStatusSummary.from(emptyList())
        )
    }
}
