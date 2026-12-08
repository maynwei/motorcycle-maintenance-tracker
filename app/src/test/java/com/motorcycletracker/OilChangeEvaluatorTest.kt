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
    fun evaluatesPersonalTargetAndManufacturerLimitBoundaries() {
        assertEquals(
            OilChangeStatus.GOOD,
            OilChangeEvaluator.evaluate(101_999, 100_000).status
        )
        assertEquals(
            OilChangeStatus.NEED_CHANGE,
            OilChangeEvaluator.evaluate(102_000, 100_000).status
        )
        assertEquals(
            OilChangeStatus.NEED_CHANGE,
            OilChangeEvaluator.evaluate(102_001, 100_000).status
        )
        assertEquals(
            OilChangeStatus.NEED_CHANGE,
            OilChangeEvaluator.evaluate(103_000, 100_000).status
        )
        assertEquals(
            OilChangeStatus.OVERDUE,
            OilChangeEvaluator.evaluate(103_001, 100_000).status
        )
    }

    @Test
    fun respectsProductMaximumAndReportsUnknownServiceBaseline() {
        val limitedOil = OilChangeEvaluator.evaluate(
            currentOdometerKm = 101_501,
            lastChangeOdometerKm = 100_000,
            personalTargetKm = 2_000,
            manufacturerIntervalKm = 3_000,
            productMaximumKm = 1_500
        )
        assertEquals(OilChangeStatus.OVERDUE, limitedOil.status)
        assertEquals(1_500, limitedOil.effectiveMaximumKm)

        assertEquals(
            OilChangeStatus.UNKNOWN_BASELINE,
            OilChangeEvaluator.evaluate(100_000, null).status
        )
    }
}
