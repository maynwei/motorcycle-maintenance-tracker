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
            name = "Vixion, \"Red\" 3C1",
            brand = "Yamaha",
            model = "Vixion",
            year = 2010,
            variant = null,
            isVariantConfirmed = false,
            currentOdometerKm = 45_000,
            hasUnknownServiceHistory = false,
            notes = null,
            registrationExpiryDate = "2027-08-02",
            plateExpiryDate = "2027-06-30",
            modelId = "yamaha_vixion_3c1",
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
            motorcycleTires = listOf(
                MotorcycleTireEntity(
                    id = 1L,
                    motorcycleId = 1L,
                    position = TirePosition.FRONT,
                    brand = "Federal",
                    model = "FT 293",
                    tireSize = "100/90-12",
                    dotWeek = 17,
                    dotYear = 2022,
                    installedAtOdometerKm = 30_000,
                    installedAtEpochMillis = 1_704_067_200_000L
                ),
                MotorcycleTireEntity(
                    id = 2L,
                    motorcycleId = 1L,
                    position = TirePosition.REAR,
                    brand = "Federal",
                    model = "FT 293",
                    tireSize = "110/90-12",
                    dotWeek = 16,
                    dotYear = 2022,
                    installedAtOdometerKm = 31_000,
                    installedAtEpochMillis = 1_704_067_200_000L
                )
            ),
            zoneId = ZoneId.of("Asia/Jakarta")
        )

        val expected = listOf(
            "RecordType,MotorcycleName,BrandModel,ModelId,STNKExpiryDate,PlateExpiryDate,FrontTire,RearTire,DateTime,OdometerKm,ComponentOrTitle,Oil,ActivityOrCategory,InspectionOutcome,AmountIdr,Notes",
            "EXPENSE,\"Vixion, \"\"Red\"\" 3C1\",Yamaha Vixion,yamaha_vixion_3c1,2027-08-02,2027-06-30,Federal FT 293 100/90-12; DOT 17/2022; installed at 30000 km installed 2024-01-01,Federal FT 293 110/90-12; DOT 16/2022; installed at 31000 km installed 2024-01-01,2024-01-02 07:00,,Front Tire Valve,,Tire,,25000,Quick stop",
            "MAINTENANCE,\"Vixion, \"\"Red\"\" 3C1\",Yamaha Vixion,yamaha_vixion_3c1,2027-08-02,2027-06-30,Federal FT 293 100/90-12; DOT 17/2022; installed at 30000 km installed 2024-01-01,Federal FT 293 110/90-12; DOT 16/2022; installed at 31000 km installed 2024-01-01,2024-01-01 07:00,44000,Engine Oil,Yamalube Super Sport,REPLACEMENT,GOOD,90000,\"Full synthetic\nChecked drain bolt\""
        ).joinToString("\n")

        assertEquals(expected, csv)
        assertFalse(csv.contains("Yamahalube Super Sport"))
        assertTrue(csv.contains("2024-01-01 07:00"))
    }
}
