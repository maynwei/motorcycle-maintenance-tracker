package com.motorcycletracker

import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.OilProductCatalog
import com.motorcycletracker.data.seed.TireCatalog
import com.motorcycletracker.ui.profile.OilBaseType
import com.motorcycletracker.ui.profile.OilCatalogTypeFilter
import com.motorcycletracker.ui.profile.ProfileCatalogGrouping
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileCatalogGroupingTest {
    @Test
    fun generalOilCatalogGroupsAllProductsByTypeWithoutModelNames() {
        val groups = ProfileCatalogGrouping.generalOilGroups(OilProductCatalog.products)

        assertEquals(4, groups.size)
        assertEquals(listOf("10W-30", "10W-40", "20W-40", null), groups.map { it.sae })
        val tenW40 = groups.single { it.category == OilCategory.ENGINE && it.sae == "10W-40" }
        assertEquals(
            listOf("MA", "MA2"),
            tenW40.products.map { it.jaso }.distinct().sorted()
        )
        assertEquals(
            listOf(
                OilBaseType.SEMI_SYNTHETIC,
                OilBaseType.SEMI_SYNTHETIC,
                OilBaseType.SEMI_SYNTHETIC,
                OilBaseType.FULL_SYNTHETIC,
                OilBaseType.FULL_SYNTHETIC,
                OilBaseType.FULL_SYNTHETIC,
                OilBaseType.FULL_SYNTHETIC,
                OilBaseType.FULL_SYNTHETIC
            ),
            tenW40.products.map { ProfileCatalogGrouping.oilBaseType(it.baseOil) }
        )
        val twentyW40 = groups.single { it.category == OilCategory.ENGINE && it.sae == "20W-40" }
        assertEquals(listOf("total_hiperf_700"), twentyW40.products.map { it.id })
        val scooterOil = groups.single { it.category == OilCategory.ENGINE && it.sae == "10W-30" }
        assertTrue(scooterOil.products.all { it.jaso.startsWith("MB") })
        val finalDrive = groups.single { it.category == OilCategory.FINAL_DRIVE }
        assertEquals(listOf("castrol_scooter_gear_oil"), finalDrive.products.map { it.id })
    }

    @Test
    fun additionalSaeGradesSortNumerically() {
        val sample = OilProductCatalog.products.first()
        val groups = ProfileCatalogGrouping.generalOilGroups(
            listOf(
                sample.copy(id = "sae_20w40", sae = "20W-40"),
                sample.copy(id = "sae_5w50", sae = "5W-50"),
                sample.copy(id = "sae_10w30", sae = "10W-30"),
                sample.copy(id = "sae_10w40", sae = "10W-40")
            )
        )

        assertEquals(
            listOf("5W-50", "10W-30", "10W-40", "20W-40"),
            groups.map { it.sae }
        )
    }

    @Test
    fun oilTypeAndCategoryFiltersCombineAndHideEmptyGroups() {
        val groups = ProfileCatalogGrouping.generalOilGroups(OilProductCatalog.products)
        val semiSyntheticEngineOils = ProfileCatalogGrouping.filteredOilGroups(
            groups = groups,
            typeFilter = OilCatalogTypeFilter.SEMI_SYNTHETIC,
            categoryFilter = OilCategory.ENGINE
        )

        assertEquals(listOf("10W-40", "20W-40"), semiSyntheticEngineOils.map { it.sae })
        assertTrue(
            semiSyntheticEngineOils.flatMap { it.products }
                .all { ProfileCatalogGrouping.oilBaseType(it.baseOil) == OilBaseType.SEMI_SYNTHETIC }
        )
        assertTrue(
            ProfileCatalogGrouping.filteredOilGroups(
                groups = groups,
                typeFilter = OilCatalogTypeFilter.FULL_SYNTHETIC,
                categoryFilter = OilCategory.FINAL_DRIVE
            ).isEmpty()
        )
    }

    @Test
    fun oilCatalogUsesPerModelCompatibilityAndSeparatesOilGrades() {
        val groups = ProfileCatalogGrouping.oilGroups(
            modelIds = listOf(
                MotorcycleModelIds.YAMAHA_VIXION_3C1,
                MotorcycleModelIds.HONDA_GENIO_110,
                "unknown_model"
            ),
            models = MotorcycleModelCatalog.models,
            compatibility = MotorcycleModelCatalog.oilCompatibility,
            oils = OilProductCatalog.products
        )

        val vixion = groups.single { it.model.id == MotorcycleModelIds.YAMAHA_VIXION_3C1 }
        val vixion10w40 = vixion.groups.single {
            it.category == OilCategory.ENGINE && it.sae == "10W-40"
        }
        assertTrue(vixion10w40.products.isNotEmpty())
        assertTrue(vixion10w40.products.all { it.category == OilCategory.ENGINE })
        assertTrue(vixion.groups.any { it.sae == "20W-40" })
        assertFalse(vixion.groups.any { it.category == OilCategory.FINAL_DRIVE })

        val genio = groups.single { it.model.id == MotorcycleModelIds.HONDA_GENIO_110 }
        assertEquals(
            setOf(OilCategory.ENGINE, OilCategory.FINAL_DRIVE),
            genio.groups.map { it.category }.toSet()
        )
        assertEquals(
            listOf("castrol_scooter_gear_oil"),
            genio.groups.single { it.category == OilCategory.FINAL_DRIVE }
                .products.map { it.id }
        )
        assertTrue(genio.groups.filter { it.category == OilCategory.ENGINE }
            .flatMap { it.products }
            .all { it.sae == "10W-30" && it.jaso.contains("MB") })
        assertFalse(groups.any { it.model.id == "unknown_model" })
    }

    @Test
    fun tireCatalogFiltersByAvailableModelsAndGroupsByRimSize() {
        val groups = ProfileCatalogGrouping.tireGroups(
            products = TireCatalog.products,
            availableModelIds = setOf(
                MotorcycleModelIds.YAMAHA_VIXION_3C1,
                MotorcycleModelIds.HONDA_GENIO_110
            ),
            models = MotorcycleModelCatalog.models
        )

        assertEquals(listOf(12, 17), groups.map { it.rimSizeInches })
        assertEquals(
            listOf("federal_ft_293_genio"),
            groups.single { it.rimSizeInches == 12 }.products.map { it.id }
        )
        assertEquals(
            listOf("pirelli_diablo_rosso_sport_vixion"),
            groups.single { it.rimSizeInches == 17 }.products.map { it.id }
        )
        assertTrue(
            ProfileCatalogGrouping.tireGroups(
                TireCatalog.products,
                emptySet(),
                MotorcycleModelCatalog.models
            ).isEmpty()
        )
    }

    @Test
    fun motorcycleTireSizesPreferRecordedTiresAndFallBackToModelSpecifications() {
        val genio = MotorcycleEntity(
            id = 4L,
            name = "Genio",
            brand = "Honda",
            model = "Genio",
            modelId = MotorcycleModelIds.HONDA_GENIO_110,
            currentOdometerKm = 0,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        val fallback = ProfileCatalogGrouping.tireSizesForMotorcycle(
            motorcycle = genio,
            tires = emptyList(),
            models = MotorcycleModelCatalog.models
        )
        assertEquals("100/90-12 59J", fallback.front)
        assertEquals("110/90-12 64J", fallback.rear)

        val recorded = ProfileCatalogGrouping.tireSizesForMotorcycle(
            motorcycle = genio,
            tires = listOf(
                MotorcycleTireEntity(
                    motorcycleId = genio.id,
                    position = TirePosition.FRONT,
                    brand = "Owner brand",
                    model = "Front model",
                    tireSize = "custom front",
                    dotWeek = null,
                    dotYear = null,
                    installedAtOdometerKm = null,
                    installedAtEpochMillis = null
                ),
                MotorcycleTireEntity(
                    motorcycleId = genio.id,
                    position = TirePosition.REAR,
                    brand = "Owner brand",
                    model = "Rear model",
                    tireSize = "custom rear",
                    dotWeek = null,
                    dotYear = null,
                    installedAtOdometerKm = null,
                    installedAtEpochMillis = null
                )
            ),
            models = MotorcycleModelCatalog.models
        )
        assertEquals("custom front", recorded.front)
        assertEquals("custom rear", recorded.rear)
    }
}
