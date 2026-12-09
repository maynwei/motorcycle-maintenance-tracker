package com.motorcycletracker

import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.seed.M8SeedCatalog
import com.motorcycletracker.data.seed.OilProductCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M8SeedCatalogTest {
    @Test
    fun catalogHasNineWetClutchProductsAndOfficialVixionRules() {
        assertEquals(9, OilProductCatalog.products.size)
        assertTrue(OilProductCatalog.products.all { it.wetClutchCompatible && it.jaso != "MB" })
        assertTrue(OilProductCatalog.products.all { it.oilMaxKm == null })

        val bike = M8SeedCatalog.initialVixion(1_000L)
        assertEquals("B 3515 TDL", bike.registrationNumber)
        assertEquals("2027-08-02", bike.registrationExpiryDate)
        assertEquals("130/70-17", bike.rearTireSize)

        val rules = M8SeedCatalog.manufacturerRules(1L)
        assertTrue(rules.isNotEmpty())
        assertTrue(rules.all { it.source == ScheduleSource.MANUFACTURER })
        assertTrue(rules.all { it.sourceReference == M8SeedCatalog.MANUAL_REFERENCE })
        assertTrue(rules.all { it.baselineOdometerKm == null && it.baselineDateEpochMillis == null })
        assertNotNull(rules.firstOrNull { it.componentName == "Engine Oil" })
        assertFalse(rules.any { it.componentName == "Oil Filter Cleaning" })
    }
}
