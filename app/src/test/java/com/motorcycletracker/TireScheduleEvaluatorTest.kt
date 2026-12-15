package com.motorcycletracker

import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.domain.schedule.DueTrigger
import com.motorcycletracker.domain.schedule.ScheduleStatus
import com.motorcycletracker.domain.tire.TireScheduleEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class TireScheduleEvaluatorTest {
    @Test
    fun unknownInstallationOdometer_keepsDistanceAxisUnknown_butCalculatesDotAge() {
        val tire = tire(dotWeek = 50, dotYear = 2021, installedAtOdometerKm = null)

        val result = TireScheduleEvaluator.evaluate(
            tires = listOf(tire),
            currentOdometerKm = 12_000,
            today = LocalDate.of(2026, 10, 27)
        )

        val front = result.positions.single { it.position == TirePosition.FRONT }
        assertEquals(ScheduleStatus.UNKNOWN_BASELINE, front.distance.status)
        assertEquals(ScheduleStatus.DUE_SOON, front.age.status)
        assertEquals(ScheduleStatus.DUE_SOON, result.status)
        assertEquals(DueTrigger.TIME, result.dueTrigger)
        assertNull(front.distance.remainingKm)
        assertEquals(
            TireScheduleEvaluator.dotWeekStartDate(50, 2021)!!
                .plusDays(TireScheduleEvaluator.REPLACEMENT_AGE_DAYS.toLong()),
            front.age.dueDate
        )
        assertEquals(
            ChronoUnit.DAYS.between(LocalDate.of(2026, 10, 27), front.age.dueDate),
            front.age.remainingDays
        )
    }

    @Test
    fun modelIntervalsDriveGenioDueSoonAndVixionGoodStatuses() {
        val today = LocalDate.of(2026, 12, 12)
        val genioTires = listOf(
            tire(TirePosition.FRONT, dotWeek = 14, dotYear = 2022, installedAtOdometerKm = 0),
            tire(TirePosition.REAR, dotWeek = 14, dotYear = 2022, installedAtOdometerKm = 0)
        )

        val genio = TireScheduleEvaluator.evaluate(
            tires = genioTires,
            currentOdometerKm = 15_547,
            today = today,
            intervalKm = 20_000,
            intervalDays = 1_825
        )

        assertEquals(ScheduleStatus.DUE_SOON, genio.status)
        assertEquals(LocalDate.of(2027, 4, 3), genio.nextDueDate)
        assertEquals(
            ChronoUnit.DAYS.between(today, requireNotNull(genio.nextDueDate)),
            genio.remainingDays
        )
        assertTrue(genio.positions.all { it.distance.status == ScheduleStatus.OK })
        assertEquals(4_453, genio.remainingKm)

        val vixion = TireScheduleEvaluator.evaluate(
            tires = listOf(
                tire(TirePosition.FRONT, dotWeek = 13, dotYear = 2025, installedAtOdometerKm = 10_000),
                tire(TirePosition.REAR, dotWeek = 14, dotYear = 2025, installedAtOdometerKm = 10_000)
            ),
            currentOdometerKm = 15_547,
            today = today,
            intervalKm = 15_000,
            intervalDays = 1_825
        )

        assertEquals(ScheduleStatus.OK, vixion.status)
    }

    @Test
    fun distanceWarningStartsAtConfiguredWindowAndExactLimitIsOverdue() {
        val tire = tire(dotWeek = null, dotYear = null, installedAtOdometerKm = 20_000)

        val outsideWindow = TireScheduleEvaluator.evaluate(
            listOf(tire),
            currentOdometerKm = 28_499,
            today = LocalDate.of(2026, 1, 1)
        )
        val atWarningBoundary = TireScheduleEvaluator.evaluate(
            listOf(tire),
            currentOdometerKm = 28_500,
            today = LocalDate.of(2026, 1, 1)
        )
        val atLimit = TireScheduleEvaluator.evaluate(
            listOf(tire),
            currentOdometerKm = 30_000,
            today = LocalDate.of(2026, 1, 1)
        )

        assertEquals(ScheduleStatus.UNKNOWN_BASELINE, outsideWindow.status)
        assertEquals(ScheduleStatus.DUE_SOON, atWarningBoundary.status)
        assertEquals(DueTrigger.DISTANCE, atWarningBoundary.dueTrigger)
        assertEquals(ScheduleStatus.OVERDUE, atLimit.status)
    }

    @Test
    fun unknownDotAndInstallationOdometerRemainUnknown() {
        val result = TireScheduleEvaluator.evaluate(
            tires = emptyList(),
            currentOdometerKm = 0,
            today = LocalDate.of(2026, 1, 1)
        )

        assertEquals(ScheduleStatus.UNKNOWN_BASELINE, result.status)
        assertEquals(DueTrigger.NONE, result.dueTrigger)
        assertTrue(result.positions.all {
            it.distance.status == ScheduleStatus.UNKNOWN_BASELINE &&
                it.age.status == ScheduleStatus.UNKNOWN_BASELINE
        })
    }

    @Test
    fun dotWeekUsesIsoWeekMondayAndMapsWeek53ToYearEnd() {
        assertEquals(LocalDate.of(2022, 4, 25), TireScheduleEvaluator.dotWeekStartDate(17, 2022))
        assertEquals(LocalDate.of(2021, 12, 27), TireScheduleEvaluator.dotWeekStartDate(53, 2021))
    }

    private fun tire(
        position: TirePosition = TirePosition.FRONT,
        dotWeek: Int?,
        dotYear: Int?,
        installedAtOdometerKm: Int?
    ) = MotorcycleTireEntity(
        motorcycleId = 1L,
        position = position,
        brand = null,
        model = null,
        tireSize = null,
        dotWeek = dotWeek,
        dotYear = dotYear,
        installedAtOdometerKm = installedAtOdometerKm,
        installedAtEpochMillis = null
    )
}
