package com.motorcycletracker

import com.motorcycletracker.domain.oil.OilChangeEvaluator
import com.motorcycletracker.domain.oil.OilChangeStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class OilChangeEvaluatorTest {
    @Test
    fun evaluatesPersonalManufacturerAndSemiSyntheticLimitBoundaries() {
        assertEquals(OilChangeStatus.GOOD, evaluateDistance(1_999).status)
        assertEquals(OilChangeStatus.NEED_CHANGE, evaluateDistance(2_000).status)
        assertEquals(OilChangeStatus.NEED_CHANGE, evaluateDistance(2_001).status)
        assertEquals(OilChangeStatus.NEED_CHANGE, evaluateDistance(3_000).status)
        assertEquals(OilChangeStatus.NEED_ATTENTION, evaluateDistance(3_001).status)
        assertEquals(OilChangeStatus.NEED_ATTENTION, evaluateDistance(5_000).status)
        assertEquals(OilChangeStatus.OVERDUE, evaluateDistance(5_001).status)
    }

    @Test
    fun fullSyntheticLimitExtendsAttentionButNotManufacturerBoundary() {
        assertEquals(
            OilChangeStatus.NEED_ATTENTION,
            evaluateDistance(3_001, baseOil = "Full Synthetic").status
        )
        assertEquals(
            OilChangeStatus.NEED_ATTENTION,
            evaluateDistance(10_000, baseOil = "Full Synthetic").status
        )
        assertEquals(
            OilChangeStatus.OVERDUE,
            evaluateDistance(10_001, baseOil = "Full Synthetic").status
        )
    }

    @Test
    fun usesTheManufacturerIntervalProvidedByEachModel() {
        val vixionAt3_500 = evaluateDistance(
            distance = 3_500,
            personalTargetKm = 2_000,
            manufacturerIntervalKm = 3_000
        )
        val genioAt3_500 = evaluateDistance(
            distance = 3_500,
            personalTargetKm = 3_000,
            manufacturerIntervalKm = 4_000
        )
        val genioPast4_000 = evaluateDistance(
            distance = 4_001,
            personalTargetKm = 3_000,
            manufacturerIntervalKm = 4_000
        )

        assertEquals(OilChangeStatus.NEED_ATTENTION, vixionAt3_500.status)
        assertEquals(OilChangeStatus.NEED_CHANGE, genioAt3_500.status)
        assertEquals(OilChangeStatus.NEED_ATTENTION, genioPast4_000.status)
    }

    @Test
    fun productLimitBelowManufacturerIntervalBecomesTheRedBoundary() {
        assertEquals(
            OilChangeStatus.NEED_CHANGE,
            OilChangeEvaluator.evaluate(
                currentOdometerKm = 101_500,
                lastChangeOdometerKm = 100_000,
                personalTargetKm = 2_000,
                manufacturerIntervalKm = 3_000,
                productMaximumKm = 1_500
            ).status
        )
        val beyondLimit = OilChangeEvaluator.evaluate(
            currentOdometerKm = 101_501,
            lastChangeOdometerKm = 100_000,
            personalTargetKm = 2_000,
            manufacturerIntervalKm = 3_000,
            productMaximumKm = 1_500
        )
        assertEquals(OilChangeStatus.OVERDUE, beyondLimit.status)
        assertEquals(1_500, beyondLimit.effectiveMaximumKm)
    }

    @Test
    fun evaluatesGenericTimeBoundariesForSemiAndFullSyntheticOil() {
        assertEquals(
            OilChangeStatus.NEED_ATTENTION,
            evaluateDays(119, baseOil = "Semi-Synthetic").status
        )
        assertEquals(
            OilChangeStatus.NEED_ATTENTION,
            evaluateDays(120, baseOil = "Semi-Synthetic").status
        )
        assertEquals(
            OilChangeStatus.OVERDUE,
            evaluateDays(121, baseOil = "Semi-Synthetic").status
        )
        assertEquals(
            OilChangeStatus.NEED_ATTENTION,
            evaluateDays(179, baseOil = "Full Synthetic").status
        )
        assertEquals(
            OilChangeStatus.NEED_ATTENTION,
            evaluateDays(180, baseOil = "Full Synthetic").status
        )
        assertEquals(
            OilChangeStatus.OVERDUE,
            evaluateDays(181, baseOil = "Full Synthetic").status
        )
    }

    @Test
    fun genericSemiSyntheticTimeLimitStillAppliesAlongsideGenioDistanceInterval() {
        val afterGenericLimit = OilChangeEvaluator.evaluate(
            currentOdometerKm = 100_000,
            lastChangeOdometerKm = 100_000,
            personalTargetKm = 3_000,
            manufacturerIntervalKm = 4_000,
            manufacturerIntervalDays = 180,
            baseOil = "Semi-Synthetic",
            baselineDateEpochMillis = 0L,
            nowEpochMillis = 121 * MILLIS_PER_DAY
        )

        assertEquals(OilChangeStatus.OVERDUE, afterGenericLimit.status)
        assertEquals(5_000, afterGenericLimit.effectiveMaximumKm)
    }

    @Test
    fun usesTheLowerOfManufacturerAndGenericTimeLimits() {
        assertEquals(
            OilChangeStatus.NEED_ATTENTION,
            evaluateDays(
                days = 120,
                baseOil = "Full Synthetic",
                manufacturerIntervalDays = 120
            ).status
        )
        assertEquals(
            OilChangeStatus.OVERDUE,
            evaluateDays(
                days = 121,
                baseOil = "Full Synthetic",
                manufacturerIntervalDays = 120
            ).status
        )
        assertEquals(
            OilChangeStatus.OVERDUE,
            evaluateDays(
                days = 121,
                baseOil = "Semi-Synthetic",
                manufacturerIntervalDays = 180
            ).status
        )
    }

    @Test
    fun statusUsesWorstKnownAxisAndUnknownBaselineIsNotTreatedAsGood() {
        val combined = OilChangeEvaluator.evaluate(
            currentOdometerKm = 102_000,
            lastChangeOdometerKm = 100_000,
            personalTargetKm = 2_000,
            manufacturerIntervalKm = 3_000,
            baseOil = "Semi-Synthetic",
            baselineDateEpochMillis = 0L,
            nowEpochMillis = 119 * MILLIS_PER_DAY
        )
        assertEquals(OilChangeStatus.NEED_ATTENTION, combined.status)

        assertEquals(
            OilChangeStatus.UNKNOWN_BASELINE,
            OilChangeEvaluator.evaluate(
                currentOdometerKm = 100_000,
                lastChangeOdometerKm = 100_000,
                personalTargetKm = 2_000,
                manufacturerIntervalKm = 3_000,
                baseOil = "Semi-Synthetic"
            ).status
        )
        assertEquals(
            OilChangeStatus.UNKNOWN_BASELINE,
            OilChangeEvaluator.evaluate(
                currentOdometerKm = 100_000,
                lastChangeOdometerKm = null,
                personalTargetKm = 2_000,
                manufacturerIntervalKm = 3_000,
                baseOil = "Semi-Synthetic",
                baselineDateEpochMillis = 0L,
                nowEpochMillis = 0L
            ).status
        )
    }

    @Test
    fun reportsUnknownServiceHistoryWithoutProductType() {
        assertEquals(
            OilChangeStatus.UNKNOWN_BASELINE,
            OilChangeEvaluator.evaluate(
                currentOdometerKm = 100_000,
                lastChangeOdometerKm = null,
                personalTargetKm = 2_000,
                manufacturerIntervalKm = null
            ).status
        )
    }

    private fun evaluateDistance(
        distance: Int,
        baseOil: String = "Semi-Synthetic",
        personalTargetKm: Int = 2_000,
        manufacturerIntervalKm: Int? = 3_000
    ) = OilChangeEvaluator.evaluate(
        currentOdometerKm = 100_000 + distance,
        lastChangeOdometerKm = 100_000,
        personalTargetKm = personalTargetKm,
        manufacturerIntervalKm = manufacturerIntervalKm,
        baseOil = baseOil,
        baselineDateEpochMillis = 0L,
        nowEpochMillis = 0L
    )

    private fun evaluateDays(
        days: Int,
        baseOil: String,
        manufacturerIntervalDays: Int? = null
    ) = OilChangeEvaluator.evaluate(
        currentOdometerKm = 100_000,
        lastChangeOdometerKm = 100_000,
        personalTargetKm = 2_000,
        manufacturerIntervalKm = 3_000,
        manufacturerIntervalDays = manufacturerIntervalDays,
        baseOil = baseOil,
        baselineDateEpochMillis = 0L,
        nowEpochMillis = days * MILLIS_PER_DAY
    )

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
