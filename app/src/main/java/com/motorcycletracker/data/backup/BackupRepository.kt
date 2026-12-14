package com.motorcycletracker.data.backup

import com.motorcycletracker.data.export.CsvReportExporter
import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.LicenseDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.MotorcycleTireDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.dao.OilProductDao
import com.motorcycletracker.data.local.dao.PersonalPreferencesDao
import com.motorcycletracker.data.local.entity.MaintenanceComponentTemplateEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.RulePreferencesEntity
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
    private val personalPreferencesDao: PersonalPreferencesDao,
    private val templatesForModel: suspend (String) -> List<MaintenanceComponentTemplateEntity> =
        { emptyList() },
    private val transactionRunner: TransactionRunner,
    private val reminderSettingsSource: ReminderSettingsSource,
    private val onReminderSettingsRestored: (ReminderSettings) -> Unit = {},
    private val onLanguageRestored: (String?) -> Unit = {},
    private val onAfterRestore: suspend () -> Unit = {}
) : BackupRepository {

    override suspend fun exportBackupJson(nowEpochMillis: Long): String {
        val snapshot = transactionRunner.runInTransaction {
            val tiresByMotorcycle = motorcycleTireDao.getAll().groupBy { it.motorcycleId }
            val motorcycles = motorcycleDao.getAll()
            val rules = maintenanceDao.getAllRules()
            val motorcyclePreferences = personalPreferencesDao
                .getAllMotorcyclePreferences()
                .associateBy { it.motorcycleId }
            val rulePreferences = personalPreferencesDao
                .getAllRulePreferences()
                .associateBy { it.ruleId }
            AppBackupSnapshot(
                schemaVersion = AppBackupSnapshot.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMillis = nowEpochMillis,
                personalData = BackupPersonalData(
                    motorcycles = motorcycles.map { bike ->
                    bike.toBackup(tiresByMotorcycle[bike.id].orEmpty())
                },
                    odometerEntries = odometerDao.getAllEntries().map { it.toBackup() },
                    maintenanceRules = rules.map { it.toBackup() },
                    maintenanceRecords = maintenanceDao.getAllRecords().map { it.toBackup() },
                    expenses = maintenanceDao.getAllExpenses().map { it.toBackup() },
                    licenses = licenseDao.getAll().map { it.toBackup() }
                ),
                personalPreferences = BackupPersonalPreferences(
                    motorcycles = motorcycles.map { bike ->
                        motorcyclePreferences[bike.id]?.toBackup()
                            ?: BackupMotorcyclePreferences(
                                motorcycleId = bike.id,
                                preferredOilProductId = bike.selectedOilProductId,
                                preferredFinalDriveOilProductId =
                                    bike.selectedFinalDriveOilProductId,
                                personalOilTargetKm =
                                    bike.personalOilTargetKm.takeIf { it > 0 }
                            )
                    },
                    maintenanceRules = rules.map { rule ->
                        rulePreferences[rule.id]?.toBackup()
                            ?: BackupRulePreferences(
                                ruleId = rule.id,
                                personalTargetKm = rule.personalTargetKm,
                                personalTargetDays = rule.personalTargetDays,
                                personalLimitKm = rule.limitKm,
                                personalLimitDays = rule.limitDays,
                                personalLimitSource = rule.limitSource,
                                personalLimitReference = rule.limitReference
                            )
                    },
                    reminderSettings = reminderSettingsSource.currentSettings().toBackup()
                )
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
        val motorcyclePreferencesById = restoredSnapshot.personalPreferences.motorcycles
            .associateBy { it.motorcycleId }
        val restoredMotorcycles = restoredSnapshot.motorcycles.map { bike ->
            val preferences = motorcyclePreferencesById[bike.id]
            bike.copy(
                selectedOilProductId = preferences?.preferredOilProductId,
                selectedFinalDriveOilProductId = preferences?.preferredFinalDriveOilProductId,
                personalOilTargetKm = preferences?.personalOilTargetKm
            )
        }
        val rulePreferencesById = restoredSnapshot.personalPreferences.maintenanceRules
            .associateBy { it.ruleId }
        val restoredRules = restoredSnapshot.maintenanceRules.map { rule ->
            val preferences = rulePreferencesById[rule.id]
            rule.copy(
                personalTargetKm = preferences?.personalTargetKm,
                personalTargetDays = preferences?.personalTargetDays,
                limitKm = preferences?.personalLimitKm,
                limitDays = preferences?.personalLimitDays,
                limitSource = preferences?.personalLimitSource,
                limitReference = preferences?.personalLimitReference
            )
        }

        // Replace all existing data atomically; never auto-merge with current state.
        transactionRunner.runInTransaction {
            maintenanceDao.deleteAllExpenses()
            maintenanceDao.deleteAllRecords()
            maintenanceDao.deleteAllRules()
            personalPreferencesDao.clearAllRulePreferences()
            odometerDao.deleteAll()
            motorcycleTireDao.deleteAll()
            personalPreferencesDao.clearAllMotorcyclePreferences()
            motorcycleDao.deleteAll()
            if (snapshot.schemaVersion >= LICENSES_SINCE_SCHEMA_VERSION) {
                licenseDao.deleteAll()
            }

            motorcycleDao.insertAll(restoredMotorcycles.map { it.toEntity() })
            motorcycleTireDao.insertAll(restoredMotorcycles.flatMap { it.toTireEntities() })
            odometerDao.insertAll(restoredSnapshot.odometerEntries.map { it.toEntity() })
            maintenanceDao.insertRules(restoredRules.map { it.toEntity() })
            personalPreferencesDao.saveAllMotorcyclePreferences(
                restoredSnapshot.personalPreferences.motorcycles.map {
                    it.toEntity()
                }
            )
            personalPreferencesDao.saveAllRulePreferences(
                restoredSnapshot.personalPreferences.maintenanceRules.map {
                    it.toEntity()
                }
            )
            maintenanceDao.insertRecords(restoredSnapshot.maintenanceRecords.map { it.toEntity() })
            maintenanceDao.insertExpenses(restoredSnapshot.expenses.map { it.toEntity() })
            if (snapshot.schemaVersion >= LICENSES_SINCE_SCHEMA_VERSION) {
                licenseDao.insertAll(restoredSnapshot.licenses.map { it.toEntity() })
            }
        }

        reminderSettingsSource.setMaintenanceRemindersPreference(
            snapshot.reminderSettings.maintenanceRemindersEnabled
        )
        reminderSettingsSource.setOdometerRemindersPreference(
            snapshot.reminderSettings.odometerRemindersEnabled
        )
        reminderSettingsSource.setOdometerReminderIntervalPreference(
            snapshot.reminderSettings.odometerReminderIntervalDays
        )
        reminderSettingsSource.setDueSoonKmThreshold(
            snapshot.reminderSettings.dueSoonKmThreshold
        )
        reminderSettingsSource.setDueSoonDaysThreshold(
            snapshot.reminderSettings.dueSoonDaysThreshold
        )
        reminderSettingsSource.setLanguage(snapshot.reminderSettings.language)
        onLanguageRestored(snapshot.reminderSettings.language)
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

private fun MotorcyclePreferencesEntity.toBackup() = BackupMotorcyclePreferences(
    motorcycleId = motorcycleId,
    preferredOilProductId = preferredOilProductId,
    preferredFinalDriveOilProductId = preferredFinalDriveOilProductId,
    personalOilTargetKm = personalOilTargetKm
)

private fun BackupMotorcyclePreferences.toEntity() = MotorcyclePreferencesEntity(
    motorcycleId = motorcycleId,
    preferredOilProductId = preferredOilProductId,
    preferredFinalDriveOilProductId = preferredFinalDriveOilProductId,
    personalOilTargetKm = personalOilTargetKm
)

private fun RulePreferencesEntity.toBackup() = BackupRulePreferences(
    ruleId = ruleId,
    personalTargetKm = personalTargetKm,
    personalTargetDays = personalTargetDays,
    personalLimitKm = personalLimitKm,
    personalLimitDays = personalLimitDays,
    personalLimitSource = personalLimitSource,
    personalLimitReference = personalLimitReference
)

private fun BackupRulePreferences.toEntity() = RulePreferencesEntity(
    ruleId = ruleId,
    personalTargetKm = personalTargetKm,
    personalTargetDays = personalTargetDays,
    personalLimitKm = personalLimitKm,
    personalLimitDays = personalLimitDays,
    personalLimitSource = personalLimitSource,
    personalLimitReference = personalLimitReference
)
