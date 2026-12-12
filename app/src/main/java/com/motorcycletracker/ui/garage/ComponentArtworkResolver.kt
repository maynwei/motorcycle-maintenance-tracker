package com.motorcycletracker.ui.garage

internal sealed interface ComponentArtwork {
    data class Drawable(val resourceId: Int) : ComponentArtwork
    data object NeutralIcon : ComponentArtwork
}

internal fun componentArtworkResourceName(componentKey: String?): String? =
    when (componentKey) {
        "oil_filter", "oil_filter_element" -> "component_oil_filter"
        null -> null
        else -> "component_$componentKey"
    }

internal fun resolveComponentArtwork(drawableId: Int): ComponentArtwork =
    if (drawableId == 0) ComponentArtwork.NeutralIcon else ComponentArtwork.Drawable(drawableId)
