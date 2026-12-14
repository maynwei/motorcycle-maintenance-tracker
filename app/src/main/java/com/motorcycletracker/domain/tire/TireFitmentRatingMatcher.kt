package com.motorcycletracker.domain.tire

import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.seed.TireCatalog
import com.motorcycletracker.data.seed.TireCatalogConfidence
import com.motorcycletracker.data.seed.TireCatalogFitment
import com.motorcycletracker.data.seed.TireCatalogProduct
import java.util.Locale

data class TireFitmentRatingMatch(
    val fitment: TireCatalogFitment,
    val rating: TireRating
)

object TireFitmentRatingMatcher {
    private val ratingSuffixRegex = Regex("\\s*(\\d{2,3}[A-Z])$")

    fun match(
        motorcycle: MotorcycleEntity,
        position: TirePosition,
        installedTires: List<MotorcycleTireEntity>,
        products: List<TireCatalogProduct> = TireCatalog.products
    ): TireFitmentRatingMatch? {
        val product = matchProduct(motorcycle, position, installedTires, products)
        val tire = installedTires.singleOrNull {
            it.motorcycleId == motorcycle.id && it.position == position
        }
        val size = tire?.tireSize ?: if (tire == null) motorcycle.recordedTireSize(position) else null
        if (size.isNullOrBlank()) return null
        val matchedProduct = product ?: return null
        val fitment = matchedProduct.fitments.singleOrNull {
            it.position == position && recordedSizeMatchesFitment(size, it.sizeWithRating)
        } ?: return null
        val rating = TireRatingCodeParser.fromTireSize(fitment.sizeWithRating) ?: return null
        return TireFitmentRatingMatch(fitment, rating)
    }

    fun matchProduct(
        motorcycle: MotorcycleEntity,
        position: TirePosition,
        installedTires: List<MotorcycleTireEntity>,
        products: List<TireCatalogProduct> = TireCatalog.products
    ): TireCatalogProduct? {
        val tire = installedTires.singleOrNull {
            it.motorcycleId == motorcycle.id && it.position == position
        }
        val brand = tire?.brand ?: if (tire == null) motorcycle.recordedTireBrand(position) else null
        if (brand.isNullOrBlank()) return null

        val compatibleProductIds = TireCatalog.forModel(motorcycle.modelId)
            .mapTo(mutableSetOf()) { it.id }
        return products.asSequence()
            .filter { it.id in compatibleProductIds }
            .singleOrNull { candidate ->
                candidate.matchesRecordedProduct(brand, tire?.model)
            }
    }

    private fun TireCatalogProduct.matchesRecordedProduct(brand: String, model: String?): Boolean {
        val recordedName = listOfNotNull(brand.trim(), model?.trim()?.takeIf(String::isNotEmpty))
            .joinToString(" ")
            .normalizeProductName()
        val catalogName = listOf(this.brand, this.model)
            .joinToString(" ")
            .normalizeProductName()
        if (recordedName == catalogName) return true

        return model.isNullOrBlank() &&
            confidence == TireCatalogConfidence.OEM_CONFIRMED &&
            brand.normalizeProductName() == this.brand.normalizeProductName()
    }

    private fun MotorcycleEntity.recordedTireBrand(position: TirePosition): String? =
        if (position == TirePosition.FRONT) frontTireBrand else rearTireBrand

    private fun MotorcycleEntity.recordedTireSize(position: TirePosition): String? =
        if (position == TirePosition.FRONT) frontTireSize else rearTireSize

    private fun String.normalizeProductName(): String =
        trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)

    private fun recordedSizeMatchesFitment(recordedSize: String, fitmentSize: String): Boolean {
        val recordedNormalized = recordedSize.trim().uppercase(Locale.ROOT)
        val fitmentNormalized = fitmentSize.trim().uppercase(Locale.ROOT)
        val recordedRating = ratingSuffixRegex.find(recordedNormalized)?.groupValues?.get(1)
        val fitmentRating = ratingSuffixRegex.find(fitmentNormalized)?.groupValues?.get(1)
        if (recordedRating != null && recordedRating != fitmentRating) return false

        return normalizeSizeBase(recordedNormalized) == normalizeSizeBase(fitmentNormalized)
    }

    private fun normalizeSizeBase(size: String): String =
        ratingSuffixRegex.replace(size, "").replace(Regex("\\s+"), " ").trim()
}
