package com.motorcycletracker

import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.domain.schedule.RuleValidationResult
import com.motorcycletracker.domain.schedule.ScheduleSourcePolicy
import com.motorcycletracker.domain.template.MaintenanceTemplateCatalog
import com.motorcycletracker.domain.template.MotorcycleTemplatePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MaintenanceTemplateCatalogTest {

    @Test
    fun vixionPresetAndGenericTemplate_neverClaimManufacturerAndKeepBaselinesNull() {
        val presets = listOf(
            MotorcycleTemplatePreset.VIXION_GENERIC_BASELINE,
            MotorcycleTemplatePreset.GENERIC_COMMUTER
        )

        presets.forEach { preset ->
            val rules = MaintenanceTemplateCatalog.buildRules(motorcycleId = 7L, preset = preset)
            assertTrue(rules.isNotEmpty())
            rules.forEach { rule ->
                assertEquals(ScheduleSource.GENERIC, rule.source)
                assertTrue(!rule.sourceReference.isNullOrBlank())
                assertNull(rule.baselineOdometerKm)
                assertNull(rule.baselineDateEpochMillis)
                assertEquals(RuleValidationResult.Valid, ScheduleSourcePolicy.validate(rule))
            }
        }
    }

    @Test
    fun customEmptyPreset_returnsNoRules() {
        val rules = MaintenanceTemplateCatalog.buildRules(
            motorcycleId = 1L,
            preset = MotorcycleTemplatePreset.CUSTOM_EMPTY
        )
        assertTrue(rules.isEmpty())
    }

    @Test
    fun customTemplateStartsWithCoreComponentsAndOffersSecondaryTemplatesSeparately() {
        val coreRules = MaintenanceTemplateCatalog.buildRules(
            motorcycleId = 1L,
            preset = MotorcycleTemplatePreset.GENERIC_COMMUTER
        )
        val allTemplates = MaintenanceTemplateCatalog.buildApplicationTemplates(1L)

        assertTrue(coreRules.any { it.componentName == "Engine Oil" })
        assertTrue(coreRules.any { it.componentName == "Tires" })
        assertTrue(coreRules.any { it.componentName == "Tire Pressure" })
        assertTrue(coreRules.none { it.componentName == "Spark Plug Inspection" })
        assertTrue(allTemplates.any { it.componentName == "Spark Plug Inspection" })
        assertTrue(allTemplates.any { it.componentName == "Valve Clearance" })
    }
}
