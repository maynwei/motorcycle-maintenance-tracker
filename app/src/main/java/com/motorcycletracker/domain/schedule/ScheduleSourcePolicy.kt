package com.motorcycletracker.domain.schedule

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource

enum class RuleValidationError {
    BLANK_COMPONENT_NAME,
    MISSING_MANUFACTURER_REFERENCE,
    INVALID_DISTANCE_INTERVAL,
    INVALID_TIME_INTERVAL
}

sealed interface RuleValidationResult {
    data object Valid : RuleValidationResult
    data class Invalid(val errors: Set<RuleValidationError>) : RuleValidationResult
}

/**
 * Enforces business rules for maintenance schedule definitions, including
 * prohibiting MANUFACTURER rules without an official source reference.
 */
object ScheduleSourcePolicy {
    fun validate(rule: MaintenanceRuleEntity): RuleValidationResult {
        val errors = linkedSetOf<RuleValidationError>()

        if (rule.componentName.isBlank()) {
            errors += RuleValidationError.BLANK_COMPONENT_NAME
        }

        if (rule.source == ScheduleSource.MANUFACTURER && rule.sourceReference.isNullOrBlank()) {
            errors += RuleValidationError.MISSING_MANUFACTURER_REFERENCE
        }

        val hasNoScheduleInterval = rule.intervalKm == null && rule.intervalDays == null
        val unscheduledGenericTemplate =
            rule.source == ScheduleSource.GENERIC && hasNoScheduleInterval
        val needsDistance = !unscheduledGenericTemplate &&
            (rule.intervalType == IntervalType.DISTANCE || rule.intervalType == IntervalType.HYBRID)
        val needsTime = !unscheduledGenericTemplate &&
            (rule.intervalType == IntervalType.TIME || rule.intervalType == IntervalType.HYBRID)

        if (needsDistance && (rule.intervalKm == null || rule.intervalKm <= 0)) {
            errors += RuleValidationError.INVALID_DISTANCE_INTERVAL
        }
        if (needsTime && (rule.intervalDays == null || rule.intervalDays <= 0)) {
            errors += RuleValidationError.INVALID_TIME_INTERVAL
        }

        return if (errors.isEmpty()) RuleValidationResult.Valid else RuleValidationResult.Invalid(errors)
    }
}
