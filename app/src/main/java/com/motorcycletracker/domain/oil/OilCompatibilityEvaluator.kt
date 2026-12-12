package com.motorcycletracker.domain.oil

import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.OilCategory

object OilCompatibilityEvaluator {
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
