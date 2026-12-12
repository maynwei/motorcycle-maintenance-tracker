package com.motorcycletracker

import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.seed.shouldUpdateGenioPersonalOilTarget
import com.motorcycletracker.data.seed.shouldSetDefaultGenioFinalDriveOil
import com.motorcycletracker.data.seed.M8SeedCatalog
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.OilProductCatalog
import com.motorcycletracker.data.seed.TireCatalog
import com.motorcycletracker.data.seed.TireCompoundScheduleDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M8SeedCatalogTest {
    @Test
    fun catalogUsesOwnerProvidedOilAndFederalTireImages() {
        assertEquals(
            "oil_castrol_power1_matic_10w30",
            OilProductCatalog.products.single { it.id == "castrol_power1_matic_10w30" }
                .imageResourceName
        )
        assertEquals(
            "oil_ahm_mpx2_10w30",
            OilProductCatalog.products.single { it.id == "ahm_mpx2_10w30" }
                .imageResourceName
        )
        assertEquals(
            "oil_castrol_scooter_gear_oil",
            OilProductCatalog.products.single { it.id == "castrol_scooter_gear_oil" }
                .imageResourceName
        )
        val federal = TireCatalog.products.single { it.id == "federal_ft_293_genio" }
        assertEquals("tire_federal_ft293", federal.imageResourceName)
        assertEquals(
            com.motorcycletracker.data.seed.TireCatalogConfidence.OEM_CONFIRMED,
            federal.confidence
        )
        val genioGearOilCompatibility = MotorcycleModelCatalog.oilCompatibility.single {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                it.oilProductId == "castrol_scooter_gear_oil"
        }
        assertEquals(OilCategory.FINAL_DRIVE, genioGearOilCompatibility.category)
    }

    @Test
    fun genioOilTargetDefaultsTo2000AndOnlySeedDefaultCanBeMigrated() {
        val genioModel = MotorcycleModelCatalog.models
            .single { it.id == MotorcycleModelIds.HONDA_GENIO_110 }
        assertEquals(2_000, genioModel.defaultPersonalOilTargetKm)

        val seededGenio = MotorcycleEntity(
            id = 1L,
            name = M8SeedCatalog.GENIO_SEED_NAME,
            brand = "Honda",
            model = "Genio",
            modelId = MotorcycleModelIds.HONDA_GENIO_110,
            currentOdometerKm = 0,
            selectedOilProductId = "castrol_power1_matic_10w30",
            personalOilTargetKm = 3_000,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        assertTrue(shouldUpdateGenioPersonalOilTarget(seededGenio))
        assertFalse(shouldUpdateGenioPersonalOilTarget(seededGenio.copy(personalOilTargetKm = 2_500)))
        assertFalse(shouldUpdateGenioPersonalOilTarget(seededGenio.copy(name = "Genio edited")))
        assertFalse(
            shouldUpdateGenioPersonalOilTarget(
                seededGenio.copy(modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1)
            )
        )
    }

    @Test
    fun finalDriveOilDefaultOnlyAppliesToGenioWhenSelectionIsMissing() {
        val genio = MotorcycleEntity(
            id = 1L,
            name = "Genio",
            brand = "Honda",
            model = "Genio",
            modelId = MotorcycleModelIds.HONDA_GENIO_110,
            currentOdometerKm = 0,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )

        assertTrue(shouldSetDefaultGenioFinalDriveOil(genio))
        assertFalse(
            shouldSetDefaultGenioFinalDriveOil(
                genio.copy(selectedFinalDriveOilProductId = "owner-selected-oil")
            )
        )
        assertFalse(
            shouldSetDefaultGenioFinalDriveOil(
                genio.copy(modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1)
            )
        )
        assertEquals(
            "castrol_scooter_gear_oil",
            M8SeedCatalog.initialGenioInput().selectedFinalDriveOilProductId
        )
    }

    @Test
    fun templatesExposeOnlyDocumentedSpecificationsWithManualReferences() {
        val templates = MotorcycleModelCatalog.templates
        val vixionEngineOil = templates.single {
            it.modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1 &&
                it.componentKey == "engine_oil"
        }
        assertEquals(
            "0.95 L without oil filter element change; 1.00 L with element change; SAE 20W-40 or 20W-50; API SF, SG, or SJ.",
            vixionEngineOil.specificationText
        )
        val vixionSparkPlug = templates.single {
            it.modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1 &&
                it.componentKey == "spark_plug"
        }
        assertEquals(
            "NGK CR8E / DENSO U24ESR-N; spark plug gap 0.7-0.8 mm.",
            vixionSparkPlug.specificationText
        )
        assertTrue(vixionSparkPlug.sourceReference!!.contains("8-1..8-3"))

        val genioEngineOil = templates.single {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                it.componentKey == "engine_oil"
        }
        val genioEngineOilSpec = genioEngineOil.specificationText.orEmpty()
        assertTrue(genioEngineOilSpec.contains("0.65 L"))
        assertTrue(genioEngineOilSpec.contains("0.8 L"))
        assertTrue(genioEngineOilSpec.contains("JASO T 903 MB"))
        val genioFinalDrive = templates.single {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                it.componentKey == "final_drive_oil"
        }
        val genioFinalDriveSpec = genioFinalDrive.specificationText.orEmpty()
        assertTrue(genioFinalDriveSpec.contains("0.07 L"))
        assertTrue(genioFinalDriveSpec.contains("0.09 L"))
        assertTrue(genioFinalDriveSpec.contains("8,000 km or 2 years"))
        assertTrue(genioFinalDrive.sourceReference!!.contains("pp. 49-50, 105"))

        val genioSparkPlug = templates.single {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                it.componentKey == "spark_plug"
        }
        assertEquals(
            "NGK MR9C-9N; spark plug gap 0.8-0.9 mm.",
            genioSparkPlug.specificationText
        )
        val roller = templates.single {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                it.componentKey == "roller_weight"
        }
        assertNull(roller.specificationText)
    }

    @Test
    fun catalogSeparatesEngineAndFinalDriveProductsAndModelTemplates() {
        assertEquals(12, OilProductCatalog.products.size)
        assertEquals(9, OilProductCatalog.products.count { it.wetClutchCompatible })
        assertEquals(2, OilProductCatalog.products.count { it.category == OilCategory.ENGINE && !it.wetClutchCompatible })
        assertEquals(1, OilProductCatalog.products.count { it.category == OilCategory.FINAL_DRIVE })
        assertTrue(OilProductCatalog.products.all { it.oilMaxKm == null })

        val bike = M8SeedCatalog.initialVixion(1_000L)
        assertEquals(MotorcycleModelIds.YAMAHA_VIXION_3C1, bike.modelId)
        assertEquals(2_000, bike.personalOilTargetKm)
        assertEquals("B 3515 TDL", bike.registrationNumber)
        assertEquals("2027-08-02", bike.registrationExpiryDate)
        assertEquals("90/80-17 46S", bike.frontTireSize)
        assertEquals("130/70-17 62S", bike.rearTireSize)

        val rules = M8SeedCatalog.manufacturerRules(1L)
        assertTrue(rules.isNotEmpty())
        assertTrue(rules.all { it.source == ScheduleSource.MANUFACTURER })
        assertTrue(rules.all { it.sourceReference?.contains("3C1-F8199-B3") == true })
        assertTrue(rules.all { it.baselineOdometerKm == null && it.baselineDateEpochMillis == null })
        assertNotNull(rules.firstOrNull { it.componentName == "Engine Oil" })
        assertFalse(rules.any { it.componentName == "Oil Filter Cleaning" })
        assertEquals(
            4_000,
            MotorcycleModelCatalog.models.single { it.id == MotorcycleModelIds.HONDA_GENIO_110 }
                .manufacturerEngineOilIntervalKm
        )
        val genioEngineOil = MotorcycleModelCatalog.templates.single {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                it.componentKey == "engine_oil"
        }
        val genioModel = MotorcycleModelCatalog.models.single {
            it.id == MotorcycleModelIds.HONDA_GENIO_110
        }
        assertEquals(
            MotorcycleModelCatalog.GENIO_MODEL_SPECIFICATION_REFERENCE,
            genioModel.specificationReference
        )
        val genioTires = MotorcycleModelCatalog.templates.single {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 && it.componentKey == "tires"
        }
        assertEquals(MotorcycleModelCatalog.GENIO_TIRE_SPECIFICATION, genioTires.specificationText)
        assertEquals(IntervalType.DISTANCE, genioEngineOil.intervalType)
        assertEquals(4_000, genioEngineOil.intervalKm)
        assertTrue(genioEngineOil.intervalDays == null)
        assertEquals(ScheduleSource.MANUFACTURER, genioEngineOil.source)
        assertTrue(genioEngineOil.sourceReference?.contains("Honda Genio Owner Manual") == true)
        val rollerTemplate = MotorcycleModelCatalog.templates.single {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                it.componentKey == "roller_weight"
        }
        assertEquals(IntervalType.HYBRID, rollerTemplate.intervalType)
        assertEquals(25_000, rollerTemplate.intervalKm)
        assertEquals(730, rollerTemplate.intervalDays)
        assertEquals(ScheduleSource.CUSTOM, rollerTemplate.source)
        assertEquals(
            "Owner decision; manual interval not found",
            rollerTemplate.sourceReference
        )
        listOf(
            MotorcycleModelIds.YAMAHA_VIXION_3C1,
            MotorcycleModelIds.HONDA_GENIO_110
        ).forEach { modelId ->
            val tireTemplate = MotorcycleModelCatalog.templates.single {
                it.modelId == modelId && it.componentName == TIRES_COMPONENT_NAME
            }
            assertEquals(IntervalType.HYBRID, tireTemplate.intervalType)
            assertEquals(
                TireCompoundScheduleDefaults.intervalForModel(modelId),
                tireTemplate.intervalKm
            )
            assertEquals(
                if (modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1) 15_000 else 20_000,
                tireTemplate.intervalKm
            )
            assertEquals(1_825, tireTemplate.intervalDays)
            assertEquals(ScheduleSource.CUSTOM, tireTemplate.source)
            assertTrue(tireTemplate.sourceReference!!.contains("5 years"))

            val pressureTemplate = MotorcycleModelCatalog.templates.single {
                it.modelId == modelId && it.componentName == TIRE_PRESSURE_COMPONENT_NAME
            }
            assertEquals(IntervalType.DISTANCE, pressureTemplate.intervalType)
            assertEquals(1_000, pressureTemplate.intervalKm)
            assertNull(pressureTemplate.intervalDays)
            assertEquals(ScheduleSource.CUSTOM, pressureTemplate.source)
        }
        assertFalse(
            MotorcycleModelCatalog.templates.any {
                it.componentName == "Tires & Tire Pressure"
            }
        )
        assertTrue(MotorcycleModelCatalog.tirePressures.all {
            it.source == ScheduleSource.MANUFACTURER && it.sourceReference.contains("p.")
        })
        val vixionHigherLoadPressure = MotorcycleModelCatalog.tirePressures.single {
            it.id == "vixion_90_110"
        }
        assertEquals(200, vixionHigherLoadPressure.frontPressureKpa)
        assertEquals(225, vixionHigherLoadPressure.rearPressureKpa)
        assertTrue(vixionHigherLoadPressure.sourceReference.contains("6-16"))
        assertTrue(vixionHigherLoadPressure.sourceReference.contains("8-2"))
    }

    @Test
    fun initialGenioInputUsesOwnerApprovedProfileWithUnknownBaselines() {
        val input = M8SeedCatalog.initialGenioInput()

        assertEquals("Genio Hitam Coklat (C1M02N41L1)", input.name)
        assertEquals("Honda", input.brand)
        assertEquals("Genio", input.model)
        assertEquals(MotorcycleModelIds.HONDA_GENIO_110, input.modelId)
        assertEquals("C1M02N41L1 AT", input.variant)
        assertEquals(2022, input.year)
        assertEquals(0, input.initialOdometerKm)
        assertTrue(input.hasUnknownServiceHistory)
        assertTrue(input.notes!!.contains("Odometer belum diisi"))
        assertEquals("B 5124 TKV", input.registrationNumber)
        assertEquals("2027-06-30", input.plateExpiryDate)
        assertEquals("2027-06-13", input.registrationExpiryDate)
        assertEquals(263_000L, input.annualTaxIdr)
        assertEquals("Federal", input.frontTireBrand)
        assertEquals("100/90-12 59J", input.frontTireSize)
        assertEquals(17, input.frontTireDotCode?.week)
        assertEquals(2022, input.frontTireDotCode?.year)
        assertEquals("Federal", input.rearTireBrand)
        assertEquals("110/90-12 64J", input.rearTireSize)
        assertEquals(16, input.rearTireDotCode?.week)
        assertEquals(2022, input.rearTireDotCode?.year)
        assertEquals("castrol_power1_matic_10w30", input.selectedOilProductId)
    }
}
