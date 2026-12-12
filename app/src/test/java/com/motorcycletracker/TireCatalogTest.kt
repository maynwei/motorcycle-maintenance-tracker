package com.motorcycletracker

import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.TireCatalog
import com.motorcycletracker.data.seed.TireCatalogConfidence
import com.motorcycletracker.data.seed.TireCatalogFitment
import com.motorcycletracker.data.seed.TireCompound
import com.motorcycletracker.data.seed.TireFitmentRatingSource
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
        assertEquals(
            listOf(
                TireCatalogFitment(
                    TirePosition.FRONT,
                    "90/80-17 46S",
                    TireFitmentRatingSource.OWNER_CONFIRMED
                ),
                TireCatalogFitment(
                    TirePosition.REAR,
                    "130/70-17 62S",
                    TireFitmentRatingSource.PRODUCT_LISTING,
                    "tire_fitment_check_sidewall"
                )
            ),
            pirelli.fitments
        )
        assertEquals("S", pirelli.speedRating)
        assertEquals(180, pirelli.speedRatingMaxKmh)
        assertEquals(TireCatalogConfidence.OWNER_RECORDED, pirelli.confidence)
        assertTrue(pirelli.sourceReference.contains("Pirelli Diablo Rosso Sport listing"))

        val federal = TireCatalog.forModel(MotorcycleModelIds.HONDA_GENIO_110).single()
        assertEquals("Federal", federal.brand)
        assertEquals("FT 293", federal.model)
        assertEquals(TireCompound.HARD, federal.compound)
        assertEquals(20_000, federal.compound.defaultIntervalKm)
        assertEquals(
            listOf(
                TireCatalogFitment(
                    TirePosition.FRONT,
                    "100/90-12 59J",
                    TireFitmentRatingSource.OWNER_MANUAL
                ),
                TireCatalogFitment(
                    TirePosition.REAR,
                    "110/90-12 64J",
                    TireFitmentRatingSource.OWNER_MANUAL
                )
            ),
            federal.fitments
        )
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
