package com.motorcycletracker.data.backup

import com.motorcycletracker.data.export.CsvReportExporter
import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.LicenseDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.MotorcycleTireDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.dao.OilProductDao
import com.motorcycletracker.data.local.entity.MaintenanceComponentTemplateEntity
import com.motorcycletracker.data.preferences.ReminderSettings
import com.motorcycletracker.data.preferences.ReminderSettingsSource
import com.motorcycletracker.data.repository.TransactionRunner
import java.time.ZoneId

sealed interface RestoreOutcome {
    data class Restored(val summary: BackupSummary, val mode: RestoreMode) : RestoreOutcome
    data class Rejected(val errors: Set<BackupValidationError>) : RestoreOutcome
}

interface BackupRepository {
    suspend fun exportBackupJson(nowEpochMillis: Long = System.currentTimeMillis()): String
    fun validateBackupJson(rawJson: String): BackupValidationResult
    suspend fun restoreFromSnapshot(
        snapshot: AppBackupSnapshot,
        mode: RestoreMode = RestoreMode.COMPLETE
    ): RestoreOutcome
    suspend fun exportCsvReport(zoneId: ZoneId = ZoneId.of("Asia/Jakarta")): String
}

/**
 * Handles full local-first JSON backup, strictly validated non-merging restore,
 * and CSV report generation.
 */
class LocalBackupRepository(
    private val motorcycleDao: MotorcycleDao,
    private val motorcycleTireDao: MotorcycleTireDao,
    private val odometerDao: OdometerDao,
    private val maintenanceDao: MaintenanceDao,
    private val oilProductDao: OilProductDao,
    private val licenseDao: LicenseDao,
    private val templatesForModel: suspend (String) -> List<MaintenanceComponentTemplateEntity> =
        { emptyList() },
    private val transactionRunner: TransactionRunner,
    private val reminderSettingsSource: ReminderSettingsSource,
    private val onReminderSettingsRestored: (ReminderSettings) -> Unit = {},
    private val onAfterRestore: suspend () -> Unit = {}
) : BackupRepository {

    override suspend fun exportBackupJson(nowEpochMillis: Long): String {
        val snapshot = transactionRunner.runInTransaction {
            val tiresByMotorcycle = motorcycleTireDao.getAll().groupBy { it.motorcycleId }
            AppBackupSnapshot(
                schemaVersion = AppBackupSnapshot.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMillis = nowEpochMillis,
                motorcycles = motorcycleDao.getAll().map { bike ->
                    bike.toBackup(tiresByMotorcycle[bike.id].orEmpty())
                },
                odometerEntries = odometerDao.getAllEntries().map { it.toBackup() },
                maintenanceRules = maintenanceDao.getAllRules().map { it.toBackup() },
                maintenanceRecords = maintenanceDao.getAllRecords().map { it.toBackup() },
                expenses = maintenanceDao.getAllExpenses().map { it.toBackup() },
                reminderSettings = reminderSettingsSource.currentSettings().toBackup(),
                licenses = licenseDao.getAll().map { it.toBackup() }
            )
        }
        return BackupValidator.encode(snapshot)
    }

    override fun validateBackupJson(rawJson: String): BackupValidationResult =
        BackupValidator.parseAndValidate(rawJson)

    override suspend fun restoreFromSnapshot(
        snapshot: AppBackupSnapshot,
        mode: RestoreMode
    ): RestoreOutcome {
        val validation = BackupValidator.validateSnapshot(snapshot)
        if (validation is BackupValidationResult.Invalid) {
            return RestoreOutcome.Rejected(validation.errors)
        }
        val summary = (validation as BackupValidationResult.Valid).summary
        val templatesByModel = if (mode == RestoreMode.MY_DATA) {
            snapshot.motorcycles.mapNotNull { it.modelId }.distinct()
                .associateWith { modelId -> templatesForModel(modelId) }
        } else {
            emptyMap()
        }
        val restoredSnapshot = snapshot.withRestoreMode(mode, templatesByModel)

        // Replace all existing data atomically; never auto-merge with current state.
        transactionRunner.runInTransaction {
            maintenanceDao.deleteAllExpenses()
            maintenanceDao.deleteAllRecords()
            maintenanceDao.deleteAllRules()
            odometerDao.deleteAll()
            motorcycleTireDao.deleteAll()
            motorcycleDao.deleteAll()
            if (snapshot.schemaVersion >= AppBackupSnapshot.CURRENT_SCHEMA_VERSION) {
                licenseDao.deleteAll()
            }

            motorcycleDao.insertAll(restoredSnapshot.motorcycles.map { it.toEntity() })
            motorcycleTireDao.insertAll(restoredSnapshot.motorcycles.flatMap { it.toTireEntities() })
            odometerDao.insertAll(restoredSnapshot.odometerEntries.map { it.toEntity() })
            maintenanceDao.insertRules(restoredSnapshot.maintenanceRules.map { it.toEntity() })
            maintenanceDao.insertRecords(restoredSnapshot.maintenanceRecords.map { it.toEntity() })
            maintenanceDao.insertExpenses(restoredSnapshot.expenses.map { it.toEntity() })
            if (snapshot.schemaVersion >= AppBackupSnapshot.CURRENT_SCHEMA_VERSION) {
                licenseDao.insertAll(restoredSnapshot.licenses.map { it.toEntity() })
            }
        }

        reminderSettingsSource.setMaintenanceRemindersEnabled(
            snapshot.reminderSettings.maintenanceRemindersEnabled
        )
        reminderSettingsSource.setOdometerRemindersEnabled(
            snapshot.reminderSettings.odometerRemindersEnabled
        )
        reminderSettingsSource.setOdometerReminderIntervalDays(
            snapshot.reminderSettings.odometerReminderIntervalDays
        )
        onReminderSettingsRestored(reminderSettingsSource.currentSettings())
        onAfterRestore()

        return RestoreOutcome.Restored(summary, mode)
    }

    override suspend fun exportCsvReport(zoneId: ZoneId): String {
        val motorcycles = motorcycleDao.getAll()
        val records = maintenanceDao.getAllRecords()
        val expenses = maintenanceDao.getAllExpenses()
        val oilProducts = oilProductDao.getAll()
        val tires = motorcycleTireDao.getAll()
        return CsvReportExporter.export(
            motorcycles = motorcycles,
            records = records,
            expenses = expenses,
            oilProducts = oilProducts,
            motorcycleTires = tires,
            zoneId = zoneId
        )
    }
}
