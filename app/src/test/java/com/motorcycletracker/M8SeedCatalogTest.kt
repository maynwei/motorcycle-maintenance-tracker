package com.motorcycletracker

import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.data.seed.M8SeedCatalog
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.OilProductCatalog
import com.motorcycletracker.data.seed.TireCatalog
import com.motorcycletracker.data.seed.TireCompound
import com.motorcycletracker.data.seed.TireCompoundScheduleDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M8SeedCatalogTest {
    @Test
    fun tireProductsAreStandaloneAndFitmentCompatibilityIsModelScoped() {
        assertEquals(
            setOf("pirelli_diablo_rosso_sport", "federal_ft_293"),
            TireCatalog.products.map { it.id }.toSet()
        )
        assertTrue(TireCatalog.products.all { it.id.isNotBlank() })
        assertTrue(TireCatalog.fitments.all { fitment ->
            TireCatalog.products.any { product ->
                product.fitments.any { it.id == fitment.id }
            }
        })
        assertTrue(TireCatalog.compatibility.all { row ->
            TireCatalog.fitments.any { it.id == row.fitmentId }
        })
        assertEquals(
            setOf("pirelli_diablo_rosso_sport"),
            TireCatalog.forModel(MotorcycleModelIds.YAMAHA_VIXION_3C1).map { it.id }.toSet()
        )
        assertEquals(
            setOf("federal_ft_293"),
            TireCatalog.forModel(MotorcycleModelIds.HONDA_GENIO_110).map { it.id }.toSet()
        )
        assertTrue(TireCatalog.forModel(null).isEmpty())
        assertNotEquals(
            MotorcycleModelIds.YAMAHA_VIXION_3C1,
            TireCatalog.products.first().id
        )
        assertEquals(3, TireCatalog.compatibility.size)
    }

    @Test
    fun catalogUsesStableProductDataAndOilImages() {
        assertEquals(
            "oil_generic_illustration",
            OilProductCatalog.products.single { it.id == "castrol_power1_matic_10w30" }
                .imageResourceName
        )
        assertEquals(
            "oil_generic_illustration",
            OilProductCatalog.products.single { it.id == "ahm_mpx2_10w30" }
                .imageResourceName
        )
        assertEquals(
            "oil_generic_illustration",
            OilProductCatalog.products.single { it.id == "castrol_scooter_gear_oil" }
                .imageResourceName
        )
        val federal = TireCatalog.products.single { it.id == "federal_ft_293" }
        assertEquals("tire_generic_illustration", federal.imageResourceName)
        assertEquals(TireCompound.HARD, federal.compound)
        assertEquals(OilCategory.FINAL_DRIVE, MotorcycleModelCatalog.oilCompatibility.single {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                it.oilProductId == "castrol_scooter_gear_oil"
        }.category)
    }

    @Test
    fun newModelTemplatesExposeOnlyCoreComponentsByDefault() {
        val vixionKeys = MotorcycleModelCatalog.coreTemplateKeys(
            MotorcycleModelIds.YAMAHA_VIXION_3C1
        )
        val genioKeys = MotorcycleModelCatalog.coreTemplateKeys(
            MotorcycleModelIds.HONDA_GENIO_110
        )

        assertTrue("spark_plug" in vixionKeys)
        assertTrue("spark_plug" in genioKeys)
        assertTrue("oil_filter_element" in vixionKeys)
        assertTrue("final_drive_oil" in genioKeys)
        assertTrue("tires" in vixionKeys && "tire_pressure" in vixionKeys)
        assertTrue("tires" in genioKeys && "tire_pressure" in genioKeys)
        assertFalse("spark_plug_inspection" in genioKeys)
        assertFalse("drive_belt_inspection" in genioKeys)
        assertFalse("oil_strainer" in genioKeys)
    }

    @Test
    fun templatesExposeDocumentedSpecificationsWithManualReferences() {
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
        assertEquals("NGK MR9C-9N; spark plug gap 0.8-0.9 mm.", genioSparkPlug.specificationText)
        assertFalse(templates.any {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                it.componentKey == "roller_weight"
        })
        assertTrue(templates.all {
            it.source == ScheduleSource.MANUFACTURER || it.source == ScheduleSource.GENERIC
        })
    }

    @Test
    fun catalogSeparatesEngineAndFinalDriveProductsAndModelTemplates() {
        assertEquals(12, OilProductCatalog.products.size)
        assertEquals(9, OilProductCatalog.products.count { it.wetClutchCompatible })
        assertEquals(
            2,
            OilProductCatalog.products.count {
                it.category == OilCategory.ENGINE && !it.wetClutchCompatible
            }
        )
        assertEquals(1, OilProductCatalog.products.count { it.category == OilCategory.FINAL_DRIVE })
        assertTrue(OilProductCatalog.products.all { it.oilMaxKm == null })

        val rules = M8SeedCatalog.manufacturerRules(1L)
        assertTrue(rules.isNotEmpty())
        assertTrue(rules.all { it.source == ScheduleSource.MANUFACTURER })
        assertTrue(rules.all { it.sourceReference?.contains("3C1-F8199-B3") == true })
        assertTrue(rules.all {
            it.baselineOdometerKm == null && it.baselineDateEpochMillis == null
        })
        assertNotNull(rules.firstOrNull { it.componentName == "Engine Oil" })
        assertFalse(rules.any { it.componentName == "Oil Filter Cleaning" })
        assertEquals(
            4_000,
            MotorcycleModelCatalog.models.single {
                it.id == MotorcycleModelIds.HONDA_GENIO_110
            }.manufacturerEngineOilIntervalKm
        )

        val genioEngineOil = MotorcycleModelCatalog.templates.single {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                it.componentKey == "engine_oil"
        }
        val genioModel = MotorcycleModelCatalog.models.single {
            it.id == MotorcycleModelIds.HONDA_GENIO_110
        }
        assertEquals(MotorcycleModelCatalog.GENIO_MODEL_SPECIFICATION_REFERENCE, genioModel.specificationReference)
        val genioTires = MotorcycleModelCatalog.templates.single {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 && it.componentKey == "tires"
        }
        assertEquals(MotorcycleModelCatalog.GENIO_TIRE_SPECIFICATION, genioTires.specificationText)
        assertEquals(IntervalType.HYBRID, genioEngineOil.intervalType)
        assertEquals(4_000, genioEngineOil.intervalKm)
        assertEquals(120, genioEngineOil.intervalDays)
        assertEquals(ScheduleSource.MANUFACTURER, genioEngineOil.source)
        assertTrue(genioEngineOil.sourceReference?.contains("Honda Genio Owner Manual") == true)
        assertFalse(MotorcycleModelCatalog.templates.any {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                it.componentKey == "roller_weight"
        })
        listOf(
            MotorcycleModelIds.YAMAHA_VIXION_3C1,
            MotorcycleModelIds.HONDA_GENIO_110
        ).forEach { modelId ->
            val tireTemplate = MotorcycleModelCatalog.templates.single {
                it.modelId == modelId && it.componentName == TIRES_COMPONENT_NAME
            }
            assertEquals(IntervalType.HYBRID, tireTemplate.intervalType)
            assertEquals(
                TireCompoundScheduleDefaults.seedIntervalForModel(modelId),
                tireTemplate.intervalKm
            )
            assertEquals(
                if (modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1) 15_000 else 20_000,
                tireTemplate.intervalKm
            )
            assertEquals(1_825, tireTemplate.intervalDays)
            assertEquals(ScheduleSource.GENERIC, tireTemplate.source)
            assertTrue(tireTemplate.sourceReference!!.contains("Generic"))

            val pressureTemplate = MotorcycleModelCatalog.templates.single {
                it.modelId == modelId && it.componentName == TIRE_PRESSURE_COMPONENT_NAME
            }
            assertEquals(IntervalType.DISTANCE, pressureTemplate.intervalType)
            assertEquals(1_000, pressureTemplate.intervalKm)
            assertNull(pressureTemplate.intervalDays)
            assertEquals(ScheduleSource.GENERIC, pressureTemplate.source)
        }
        assertFalse(MotorcycleModelCatalog.templates.any {
            it.componentName == "Tires & Tire Pressure"
        })
        assertTrue(MotorcycleModelCatalog.tirePressures.all {
            it.source == ScheduleSource.MANUFACTURER && it.sourceReference.contains("p.")
        })
        val higherLoadPressure = MotorcycleModelCatalog.tirePressures.single {
            it.id == "vixion_90_110"
        }
        assertEquals(200, higherLoadPressure.frontPressureKpa)
        assertEquals(225, higherLoadPressure.rearPressureKpa)
        assertTrue(higherLoadPressure.sourceReference.contains("6-16"))
        assertTrue(higherLoadPressure.sourceReference.contains("8-2"))
        assertTrue(TireCatalog.fitments.any {
            it.position == TirePosition.FRONT && it.sizeWithRating == "100/90-12 59J"
        })
    }
}
