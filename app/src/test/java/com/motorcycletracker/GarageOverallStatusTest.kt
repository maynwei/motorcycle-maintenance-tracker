package com.motorcycletracker

import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.domain.schedule.ScheduleStatus
import com.motorcycletracker.ui.garage.evaluateNonCatalogOverallStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GarageOverallStatusTest {
    @Test
    fun genericMotorcycleUsesWorstKnownRuleStatusAndIgnoresUnknownBaselines() {
        assertEquals(
            ScheduleStatus.OVERDUE,
            evaluateNonCatalogOverallStatus(
                modelId = null,
                activeRuleStatuses = listOf(
                    ScheduleStatus.OK,
                    ScheduleStatus.UNKNOWN_BASELINE,
                    ScheduleStatus.DUE_SOON,
                    ScheduleStatus.OVERDUE
                )
            )
        )
    }

    @Test
    fun genericMotorcycleWithoutAnyKnownBaselineReportsNoData() {
        assertEquals(
            ScheduleStatus.UNKNOWN_BASELINE,
            evaluateNonCatalogOverallStatus(
                modelId = "custom_model",
                activeRuleStatuses = listOf(
                    ScheduleStatus.UNKNOWN_BASELINE,
                    ScheduleStatus.UNKNOWN_BASELINE
                )
            )
        )
    }

    @Test
    fun catalogModelsKeepTheirExistingStatusPresentation() {
        assertNull(
            evaluateNonCatalogOverallStatus(
                MotorcycleModelIds.YAMAHA_VIXION_3C1,
                listOf(ScheduleStatus.OVERDUE)
            )
        )
        assertNull(
            evaluateNonCatalogOverallStatus(
                MotorcycleModelIds.HONDA_GENIO_110,
                listOf(ScheduleStatus.OVERDUE)
            )
        )
    }
}
