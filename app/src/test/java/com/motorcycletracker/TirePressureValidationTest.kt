package com.motorcycletracker

import com.motorcycletracker.domain.tire.TirePressureConverter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TirePressureValidationTest {
    @Test
    fun pressureRangesRejectUnreasonableValues() {
        assertFalse(TirePressureConverter.isValidPsi(10))
        assertTrue(TirePressureConverter.isValidPsi(29))
        assertFalse(TirePressureConverter.isValidPsi(81))
        assertFalse(TirePressureConverter.isValidKpa(74))
        assertTrue(TirePressureConverter.isValidKpa(200))
    }
}
