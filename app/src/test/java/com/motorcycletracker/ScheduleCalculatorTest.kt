package com.motorcycletracker

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.domain.schedule.DueTrigger
import com.motorcycletracker.domain.schedule.ScheduleCalculator
import com.motorcycletracker.domain.schedule.ScheduleStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ScheduleCalculatorTest {

    private val jakartaZone: ZoneId = ZoneId.of("Asia/Jakarta")

    private fun epochAt(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(jakartaZone).toInstant().toEpochMilli()

    @Test
    fun distanceRule_evaluatesOkDueSoonAndOverdue() {
        val rule = MaintenanceRuleEntity(
            id = 1L,
            motorcycleId = 1L,
            componentName = "Drive Chain",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.DISTANCE,
            intervalKm = 15_000,
            source = ScheduleSource.GENERIC,
            baselineOdometerKm = 10_000
        )

        val okEval = ScheduleCalculator.evaluate(rule, currentOdometerKm = 20_000, currentEpochMillis = epochAt(2026, 6, 1))
        assertEquals(ScheduleStatus.OK, okEval.status)
        assertEquals(DueTrigger.DISTANCE, okEval.dueTrigger)
        assertEquals(25_000, okEval.nextDueKm)
        assertEquals(5_000, okEval.remainingKm)

        val dueSoonEval = ScheduleCalculator.evaluate(rule, currentOdometerKm = 24_600, currentEpochMillis = epochAt(2026, 6, 1))
        assertEquals(ScheduleStatus.DUE_SOON, dueSoonEval.status)
        assertEquals(400, dueSoonEval.remainingKm)

        val overdueBoundary = ScheduleCalculator.evaluate(rule, currentOdometerKm = 25_000, currentEpochMillis = epochAt(2026, 6, 1))
        assertEquals(ScheduleStatus.OVERDUE, overdueBoundary.status)
        assertEquals(0, overdueBoundary.remainingKm)

        val overduePast = ScheduleCalculator.evaluate(rule, currentOdometerKm = 25_400, currentEpochMillis = epochAt(2026, 6, 1))
        assertEquals(ScheduleStatus.OVERDUE, overduePast.status)
        assertEquals(-400, overduePast.remainingKm)
    }

    @Test
    fun timeRule_evaluatesNextDueDateAcrossCalendarDays() {
        val baseline = epochAt(2026, 1, 1)
        val rule = MaintenanceRuleEntity(
            id = 2L,
            motorcycleId = 1L,
            componentName = "Brake Fluid",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.TIME,
            intervalDays = 180,
            source = ScheduleSource.CUSTOM,
            baselineDateEpochMillis = baseline
        )

        val okEval = ScheduleCalculator.evaluate(rule, currentOdometerKm = 12_000, currentEpochMillis = epochAt(2026, 3, 1))
        assertEquals(ScheduleStatus.OK, okEval.status)
        assertEquals(DueTrigger.TIME, okEval.dueTrigger)
        assertEquals(LocalDate.of(2026, 6, 30), okEval.nextDueDate)
        assertEquals(121L, okEval.remainingDays)

        val dueSoonEval = ScheduleCalculator.evaluate(rule, currentOdometerKm = 12_000, currentEpochMillis = epochAt(2026, 6, 20))
        assertEquals(ScheduleStatus.DUE_SOON, dueSoonEval.status)
        assertEquals(10L, dueSoonEval.remainingDays)

        val overdueEval = ScheduleCalculator.evaluate(rule, currentOdometerKm = 12_000, currentEpochMillis = epochAt(2026, 7, 5))
        assertEquals(ScheduleStatus.OVERDUE, overdueEval.status)
        assertEquals(-5L, overdueEval.remainingDays)
    }

    @Test
    fun hybridRule_triggersWhicheverConditionOccursFirst() {
        val rule = MaintenanceRuleEntity(
            id = 3L,
            motorcycleId = 1L,
            componentName = "Engine Oil",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.HYBRID,
            intervalKm = 2_000,
            intervalDays = 60,
            source = ScheduleSource.GENERIC,
            baselineOdometerKm = 30_000,
            baselineDateEpochMillis = epochAt(2026, 1, 1)
        )

        val distanceFirst = ScheduleCalculator.evaluate(
            rule = rule,
            currentOdometerKm = 32_100,
            currentEpochMillis = epochAt(2026, 1, 15)
        )
        assertEquals(ScheduleStatus.OVERDUE, distanceFirst.status)
        assertEquals(DueTrigger.DISTANCE, distanceFirst.dueTrigger)

        val timeFirst = ScheduleCalculator.evaluate(
            rule = rule,
            currentOdometerKm = 30_500,
            currentEpochMillis = epochAt(2026, 3, 5)
        )
        assertEquals(ScheduleStatus.OVERDUE, timeFirst.status)
        assertEquals(DueTrigger.TIME, timeFirst.dueTrigger)

        val bothOverdue = ScheduleCalculator.evaluate(
            rule = rule,
            currentOdometerKm = 32_500,
            currentEpochMillis = epochAt(2026, 3, 10)
        )
        assertEquals(ScheduleStatus.OVERDUE, bothOverdue.status)
        assertEquals(DueTrigger.BOTH, bothOverdue.dueTrigger)
    }

    @Test
    fun unknownBaseline_neverReportsOkAndPreservesNullDueFields() {
        val rule = MaintenanceRuleEntity(
            id = 4L,
            motorcycleId = 1L,
            componentName = "Spark Plug",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.HYBRID,
            intervalKm = 8_000,
            intervalDays = 365,
            source = ScheduleSource.GENERIC,
            baselineOdometerKm = null,
            baselineDateEpochMillis = null
        )

        val eval = ScheduleCalculator.evaluate(
            rule = rule,
            currentOdometerKm = 42_000,
            currentEpochMillis = epochAt(2026, 12, 7)
        )
        assertEquals(ScheduleStatus.UNKNOWN_BASELINE, eval.status)
        assertEquals(DueTrigger.NONE, eval.dueTrigger)
        assertNull(eval.nextDueKm)
        assertNull(eval.remainingKm)
        assertNull(eval.nextDueDate)
        assertNull(eval.remainingDays)
    }

    @Test
    fun hybridPartialBaseline_neverSilentlyReportsOk() {
        val ruleMissingDate = MaintenanceRuleEntity(
            id = 5L,
            motorcycleId = 1L,
            componentName = "Gear Oil",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.HYBRID,
            intervalKm = 4_000,
            intervalDays = 120,
            source = ScheduleSource.GENERIC,
            baselineOdometerKm = 10_000,
            baselineDateEpochMillis = null
        )

        val okDistanceOnly = ScheduleCalculator.evaluate(
            rule = ruleMissingDate,
            currentOdometerKm = 11_000,
            currentEpochMillis = epochAt(2026, 6, 1)
        )
        assertEquals(ScheduleStatus.UNKNOWN_BASELINE, okDistanceOnly.status)

        val overdueDistance = ScheduleCalculator.evaluate(
            rule = ruleMissingDate,
            currentOdometerKm = 14_200,
            currentEpochMillis = epochAt(2026, 6, 1)
        )
        assertEquals(ScheduleStatus.OVERDUE, overdueDistance.status)
        assertEquals(DueTrigger.DISTANCE, overdueDistance.dueTrigger)
    }

    @Test
    fun distanceTier_evaluatesTargetAttentionLimitAndLegacyFallback() {
        val rule = MaintenanceRuleEntity(
            id = 6L,
            motorcycleId = 1L,
            componentName = "Drive Chain",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.DISTANCE,
            intervalKm = 1_000,
            personalTargetKm = 200,
            limitKm = 1_000,
            source = ScheduleSource.CUSTOM,
            baselineOdometerKm = 1_000
        )

        assertEquals(
            ScheduleStatus.OK,
            ScheduleCalculator.evaluate(rule, 1_199, epochAt(2026, 1, 1)).status
        )
        assertEquals(
            ScheduleStatus.DUE_SOON,
            ScheduleCalculator.evaluate(rule, 1_200, epochAt(2026, 1, 1)).status
        )
        assertEquals(
            ScheduleStatus.NEED_ATTENTION,
            ScheduleCalculator.evaluate(rule, 2_000, epochAt(2026, 1, 1)).status
        )
        assertEquals(
            ScheduleStatus.OVERDUE,
            ScheduleCalculator.evaluate(rule, 3_001, epochAt(2026, 1, 1)).status
        )

        val legacy = rule.copy(personalTargetKm = null, limitKm = null)
        assertEquals(
            ScheduleStatus.DUE_SOON,
            ScheduleCalculator.evaluate(legacy, 1_500, epochAt(2026, 1, 1)).status
        )
        assertEquals(
            ScheduleStatus.OVERDUE,
            ScheduleCalculator.evaluate(legacy, 2_000, epochAt(2026, 1, 1)).status
        )
    }

    @Test
    fun timeTier_evaluatesTargetAttentionLimitAndUnknownBaseline() {
        val baseline = epochAt(2026, 1, 1)
        val rule = MaintenanceRuleEntity(
            id = 7L,
            motorcycleId = 1L,
            componentName = "Brake Fluid",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.TIME,
            intervalDays = 60,
            personalTargetDays = 30,
            limitDays = 90,
            source = ScheduleSource.CUSTOM,
            baselineDateEpochMillis = baseline
        )

        assertEquals(
            ScheduleStatus.OK,
            ScheduleCalculator.evaluate(rule, 12_000, epochAt(2026, 1, 30)).status
        )
        assertEquals(
            ScheduleStatus.DUE_SOON,
            ScheduleCalculator.evaluate(rule, 12_000, epochAt(2026, 1, 31)).status
        )
        assertEquals(
            ScheduleStatus.NEED_ATTENTION,
            ScheduleCalculator.evaluate(rule, 12_000, epochAt(2026, 3, 2)).status
        )
        assertEquals(
            ScheduleStatus.OVERDUE,
            ScheduleCalculator.evaluate(rule, 12_000, epochAt(2026, 4, 2)).status
        )

        val unknown = rule.copy(baselineDateEpochMillis = null)
        assertEquals(
            ScheduleStatus.UNKNOWN_BASELINE,
            ScheduleCalculator.evaluate(unknown, 12_000, epochAt(2026, 4, 2)).status
        )
    }

    @Test
    fun hybridTier_usesMostUrgentKnownAxis() {
        val rule = MaintenanceRuleEntity(
            id = 8L,
            motorcycleId = 1L,
            componentName = "Hybrid Component",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.HYBRID,
            intervalKm = 1_000,
            intervalDays = 60,
            personalTargetKm = 500,
            personalTargetDays = 30,
            limitKm = 2_000,
            limitDays = 90,
            source = ScheduleSource.CUSTOM,
            baselineOdometerKm = 10_000,
            baselineDateEpochMillis = epochAt(2026, 1, 1)
        )

        val distanceAttention = ScheduleCalculator.evaluate(
            rule,
            currentOdometerKm = 11_500,
            currentEpochMillis = epochAt(2026, 1, 20)
        )
        assertEquals(ScheduleStatus.NEED_ATTENTION, distanceAttention.status)
        assertEquals(DueTrigger.DISTANCE, distanceAttention.dueTrigger)

        val timeOverdue = ScheduleCalculator.evaluate(
            rule,
            currentOdometerKm = 10_500,
            currentEpochMillis = epochAt(2026, 4, 2)
        )
        assertEquals(ScheduleStatus.OVERDUE, timeOverdue.status)
        assertEquals(DueTrigger.TIME, timeOverdue.dueTrigger)
    }
}
