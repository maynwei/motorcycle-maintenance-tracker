package com.motorcycletracker.data.backup

import com.motorcycletracker.domain.schedule.RuleValidationResult
import com.motorcycletracker.domain.schedule.ScheduleSourcePolicy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.format.DateTimeParseException

enum class BackupValidationError {
    INVALID_JSON,
    UNSUPPORTED_SCHEMA_VERSION,
    NEGATIVE_TIMESTAMP,
    NON_POSITIVE_ID,
    DUPLICATE_ID,
    BLANK_REQUIRED_FIELD,
    NEGATIVE_VALUE,
    MISSING_CORRECTION_REASON,
    BROKEN_MOTORCYCLE_REFERENCE,
    BROKEN_RULE_REFERENCE,
    BROKEN_RECORD_REFERENCE,
    INVALID_RULE_DEFINITION,
    INVALID_REMINDER_INTERVAL,
    INVALID_REGISTRATION_DATE,
    INVALID_PLATE_DATE,
    INVALID_LICENSE_DATE,
    INVALID_TIRE_DATA,
    DUPLICATE_TIRE_POSITION
}

data class BackupSummary(
    val exportedAtEpochMillis: Long,
    val motorcycleCount: Int,
    val odometerEntryCount: Int,
    val ruleCount: Int,
    val recordCount: Int,
    val expenseCount: Int
)

sealed interface BackupValidationResult {
    data class Valid(
        val snapshot: AppBackupSnapshot,
        val summary: BackupSummary
    ) : BackupValidationResult

    data class Invalid(
        val errors: Set<BackupValidationError>
    ) : BackupValidationResult
}

/**
 * Parses and strictly validates full JSON backup snapshots before allowing restore.
 */
object BackupValidator {
    val jsonCodec = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = false
    }

    fun encode(snapshot: AppBackupSnapshot): String =
        jsonCodec.encodeToString(AppBackupSnapshot.serializer(), snapshot)

    fun parseAndValidate(rawJson: String): BackupValidationResult {
        val sourceVersion = try {
            jsonCodec.parseToJsonElement(rawJson)
                .jsonObject["schemaVersion"]
                ?.jsonPrimitive
                ?.intOrNull
        } catch (_: SerializationException) {
            return BackupValidationResult.Invalid(setOf(BackupValidationError.INVALID_JSON))
        } catch (_: IllegalArgumentException) {
            return BackupValidationResult.Invalid(setOf(BackupValidationError.INVALID_JSON))
        }
        if (sourceVersion == null) {
            return BackupValidationResult.Invalid(setOf(BackupValidationError.INVALID_JSON))
        }
        if (sourceVersion < 1) {
            return BackupValidationResult.Invalid(
                setOf(BackupValidationError.UNSUPPORTED_SCHEMA_VERSION)
            )
        }
        val snapshot = try {
            when {
                sourceVersion in 1 until AppBackupSnapshot.CURRENT_SCHEMA_VERSION ->
                    jsonCodec.decodeFromString(LegacyBackupSnapshot.serializer(), rawJson)
                        .toCurrentSnapshot()
                sourceVersion == AppBackupSnapshot.CURRENT_SCHEMA_VERSION ->
                    jsonCodec.decodeFromString(AppBackupSnapshot.serializer(), rawJson)
                else -> {
                    try {
                        jsonCodec.decodeFromString(AppBackupSnapshot.serializer(), rawJson)
                    } catch (_: SerializationException) {
                        jsonCodec.decodeFromString(LegacyBackupSnapshot.serializer(), rawJson)
                            .toCurrentSnapshot()
                    }
                }
            }
        } catch (_: SerializationException) {
            return BackupValidationResult.Invalid(setOf(BackupValidationError.INVALID_JSON))
        } catch (_: IllegalArgumentException) {
            return BackupValidationResult.Invalid(setOf(BackupValidationError.INVALID_JSON))
        }
        return validateSnapshot(snapshot)
    }

    fun validateSnapshot(snapshot: AppBackupSnapshot): BackupValidationResult {
        val errors = linkedSetOf<BackupValidationError>()

        if (snapshot.schemaVersion !in 1..AppBackupSnapshot.CURRENT_SCHEMA_VERSION) {
            errors += BackupValidationError.UNSUPPORTED_SCHEMA_VERSION
        }
        if (snapshot.exportedAtEpochMillis < 0L) {
            errors += BackupValidationError.NEGATIVE_TIMESTAMP
        }
        if (snapshot.reminderSettings.odometerReminderIntervalDays?.let { it < 1 } == true) {
            errors += BackupValidationError.INVALID_REMINDER_INTERVAL
        }

        val bikeIds = collectUniquePositiveIds(snapshot.motorcycles.map { it.id }, errors)
        val ruleMap = snapshot.maintenanceRules.associateBy { it.id }
        val recordMap = snapshot.maintenanceRecords.associateBy { it.id }

        collectUniquePositiveIds(snapshot.odometerEntries.map { it.id }, errors)
        val ruleIds = collectUniquePositiveIds(snapshot.maintenanceRules.map { it.id }, errors)
        val recordIds = collectUniquePositiveIds(snapshot.maintenanceRecords.map { it.id }, errors)
        collectUniquePositiveIds(snapshot.expenses.map { it.id }, errors)
        collectUniquePositiveIds(snapshot.licenses.map { it.id }, errors)

        snapshot.motorcycles.forEach { bike ->
            if (bike.name.isBlank() || bike.brand.isBlank() || bike.model.isBlank()) {
                errors += BackupValidationError.BLANK_REQUIRED_FIELD
            }
            if (bike.modelId?.isBlank() == true) {
                errors += BackupValidationError.BLANK_REQUIRED_FIELD
            }
            if (bike.selectedFinalDriveOilProductId?.isBlank() == true) {
                errors += BackupValidationError.BLANK_REQUIRED_FIELD
            }
            if (bike.currentOdometerKm < 0) {
                errors += BackupValidationError.NEGATIVE_VALUE
            }
            if ((bike.annualTaxIdr != null && bike.annualTaxIdr < 0L) ||
                listOfNotNull(bike.frontTireProductionYear, bike.rearTireProductionYear)
                    .any { it !in 1900..2100 }
            ) {
                errors += BackupValidationError.NEGATIVE_VALUE
            }
            if (bike.registrationExpiryDate != null &&
                !isValidIsoDate(bike.registrationExpiryDate)
            ) {
                errors += BackupValidationError.INVALID_REGISTRATION_DATE
            }
            if (bike.plateExpiryDate != null && !isValidIsoDate(bike.plateExpiryDate)) {
                errors += BackupValidationError.INVALID_PLATE_DATE
            }
            val tirePositions = HashSet<com.motorcycletracker.data.model.TirePosition>()
            bike.tires.forEach { tire ->
                if (!tirePositions.add(tire.position)) {
                    errors += BackupValidationError.DUPLICATE_TIRE_POSITION
                }
                if ((tire.dotWeek != null &&
                        (tire.dotWeek !in 1..53 || tire.dotYear == null)) ||
                    (tire.dotYear != null && tire.dotYear !in 1900..2100)
                ) {
                    errors += BackupValidationError.INVALID_TIRE_DATA
                }
                if (tire.installedAtOdometerKm != null && tire.installedAtOdometerKm < 0) {
                    errors += BackupValidationError.NEGATIVE_VALUE
                }
                if (tire.installedAtEpochMillis != null && tire.installedAtEpochMillis < 0L) {
                    errors += BackupValidationError.NEGATIVE_TIMESTAMP
                }
            }
            if (bike.createdAtEpochMillis < 0L || bike.updatedAtEpochMillis < 0L) {
                errors += BackupValidationError.NEGATIVE_TIMESTAMP
            }
        }

        snapshot.odometerEntries.forEach { entry ->
            if (entry.motorcycleId !in bikeIds) {
                errors += BackupValidationError.BROKEN_MOTORCYCLE_REFERENCE
            }
            if (entry.readingKm < 0 || (entry.previousReadingKm != null && entry.previousReadingKm < 0)) {
                errors += BackupValidationError.NEGATIVE_VALUE
            }
            if (entry.recordedAtEpochMillis < 0L) {
                errors += BackupValidationError.NEGATIVE_TIMESTAMP
            }
            if (entry.isCorrection && entry.correctionReason.isNullOrBlank()) {
                errors += BackupValidationError.MISSING_CORRECTION_REASON
            }
        }

        snapshot.maintenanceRules.forEach { rule ->
            if (rule.motorcycleId !in bikeIds) {
                errors += BackupValidationError.BROKEN_MOTORCYCLE_REFERENCE
            }
            if (ScheduleSourcePolicy.validate(rule.toEntity()) is RuleValidationResult.Invalid) {
                errors += BackupValidationError.INVALID_RULE_DEFINITION
            }
            if ((rule.baselineOdometerKm != null && rule.baselineOdometerKm < 0) ||
                (rule.baselineDateEpochMillis != null && rule.baselineDateEpochMillis < 0L)
            ) {
                errors += BackupValidationError.NEGATIVE_VALUE
            }
            if (listOfNotNull(
                    rule.personalTargetKm,
                    rule.personalTargetDays,
                    rule.limitKm,
                    rule.limitDays
                ).any { it <= 0 }
            ) {
                errors += BackupValidationError.NEGATIVE_VALUE
            }
            if (rule.limitSource != null &&
                rule.limitSource !in setOf(
                    com.motorcycletracker.data.model.ScheduleSource.MANUFACTURER,
                    com.motorcycletracker.data.model.ScheduleSource.GENERIC,
                    com.motorcycletracker.data.model.ScheduleSource.CUSTOM
                )
            ) {
                errors += BackupValidationError.INVALID_RULE_DEFINITION
            }
        }

        snapshot.maintenanceRecords.forEach { record ->
            if (record.motorcycleId !in bikeIds) {
                errors += BackupValidationError.BROKEN_MOTORCYCLE_REFERENCE
            }
            if (record.ruleId != null) {
                val linkedRule = ruleMap[record.ruleId]
                if (record.ruleId !in ruleIds || linkedRule?.motorcycleId != record.motorcycleId) {
                    errors += BackupValidationError.BROKEN_RULE_REFERENCE
                }
            }
            if (record.componentName.isBlank() || record.oilProductId?.isBlank() == true) {
                errors += BackupValidationError.BLANK_REQUIRED_FIELD
            }
            if (record.odometerKm < 0) {
                errors += BackupValidationError.NEGATIVE_VALUE
            }
            if (record.performedAtEpochMillis < 0L) {
                errors += BackupValidationError.NEGATIVE_TIMESTAMP
            }
        }

        snapshot.expenses.forEach { expense ->
            if (expense.motorcycleId !in bikeIds) {
                errors += BackupValidationError.BROKEN_MOTORCYCLE_REFERENCE
            }
            if (expense.maintenanceRecordId != null) {
                val linkedRecord = recordMap[expense.maintenanceRecordId]
                if (expense.maintenanceRecordId !in recordIds || linkedRecord?.motorcycleId != expense.motorcycleId) {
                    errors += BackupValidationError.BROKEN_RECORD_REFERENCE
                }
            }
            if (expense.title.isBlank()) {
                errors += BackupValidationError.BLANK_REQUIRED_FIELD
            }
            if (expense.amountIdr < 0L) {
                errors += BackupValidationError.NEGATIVE_VALUE
            }
            if (expense.incurredAtEpochMillis < 0L) {
                errors += BackupValidationError.NEGATIVE_TIMESTAMP
            }
        }

        snapshot.licenses.forEach { license ->
            if (license.holderName.isBlank() || license.licenseType.isBlank()) {
                errors += BackupValidationError.BLANK_REQUIRED_FIELD
            }

            val motorcyclePreferenceIds = collectUniquePositiveIds(
                snapshot.personalPreferences.motorcycles.map { it.motorcycleId },
                errors
            )
            snapshot.personalPreferences.motorcycles.forEach { preferences ->
                if (preferences.motorcycleId !in bikeIds) {
                    errors += BackupValidationError.BROKEN_MOTORCYCLE_REFERENCE
                }
                if (preferences.preferredOilProductId?.isBlank() == true ||
                    preferences.preferredFinalDriveOilProductId?.isBlank() == true
                ) {
                    errors += BackupValidationError.BLANK_REQUIRED_FIELD
                }
                if (preferences.personalOilTargetKm != null && preferences.personalOilTargetKm < 1) {
                    errors += BackupValidationError.NEGATIVE_VALUE
                }
            }
            val rulePreferenceIds = collectUniquePositiveIds(
                snapshot.personalPreferences.maintenanceRules.map { it.ruleId },
                errors
            )
            snapshot.personalPreferences.maintenanceRules.forEach { preferences ->
                if (preferences.ruleId !in ruleIds) {
                    errors += BackupValidationError.BROKEN_RULE_REFERENCE
                }
                if (listOfNotNull(
                        preferences.personalTargetKm,
                        preferences.personalTargetDays,
                        preferences.personalLimitKm,
                        preferences.personalLimitDays
                    ).any { it <= 0 }
                ) {
                    errors += BackupValidationError.NEGATIVE_VALUE
                }
                if (preferences.personalLimitSource != null &&
                    preferences.personalLimitSource !in setOf(
                        com.motorcycletracker.data.model.ScheduleSource.MANUFACTURER,
                        com.motorcycletracker.data.model.ScheduleSource.GENERIC,
                        com.motorcycletracker.data.model.ScheduleSource.CUSTOM
                    )
                ) {
                    errors += BackupValidationError.INVALID_RULE_DEFINITION
                }
            }
            if (snapshot.personalPreferences.reminderSettings.odometerReminderIntervalDays != null &&
                snapshot.personalPreferences.reminderSettings.odometerReminderIntervalDays < 1
            ) {
                errors += BackupValidationError.INVALID_REMINDER_INTERVAL
            }
            if (listOfNotNull(
                    snapshot.personalPreferences.reminderSettings.dueSoonKmThreshold,
                    snapshot.personalPreferences.reminderSettings.dueSoonDaysThreshold
                ).any { it < 0 }
            ) {
                errors += BackupValidationError.INVALID_REMINDER_INTERVAL
            }
            if (license.expiryDate.isBlank() || !isValidIsoDate(license.expiryDate)) {
                errors += BackupValidationError.INVALID_LICENSE_DATE
            }
            if (license.createdAt < 0L || license.updatedAt < 0L) {
                errors += BackupValidationError.NEGATIVE_TIMESTAMP
            }
        }

        return if (errors.isEmpty()) {
            BackupValidationResult.Valid(
                snapshot = snapshot,
                summary = BackupSummary(
                    exportedAtEpochMillis = snapshot.exportedAtEpochMillis,
                    motorcycleCount = snapshot.motorcycles.size,
                    odometerEntryCount = snapshot.odometerEntries.size,
                    ruleCount = snapshot.maintenanceRules.size,
                    recordCount = snapshot.maintenanceRecords.size,
                    expenseCount = snapshot.expenses.size
                )
            )
        } else {
            BackupValidationResult.Invalid(errors)
        }
    }

    private fun collectUniquePositiveIds(
        ids: List<Long>,
        errors: MutableSet<BackupValidationError>
    ): Set<Long> {
        val seen = HashSet<Long>(ids.size)
        ids.forEach { id ->
            if (id <= 0L) {
                errors += BackupValidationError.NON_POSITIVE_ID
            } else if (!seen.add(id)) {
                errors += BackupValidationError.DUPLICATE_ID
            }
        }
        return seen
    }

    private fun isValidIsoDate(value: String): Boolean = try {
        LocalDate.parse(value)
        true
    } catch (_: DateTimeParseException) {
        false
    }
}
