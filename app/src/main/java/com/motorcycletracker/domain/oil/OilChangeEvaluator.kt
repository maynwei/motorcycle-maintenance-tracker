package com.motorcycletracker.domain.oil

enum class OilChangeStatus {
    GOOD,
    NEED_CHANGE,
    OVERDUE,
    UNKNOWN_BASELINE
}

data class OilChangeEvaluation(
    val status: OilChangeStatus,
    val kilometersSinceChange: Int?,
    val effectiveMaximumKm: Int
)

object OilChangeEvaluator {
    const val DEFAULT_PERSONAL_TARGET_KM = 2_000
    const val VIXION_MANUFACTURER_INTERVAL_KM = 3_000

    fun isVixionModel(model: String): Boolean =
        model.filter(Char::isLetterOrDigit).contains("vixion", ignoreCase = true)

    fun evaluate(
        currentOdometerKm: Int,
        lastChangeOdometerKm: Int?,
        personalTargetKm: Int = DEFAULT_PERSONAL_TARGET_KM,
        manufacturerIntervalKm: Int = VIXION_MANUFACTURER_INTERVAL_KM,
        productMaximumKm: Int? = null
    ): OilChangeEvaluation {
        require(currentOdometerKm >= 0)
        require(personalTargetKm > 0)
        require(manufacturerIntervalKm > 0)
        require(productMaximumKm == null || productMaximumKm > 0)

        val maximumKm = minOf(manufacturerIntervalKm, productMaximumKm ?: Int.MAX_VALUE)
        if (lastChangeOdometerKm == null) {
            return OilChangeEvaluation(
                status = OilChangeStatus.UNKNOWN_BASELINE,
                kilometersSinceChange = null,
                effectiveMaximumKm = maximumKm
            )
        }
        require(lastChangeOdometerKm >= 0)

        val distanceSinceChange = (currentOdometerKm - lastChangeOdometerKm).coerceAtLeast(0)
        val status = when {
            distanceSinceChange > maximumKm -> OilChangeStatus.OVERDUE
            distanceSinceChange >= personalTargetKm -> OilChangeStatus.NEED_CHANGE
            else -> OilChangeStatus.GOOD
        }
        return OilChangeEvaluation(status, distanceSinceChange, maximumKm)
    }
}
