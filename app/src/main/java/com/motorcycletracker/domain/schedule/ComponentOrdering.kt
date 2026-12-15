package com.motorcycletracker.domain.schedule

import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME

data class ComponentOrderEntry(
    val ruleId: Long,
    val componentName: String,
    val sortOrder: Int?
)

object ComponentOrdering {
    fun order(entries: List<ComponentOrderEntry>): List<Long> =
        entries.sortedWith(
            compareBy<ComponentOrderEntry> { if (isPinned(it.componentName)) 1 else 0 }
                .thenBy { pinnedPriority(it.componentName) }
                .thenBy { it.sortOrder ?: Int.MAX_VALUE }
                .thenBy { defaultPriority(it.componentName) }
                .thenBy { it.componentName.trim().lowercase() }
                .thenBy { it.ruleId }
        ).map { it.ruleId }

    fun isPinned(componentName: String): Boolean =
        componentName.equals(TIRES_COMPONENT_NAME, ignoreCase = true) ||
            componentName.equals(TIRE_PRESSURE_COMPONENT_NAME, ignoreCase = true)

    private fun pinnedPriority(componentName: String): Int =
        when {
            componentName.equals(TIRES_COMPONENT_NAME, ignoreCase = true) -> 0
            componentName.equals(TIRE_PRESSURE_COMPONENT_NAME, ignoreCase = true) -> 1
            else -> 0
        }

    private fun defaultPriority(componentName: String): Int =
        when (componentName.trim().lowercase()) {
            "engine oil" -> 0
            "oil filter", "oil filter element", "final drive oil" -> 1
            "air filter" -> 2
            "spark plug" -> 3
            "drive chain", "drive chain & sprocket check", "drive belt" -> 4
            "brake system", "brake system inspection", "brake pad inspection" -> 5
            "brake fluid" -> 6
            "coolant" -> 7
            else -> 100
        }
}
