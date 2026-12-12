package com.motorcycletracker

import com.motorcycletracker.domain.tire.TirePressureConverter
import org.junit.Assert.assertEquals
import org.junit.Test

class TirePressureConverterTest {
    @Test
    fun convertsKilopascalsToNearestWholePsi() {
        assertEquals(25, TirePressureConverter.psiFromKpa(175))
        assertEquals(29, TirePressureConverter.psiFromKpa(200))
        assertEquals(33, TirePressureConverter.psiFromKpa(225))
        assertEquals(15, TirePressureConverter.psiFromKpa(100))
    }
}
