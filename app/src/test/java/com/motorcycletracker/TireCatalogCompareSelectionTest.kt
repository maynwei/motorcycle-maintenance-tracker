package com.motorcycletracker

import com.motorcycletracker.ui.profile.TireCatalogCompareSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TireCatalogCompareSelectionTest {
    @Test
    fun allowsThreeSelectionsAndRejectsFourthUntilAnItemIsRemoved() {
        var selection = TireCatalogCompareSelection.toggle(emptyList(), "front")
        selection = TireCatalogCompareSelection.toggle(selection.selectedProductIds, "rear")
        selection = TireCatalogCompareSelection.toggle(selection.selectedProductIds, "touring")

        assertEquals(listOf("front", "rear", "touring"), selection.selectedProductIds)
        assertFalse(selection.limitReached)

        val fourth = TireCatalogCompareSelection.toggle(selection.selectedProductIds, "sport")
        assertEquals(selection.selectedProductIds, fourth.selectedProductIds)
        assertTrue(fourth.limitReached)

        val removed = TireCatalogCompareSelection.toggle(selection.selectedProductIds, "rear")
        assertEquals(listOf("front", "touring"), removed.selectedProductIds)
        assertFalse(removed.limitReached)
    }
}
