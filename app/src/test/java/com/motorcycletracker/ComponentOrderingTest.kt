package com.motorcycletracker

import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.domain.schedule.ComponentOrderEntry
import com.motorcycletracker.domain.schedule.ComponentOrdering
import org.junit.Assert.assertEquals
import org.junit.Test

class ComponentOrderingTest {
    @Test
    fun defaultOrderIsStableAndKeepsTiresAtTheEnd() {
        val entries = listOf(
            ComponentOrderEntry(7L, TIRE_PRESSURE_COMPONENT_NAME, null),
            ComponentOrderEntry(6L, TIRES_COMPONENT_NAME, null),
            ComponentOrderEntry(5L, "Coolant", null),
            ComponentOrderEntry(4L, "Spark Plug", null),
            ComponentOrderEntry(3L, "Air Filter", null),
            ComponentOrderEntry(2L, "Oil Filter Element", null),
            ComponentOrderEntry(1L, "Engine Oil", null)
        )

        assertEquals(
            listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L),
            ComponentOrdering.order(entries)
        )
    }

    @Test
    fun customOrderIsAppliedButCannotMoveTiresAboveOtherComponents() {
        val entries = listOf(
            ComponentOrderEntry(1L, "Engine Oil", 2),
            ComponentOrderEntry(2L, "Air Filter", 0),
            ComponentOrderEntry(3L, TIRES_COMPONENT_NAME, -10),
            ComponentOrderEntry(4L, TIRE_PRESSURE_COMPONENT_NAME, -20)
        )

        assertEquals(
            listOf(2L, 1L, 3L, 4L),
            ComponentOrdering.order(entries)
        )
    }
}
