package com.motorcycletracker.domain.template

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource

enum class MotorcycleTemplatePreset {
    VIXION_GENERIC_BASELINE,
    GENERIC_COMMUTER,
    CUSTOM_EMPTY
}

private data class TemplateRuleSpec(
    val componentName: String,
    val activityType: ActivityType,
    val intervalType: IntervalType,
    val intervalKm: Int? = null,
    val intervalDays: Int? = null
)

/**
 * Provides non-manufacturer baseline templates for onboarding motorcycles.
 * Unconfirmed variants (e.g., 2011 Vixion, ~2022 Genio) must never be labeled MANUFACTURER.
 */
object MaintenanceTemplateCatalog {
    private const val VIXION_REFERENCE =
        "Generic Vixion-class commuter baseline (not an official manufacturer manual; variant unconfirmed)"
    private const val GENERIC_REFERENCE =
        "Generic commuter motorcycle baseline (verify against official owner manual)"

    private val vixionSpecs = listOf(
        TemplateRuleSpec("Engine Oil", ActivityType.REPLACEMENT, IntervalType.HYBRID, intervalKm = 2_000, intervalDays = 60),
        TemplateRuleSpec("Oil Filter", ActivityType.REPLACEMENT, IntervalType.DISTANCE, intervalKm = 6_000),
        TemplateRuleSpec("Spark Plug", ActivityType.REPLACEMENT, IntervalType.DISTANCE, intervalKm = 8_000),
        TemplateRuleSpec("Air Filter", ActivityType.REPLACEMENT, IntervalType.DISTANCE, intervalKm = 12_000),
        TemplateRuleSpec("Drive Chain & Sprocket Check", ActivityType.INSPECTION, IntervalType.HYBRID, intervalKm = 1_000, intervalDays = 30),
        TemplateRuleSpec("Brake Pad Inspection", ActivityType.INSPECTION, IntervalType.HYBRID, intervalKm = 4_000, intervalDays = 120)
    )

    private val genericCommuterSpecs = listOf(
        TemplateRuleSpec("Engine Oil", ActivityType.REPLACEMENT, IntervalType.HYBRID, intervalKm = 2_000, intervalDays = 60),
        TemplateRuleSpec("Spark Plug", ActivityType.REPLACEMENT, IntervalType.DISTANCE, intervalKm = 8_000),
        TemplateRuleSpec("Air Filter", ActivityType.REPLACEMENT, IntervalType.DISTANCE, intervalKm = 12_000),
        TemplateRuleSpec("Brake System Inspection", ActivityType.INSPECTION, IntervalType.HYBRID, intervalKm = 4_000, intervalDays = 120),
        TemplateRuleSpec("Tire & Tread Inspection", ActivityType.INSPECTION, IntervalType.HYBRID, intervalKm = 2_000, intervalDays = 60)
    )

    fun buildRules(
        motorcycleId: Long,
        preset: MotorcycleTemplatePreset
    ): List<MaintenanceRuleEntity> {
        val (specs, reference) = when (preset) {
            MotorcycleTemplatePreset.VIXION_GENERIC_BASELINE -> vixionSpecs to VIXION_REFERENCE
            MotorcycleTemplatePreset.GENERIC_COMMUTER -> genericCommuterSpecs to GENERIC_REFERENCE
            MotorcycleTemplatePreset.CUSTOM_EMPTY -> return emptyList()
        }

        // Baselines remain null until a concrete replacement is logged so unknown service
        // history is never silently treated as freshly serviced.
        return specs.map { spec ->
            MaintenanceRuleEntity(
                motorcycleId = motorcycleId,
                componentName = spec.componentName,
                activityType = spec.activityType,
                intervalType = spec.intervalType,
                intervalKm = spec.intervalKm,
                intervalDays = spec.intervalDays,
                source = ScheduleSource.GENERIC,
                sourceReference = reference,
                baselineOdometerKm = null,
                baselineDateEpochMillis = null,
                isActive = true
            )
        }
    }
}
