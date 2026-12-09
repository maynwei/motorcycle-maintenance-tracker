package com.motorcycletracker.domain.oil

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
    val effectiveMaximumKm: Int
)

object OilChangeEvaluator {
    const val DEFAULT_PERSONAL_TARGET_KM = 2_000
    const val VIXION_MANUFACTURER_INTERVAL_KM = 3_000
    const val SEMI_SYNTHETIC_MAXIMUM_KM = 5_000
    const val SEMI_SYNTHETIC_MAXIMUM_DAYS = 120
    const val FULL_SYNTHETIC_MAXIMUM_KM = 10_000
    const val FULL_SYNTHETIC_MAXIMUM_DAYS = 180
    private const val MILLIS_PER_DAY = 86_400_000L

    fun isVixionModel(model: String): Boolean =
        model.filter(Char::isLetterOrDigit).contains("vixion", ignoreCase = true)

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
        personalTargetKm: Int = DEFAULT_PERSONAL_TARGET_KM,
        manufacturerIntervalKm: Int = VIXION_MANUFACTURER_INTERVAL_KM,
        productMaximumKm: Int? = null,
        baseOil: String? = null,
        baselineDateEpochMillis: Long? = null,
        nowEpochMillis: Long = System.currentTimeMillis(),
        dueSoonDaysThreshold: Int = 14
    ): OilChangeEvaluation {
        require(currentOdometerKm >= 0)
        require(personalTargetKm > 0)
        require(manufacturerIntervalKm > 0)
        require(productMaximumKm == null || productMaximumKm > 0)
        require(dueSoonDaysThreshold >= 0)

        val genericLimit = genericLimitFor(baseOil)
        val maximumKm = productMaximumKm ?: genericLimit?.maximumKm ?: manufacturerIntervalKm
        val distanceSinceChange = lastChangeOdometerKm?.let {
            require(it >= 0)
            (currentOdometerKm - it).coerceAtLeast(0)
        }
        val distanceStatus = distanceSinceChange?.let { distance ->
            when {
                distance > maximumKm -> OilChangeStatus.OVERDUE
                distance > manufacturerIntervalKm -> OilChangeStatus.NEED_ATTENTION
                distance >= minOf(personalTargetKm, manufacturerIntervalKm, maximumKm) ->
                    OilChangeStatus.NEED_CHANGE
                else -> OilChangeStatus.GOOD
            }
        } ?: OilChangeStatus.UNKNOWN_BASELINE

        val timeStatus = if (genericLimit == null) {
            null
        } else {
            baselineDateEpochMillis?.let { baselineDate ->
                val daysSinceChange = ((nowEpochMillis - baselineDate).coerceAtLeast(0L) / MILLIS_PER_DAY)
                when {
                    daysSinceChange > genericLimit.maximumDays -> OilChangeStatus.OVERDUE
                    daysSinceChange >= (genericLimit.maximumDays - dueSoonDaysThreshold).coerceAtLeast(0) ->
                        OilChangeStatus.NEED_ATTENTION
                    else -> OilChangeStatus.GOOD
                }
            } ?: OilChangeStatus.UNKNOWN_BASELINE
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
            effectiveMaximumKm = maximumKm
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
