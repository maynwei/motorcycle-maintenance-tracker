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
    fun matchesOnlyCatalogSourcedVixionAndGenioFitmentsPerPosition() {
        val vixion = motorcycle(
            id = 1L,
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            frontBrand = "Example Tire",
            frontSize = "110/70-17",
            rearBrand = "Pirelli Diablo Rosso Sport",
            rearSize = "130/70-17"
        )
        val vixionTires = listOf(
            installedTire(
                vixion.id,
                TirePosition.FRONT,
                "Example",
                "Tire",
                "110/70-17"
            ),
            installedTire(
                vixion.id,
                TirePosition.REAR,
                "Pirelli",
                "Diablo Rosso Sport",
                "130/70-17"
            )
        )
        val vixionFront = match(vixion, TirePosition.FRONT, vixionTires)
        val vixionRear = match(vixion, TirePosition.REAR, vixionTires)!!
        assertNull(vixionFront)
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
        val genioFront = match(genio, TirePosition.FRONT, genioTires)!!
        val genioRear = match(genio, TirePosition.REAR, genioTires)!!
        assertEquals("59J", genioFront.rating.code)
        assertEquals(243, genioFront.rating.maxLoadKg)
        assertEquals(TireFitmentRatingSource.OWNER_MANUAL, genioFront.fitment.ratingSource)
        assertEquals("64J", genioRear.rating.code)
        assertEquals(280, genioRear.rating.maxLoadKg)
        assertEquals(TireFitmentRatingSource.OWNER_MANUAL, genioRear.fitment.ratingSource)
    }

    @Test
    fun acceptsListingBackedRatingAndRejectsDifferentRatingOrBaseSize() {
        val vixion = motorcycle(
            id = 1L,
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            frontBrand = null,
            frontSize = null,
            rearBrand = null,
            rearSize = null
        )
        val rear = installedTire(
            motorcycleId = vixion.id,
            position = TirePosition.REAR,
            brand = "Pirelli",
            model = "Diablo Rosso Sport",
            tireSize = "130/70-17 62S"
        )
        assertEquals(
            "62S",
            match(vixion, TirePosition.REAR, listOf(rear))
                ?.rating?.code
        )
        assertNull(
            match(vixion, TirePosition.REAR, listOf(rear.copy(tireSize = "130/70-17 65S")))
        )
        assertNull(
            match(vixion, TirePosition.REAR, listOf(rear.copy(tireSize = "140/70-17 62S")))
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
        val rear = installedTire(
            motorcycleId = vixion.id,
            position = TirePosition.REAR,
            brand = "Pirelli",
            model = "Diablo Rosso Sport",
            tireSize = "130/70-17 62S"
        )
        assertEquals(
            "62S",
            match(vixion, TirePosition.REAR, listOf(rear))
                ?.rating?.code
        )
        assertEquals(
            "62S",
            match(vixion, TirePosition.REAR, listOf(rear.copy(tireSize = "130/70-17")))
                ?.rating?.code
        )
        assertNull(
            match(vixion, TirePosition.REAR, listOf(rear.copy(brand = "Unknown brand")))
        )
        assertNull(match(vixion, TirePosition.FRONT, listOf(rear)))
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
        assertNull(match(vixion, TirePosition.FRONT, emptyList()))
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
            position = TirePosition.REAR,
            brand = "Pirelli",
            model = "Diablo Rosso Sport",
            tireSize = "130/70-17"
        )

        assertEquals(
            TireCatalog.forModel(MotorcycleModelIds.YAMAHA_VIXION_3C1).single().id,
            TireFitmentRatingMatcher.matchProduct(
                vixion,
                TirePosition.REAR,
                listOf(installed),
                TireCatalog.forModel(vixion.modelId)
            )?.id
        )
        assertNull(
            TireFitmentRatingMatcher.matchProduct(
                vixion.copy(modelId = MotorcycleModelIds.HONDA_GENIO_110),
                TirePosition.REAR,
                listOf(installed),
                TireCatalog.forModel(MotorcycleModelIds.HONDA_GENIO_110)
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

    private fun match(
        motorcycle: MotorcycleEntity,
        position: TirePosition,
        installedTires: List<MotorcycleTireEntity>
    ) = TireFitmentRatingMatcher.match(
        motorcycle = motorcycle,
        position = position,
        installedTires = installedTires,
        products = TireCatalog.forModel(motorcycle.modelId)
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
