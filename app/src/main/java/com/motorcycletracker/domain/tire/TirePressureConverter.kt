package com.motorcycletracker.domain.tire

import kotlin.math.roundToInt

object TirePressureConverter {
    fun psiFromKpa(kpa: Int): Int = (kpa / 6.894757293168).roundToInt()
    fun kpaFromPsi(psi: Int): Int = (psi * 6.894757293168).roundToInt()

    fun isValidPsi(psi: Int): Boolean = psi in 11..80
    fun isValidKpa(kpa: Int): Boolean = kpa in 75..550
}
