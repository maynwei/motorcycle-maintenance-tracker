package com.motorcycletracker.domain.oil

import com.motorcycletracker.domain.schedule.ScheduleStatus

enum class OilChangeStatus {
    GOOD,
    NEED_CHANGE,
    NEED_ATTENTION,
    OVERDUE,
    UNKNOWN_BASELINE
}

data class OilChangeGenericLimit(
    val maximumKm: Int,
    val maximumDays: Int,
    val months: Int
)

data class OilChangeEvaluation(
    val status: OilChangeStatus,
    val kilometersSinceChange: Int?,
    val effectiveMaximumKm: Int?,
    val distanceStatus: OilChangeStatus,
    val timeStatus: OilChangeStatus?,
    val remainingKm: Int?,
    val remainingDays: Long?
)

object OilChangeEvaluator {
    const val SEMI_SYNTHETIC_MAXIMUM_KM = 5_000
    const val SEMI_SYNTHETIC_MAXIMUM_DAYS = 120
    const val FULL_SYNTHETIC_MAXIMUM_KM = 10_000
    const val FULL_SYNTHETIC_MAXIMUM_DAYS = 180
    private const val MILLIS_PER_DAY = 86_400_000L

    fun genericLimitFor(baseOil: String?): OilChangeGenericLimit? = when {
        baseOil == null -> null
        baseOil.startsWith("Full Synthetic", ignoreCase = true) ->
            OilChangeGenericLimit(
                maximumKm = FULL_SYNTHETIC_MAXIMUM_KM,
                maximumDays = FULL_SYNTHETIC_MAXIMUM_DAYS,
                months = 6
            )
        baseOil.startsWith("Semi-Synthetic", ignoreCase = true) ->
            OilChangeGenericLimit(
                maximumKm = SEMI_SYNTHETIC_MAXIMUM_KM,
                maximumDays = SEMI_SYNTHETIC_MAXIMUM_DAYS,
                months = 4
            )
        else -> null
    }

    fun evaluate(
        currentOdometerKm: Int,
        lastChangeOdometerKm: Int?,
        personalTargetKm: Int?,
        manufacturerIntervalKm: Int?,
        manufacturerIntervalDays: Int? = null,
        productMaximumKm: Int? = null,
        baseOil: String? = null,
        baselineDateEpochMillis: Long? = null,
        nowEpochMillis: Long = System.currentTimeMillis(),
        dueSoonDaysThreshold: Int = 14
    ): OilChangeEvaluation {
        require(currentOdometerKm >= 0)
        require(personalTargetKm == null || personalTargetKm > 0)
        require(manufacturerIntervalKm == null || manufacturerIntervalKm > 0)
        require(manufacturerIntervalDays == null || manufacturerIntervalDays > 0)
        require(productMaximumKm == null || productMaximumKm > 0)
        require(dueSoonDaysThreshold >= 0)

        val genericLimit = genericLimitFor(baseOil)
        val maximumKm = productMaximumKm ?: genericLimit?.maximumKm ?: manufacturerIntervalKm
        val distanceSinceChange = lastChangeOdometerKm?.let {
            require(it >= 0)
            (currentOdometerKm - it).coerceAtLeast(0)
        }
        val distanceStatus = distanceSinceChange
            ?.takeIf {
                personalTargetKm != null || manufacturerIntervalKm != null || maximumKm != null
            }
            ?.let { distance ->
            when {
                maximumKm != null && distance > maximumKm -> OilChangeStatus.OVERDUE
                manufacturerIntervalKm != null && distance > manufacturerIntervalKm ->
                    OilChangeStatus.NEED_ATTENTION
                distance >= minOf(
                    personalTargetKm ?: Int.MAX_VALUE,
                    manufacturerIntervalKm ?: Int.MAX_VALUE,
                    maximumKm ?: Int.MAX_VALUE
                ) ->
                    OilChangeStatus.NEED_CHANGE
                else -> OilChangeStatus.GOOD
            }
        } ?: OilChangeStatus.UNKNOWN_BASELINE

        val maximumDays = listOfNotNull(
            genericLimit?.maximumDays,
            manufacturerIntervalDays
        ).minOrNull()
        val daysSinceChange = baselineDateEpochMillis?.let { baselineDate ->
            (nowEpochMillis - baselineDate).coerceAtLeast(0L) / MILLIS_PER_DAY
        }
        val timeStatus = when {
            maximumDays == null -> null
            daysSinceChange == null -> OilChangeStatus.UNKNOWN_BASELINE
            daysSinceChange > maximumDays -> OilChangeStatus.OVERDUE
            daysSinceChange >= (maximumDays - dueSoonDaysThreshold).coerceAtLeast(0) ->
                OilChangeStatus.NEED_ATTENTION
            else -> OilChangeStatus.GOOD
        }
        val distanceTargetKm = listOfNotNull(
            personalTargetKm,
            manufacturerIntervalKm,
            maximumKm
        ).minOrNull()
        val remainingKm = if (distanceSinceChange != null && distanceTargetKm != null) {
            distanceTargetKm - distanceSinceChange
        } else {
            null
        }
        val remainingDays = if (daysSinceChange != null && maximumDays != null) {
            maximumDays.toLong() - daysSinceChange
        } else {
            null
        }

        val knownStatuses = listOfNotNull(distanceStatus, timeStatus)
            .filterNot { it == OilChangeStatus.UNKNOWN_BASELINE }
        val worstKnownStatus = knownStatuses.maxByOrNull(::severity)
        val hasUnknownAxis = distanceStatus == OilChangeStatus.UNKNOWN_BASELINE ||
            timeStatus == OilChangeStatus.UNKNOWN_BASELINE
        val status = when {
            worstKnownStatus == null -> OilChangeStatus.UNKNOWN_BASELINE
            hasUnknownAxis && worstKnownStatus == OilChangeStatus.GOOD -> OilChangeStatus.UNKNOWN_BASELINE
            else -> worstKnownStatus
        }

        return OilChangeEvaluation(
            status = status,
            kilometersSinceChange = distanceSinceChange,
            effectiveMaximumKm = maximumKm,
            distanceStatus = distanceStatus,
            timeStatus = timeStatus,
            remainingKm = remainingKm,
            remainingDays = remainingDays
        )
    }

    private fun severity(status: OilChangeStatus): Int = when (status) {
        OilChangeStatus.GOOD -> 0
        OilChangeStatus.NEED_CHANGE -> 1
        OilChangeStatus.NEED_ATTENTION -> 2
        OilChangeStatus.OVERDUE -> 3
        OilChangeStatus.UNKNOWN_BASELINE -> -1
    }
}

fun OilChangeStatus.toScheduleStatus(fallback: ScheduleStatus): ScheduleStatus = when (this) {
    OilChangeStatus.GOOD -> ScheduleStatus.OK
    OilChangeStatus.NEED_CHANGE,
    OilChangeStatus.NEED_ATTENTION -> ScheduleStatus.DUE_SOON
    OilChangeStatus.OVERDUE -> ScheduleStatus.OVERDUE
    OilChangeStatus.UNKNOWN_BASELINE -> fallback
}
