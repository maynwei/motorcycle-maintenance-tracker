package com.motorcycletracker.data.seed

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
    val speedRatingMaxKmh: Int?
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
            speedRatingMaxKmh = 180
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
            speedRatingMaxKmh = null
        )
    )

    fun forModel(modelId: String?): List<TireCatalogProduct> =
        products.filter { it.modelId == modelId }
}
