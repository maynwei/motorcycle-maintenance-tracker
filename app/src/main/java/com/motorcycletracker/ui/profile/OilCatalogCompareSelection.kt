package com.motorcycletracker.ui.profile

data class OilCompareSelectionUpdate(
    val selectedProductIds: List<String>,
    val limitReached: Boolean
)

object OilCatalogCompareSelection {
    const val MAX_SELECTION_COUNT = 3

    fun toggle(
        selectedProductIds: List<String>,
        productId: String
    ): OilCompareSelectionUpdate {
        if (productId in selectedProductIds) {
            return OilCompareSelectionUpdate(
                selectedProductIds = selectedProductIds.filterNot { it == productId },
                limitReached = false
            )
        }
        if (selectedProductIds.size >= MAX_SELECTION_COUNT) {
            return OilCompareSelectionUpdate(
                selectedProductIds = selectedProductIds,
                limitReached = true
            )
        }
        return OilCompareSelectionUpdate(
            selectedProductIds = selectedProductIds + productId,
            limitReached = false
        )
    }
}
