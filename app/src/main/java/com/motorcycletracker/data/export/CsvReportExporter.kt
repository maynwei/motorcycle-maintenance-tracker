package com.motorcycletracker.data.export

import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Exports maintenance history and IDR expenses as an RFC-4180 CSV report
 * without double-counting expenses linked directly to maintenance records.
 */
object CsvReportExporter {
    private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private const val HEADER =
        "RecordType,MotorcycleName,BrandModel,DateTime,OdometerKm,ComponentOrTitle,Oil,ActivityOrCategory,InspectionOutcome,AmountIdr,Notes"

    private data class ExportRow(
        val sortTimestamp: Long,
        val cells: List<String>
    )

    fun export(
        motorcycles: List<MotorcycleEntity>,
        records: List<MaintenanceRecordEntity>,
        expenses: List<ExpenseEntity>,
        oilProducts: List<OilProductEntity> = emptyList(),
        zoneId: ZoneId = ZoneId.of("Asia/Jakarta")
    ): String {
        val bikesById = motorcycles.associateBy { it.id }
        val oilsById = oilProducts.associateBy { it.id }
        val linkedExpenseTotals = expenses
            .filter { it.maintenanceRecordId != null }
            .groupBy { it.maintenanceRecordId!! }
            .mapValues { (_, list) -> list.sumOf { it.amountIdr } }

        val rows = mutableListOf<ExportRow>()

        records.forEach { record ->
            val bike = bikesById[record.motorcycleId]
            val linkedAmount = linkedExpenseTotals[record.id]
            rows += ExportRow(
                sortTimestamp = record.performedAtEpochMillis,
                cells = listOf(
                    "MAINTENANCE",
                    bike?.name.orEmpty(),
                    bike?.let { "${it.brand} ${it.model}" }.orEmpty(),
                    formatTimestamp(record.performedAtEpochMillis, zoneId),
                    record.odometerKm.toString(),
                    record.componentName,
                    record.oilProductId
                        ?.let(oilsById::get)
                        ?.let { "${it.brand} ${it.productName}" }
                        .orEmpty(),
                    record.activityType.name,
                    record.inspectionOutcome?.name.orEmpty(),
                    linkedAmount?.toString().orEmpty(),
                    record.notes.orEmpty()
                )
            )
        }

        expenses.filter { it.maintenanceRecordId == null }.forEach { expense ->
            val bike = bikesById[expense.motorcycleId]
            rows += ExportRow(
                sortTimestamp = expense.incurredAtEpochMillis,
                cells = listOf(
                    "EXPENSE",
                    bike?.name.orEmpty(),
                    bike?.let { "${it.brand} ${it.model}" }.orEmpty(),
                    formatTimestamp(expense.incurredAtEpochMillis, zoneId),
                    "",
                    expense.title,
                    "",
                    expense.category,
                    "",
                    expense.amountIdr.toString(),
                    expense.notes.orEmpty()
                )
            )
        }

        return buildString {
            append(HEADER)
            rows.sortedByDescending { it.sortTimestamp }.forEach { row ->
                append('\n')
                append(row.cells.joinToString(",") { escapeCsvCell(it) })
            }
        }
    }

    private fun formatTimestamp(epochMillis: Long, zoneId: ZoneId): String =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(DATE_FORMATTER)

    private fun escapeCsvCell(value: String): String {
        val needsQuoting = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (!needsQuoting) {
            value
        } else {
            "\"${value.replace("\"", "\"\"")}\""
        }
    }
}
