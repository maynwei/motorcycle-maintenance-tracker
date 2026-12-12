package com.motorcycletracker.domain.tire

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.domain.schedule.DueTrigger
import com.motorcycletracker.domain.schedule.ScheduleEvaluation
import com.motorcycletracker.domain.schedule.ScheduleStatus
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields

data class TireAxisEvaluation(
    val status: ScheduleStatus,
    val remainingKm: Int? = null,
    val remainingDays: Long? = null,
    val dueDate: LocalDate? = null,
    val nextDueKm: Int? = null
)

data class TirePositionEvaluation(
    val position: TirePosition,
    val distance: TireAxisEvaluation,
    val age: TireAxisEvaluation
) {
    val status: ScheduleStatus
        get() = combineTireStatus(distance.status, age.status)
}

data class TireScheduleEvaluation(
    val status: ScheduleStatus,
    val dueTrigger: DueTrigger,
    val remainingKm: Int?,
    val remainingDays: Long?,
    val positions: List<TirePositionEvaluation>,
    val nextDueKm: Int?,
    val nextDueDate: LocalDate?
)

object TireScheduleEvaluator {
    const val REPLACEMENT_INTERVAL_KM = 10_000
    const val REPLACEMENT_AGE_DAYS = 1_825
    const val DUE_SOON_KM = 1_500
    const val DUE_SOON_DAYS = 180

    fun evaluate(
        tires: List<MotorcycleTireEntity>,
        currentOdometerKm: Int,
        today: LocalDate,
        dueSoonKm: Int = DUE_SOON_KM,
        dueSoonDays: Int = DUE_SOON_DAYS,
        intervalKm: Int? = null,
        intervalDays: Int? = null
    ): TireScheduleEvaluation {
        require(currentOdometerKm >= 0)
        require(dueSoonKm >= 0)
        require(dueSoonDays >= 0)

        val distanceIntervalKm = intervalKm?.takeIf { it > 0 } ?: REPLACEMENT_INTERVAL_KM
        val ageIntervalDays = intervalDays?.takeIf { it > 0 } ?: REPLACEMENT_AGE_DAYS
        val tiresByPosition = tires.associateBy { it.position }
        val positions = TirePosition.entries.map { position ->
            val tire = tiresByPosition[position]
            TirePositionEvaluation(
                position = position,
                distance = evaluateDistance(
                    tire?.installedAtOdometerKm,
                    currentOdometerKm,
                    distanceIntervalKm,
                    dueSoonKm
                ),
                age = evaluateAge(
                    tire?.dotWeek,
                    tire?.dotYear,
                    today,
                    ageIntervalDays,
                    dueSoonDays
                )
            )
        }
        val axes = positions.flatMap { listOf(it.distance, it.age) }
        val status = axes.fold(ScheduleStatus.OK) { current, axis ->
            combineTireStatus(current, axis.status)
        }
        val distanceTriggers = positions.any { it.distance.status.isDue() }
        val timeTriggers = positions.any { it.age.status.isDue() }
        val trigger = when {
            distanceTriggers && timeTriggers -> DueTrigger.BOTH
            distanceTriggers -> DueTrigger.DISTANCE
            timeTriggers -> DueTrigger.TIME
            else -> DueTrigger.NONE
        }

        return TireScheduleEvaluation(
            status = status,
            dueTrigger = trigger,
            remainingKm = positions.mapNotNull { it.distance.remainingKm }.minOrNull(),
            remainingDays = positions.mapNotNull { it.age.remainingDays }.minOrNull(),
            positions = positions,
            nextDueKm = positions.mapNotNull { it.distance.nextDueKm }.minOrNull(),
            nextDueDate = positions.mapNotNull { it.age.dueDate }.minOrNull()
        )
    }

    fun dotWeekStartDate(dotWeek: Int, dotYear: Int): LocalDate? {
        if (dotWeek !in 1..53 || dotYear !in 1900..2100) return null
        val weekOneMonday = LocalDate.of(dotYear, 1, 4)
            .with(WeekFields.ISO.dayOfWeek(), 1)
        val date = weekOneMonday.plusWeeks((dotWeek - 1).toLong())
        return if (dotWeek == 53 && date.get(WeekFields.ISO.weekBasedYear()) != dotYear) {
            LocalDate.of(dotYear, 12, 31)
                .with(WeekFields.ISO.dayOfWeek(), DayOfWeek.MONDAY.value.toLong())
        } else {
            date.takeIf {
                it.get(WeekFields.ISO.weekBasedYear()) == dotYear &&
                    it.get(WeekFields.ISO.weekOfWeekBasedYear()) == dotWeek &&
                    it.dayOfWeek == DayOfWeek.MONDAY
            }
        }
    }

    private fun evaluateDistance(
        installedAtOdometerKm: Int?,
        currentOdometerKm: Int,
        intervalKm: Int,
        dueSoonKm: Int
    ): TireAxisEvaluation {
        if (installedAtOdometerKm == null) {
            return TireAxisEvaluation(ScheduleStatus.UNKNOWN_BASELINE)
        }
        val nextDueKm = installedAtOdometerKm.toLong() + intervalKm
        val remaining = nextDueKm - currentOdometerKm
        val status = when {
            remaining <= 0L -> ScheduleStatus.OVERDUE
            remaining <= dueSoonKm.toLong() -> ScheduleStatus.DUE_SOON
            else -> ScheduleStatus.OK
        }
        return TireAxisEvaluation(
            status = status,
            remainingKm = remaining.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt(),
            nextDueKm = nextDueKm.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
        )
    }

    private fun evaluateAge(
        dotWeek: Int?,
        dotYear: Int?,
        today: LocalDate,
        intervalDays: Int,
        dueSoonDays: Int
    ): TireAxisEvaluation {
        if (dotWeek == null || dotYear == null) {
            return TireAxisEvaluation(ScheduleStatus.UNKNOWN_BASELINE)
        }
        val productionDate = dotWeekStartDate(dotWeek, dotYear)
            ?: return TireAxisEvaluation(ScheduleStatus.UNKNOWN_BASELINE)
        val dueDate = productionDate.plusDays(intervalDays.toLong())
        val remainingDays = ChronoUnit.DAYS.between(today, dueDate)
        val status = when {
            remainingDays <= 0L -> ScheduleStatus.OVERDUE
            remainingDays <= dueSoonDays.toLong() -> ScheduleStatus.DUE_SOON
            else -> ScheduleStatus.OK
        }
        return TireAxisEvaluation(status, remainingDays = remainingDays, dueDate = dueDate)
    }

    private fun ScheduleStatus.isDue(): Boolean =
        this == ScheduleStatus.DUE_SOON || this == ScheduleStatus.OVERDUE
}

fun TireScheduleEvaluation.toScheduleEvaluation(
    rule: MaintenanceRuleEntity
): ScheduleEvaluation = ScheduleEvaluation(
    ruleId = rule.id,
    componentName = rule.componentName,
    status = status,
    dueTrigger = dueTrigger,
    nextDueKm = nextDueKm,
    remainingKm = remainingKm,
    nextDueDate = nextDueDate,
    remainingDays = remainingDays
)

private fun combineTireStatus(first: ScheduleStatus, second: ScheduleStatus): ScheduleStatus = when {
    first == ScheduleStatus.OVERDUE || second == ScheduleStatus.OVERDUE -> ScheduleStatus.OVERDUE
    first == ScheduleStatus.DUE_SOON || second == ScheduleStatus.DUE_SOON -> ScheduleStatus.DUE_SOON
    first == ScheduleStatus.UNKNOWN_BASELINE || second == ScheduleStatus.UNKNOWN_BASELINE ->
        ScheduleStatus.UNKNOWN_BASELINE
    else -> ScheduleStatus.OK
}
