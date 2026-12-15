package com.motorcycletracker

import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.TireCatalog
import com.motorcycletracker.data.seed.TireFitmentRatingSource
import com.motorcycletracker.domain.tire.TireFitmentRatingMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TireFitmentRatingMatcherTest {
    @Test
    fun matchesRecordedVixionPirelliAndGenioFederalFitmentsPerPosition() {
        val vixion = motorcycle(
            id = 1L,
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            frontBrand = "Pirelli Diablo Rosso Sport",
            frontSize = "90/80-17",
            rearBrand = "Pirelli Diablo Rosso Sport",
            rearSize = "130/70-17"
        )
        val vixionTires = listOf(
            installedTire(
                vixion.id,
                TirePosition.FRONT,
                "Pirelli",
                "Diablo Rosso Sport",
                "90/80-17"
            ),
            installedTire(
                vixion.id,
                TirePosition.REAR,
                "Pirelli",
                "Diablo Rosso Sport",
                "130/70-17"
            )
        )
        val vixionFront = TireFitmentRatingMatcher.match(
            vixion,
            TirePosition.FRONT,
            vixionTires
        )!!
        val vixionRear = TireFitmentRatingMatcher.match(
            vixion,
            TirePosition.REAR,
            vixionTires
        )!!
        assertEquals("46S", vixionFront.rating.code)
        assertEquals(159, vixionFront.rating.maxLoadKg)
        assertEquals(TireFitmentRatingSource.OWNER_CONFIRMED, vixionFront.fitment.ratingSource)
        assertEquals("62S", vixionRear.rating.code)
        assertEquals(265, vixionRear.rating.maxLoadKg)
        assertEquals(TireFitmentRatingSource.PRODUCT_LISTING, vixionRear.fitment.ratingSource)

        val genio = motorcycle(
            id = 2L,
            modelId = MotorcycleModelIds.HONDA_GENIO_110,
            frontBrand = "Federal",
            frontSize = "100/90-12 59J",
            rearBrand = "Federal",
            rearSize = "110/90-12 64J"
        )
        val genioTires = listOf(
            installedTire(
                genio.id,
                TirePosition.FRONT,
                "Federal",
                "FT 293",
                "100/90-12 59J"
            ),
            installedTire(
                genio.id,
                TirePosition.REAR,
                "Federal",
                "FT 293",
                "110/90-12 64J"
            )
        )
        val genioFront = TireFitmentRatingMatcher.match(
            genio,
            TirePosition.FRONT,
            genioTires
        )!!
        val genioRear = TireFitmentRatingMatcher.match(
            genio,
            TirePosition.REAR,
            genioTires
        )!!
        assertEquals("59J", genioFront.rating.code)
        assertEquals(243, genioFront.rating.maxLoadKg)
        assertEquals(TireFitmentRatingSource.OWNER_MANUAL, genioFront.fitment.ratingSource)
        assertEquals("64J", genioRear.rating.code)
        assertEquals(280, genioRear.rating.maxLoadKg)
        assertEquals(TireFitmentRatingSource.OWNER_MANUAL, genioRear.fitment.ratingSource)
    }

    @Test
    fun acceptsMatchingRecordedRatingAndRejectsDifferentRatingOrBaseSize() {
        val vixion = motorcycle(
            id = 1L,
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            frontBrand = null,
            frontSize = null,
            rearBrand = null,
            rearSize = null
        )
        val front = installedTire(
            motorcycleId = vixion.id,
            position = TirePosition.FRONT,
            brand = "Pirelli",
            model = "Diablo Rosso Sport",
            tireSize = "90/80-17 46S"
        )
        assertEquals(
            "46S",
            TireFitmentRatingMatcher.match(vixion, TirePosition.FRONT, listOf(front))
                ?.rating?.code
        )
        assertNull(
            TireFitmentRatingMatcher.match(
                vixion,
                TirePosition.FRONT,
                listOf(front.copy(tireSize = "90/80-17 50S"))
            )
        )
        assertNull(
            TireFitmentRatingMatcher.match(
                vixion,
                TirePosition.FRONT,
                listOf(front.copy(tireSize = "90/90-17 46S"))
            )
        )
    }

    @Test
    fun prefersPositionedTireRecordAndHidesUnknownProductOrSize() {
        val vixion = motorcycle(
            id = 1L,
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            frontBrand = null,
            frontSize = null,
            rearBrand = null,
            rearSize = null
        )
        val front = installedTire(
            motorcycleId = vixion.id,
            position = TirePosition.FRONT,
            brand = "Pirelli",
            model = "Diablo Rosso Sport",
            tireSize = "90/80-17 46S"
        )
        assertEquals(
            "46S",
            TireFitmentRatingMatcher.match(vixion, TirePosition.FRONT, listOf(front))
                ?.rating?.code
        )
        assertEquals(
            "46S",
            TireFitmentRatingMatcher.match(
                vixion,
                TirePosition.FRONT,
                listOf(front.copy(tireSize = "90/80-17"))
            )?.rating?.code
        )
        assertNull(
            TireFitmentRatingMatcher.match(
                vixion,
                TirePosition.FRONT,
                listOf(front.copy(brand = "Unknown brand"))
            )
        )
        assertNull(TireFitmentRatingMatcher.match(vixion, TirePosition.REAR, listOf(front)))
    }

    @Test
    fun modelIdAloneDoesNotSupplyARecordedTireRating() {
        val vixion = motorcycle(
            id = 1L,
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            frontBrand = null,
            frontSize = null,
            rearBrand = null,
            rearSize = null
        )
        assertNull(TireFitmentRatingMatcher.match(vixion, TirePosition.FRONT, emptyList()))
    }

    @Test
    fun matchesInstalledTireProductOnlyForItsMotorcycleModel() {
        val vixion = motorcycle(
            id = 1L,
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            frontBrand = null,
            frontSize = null,
            rearBrand = null,
            rearSize = null
        )
        val installed = installedTire(
            motorcycleId = vixion.id,
            position = TirePosition.FRONT,
            brand = "Pirelli",
            model = "Diablo Rosso Sport",
            tireSize = "90/80-17"
        )

        assertEquals(
            TireCatalog.forModel(MotorcycleModelIds.YAMAHA_VIXION_3C1).single().id,
            TireFitmentRatingMatcher.matchProduct(
                vixion,
                TirePosition.FRONT,
                listOf(installed)
            )?.id
        )
        assertNull(
            TireFitmentRatingMatcher.matchProduct(
                vixion.copy(modelId = MotorcycleModelIds.HONDA_GENIO_110),
                TirePosition.FRONT,
                listOf(installed)
            )
        )
    }

    private fun motorcycle(
        id: Long,
        modelId: String,
        frontBrand: String?,
        frontSize: String?,
        rearBrand: String?,
        rearSize: String?
    ) = MotorcycleEntity(
        id = id,
        name = "Test motorcycle",
        brand = "Test",
        model = "Test",
        currentOdometerKm = 0,
        modelId = modelId,
        frontTireBrand = frontBrand,
        frontTireSize = frontSize,
        rearTireBrand = rearBrand,
        rearTireSize = rearSize,
        createdAtEpochMillis = 0L,
        updatedAtEpochMillis = 0L
    )

    private fun installedTire(
        motorcycleId: Long,
        position: TirePosition,
        brand: String?,
        model: String?,
        tireSize: String?
    ) = MotorcycleTireEntity(
        motorcycleId = motorcycleId,
        position = position,
        brand = brand,
        model = model,
        tireSize = tireSize,
        dotWeek = null,
        dotYear = null,
        installedAtOdometerKm = null,
        installedAtEpochMillis = null
    )
}
