package com.motorcycletracker.domain.tire

import kotlin.math.roundToInt

object TirePressureConverter {
    fun psiFromKpa(kpa: Int): Int = (kpa / 6.894757293168).roundToInt()
}
