package com.motorcycletracker

import com.motorcycletracker.domain.oil.OilChangeEvaluator
import com.motorcycletracker.domain.oil.OilChangeStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OilChangeEvaluatorTest {
    @Test
    fun recognizesVixionModelWithManufacturerHyphenation() {
        assertTrue(OilChangeEvaluator.isVixionModel("3C1 V-IXION 150"))
        assertFalse(OilChangeEvaluator.isVixionModel("Honda Genio"))
    }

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
    fun productLimitBelowManufacturerIntervalBecomesTheRedBoundary() {
        assertEquals(
            OilChangeStatus.NEED_CHANGE,
            OilChangeEvaluator.evaluate(
                currentOdometerKm = 101_500,
                lastChangeOdometerKm = 100_000,
                productMaximumKm = 1_500
            ).status
        )
        val beyondLimit = OilChangeEvaluator.evaluate(
            currentOdometerKm = 101_501,
            lastChangeOdometerKm = 100_000,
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
    fun statusUsesWorstKnownAxisAndUnknownBaselineIsNotTreatedAsGood() {
        val combined = OilChangeEvaluator.evaluate(
            currentOdometerKm = 102_000,
            lastChangeOdometerKm = 100_000,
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
                baseOil = "Semi-Synthetic"
            ).status
        )
        assertEquals(
            OilChangeStatus.UNKNOWN_BASELINE,
            OilChangeEvaluator.evaluate(
                currentOdometerKm = 100_000,
                lastChangeOdometerKm = null,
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
            OilChangeEvaluator.evaluate(100_000, null).status
        )
    }

    private fun evaluateDistance(
        distance: Int,
        baseOil: String = "Semi-Synthetic"
    ) = OilChangeEvaluator.evaluate(
        currentOdometerKm = 100_000 + distance,
        lastChangeOdometerKm = 100_000,
        baseOil = baseOil,
        baselineDateEpochMillis = 0L,
        nowEpochMillis = 0L
    )

    private fun evaluateDays(days: Int, baseOil: String) = OilChangeEvaluator.evaluate(
        currentOdometerKm = 100_000,
        lastChangeOdometerKm = 100_000,
        baseOil = baseOil,
        baselineDateEpochMillis = 0L,
        nowEpochMillis = days * MILLIS_PER_DAY
    )

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
