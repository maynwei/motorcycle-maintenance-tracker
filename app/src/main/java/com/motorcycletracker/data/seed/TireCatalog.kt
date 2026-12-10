package com.motorcycletracker.data.seed

enum class TireCatalogConfidence {
    OWNER_RECORDED,
    SUSPECTED_UNCONFIRMED
}

data class TireCatalogProduct(
    val id: String,
    val modelId: String,
    val brand: String,
    val model: String,
    val frontTireSize: String?,
    val rearTireSize: String?,
    val imageResourceName: String,
    val descriptionResourceName: String,
    val fitmentNoteResourceName: String,
    val sourceReference: String,
    val confidence: TireCatalogConfidence
)

object TireCatalog {
    val products = listOf(
        TireCatalogProduct(
            id = "pirelli_diablo_rosso_sport_vixion",
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            brand = "Pirelli",
            model = "Diablo Rosso Sport",
            frontTireSize = "90/80-17",
            rearTireSize = "130/70-17",
            imageResourceName = "tire_pirelli_diablo_rosso_sport",
            descriptionResourceName = "tire_catalog_pirelli_description",
            fitmentNoteResourceName = "tire_catalog_pirelli_fitment",
            sourceReference = "M8_SEED_CATALOG_AND_MANUAL.md, Ban Terpasang Saat Ini (User)",
            confidence = TireCatalogConfidence.OWNER_RECORDED
        ),
        TireCatalogProduct(
            id = "federal_ft_293_genio",
            modelId = MotorcycleModelIds.HONDA_GENIO_110,
            brand = "Federal",
            model = "FT 293",
            frontTireSize = "100/90-12 59J",
            rearTireSize = "110/90-12 64J",
            imageResourceName = "tire_generic_illustration",
            descriptionResourceName = "tire_catalog_federal_description",
            fitmentNoteResourceName = "tire_catalog_federal_fitment",
            sourceReference = "GENIO_DATA.md, Buku Pedoman Pemilik, p. 105",
            confidence = TireCatalogConfidence.SUSPECTED_UNCONFIRMED
        )
    )

    fun forModel(modelId: String?): List<TireCatalogProduct> =
        products.filter { it.modelId == modelId }
}
