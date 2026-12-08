package com.motorcycletracker.domain.oil

import com.motorcycletracker.domain.schedule.ScheduleStatus

object OilFilterStatusEvaluator {
    const val PERSONAL_INTERVAL_KM = 4_000

    fun evaluate(
        currentOdometerKm: Int,
        lastChangeOdometerKm: Int?,
        manufacturerIntervalKm: Int?
    ): ScheduleStatus {
        if (lastChangeOdometerKm == null || manufacturerIntervalKm == null || manufacturerIntervalKm <= 0) {
            return ScheduleStatus.UNKNOWN_BASELINE
        }

        val distanceSinceChange = (currentOdometerKm - lastChangeOdometerKm).coerceAtLeast(0)
        return when {
            distanceSinceChange > manufacturerIntervalKm -> ScheduleStatus.OVERDUE
            distanceSinceChange >= PERSONAL_INTERVAL_KM -> ScheduleStatus.DUE_SOON
            else -> ScheduleStatus.OK
        }
    }
}
