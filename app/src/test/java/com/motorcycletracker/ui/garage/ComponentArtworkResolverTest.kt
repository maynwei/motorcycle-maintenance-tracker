package com.motorcycletracker.ui.garage

import org.junit.Assert.assertEquals
import org.junit.Test

class ComponentArtworkResolverTest {
    @Test
    fun missingDrawableUsesNeutralIconAndAvailableDrawableIsUsed() {
        assertEquals(ComponentArtwork.NeutralIcon, resolveComponentArtwork(0))
        assertEquals(ComponentArtwork.Drawable(42), resolveComponentArtwork(42))
    }

    @Test
    fun oilFilterElementUsesNeutralArtwork() {
        assertEquals(null, componentArtworkResourceName("oil_filter_element"))
        assertEquals(
            ComponentArtwork.NeutralIcon,
            resolveComponentArtwork("oil_filter_element", drawableId = 42)
        )
    }
}
