package com.motorcycletracker.ui.garage

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.motorcycletracker.R

@Composable
fun localizedComponentName(componentKey: String, fallbackName: String): String {
    val resourceId = componentNameResource(componentKey)
    return if (resourceId == null) fallbackName else stringResource(resourceId)
}

@StringRes
private fun componentNameResource(componentKey: String): Int? = when (componentKey) {
    "oil_filter_element" -> R.string.component_oil_filter_element
    "oil_filter" -> R.string.component_oil_filter
    "final_drive_oil" -> R.string.component_final_drive_oil
    else -> null
}
