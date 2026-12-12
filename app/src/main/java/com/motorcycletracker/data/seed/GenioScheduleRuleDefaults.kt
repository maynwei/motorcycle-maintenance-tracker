package com.motorcycletracker.data.seed

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.ENGINE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.seed.MotorcycleModelCatalog.GENIO_ENGINE_OIL_INTERVAL_DAYS
import com.motorcycletracker.data.seed.MotorcycleModelCatalog.GENIO_ENGINE_OIL_INTERVAL_KM
import com.motorcycletracker.data.seed.MotorcycleModelCatalog.GENIO_REFERENCE

object GenioScheduleRuleDefaults {
    const val GENIO_TIRES_SOURCE_REFERENCE =
        "Distance 20,000 km since installation: Custom; tire age 5 years from DOT week/year: Generic"
    const val GENIO_ROLLER_SOURCE_REFERENCE =
        "Owner decision; manual interval not found"

    private const val LEGACY_GENIO_TIRES_SOURCE_REFERENCE =
        "Distance 10,000 km since installation: Custom; tire age 5 years from DOT week/year: Generic"
    private const val LEGACY_ROLLER_SOURCE_REFERENCE = "Manual interval not found"

    fun updateIfStillSeedDefault(rule: MaintenanceRuleEntity): MaintenanceRuleEntity? {
        if (!rule.isActive) return null

        return when {
            rule.componentName.equals(ENGINE_OIL_COMPONENT_NAME, ignoreCase = true) &&
                rule.activityType == ActivityType.REPLACEMENT &&
                rule.intervalType == IntervalType.DISTANCE &&
                rule.intervalKm == GENIO_ENGINE_OIL_INTERVAL_KM &&
                rule.intervalDays == null &&
                rule.source == ScheduleSource.MANUFACTURER &&
                rule.sourceReference == GENIO_REFERENCE ->
                rule.copy(
                    intervalType = IntervalType.HYBRID,
                    intervalDays = GENIO_ENGINE_OIL_INTERVAL_DAYS
                )

            rule.componentName.equals(TIRES_COMPONENT_NAME, ignoreCase = true) &&
                rule.activityType == ActivityType.REPLACEMENT &&
                rule.intervalType == IntervalType.HYBRID &&
                rule.intervalKm == 10_000 &&
                rule.intervalDays == 1_825 &&
                rule.source == ScheduleSource.CUSTOM &&
                rule.sourceReference == LEGACY_GENIO_TIRES_SOURCE_REFERENCE ->
                rule.copy(
                    intervalKm = 20_000,
                    sourceReference = GENIO_TIRES_SOURCE_REFERENCE
                )

            rule.componentName.equals("Roller Weight", ignoreCase = true) &&
                rule.activityType == ActivityType.INSPECTION &&
                rule.intervalType == IntervalType.DISTANCE &&
                rule.intervalKm == null &&
                rule.intervalDays == null &&
                rule.source == ScheduleSource.GENERIC &&
                rule.sourceReference == LEGACY_ROLLER_SOURCE_REFERENCE ->
                rule.copy(
                    intervalType = IntervalType.HYBRID,
                    intervalKm = 25_000,
                    intervalDays = 730,
                    source = ScheduleSource.CUSTOM,
                    sourceReference = GENIO_ROLLER_SOURCE_REFERENCE
                )

            else -> null
        }
    }
}
