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
    fun formulaLikeValuesAreEscapedWithoutChangingPlainCsvValues() {
        val bike = MotorcycleEntity(
            id = 1L,
            name = "=Synthetic Bike",
            brand = "+Test",
            model = "-Model",
            currentOdometerKm = 1_000,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        val record = MaintenanceRecordEntity(
            id = 10L,
            motorcycleId = 1L,
            ruleId = null,
            componentName = "@Synthetic Component",
            activityType = ActivityType.INSPECTION,
            performedAtEpochMillis = 1_000L,
            odometerKm = 1_000
        )

        val csv = CsvReportExporter.export(
            motorcycles = listOf(bike),
            records = listOf(record),
            expenses = emptyList(),
            zoneId = ZoneId.of("Asia/Jakarta")
        )

        assertTrue(csv.contains("'=Synthetic Bike"))
        assertTrue(csv.contains("'+Test -Model"))
        assertTrue(csv.contains("'@Synthetic Component"))
        assertTrue(csv.contains(",1000,"))
    }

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
            registrationExpiryDate = "2032-05-12",
            plateExpiryDate = "2032-04-12",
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
            odometerKm = 12_300,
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
            amountIdr = 20_000L,
            incurredAtEpochMillis = 1_704_067_200_000L,
            category = "Maintenance",
            notes = null
        )
        val standaloneExpense = ExpenseEntity(
            id = 101L,
            motorcycleId = 1L,
            maintenanceRecordId = null,
            title = "Front Tire Valve",
            amountIdr = 5_000L,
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
                    tireSize = "110/70-12",
                    dotWeek = 7,
                    dotYear = 2021,
                    installedAtOdometerKm = 12_000,
                    installedAtEpochMillis = 1_704_067_200_000L
                ),
                MotorcycleTireEntity(
                    id = 2L,
                    motorcycleId = 1L,
                    position = TirePosition.REAR,
                    brand = "Test Tire",
                    model = "Rear",
                    tireSize = "120/80-12",
                    dotWeek = 8,
                    dotYear = 2021,
                    installedAtOdometerKm = 13_000,
                    installedAtEpochMillis = 1_704_067_200_000L
                )
            ),
            zoneId = ZoneId.of("Asia/Jakarta")
        )

        val expected = listOf(
            "RecordType,MotorcycleName,BrandModel,ModelId,STNKExpiryDate,PlateExpiryDate,FrontTire,RearTire,DateTime,OdometerKm,ComponentOrTitle,Oil,ActivityOrCategory,InspectionOutcome,AmountIdr,Notes",
            "EXPENSE,\"Synthetic, \"\"Bike\"\"\",Test Brand Test Model,synthetic_model,2032-05-12,2032-04-12,Test Tire Front 110/70-12; DOT 07/2021; installed at 12000 km installed 2024-01-01,Test Tire Rear 120/80-12; DOT 08/2021; installed at 13000 km installed 2024-01-01,2024-01-02 07:00,,Front Tire Valve,,Tire,,5000,Quick stop",
            "MAINTENANCE,\"Synthetic, \"\"Bike\"\"\",Test Brand Test Model,synthetic_model,2032-05-12,2032-04-12,Test Tire Front 110/70-12; DOT 07/2021; installed at 12000 km installed 2024-01-01,Test Tire Rear 120/80-12; DOT 08/2021; installed at 13000 km installed 2024-01-01,2024-01-01 07:00,12300,Engine Oil,Test Brand Synthetic Test Oil,REPLACEMENT,GOOD,20000,\"Full synthetic\nChecked drain bolt\""
        ).joinToString("\n")

        assertEquals(expected, csv)
        assertFalse(csv.contains("Synthetic Expense"))
        assertTrue(csv.contains("2024-01-01 07:00"))
    }
}
