package com.motorcycletracker

import com.motorcycletracker.data.export.CsvReportExporter
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.TirePosition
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
            name = "Synthetic, \"Bike\"",
            brand = "Test Brand",
            model = "Test Model",
            year = 2021,
            variant = null,
            isVariantConfirmed = false,
            currentOdometerKm = 12_500,
            hasUnknownServiceHistory = false,
            notes = null,
            registrationExpiryDate = "2031-04-30",
            plateExpiryDate = "2031-03-31",
            modelId = "synthetic_model",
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
            oilProductId = "synthetic-oil"
        )
        val oil = OilProductEntity(
            id = "synthetic-oil",
            brand = "Test Brand",
            productName = "Synthetic Test Oil",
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
            title = "Synthetic Expense",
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
            motorcycleTires = listOf(
                MotorcycleTireEntity(
                    id = 1L,
                    motorcycleId = 1L,
                    position = TirePosition.FRONT,
                    brand = "Test Tire",
                    model = "Front",
                    tireSize = "90/90-12",
                    dotWeek = 18,
                    dotYear = 2023,
                    installedAtOdometerKm = 12_000,
                    installedAtEpochMillis = 1_704_067_200_000L
                ),
                MotorcycleTireEntity(
                    id = 2L,
                    motorcycleId = 1L,
                    position = TirePosition.REAR,
                    brand = "Test Tire",
                    model = "Rear",
                    tireSize = "100/80-12",
                    dotWeek = 19,
                    dotYear = 2023,
                    installedAtOdometerKm = 13_000,
                    installedAtEpochMillis = 1_704_067_200_000L
                )
            ),
            zoneId = ZoneId.of("Asia/Jakarta")
        )

        val expected = listOf(
            "RecordType,MotorcycleName,BrandModel,ModelId,STNKExpiryDate,PlateExpiryDate,FrontTire,RearTire,DateTime,OdometerKm,ComponentOrTitle,Oil,ActivityOrCategory,InspectionOutcome,AmountIdr,Notes",
            "EXPENSE,\"Synthetic, \"\"Bike\"\"\",Test Brand Test Model,synthetic_model,2031-04-30,2031-03-31,Test Tire Front 90/90-12; DOT 18/2023; installed at 12000 km installed 2024-01-01,Test Tire Rear 100/80-12; DOT 19/2023; installed at 13000 km installed 2024-01-01,2024-01-02 07:00,,Front Tire Valve,,Tire,,25000,Quick stop",
            "MAINTENANCE,\"Synthetic, \"\"Bike\"\"\",Test Brand Test Model,synthetic_model,2031-04-30,2031-03-31,Test Tire Front 90/90-12; DOT 18/2023; installed at 12000 km installed 2024-01-01,Test Tire Rear 100/80-12; DOT 19/2023; installed at 13000 km installed 2024-01-01,2024-01-01 07:00,44000,Engine Oil,Test Brand Synthetic Test Oil,REPLACEMENT,GOOD,90000,\"Full synthetic\nChecked drain bolt\""
        ).joinToString("\n")

        assertEquals(expected, csv)
        assertFalse(csv.contains("Synthetic Expense"))
        assertTrue(csv.contains("2024-01-01 07:00"))
    }
}
