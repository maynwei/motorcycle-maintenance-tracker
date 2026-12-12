package com.motorcycletracker

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.seed.GenioScheduleRuleDefaults
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GenioScheduleRuleDefaultsTest {
    @Test
    fun migratesDefaultGenioEngineOilTimeAxisAndIsIdempotent() {
        val legacy = engineOilRule()
        val migrated = GenioScheduleRuleDefaults.updateIfStillSeedDefault(legacy)!!

        assertEquals(IntervalType.HYBRID, migrated.intervalType)
        assertEquals(MotorcycleModelCatalog.GENIO_ENGINE_OIL_INTERVAL_KM, migrated.intervalKm)
        assertEquals(MotorcycleModelCatalog.GENIO_ENGINE_OIL_INTERVAL_DAYS, migrated.intervalDays)
        assertEquals(legacy.baselineOdometerKm, migrated.baselineOdometerKm)
        assertEquals(legacy.baselineDateEpochMillis, migrated.baselineDateEpochMillis)
        assertNull(GenioScheduleRuleDefaults.updateIfStillSeedDefault(migrated))
    }

    @Test
    fun migratesDefaultTiresIntervalAndPreservesBaseline() {
        val legacy = tiresRule()
        val migrated = GenioScheduleRuleDefaults.updateIfStillSeedDefault(legacy)!!

        assertEquals(20_000, migrated.intervalKm)
        assertEquals(1_825, migrated.intervalDays)
        assertEquals(ScheduleSource.CUSTOM, migrated.source)
        assertEquals(legacy.baselineOdometerKm, migrated.baselineOdometerKm)
        assertEquals(legacy.baselineDateEpochMillis, migrated.baselineDateEpochMillis)
        assertNull(GenioScheduleRuleDefaults.updateIfStillSeedDefault(migrated))
    }

    @Test
    fun migratesDefaultRollerToHybridAndPreservesBaseline() {
        val legacy = rollerRule()
        val migrated = GenioScheduleRuleDefaults.updateIfStillSeedDefault(legacy)!!

        assertEquals(IntervalType.HYBRID, migrated.intervalType)
        assertEquals(25_000, migrated.intervalKm)
        assertEquals(730, migrated.intervalDays)
        assertEquals(ScheduleSource.CUSTOM, migrated.source)
        assertEquals(legacy.baselineOdometerKm, migrated.baselineOdometerKm)
        assertEquals(legacy.baselineDateEpochMillis, migrated.baselineDateEpochMillis)
        assertNull(GenioScheduleRuleDefaults.updateIfStillSeedDefault(migrated))
    }

    @Test
    fun leavesOwnerModifiedRulesUntouched() {
        assertNull(
            GenioScheduleRuleDefaults.updateIfStillSeedDefault(
                tiresRule().copy(intervalKm = 15_000)
            )
        )
        assertNull(
            GenioScheduleRuleDefaults.updateIfStillSeedDefault(
                tiresRule().copy(sourceReference = "Owner adjustment")
            )
        )
        assertNull(
            GenioScheduleRuleDefaults.updateIfStillSeedDefault(
                rollerRule().copy(intervalKm = 12_000, source = ScheduleSource.CUSTOM)
            )
        )
        assertNull(
            GenioScheduleRuleDefaults.updateIfStillSeedDefault(
                rollerRule().copy(isActive = false)
            )
        )
        assertNull(
            GenioScheduleRuleDefaults.updateIfStillSeedDefault(
                engineOilRule().copy(intervalType = IntervalType.HYBRID, intervalDays = 90)
            )
        )
    }

    private fun engineOilRule() = MaintenanceRuleEntity(
        id = 3,
        motorcycleId = 7,
        componentName = "Engine Oil",
        activityType = ActivityType.REPLACEMENT,
        intervalType = IntervalType.DISTANCE,
        intervalKm = MotorcycleModelCatalog.GENIO_ENGINE_OIL_INTERVAL_KM,
        intervalDays = null,
        source = ScheduleSource.MANUFACTURER,
        sourceReference = MotorcycleModelCatalog.GENIO_REFERENCE,
        baselineOdometerKm = 2_500,
        baselineDateEpochMillis = 4_000
    )

    private fun tiresRule() = MaintenanceRuleEntity(
        id = 1,
        motorcycleId = 7,
        componentName = TIRES_COMPONENT_NAME,
        activityType = ActivityType.REPLACEMENT,
        intervalType = IntervalType.HYBRID,
        intervalKm = 10_000,
        intervalDays = 1_825,
        source = ScheduleSource.CUSTOM,
        sourceReference =
            "Distance 10,000 km since installation: Custom; tire age 5 years from DOT week/year: Generic",
        baselineOdometerKm = 1_234,
        baselineDateEpochMillis = 5_678
    )

    private fun rollerRule() = MaintenanceRuleEntity(
        id = 2,
        motorcycleId = 7,
        componentName = "Roller Weight",
        activityType = ActivityType.INSPECTION,
        intervalType = IntervalType.DISTANCE,
        intervalKm = null,
        intervalDays = null,
        source = ScheduleSource.GENERIC,
        sourceReference = "Manual interval not found",
        baselineOdometerKm = 2_345,
        baselineDateEpochMillis = 6_789
    )
}
