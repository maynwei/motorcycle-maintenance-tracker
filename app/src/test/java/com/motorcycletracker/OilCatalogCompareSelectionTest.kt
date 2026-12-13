package com.motorcycletracker

import com.motorcycletracker.ui.profile.OilCatalogCompareSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OilCatalogCompareSelectionTest {
    @Test
    fun toggleAddsAndRemovesProducts() {
        val added = OilCatalogCompareSelection.toggle(listOf("oil_a"), "oil_b")
        assertEquals(listOf("oil_a", "oil_b"), added.selectedProductIds)
        assertFalse(added.limitReached)

        val removed = OilCatalogCompareSelection.toggle(added.selectedProductIds, "oil_a")
        assertEquals(listOf("oil_b"), removed.selectedProductIds)
        assertFalse(removed.limitReached)
    }

    @Test
    fun selectionStopsAtThreeProducts() {
        val atLimit = OilCatalogCompareSelection.toggle(
            listOf("oil_a", "oil_b"),
            "oil_c"
        )
        assertEquals(listOf("oil_a", "oil_b", "oil_c"), atLimit.selectedProductIds)
        assertFalse(atLimit.limitReached)

        val rejected = OilCatalogCompareSelection.toggle(atLimit.selectedProductIds, "oil_d")
        assertEquals(atLimit.selectedProductIds, rejected.selectedProductIds)
        assertTrue(rejected.limitReached)
    }
}
