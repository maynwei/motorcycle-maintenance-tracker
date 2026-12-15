package com.motorcycletracker

import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.seed.TireCatalogFitment
import com.motorcycletracker.data.seed.TireCatalogProduct
import com.motorcycletracker.data.seed.TireCatalogConfidence
import com.motorcycletracker.data.seed.TireCompound
import com.motorcycletracker.data.seed.TireFitmentRatingSource
import com.motorcycletracker.data.seed.fitmentSizeFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TireCatalogFitmentSelectionTest {
    @Test
    fun selectedProductFitmentSizeIsUsedInsteadOfModelOemSize() {
        val selectedProduct = TireCatalogProduct(
            id = "synthetic_tire",
            brand = "Example",
            model = "Road",
            imageResourceName = "",
            descriptionResourceName = "",
            fitmentNoteResourceName = "",
            sourceReference = "Synthetic test data",
            confidence = TireCatalogConfidence.SUSPECTED_UNCONFIRMED,
            compound = TireCompound.UNKNOWN,
            fitments = listOf(
                TireCatalogFitment(
                    id = "synthetic_tire_front",
                    position = TirePosition.FRONT,
                    sizeWithRating = "110/70-17 54H",
                    ratingSource = TireFitmentRatingSource.PRODUCT_LISTING
                )
            )
        )

        assertEquals("110/70-17 54H", selectedProduct.fitmentSizeFor(TirePosition.FRONT))
        assertNull(selectedProduct.fitmentSizeFor(TirePosition.REAR))
    }
}
