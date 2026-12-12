package com.motorcycletracker.data.seed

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
    val noteResourceName: String? = null
)

data class TireCatalogProduct(
    val id: String,
    val modelId: String,
    val brand: String,
    val model: String,
    val imageResourceName: String,
    val descriptionResourceName: String,
    val fitmentNoteResourceName: String,
    val sourceReference: String,
    val confidence: TireCatalogConfidence,
    val compound: TireCompound,
    val speedRating: String?,
    val speedRatingMaxKmh: Int?,
    val fitments: List<TireCatalogFitment>
)

object TireCatalog {
    val products = listOf(
        TireCatalogProduct(
            id = "pirelli_diablo_rosso_sport_vixion",
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            brand = "Pirelli",
            model = "Diablo Rosso Sport",
            imageResourceName = "tire_pirelli_diablo_rosso_sport",
            descriptionResourceName = "tire_catalog_pirelli_description",
            fitmentNoteResourceName = "tire_catalog_pirelli_fitment",
            sourceReference = "Pirelli Diablo Rosso Sport listing; front rating confirmed by owner",
            confidence = TireCatalogConfidence.OWNER_RECORDED,
            compound = TireCompound.MEDIUM,
            speedRating = "S",
            speedRatingMaxKmh = 180,
            fitments = listOf(
                TireCatalogFitment(
                    position = TirePosition.FRONT,
                    sizeWithRating = "90/80-17 46S",
                    ratingSource = TireFitmentRatingSource.OWNER_CONFIRMED
                ),
                TireCatalogFitment(
                    position = TirePosition.REAR,
                    sizeWithRating = "130/70-17 62S",
                    ratingSource = TireFitmentRatingSource.PRODUCT_LISTING,
                    noteResourceName = "tire_fitment_check_sidewall"
                )
            )
        ),
        TireCatalogProduct(
            id = "federal_ft_293_genio",
            modelId = MotorcycleModelIds.HONDA_GENIO_110,
            brand = "Federal",
            model = "FT 293",
            imageResourceName = "tire_federal_ft293",
            descriptionResourceName = "tire_catalog_federal_description",
            fitmentNoteResourceName = "tire_catalog_federal_fitment",
            sourceReference = "Owner-confirmed factory fitment; Honda Genio Owner Manual p. 105",
            confidence = TireCatalogConfidence.OEM_CONFIRMED,
            compound = TireCompound.HARD,
            speedRating = null,
            speedRatingMaxKmh = null,
            fitments = listOf(
                TireCatalogFitment(
                    position = TirePosition.FRONT,
                    sizeWithRating = "100/90-12 59J",
                    ratingSource = TireFitmentRatingSource.OWNER_MANUAL
                ),
                TireCatalogFitment(
                    position = TirePosition.REAR,
                    sizeWithRating = "110/90-12 64J",
                    ratingSource = TireFitmentRatingSource.OWNER_MANUAL
                )
            )
        )
    )

    fun forModel(modelId: String?): List<TireCatalogProduct> =
        products.filter { it.modelId == modelId }
}
