package com.motorcycletracker.data.seed

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import java.util.Locale

object TireCompoundScheduleDefaults {
    const val DEFAULT_INTERVAL_KM = 10_000
    const val DEFAULT_AGE_INTERVAL_DAYS = 1_825

    fun intervalForCompounds(compounds: List<TireCompound>): Int? {
        if (compounds.isEmpty() || compounds.any { it == TireCompound.UNKNOWN }) return null
        return compounds.mapNotNull { it.defaultIntervalKm }.minOrNull()
    }

    fun seedIntervalForModel(modelId: String?): Int? {
        val products = TireCatalog.forModel(modelId)
        if (products.isEmpty()) return null
        return intervalForCompounds(products.map { it.compound })
    }

    fun sourceReference(intervalKm: Int): String =
        "Distance ${String.format(Locale.US, "%,d", intervalKm)} km since installation: " +
            "Custom; tire age 5 years from DOT week/year: Generic"

    fun genericReference(intervalKm: Int): String =
        "Generic tire replacement interval: ${String.format(Locale.US, "%,d", intervalKm)} km " +
            "from installation; generic age interval: 5 years from DOT week/year"

    fun updateIfStillDefault(
        rule: MaintenanceRuleEntity,
        previousDefaultKm: Int?,
        newDefaultKm: Int?
    ): MaintenanceRuleEntity? {
        if (previousDefaultKm == null || newDefaultKm == null ||
            previousDefaultKm == newDefaultKm
        ) {
            return null
        }
        val stillDefault = rule.isActive &&
            rule.componentName.equals(TIRES_COMPONENT_NAME, ignoreCase = true) &&
            rule.activityType == ActivityType.REPLACEMENT &&
            rule.intervalType == IntervalType.HYBRID &&
            rule.intervalKm == previousDefaultKm &&
            rule.intervalDays == DEFAULT_AGE_INTERVAL_DAYS &&
            rule.source == ScheduleSource.CUSTOM &&
            rule.sourceReference == sourceReference(previousDefaultKm)
        if (!stillDefault) return null

        return rule.copy(
            intervalKm = newDefaultKm,
            sourceReference = sourceReference(newDefaultKm)
        )
    }
}
