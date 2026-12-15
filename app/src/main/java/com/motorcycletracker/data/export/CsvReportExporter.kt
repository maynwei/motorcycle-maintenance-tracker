package com.motorcycletracker.data.export

import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.TirePosition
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
        "RecordType,MotorcycleName,BrandModel,ModelId,STNKExpiryDate,PlateExpiryDate,FrontTire,RearTire,DateTime,OdometerKm,ComponentOrTitle,Oil,ActivityOrCategory,InspectionOutcome,AmountIdr,Notes"

    private data class ExportRow(
        val sortTimestamp: Long,
        val cells: List<String>
    )

    fun export(
        motorcycles: List<MotorcycleEntity>,
        records: List<MaintenanceRecordEntity>,
        expenses: List<ExpenseEntity>,
        oilProducts: List<OilProductEntity> = emptyList(),
        motorcycleTires: List<MotorcycleTireEntity> = emptyList(),
        zoneId: ZoneId = ZoneId.of("Asia/Jakarta")
    ): String {
        val bikesById = motorcycles.associateBy { it.id }
        val oilsById = oilProducts.associateBy { it.id }
        val tiresByMotorcycle = motorcycleTires
            .groupBy { it.motorcycleId }
            .mapValues { (_, tires) -> tires.associateBy { it.position } }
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
                    bike?.modelId.orEmpty(),
                    bike?.registrationExpiryDate.orEmpty(),
                    bike?.plateExpiryDate.orEmpty(),
                    formatTire(
                        bike?.let { tiresByMotorcycle[it.id]?.get(TirePosition.FRONT) },
                        zoneId
                    ),
                    formatTire(
                        bike?.let { tiresByMotorcycle[it.id]?.get(TirePosition.REAR) },
                        zoneId
                    ),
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
                    bike?.modelId.orEmpty(),
                    bike?.registrationExpiryDate.orEmpty(),
                    bike?.plateExpiryDate.orEmpty(),
                    formatTire(
                        bike?.let { tiresByMotorcycle[it.id]?.get(TirePosition.FRONT) },
                        zoneId
                    ),
                    formatTire(
                        bike?.let { tiresByMotorcycle[it.id]?.get(TirePosition.REAR) },
                        zoneId
                    ),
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

    private fun formatTire(tire: MotorcycleTireEntity?, zoneId: ZoneId): String {
        if (tire == null) return ""
        val identification = listOfNotNull(tire.brand, tire.model, tire.tireSize)
            .map(String::trim)
            .filter(String::isNotEmpty)
            .joinToString(" ")
            .ifEmpty { null }
        val dot = when {
            tire.dotWeek != null && tire.dotYear != null ->
                "DOT ${tire.dotWeek.toString().padStart(2, '0')}/${tire.dotYear}"
            tire.dotYear != null -> "DOT year ${tire.dotYear}"
            else -> null
        }
        val installed = buildList {
            tire.installedAtOdometerKm?.let { add("installed at ${it} km") }
            tire.installedAtEpochMillis?.let {
                add("installed ${Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate()}")
            }
        }.takeIf { it.isNotEmpty() }?.joinToString(" ")

        return listOfNotNull(identification, dot, installed).joinToString("; ")
    }

    private fun escapeCsvCell(value: String): String {
        val sanitized = if (value.startsWith("=") ||
            value.startsWith("+") ||
            value.startsWith("-") ||
            value.startsWith("@")
        ) {
            "'$value"
        } else {
            value
        }
        val needsQuoting =
            sanitized.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (!needsQuoting) sanitized
        else "\"${sanitized.replace("\"", "\"\"")}\""
    }
}
