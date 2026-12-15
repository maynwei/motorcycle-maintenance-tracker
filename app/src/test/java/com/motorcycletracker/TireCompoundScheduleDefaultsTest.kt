package com.motorcycletracker

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.TireCompound
import com.motorcycletracker.data.seed.TireCompoundScheduleDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TireCompoundScheduleDefaultsTest {
    @Test
    fun intervalUsesMostRestrictiveKnownCompoundAndDoesNotGuessUnknown() {
        assertEquals(
            10_000,
            TireCompoundScheduleDefaults.intervalForCompounds(
                listOf(TireCompound.SOFT, TireCompound.HARD)
            )
        )
        assertEquals(
            15_000,
            TireCompoundScheduleDefaults.intervalForCompounds(
                listOf(TireCompound.MEDIUM, TireCompound.HARD)
            )
        )
        assertEquals(20_000, TireCompoundScheduleDefaults.seedIntervalForModel(MotorcycleModelIds.HONDA_GENIO_110))
        assertEquals(15_000, TireCompoundScheduleDefaults.seedIntervalForModel(MotorcycleModelIds.YAMAHA_VIXION_3C1))
        assertNull(
            TireCompoundScheduleDefaults.intervalForCompounds(
                listOf(TireCompound.HARD, TireCompound.UNKNOWN)
            )
        )
    }

    @Test
    fun ruleUpdatesOnlyFromExactDefaultAndPreservesBaselineAndIdentity() {
        val defaultRule = tireRule(
            intervalKm = 10_000,
            sourceReference = TireCompoundScheduleDefaults.sourceReference(10_000)
        )
        val updated = TireCompoundScheduleDefaults.updateIfStillDefault(
            rule = defaultRule,
            previousDefaultKm = 10_000,
            newDefaultKm = 15_000
        )

        assertEquals(15_000, updated?.intervalKm)
        assertEquals(TireCompoundScheduleDefaults.sourceReference(15_000), updated?.sourceReference)
        assertEquals(defaultRule.id, updated?.id)
        assertEquals(defaultRule.baselineOdometerKm, updated?.baselineOdometerKm)
        assertEquals(defaultRule.baselineDateEpochMillis, updated?.baselineDateEpochMillis)
        assertNull(
            TireCompoundScheduleDefaults.updateIfStillDefault(
                rule = updated!!,
                previousDefaultKm = 10_000,
                newDefaultKm = 15_000
            )
        )

        val ownerRule = defaultRule.copy(intervalKm = 12_000)
        assertNull(
            TireCompoundScheduleDefaults.updateIfStillDefault(
                rule = ownerRule,
                previousDefaultKm = 10_000,
                newDefaultKm = 20_000
            )
        )
    }

    private fun tireRule(
        intervalKm: Int,
        sourceReference: String
    ) = MaintenanceRuleEntity(
        id = 31L,
        motorcycleId = 7L,
        componentName = TIRES_COMPONENT_NAME,
        activityType = ActivityType.REPLACEMENT,
        intervalType = IntervalType.HYBRID,
        intervalKm = intervalKm,
        intervalDays = 1_825,
        source = ScheduleSource.CUSTOM,
        sourceReference = sourceReference,
        baselineOdometerKm = 12_000,
        baselineDateEpochMillis = 123L
    )
}
