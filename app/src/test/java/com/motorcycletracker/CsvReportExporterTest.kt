package com.motorcycletracker

import com.motorcycletracker.data.export.CsvReportExporter
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvReportExporterTest {

    @Test
    fun export_combinesLinkedExpensesWithoutDoubleCountingAndEscapesRfc4180() {
        val bike = MotorcycleEntity(
            id = 1L,
            name = "Vixion, \"Red\" 3C1",
            brand = "Yamaha",
            model = "Vixion",
            year = 2010,
            variant = null,
            isVariantConfirmed = false,
            currentOdometerKm = 45_000,
            hasUnknownServiceHistory = false,
            notes = null,
            createdAtEpochMillis = 1_000L,
            updatedAtEpochMillis = 1_000L
        )
        val record = MaintenanceRecordEntity(
            id = 10L,
            motorcycleId = 1L,
            ruleId = null,
            componentName = "Engine Oil",
            activityType = ActivityType.REPLACEMENT,
            performedAtEpochMillis = 1_704_067_200_000L, // 2024-01-01 07:00 Asia/Jakarta
            odometerKm = 44_000,
            inspectionOutcome = InspectionOutcome.GOOD,
            notes = "Full synthetic\nChecked drain bolt",
            oilProductId = "yamalube-super-sport"
        )
        val oil = OilProductEntity(
            id = "yamalube-super-sport",
            brand = "Yamalube",
            productName = "Super Sport",
            sae = "10W-40",
            baseOil = "Full Synthetic",
            api = "SL",
            jaso = "MA",
            packaging = "1L",
            imageResourceName = "oil_yamalube",
            wetClutchCompatible = true,
            oilMaxKm = 3_000
        )
        val linkedExpense = ExpenseEntity(
            id = 100L,
            motorcycleId = 1L,
            maintenanceRecordId = 10L,
            title = "Yamahalube Super Sport",
            amountIdr = 90_000L,
            incurredAtEpochMillis = 1_704_067_200_000L,
            category = "Maintenance",
            notes = null
        )
        val standaloneExpense = ExpenseEntity(
            id = 101L,
            motorcycleId = 1L,
            maintenanceRecordId = null,
            title = "Front Tire Valve",
            amountIdr = 25_000L,
            incurredAtEpochMillis = 1_704_153_600_000L, // 2024-01-02 07:00 Asia/Jakarta
            category = "Tire",
            notes = "Quick stop"
        )

        val csv = CsvReportExporter.export(
            motorcycles = listOf(bike),
            records = listOf(record),
            expenses = listOf(linkedExpense, standaloneExpense),
            oilProducts = listOf(oil),
            zoneId = ZoneId.of("Asia/Jakarta")
        )

        val expected = listOf(
            "RecordType,MotorcycleName,BrandModel,DateTime,OdometerKm,ComponentOrTitle,Oil,ActivityOrCategory,InspectionOutcome,AmountIdr,Notes",
            "EXPENSE,\"Vixion, \"\"Red\"\" 3C1\",Yamaha Vixion,2024-01-02 07:00,,Front Tire Valve,,Tire,,25000,Quick stop",
            "MAINTENANCE,\"Vixion, \"\"Red\"\" 3C1\",Yamaha Vixion,2024-01-01 07:00,44000,Engine Oil,Yamalube Super Sport,REPLACEMENT,GOOD,90000,\"Full synthetic\nChecked drain bolt\""
        ).joinToString("\n")

        assertEquals(expected, csv)
        assertFalse(csv.contains("Yamahalube Super Sport"))
        assertTrue(csv.contains("2024-01-01 07:00"))
    }
}
