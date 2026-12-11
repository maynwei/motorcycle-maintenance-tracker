package com.motorcycletracker

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.domain.schedule.RuleValidationError
import com.motorcycletracker.domain.schedule.RuleValidationResult
import com.motorcycletracker.domain.schedule.ScheduleSourcePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleSourcePolicyTest {

    private fun baseRule(
        componentName: String = "Engine Oil",
        intervalType: IntervalType = IntervalType.HYBRID,
        intervalKm: Int? = 2_000,
        intervalDays: Int? = 60,
        source: ScheduleSource = ScheduleSource.GENERIC,
        sourceReference: String? = null
    ) = MaintenanceRuleEntity(
        motorcycleId = 1L,
        componentName = componentName,
        activityType = ActivityType.REPLACEMENT,
        intervalType = intervalType,
        intervalKm = intervalKm,
        intervalDays = intervalDays,
        source = source,
        sourceReference = sourceReference
    )

    @Test
    fun manufacturerSource_withoutOfficialReference_isRejected() {
        val resultNull = ScheduleSourcePolicy.validate(
            baseRule(source = ScheduleSource.MANUFACTURER, sourceReference = null)
        )
        val resultBlank = ScheduleSourcePolicy.validate(
            baseRule(source = ScheduleSource.MANUFACTURER, sourceReference = "   ")
        )

        assertTrue(resultNull is RuleValidationResult.Invalid)
        assertTrue(
            RuleValidationError.MISSING_MANUFACTURER_REFERENCE in
                (resultNull as RuleValidationResult.Invalid).errors
        )
        assertTrue(
            RuleValidationError.MISSING_MANUFACTURER_REFERENCE in
                (resultBlank as RuleValidationResult.Invalid).errors
        )
    }

    @Test
    fun manufacturerSource_withOfficialReference_isAccepted() {
        val result = ScheduleSourcePolicy.validate(
            baseRule(
                source = ScheduleSource.MANUFACTURER,
                sourceReference = "Owner Manual Page 42"
            )
        )
        assertEquals(RuleValidationResult.Valid, result)
    }

    @Test
    fun genericAndCustomSources_withoutReference_areAccepted() {
        assertEquals(
            RuleValidationResult.Valid,
            ScheduleSourcePolicy.validate(baseRule(source = ScheduleSource.GENERIC, sourceReference = null))
        )
        assertEquals(
            RuleValidationResult.Valid,
            ScheduleSourcePolicy.validate(baseRule(source = ScheduleSource.CUSTOM, sourceReference = null))
        )
    }

    @Test
    fun genericTemplate_withoutDefinedInterval_isAcceptedAsUnscheduled() {
        assertEquals(
            RuleValidationResult.Valid,
            ScheduleSourcePolicy.validate(
                baseRule(
                    intervalType = IntervalType.DISTANCE,
                    intervalKm = null,
                    intervalDays = null
                )
            )
        )
        assertTrue(
            ScheduleSourcePolicy.validate(
                baseRule(
                    intervalType = IntervalType.DISTANCE,
                    intervalKm = null,
                    intervalDays = null,
                    source = ScheduleSource.MANUFACTURER,
                    sourceReference = "Owner Manual"
                )
            ) is RuleValidationResult.Invalid
        )
    }

    @Test
    fun intervalAndNameConstraints_areValidatedPerIntervalType() {
        val badDistance = ScheduleSourcePolicy.validate(
            baseRule(intervalType = IntervalType.DISTANCE, intervalKm = 0, intervalDays = null)
        ) as RuleValidationResult.Invalid
        assertEquals(setOf(RuleValidationError.INVALID_DISTANCE_INTERVAL), badDistance.errors)

        val badTime = ScheduleSourcePolicy.validate(
            baseRule(intervalType = IntervalType.TIME, intervalKm = null, intervalDays = -5)
        ) as RuleValidationResult.Invalid
        assertEquals(setOf(RuleValidationError.INVALID_TIME_INTERVAL), badTime.errors)

        val badHybrid = ScheduleSourcePolicy.validate(
            baseRule(componentName = " ", intervalType = IntervalType.HYBRID, intervalKm = null, intervalDays = 0)
        ) as RuleValidationResult.Invalid
        assertEquals(
            setOf(
                RuleValidationError.BLANK_COMPONENT_NAME,
                RuleValidationError.INVALID_DISTANCE_INTERVAL,
                RuleValidationError.INVALID_TIME_INTERVAL
            ),
            badHybrid.errors
        )
    }
}
