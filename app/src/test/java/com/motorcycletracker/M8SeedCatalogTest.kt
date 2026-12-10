package com.motorcycletracker

import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.seed.M8SeedCatalog
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.OilProductCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M8SeedCatalogTest {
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
        assertEquals("130/70-17", bike.rearTireSize)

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
        assertEquals(IntervalType.DISTANCE, genioEngineOil.intervalType)
        assertEquals(4_000, genioEngineOil.intervalKm)
        assertTrue(genioEngineOil.intervalDays == null)
        assertEquals(ScheduleSource.MANUFACTURER, genioEngineOil.source)
        assertTrue(genioEngineOil.sourceReference?.contains("Honda Genio Owner Manual") == true)
        assertTrue(
            MotorcycleModelCatalog.templates.any {
                it.modelId == MotorcycleModelIds.HONDA_GENIO_110 &&
                    it.componentKey == "roller_weight" &&
                    it.intervalKm == null
            }
        )
        listOf(
            MotorcycleModelIds.YAMAHA_VIXION_3C1,
            MotorcycleModelIds.HONDA_GENIO_110
        ).forEach { modelId ->
            val tireTemplate = MotorcycleModelCatalog.templates.single {
                it.modelId == modelId && it.componentName == TIRES_COMPONENT_NAME
            }
            assertEquals(IntervalType.HYBRID, tireTemplate.intervalType)
            assertEquals(10_000, tireTemplate.intervalKm)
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
    }
}
