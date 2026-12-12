package com.motorcycletracker

import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.TireCatalog
import com.motorcycletracker.data.seed.TireCatalogConfidence
import com.motorcycletracker.data.seed.TireCompound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TireCatalogTest {
    @Test
    fun catalogContainsOwnerRecordedVixionAndOwnerConfirmedGenioFitment() {
        assertEquals(2, TireCatalog.products.size)
        val pirelli = TireCatalog.forModel(MotorcycleModelIds.YAMAHA_VIXION_3C1).single()
        assertEquals("Pirelli", pirelli.brand)
        assertEquals("Diablo Rosso Sport", pirelli.model)
        assertEquals(TireCompound.MEDIUM, pirelli.compound)
        assertEquals(15_000, pirelli.compound.defaultIntervalKm)
        assertEquals("S", pirelli.speedRating)
        assertEquals(180, pirelli.speedRatingMaxKmh)
        assertEquals(TireCatalogConfidence.OWNER_RECORDED, pirelli.confidence)
        assertTrue(pirelli.sourceReference.contains("Pirelli Diablo Rosso Sport listing"))

        val federal = TireCatalog.forModel(MotorcycleModelIds.HONDA_GENIO_110).single()
        assertEquals("Federal", federal.brand)
        assertEquals("FT 293", federal.model)
        assertEquals(TireCompound.HARD, federal.compound)
        assertEquals(20_000, federal.compound.defaultIntervalKm)
        assertEquals(null, federal.speedRating)
        assertEquals(null, federal.speedRatingMaxKmh)
        assertEquals(TireCatalogConfidence.OEM_CONFIRMED, federal.confidence)
        assertTrue(federal.sourceReference.contains("p. 105"))
        assertEquals("tire_federal_ft293", federal.imageResourceName)
        assertTrue(TireCatalog.forModel(null).isEmpty())
        assertFalse(TireCatalog.products.any {
            it.model == "FT 293" && it.confidence == TireCatalogConfidence.SUSPECTED_UNCONFIRMED
        })
    }
}
