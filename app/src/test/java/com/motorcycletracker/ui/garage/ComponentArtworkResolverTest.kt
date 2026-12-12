package com.motorcycletracker.ui.garage

import org.junit.Assert.assertEquals
import org.junit.Test

class ComponentArtworkResolverTest {
    @Test
    fun missingDrawableUsesNeutralIconAndAvailableDrawableIsUsed() {
        assertEquals("component_oil_filter", componentArtworkResourceName("oil_filter_element"))
        assertEquals(ComponentArtwork.NeutralIcon, resolveComponentArtwork(0))
        assertEquals(ComponentArtwork.Drawable(42), resolveComponentArtwork(42))
    }
}
