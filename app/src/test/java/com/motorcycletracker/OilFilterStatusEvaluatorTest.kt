package com.motorcycletracker

import com.motorcycletracker.domain.oil.OilFilterStatusEvaluator
import com.motorcycletracker.domain.schedule.ScheduleStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class OilFilterStatusEvaluatorTest {
    @Test
    fun separatesPersonalReminderFromManufacturerMaximum() {
        assertEquals(ScheduleStatus.OK, OilFilterStatusEvaluator.evaluate(3_999, 0, 10_000))
        assertEquals(ScheduleStatus.DUE_SOON, OilFilterStatusEvaluator.evaluate(4_000, 0, 10_000))
        assertEquals(ScheduleStatus.DUE_SOON, OilFilterStatusEvaluator.evaluate(10_000, 0, 10_000))
        assertEquals(ScheduleStatus.OVERDUE, OilFilterStatusEvaluator.evaluate(10_001, 0, 10_000))
    }

    @Test
    fun missingBaselineOrManufacturerLimitRemainsUnknown() {
        assertEquals(ScheduleStatus.UNKNOWN_BASELINE, OilFilterStatusEvaluator.evaluate(5_000, null, 10_000))
        assertEquals(ScheduleStatus.UNKNOWN_BASELINE, OilFilterStatusEvaluator.evaluate(5_000, 0, null))
    }
}
