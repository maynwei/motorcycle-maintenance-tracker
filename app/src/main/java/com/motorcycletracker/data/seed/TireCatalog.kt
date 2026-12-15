package com.motorcycletracker.data.seed

import com.motorcycletracker.data.local.entity.MotorcycleModelTireCompatibilityEntity
import com.motorcycletracker.data.local.entity.TireFitmentEntity
import com.motorcycletracker.data.local.entity.TireProductEntity
import com.motorcycletracker.data.model.TirePosition

enum class TireCatalogConfidence {
    OWNER_RECORDED,
    OEM_CONFIRMED,
    SUSPECTED_UNCONFIRMED
}

enum class TireCompound(val defaultIntervalKm: Int?) {
    SOFT(10_000),
    MEDIUM(15_000),
    HARD(20_000),
    UNKNOWN(null)
}

enum class TireFitmentRatingSource {
    OWNER_CONFIRMED,
    PRODUCT_LISTING,
    OWNER_MANUAL
}

data class TireCatalogFitment(
    val position: TirePosition,
    val sizeWithRating: String,
    val ratingSource: TireFitmentRatingSource,
    val noteResourceName: String? = null,
    val id: String = ""
)

data class TireCatalogProduct(
    val id: String,
    val brand: String,
    val model: String,
    val imageResourceName: String,
    val descriptionResourceName: String,
    val fitmentNoteResourceName: String,
    val sourceReference: String,
    val confidence: TireCatalogConfidence,
    val compound: TireCompound,
    val fitments: List<TireCatalogFitment>
)

fun TireCatalogProduct.fitmentSizeFor(position: TirePosition): String? =
    fitments.singleOrNull { it.position == position }?.sizeWithRating

object TireCatalog {
    val products = listOf(
        TireCatalogProduct(
            id = "pirelli_diablo_rosso_sport",
            brand = "Pirelli",
            model = "Diablo Rosso Sport",
            imageResourceName = "tire_pirelli_diablo_rosso_sport",
            descriptionResourceName = "tire_catalog_pirelli_description",
            fitmentNoteResourceName = "tire_catalog_pirelli_fitment",
            sourceReference = "Pirelli Diablo Rosso Sport listing; front rating confirmed by owner",
            confidence = TireCatalogConfidence.OWNER_RECORDED,
            compound = TireCompound.MEDIUM,
            fitments = listOf(
                TireCatalogFitment(
                    id = "pirelli_diablo_rosso_sport_front",
                    position = TirePosition.FRONT,
                    sizeWithRating = "90/80-17 46S",
                    ratingSource = TireFitmentRatingSource.OWNER_CONFIRMED
                ),
                TireCatalogFitment(
                    id = "pirelli_diablo_rosso_sport_rear",
                    position = TirePosition.REAR,
                    sizeWithRating = "130/70-17 62S",
                    ratingSource = TireFitmentRatingSource.PRODUCT_LISTING,
                    noteResourceName = "tire_fitment_check_sidewall"
                )
            )
        ),
        TireCatalogProduct(
            id = "federal_ft_293",
            brand = "Federal",
            model = "FT 293",
            imageResourceName = "tire_federal_ft293",
            descriptionResourceName = "tire_catalog_federal_description",
            fitmentNoteResourceName = "tire_catalog_federal_fitment",
            sourceReference = "Honda Genio Owner Manual p. 105; factory fitment is owner-confirmed",
            confidence = TireCatalogConfidence.OEM_CONFIRMED,
            compound = TireCompound.HARD,
            fitments = listOf(
                TireCatalogFitment(
                    id = "federal_ft_293_front",
                    position = TirePosition.FRONT,
                    sizeWithRating = "100/90-12 59J",
                    ratingSource = TireFitmentRatingSource.OWNER_MANUAL
                ),
                TireCatalogFitment(
                    id = "federal_ft_293_rear",
                    position = TirePosition.REAR,
                    sizeWithRating = "110/90-12 64J",
                    ratingSource = TireFitmentRatingSource.OWNER_MANUAL
                )
            )
        )
    )

    val compatibility = listOf(
        MotorcycleModelTireCompatibilityEntity(
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            fitmentId = "pirelli_diablo_rosso_sport_front",
            isVerified = false,
            verificationNote = "Catalog listing; confirm fitment for the motorcycle."
        ),
        MotorcycleModelTireCompatibilityEntity(
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            fitmentId = "pirelli_diablo_rosso_sport_rear",
            isVerified = false,
            verificationNote = "Catalog listing; confirm fitment for the motorcycle."
        ),
        MotorcycleModelTireCompatibilityEntity(
            modelId = MotorcycleModelIds.HONDA_GENIO_110,
            fitmentId = "federal_ft_293_front",
            isVerified = true,
            verificationNote = "Factory fitment listed in the owner manual."
        ),
        MotorcycleModelTireCompatibilityEntity(
            modelId = MotorcycleModelIds.HONDA_GENIO_110,
            fitmentId = "federal_ft_293_rear",
            isVerified = true,
            verificationNote = "Factory fitment listed in the owner manual."
        )
    )

    val fitments: List<TireFitmentEntity> = products.flatMap { product ->
        product.fitments.map { fitment ->
            TireFitmentEntity(
                id = fitment.id,
                tireProductId = product.id,
                position = fitment.position,
                sizeWithRating = fitment.sizeWithRating,
                ratingSource = fitment.ratingSource.name,
                noteResourceName = fitment.noteResourceName
            )
        }
    }

    fun forModel(modelId: String?): List<TireCatalogProduct> {
        if (modelId == null) return emptyList()
        val compatibleFitmentIds = compatibility
            .filter { it.modelId == modelId }
            .mapTo(mutableSetOf()) { it.fitmentId }
        return products.filter { product ->
            product.fitments.any { it.id in compatibleFitmentIds }
        }
    }

}

fun TireCatalogProduct.toEntity() = TireProductEntity(
    id = id,
    brand = brand,
    model = model,
    imageResourceName = imageResourceName,
    descriptionResourceName = descriptionResourceName,
    fitmentNoteResourceName = fitmentNoteResourceName,
    sourceReference = sourceReference,
    confidence = confidence.name,
    compound = compound.name
)

fun tireCatalogProducts(
    products: List<TireProductEntity>,
    fitments: List<TireFitmentEntity>
): List<TireCatalogProduct> {
    val fitmentsByProductId = fitments.groupBy { it.tireProductId }
    return products.map { product ->
        TireCatalogProduct(
            id = product.id,
            brand = product.brand,
            model = product.model,
            imageResourceName = product.imageResourceName,
            descriptionResourceName = product.descriptionResourceName,
            fitmentNoteResourceName = product.fitmentNoteResourceName,
            sourceReference = product.sourceReference,
            confidence = TireCatalogConfidence.valueOf(product.confidence),
            compound = TireCompound.valueOf(product.compound),
            fitments = fitmentsByProductId[product.id].orEmpty().map { fitment ->
                TireCatalogFitment(
                    id = fitment.id,
                    position = fitment.position,
                    sizeWithRating = fitment.sizeWithRating,
                    ratingSource = TireFitmentRatingSource.valueOf(fitment.ratingSource),
                    noteResourceName = fitment.noteResourceName
                )
            }
        )
    }
}

fun compatibleTireCatalogProducts(
    products: List<TireCatalogProduct>,
    compatibility: List<MotorcycleModelTireCompatibilityEntity>,
    modelId: String?
): List<TireCatalogProduct> {
    if (modelId == null) return emptyList()
    val compatibleFitmentIds = compatibility.asSequence()
        .filter { it.modelId == modelId }
        .mapTo(mutableSetOf()) { it.fitmentId }
    return products.mapNotNull { product ->
        product.fitments.filter { it.id in compatibleFitmentIds }
            .takeIf { it.isNotEmpty() }
            ?.let { product.copy(fitments = it) }
    }
}

fun tireCatalogProductsForModel(
    products: List<TireProductEntity>,
    fitments: List<TireFitmentEntity>,
    compatibility: List<MotorcycleModelTireCompatibilityEntity>,
    modelId: String?
): List<TireCatalogProduct> = compatibleTireCatalogProducts(
    products = tireCatalogProducts(products, fitments),
    compatibility = compatibility,
    modelId = modelId
)
