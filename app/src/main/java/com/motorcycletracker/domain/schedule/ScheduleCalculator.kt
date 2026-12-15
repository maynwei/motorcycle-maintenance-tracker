package com.motorcycletracker.domain.schedule

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.IntervalType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class ScheduleStatus {
    OVERDUE,
    NEED_ATTENTION,
    DUE_SOON,
    OK,
    UNKNOWN_BASELINE;

    companion object {
        fun worstOf(statuses: Iterable<ScheduleStatus>): ScheduleStatus =
            statuses
                .filterNot { it == UNKNOWN_BASELINE }
                .minByOrNull { it.ordinal }
                ?: UNKNOWN_BASELINE
    }
}

enum class DueTrigger {
    DISTANCE,
    TIME,
    BOTH,
    NONE
}

data class ScheduleEvaluation(
    val ruleId: Long,
    val componentName: String,
    val status: ScheduleStatus,
    val dueTrigger: DueTrigger,
    val nextDueKm: Int?,
    val remainingKm: Int?,
    val nextDueDate: LocalDate?,
    val remainingDays: Long?
)

/**
 * Pure Kotlin maintenance schedule calculator.
 * Evaluates distance, time, and hybrid (whichever comes first) intervals from the last known baseline.
 */
object ScheduleCalculator {
    const val DEFAULT_DUE_SOON_KM = 500
    const val DEFAULT_DUE_SOON_DAYS = 14

    fun evaluate(
        rule: MaintenanceRuleEntity,
        currentOdometerKm: Int,
        currentEpochMillis: Long,
        dueSoonKmThreshold: Int = DEFAULT_DUE_SOON_KM,
        dueSoonDaysThreshold: Int = DEFAULT_DUE_SOON_DAYS,
        zoneId: ZoneId = ZoneId.of("Asia/Jakarta")
    ): ScheduleEvaluation {
        require(dueSoonKmThreshold >= 0) { "dueSoonKmThreshold must be non-negative" }
        require(dueSoonDaysThreshold >= 0) { "dueSoonDaysThreshold must be non-negative" }

        val distanceCheck = evaluateDistance(
            rule = rule,
            currentOdometerKm = currentOdometerKm,
            dueSoonKmThreshold = dueSoonKmThreshold
        )
        val timeCheck = evaluateTime(
            rule = rule,
            currentEpochMillis = currentEpochMillis,
            dueSoonDaysThreshold = dueSoonDaysThreshold,
            zoneId = zoneId
        )

        val (status, trigger) = when (rule.intervalType) {
            IntervalType.DISTANCE -> {
                val s = distanceCheck.status
                s to if (s == ScheduleStatus.UNKNOWN_BASELINE) DueTrigger.NONE else DueTrigger.DISTANCE
            }

            IntervalType.TIME -> {
                val s = timeCheck.status
                s to if (s == ScheduleStatus.UNKNOWN_BASELINE) DueTrigger.NONE else DueTrigger.TIME
            }

            IntervalType.HYBRID -> combineHybrid(distanceCheck, timeCheck, rule)
        }

        return ScheduleEvaluation(
            ruleId = rule.id,
            componentName = rule.componentName,
            status = status,
            dueTrigger = trigger,
            nextDueKm = distanceCheck.nextDueKm,
            remainingKm = distanceCheck.remainingKm,
            nextDueDate = timeCheck.nextDueDate,
            remainingDays = timeCheck.remainingDays
        )
    }

    private fun evaluateDistance(
        rule: MaintenanceRuleEntity,
        currentOdometerKm: Int,
        dueSoonKmThreshold: Int
    ): DimensionResult {
        val usesDistance = rule.intervalType == IntervalType.DISTANCE || rule.intervalType == IntervalType.HYBRID
        val baselineKm = rule.baselineOdometerKm
        val intervalKm = rule.intervalKm
        if (!usesDistance || baselineKm == null || intervalKm == null || intervalKm <= 0) {
            return DimensionResult(status = ScheduleStatus.UNKNOWN_BASELINE)
        }

        val nextDueKm = baselineKm + intervalKm
        val remainingKm = nextDueKm - currentOdometerKm
        val elapsedKm = (currentOdometerKm - baselineKm).coerceAtLeast(0)
        val personalTarget = rule.personalTargetKm
        val limit = rule.limitKm
        val status = when {
            limit != null && elapsedKm > limit -> ScheduleStatus.OVERDUE
            elapsedKm >= intervalKm ->
                if (limit != null) ScheduleStatus.NEED_ATTENTION
                else ScheduleStatus.OVERDUE
            personalTarget != null && elapsedKm >= personalTarget -> ScheduleStatus.DUE_SOON
            personalTarget != null && remainingKm <= dueSoonKmThreshold -> ScheduleStatus.DUE_SOON
            remainingKm <= 0 -> ScheduleStatus.OVERDUE
            remainingKm <= dueSoonKmThreshold -> ScheduleStatus.DUE_SOON
            else -> ScheduleStatus.OK
        }
        return DimensionResult(
            status = status,
            nextDueKm = nextDueKm,
            remainingKm = remainingKm,
            progressRatio = remainingKm.toDouble() / intervalKm.toDouble()
        )
    }

    private fun evaluateTime(
        rule: MaintenanceRuleEntity,
        currentEpochMillis: Long,
        dueSoonDaysThreshold: Int,
        zoneId: ZoneId
    ): DimensionResult {
        val usesTime = rule.intervalType == IntervalType.TIME || rule.intervalType == IntervalType.HYBRID
        val baselineMillis = rule.baselineDateEpochMillis
        val intervalDays = rule.intervalDays
        if (!usesTime || baselineMillis == null || intervalDays == null || intervalDays <= 0) {
            return DimensionResult(status = ScheduleStatus.UNKNOWN_BASELINE)
        }

        val baselineDate = Instant.ofEpochMilli(baselineMillis).atZone(zoneId).toLocalDate()
        val currentDate = Instant.ofEpochMilli(currentEpochMillis).atZone(zoneId).toLocalDate()
        val nextDueDate = baselineDate.plusDays(intervalDays.toLong())
        val remainingDays = ChronoUnit.DAYS.between(currentDate, nextDueDate)
        val elapsedDays = ChronoUnit.DAYS.between(baselineDate, currentDate).coerceAtLeast(0L)
        val personalTarget = rule.personalTargetDays
        val limit = rule.limitDays
        val status = when {
            limit != null && elapsedDays > limit.toLong() -> ScheduleStatus.OVERDUE
            elapsedDays >= intervalDays.toLong() ->
                if (limit != null) ScheduleStatus.NEED_ATTENTION
                else ScheduleStatus.OVERDUE
            personalTarget != null && elapsedDays >= personalTarget.toLong() -> ScheduleStatus.DUE_SOON
            remainingDays <= 0L -> ScheduleStatus.OVERDUE
            remainingDays <= dueSoonDaysThreshold.toLong() -> ScheduleStatus.DUE_SOON
            else -> ScheduleStatus.OK
        }
        return DimensionResult(
            status = status,
            nextDueDate = nextDueDate,
            remainingDays = remainingDays,
            progressRatio = remainingDays.toDouble() / intervalDays.toDouble()
        )
    }

    private fun combineHybrid(
        distance: DimensionResult,
        time: DimensionResult,
        rule: MaintenanceRuleEntity
    ): Pair<ScheduleStatus, DueTrigger> {
        val distStatus = distance.status
        val timeStatus = time.status

        if (distStatus == ScheduleStatus.UNKNOWN_BASELINE && timeStatus == ScheduleStatus.UNKNOWN_BASELINE) {
            return ScheduleStatus.UNKNOWN_BASELINE to DueTrigger.NONE
        }

        // Urgent statuses from a known dimension take precedence over missing info.
        if (distStatus == ScheduleStatus.OVERDUE || timeStatus == ScheduleStatus.OVERDUE) {
            val trigger = when {
                distStatus == ScheduleStatus.OVERDUE && timeStatus == ScheduleStatus.OVERDUE -> DueTrigger.BOTH
                distStatus == ScheduleStatus.OVERDUE -> DueTrigger.DISTANCE
                else -> DueTrigger.TIME
            }
            return ScheduleStatus.OVERDUE to trigger
        }

        if (distStatus == ScheduleStatus.NEED_ATTENTION ||
            timeStatus == ScheduleStatus.NEED_ATTENTION
        ) {
            val trigger = when {
                distStatus == ScheduleStatus.NEED_ATTENTION &&
                    timeStatus == ScheduleStatus.NEED_ATTENTION -> closerTrigger(distance.progressRatio, time.progressRatio)
                distStatus == ScheduleStatus.NEED_ATTENTION -> DueTrigger.DISTANCE
                else -> DueTrigger.TIME
            }
            return ScheduleStatus.NEED_ATTENTION to trigger
        }

        if (distStatus == ScheduleStatus.DUE_SOON || timeStatus == ScheduleStatus.DUE_SOON) {
            val trigger = when {
                distStatus == ScheduleStatus.DUE_SOON && timeStatus == ScheduleStatus.DUE_SOON ->
                    closerTrigger(distance.progressRatio, time.progressRatio)
                distStatus == ScheduleStatus.DUE_SOON -> DueTrigger.DISTANCE
                else -> DueTrigger.TIME
            }
            return ScheduleStatus.DUE_SOON to trigger
        }

        // Never treat a partially unbaselined hybrid rule as fully OK.
        if (distStatus == ScheduleStatus.UNKNOWN_BASELINE || timeStatus == ScheduleStatus.UNKNOWN_BASELINE) {
            val missingOnlyBaseline = (rule.intervalKm ?: 0) > 0 && (rule.intervalDays ?: 0) > 0
            if (missingOnlyBaseline) {
                return ScheduleStatus.UNKNOWN_BASELINE to DueTrigger.NONE
            }
        }

        return ScheduleStatus.OK to closerTrigger(distance.progressRatio, time.progressRatio)
    }

    private fun closerTrigger(distanceRatio: Double?, timeRatio: Double?): DueTrigger {
        if (distanceRatio == null && timeRatio == null) return DueTrigger.NONE
        if (distanceRatio == null) return DueTrigger.TIME
        if (timeRatio == null) return DueTrigger.DISTANCE
        return when {
            distanceRatio < timeRatio -> DueTrigger.DISTANCE
            timeRatio < distanceRatio -> DueTrigger.TIME
            else -> DueTrigger.BOTH
        }
    }

    private data class DimensionResult(
        val status: ScheduleStatus,
        val nextDueKm: Int? = null,
        val remainingKm: Int? = null,
        val nextDueDate: LocalDate? = null,
        val remainingDays: Long? = null,
        val progressRatio: Double? = null
    )
}
