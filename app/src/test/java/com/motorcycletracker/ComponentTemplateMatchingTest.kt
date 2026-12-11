package com.motorcycletracker

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.ui.garage.componentTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ComponentTemplateMatchingTest {
    @Test
    fun vixionSparkPlugSpecMatchesEvenWhenRuleReferenceFormattingDiffers() {
        val rule = MaintenanceRuleEntity(
            motorcycleId = 1,
            componentName = "Spark Plug",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.DISTANCE,
            intervalKm = 6_000,
            source = ScheduleSource.MANUFACTURER,
            sourceReference = "Yamaha V-IXION Owner Manual 3C1-F8199-B3 (p.6-2)"
        )

        val template = componentTemplate(
            rule = rule,
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1
        )

        assertNotNull(template)
        assertEquals(
            "NGK CR8E / DENSO U24ESR-N; spark plug gap 0.7-0.8 mm.",
            template?.specificationText
        )
    }
}
