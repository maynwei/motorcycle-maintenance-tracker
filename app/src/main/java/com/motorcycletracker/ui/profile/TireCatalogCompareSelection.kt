package com.motorcycletracker.ui.profile

data class TireCompareSelectionUpdate(
    val selectedProductIds: List<String>,
    val limitReached: Boolean
)

object TireCatalogCompareSelection {
    const val MAX_SELECTION_COUNT = 3

    fun toggle(
        selectedProductIds: List<String>,
        productId: String
    ): TireCompareSelectionUpdate {
        if (productId in selectedProductIds) {
            return TireCompareSelectionUpdate(
                selectedProductIds = selectedProductIds.filterNot { it == productId },
                limitReached = false
            )
        }
        if (selectedProductIds.size >= MAX_SELECTION_COUNT) {
            return TireCompareSelectionUpdate(
                selectedProductIds = selectedProductIds,
                limitReached = true
            )
        }
        return TireCompareSelectionUpdate(
            selectedProductIds = selectedProductIds + productId,
            limitReached = false
        )
    }
}
