package com.motorcycletracker.domain.oil

import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.seed.MotorcycleModelIds

object OilCompatibilityEvaluator {
    fun shouldShowVixionManualSaeNote(model: MotorcycleModelEntity?, sae: String?): Boolean =
        model?.id == MotorcycleModelIds.YAMAHA_VIXION_3C1 &&
            sae?.trim()?.uppercase(java.util.Locale.ROOT).let { it != null && it !in setOf("20W-40", "20W-50") }

    fun isWetClutchMismatch(
        model: MotorcycleModelEntity?,
        oil: OilProductEntity
    ): Boolean {
        if (oil.category != OilCategory.ENGINE) return false

        val modelJasoGrades = model?.engineOilJaso
            ?.split(gradeSeparators)
            ?.toSet()
            .orEmpty()
        val oilJasoGrades = oil.jaso
            .split(gradeSeparators)
            .toSet()

        val modelRequiresWetClutchOil = modelJasoGrades.any { it == "MA" || it == "MA2" }
        return modelRequiresWetClutchOil && "MB" in oilJasoGrades
    }

    private val gradeSeparators = Regex("[^A-Za-z0-9]+")
}
