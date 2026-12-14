package com.motorcycletracker.data.backup

import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import kotlinx.serialization.Serializable

@Serializable
internal data class LegacyBackupSnapshot(
    val schemaVersion: Int,
    val exportedAtEpochMillis: Long,
    val motorcycles: List<LegacyBackupMotorcycle>,
    val odometerEntries: List<BackupOdometerEntry>,
    val maintenanceRules: List<LegacyBackupMaintenanceRule>,
    val maintenanceRecords: List<BackupMaintenanceRecord>,
    val expenses: List<BackupExpense>,
    val reminderSettings: LegacyBackupReminderSettings,
    val licenses: List<BackupLicense> = emptyList()
) {
    fun toCurrentSnapshot() = AppBackupSnapshot(
        schemaVersion = schemaVersion,
        exportedAtEpochMillis = exportedAtEpochMillis,
        personalData = BackupPersonalData(
            motorcycles = motorcycles.map { it.toCurrentModel() },
            odometerEntries = odometerEntries,
            maintenanceRules = maintenanceRules.map { it.toCurrentModel() },
            maintenanceRecords = maintenanceRecords,
            expenses = expenses,
            licenses = licenses
        ),
        personalPreferences = BackupPersonalPreferences(
            motorcycles = motorcycles.map {
                BackupMotorcyclePreferences(
                    motorcycleId = it.id,
                    preferredOilProductId = it.selectedOilProductId,
                    preferredFinalDriveOilProductId = it.selectedFinalDriveOilProductId,
                    personalOilTargetKm = it.personalOilTargetKm
                )
            },
            maintenanceRules = maintenanceRules.map {
                BackupRulePreferences(
                    ruleId = it.id,
                    personalTargetKm = it.personalTargetKm,
                    personalTargetDays = it.personalTargetDays,
                    personalLimitKm = it.limitKm,
                    personalLimitDays = it.limitDays,
                    personalLimitSource = it.limitSource,
                    personalLimitReference = it.limitReference
                )
            },
            reminderSettings = reminderSettings.toCurrentModel()
        )
    )
}

@Serializable
internal data class LegacyBackupMotorcycle(
    val id: Long,
    val name: String,
    val brand: String,
    val model: String,
    val year: Int? = null,
    val variant: String? = null,
    val isVariantConfirmed: Boolean = false,
    val currentOdometerKm: Int,
    val hasUnknownServiceHistory: Boolean = true,
    val notes: String? = null,
    val registrationNumber: String? = null,
    val registrationExpiryDate: String? = null,
    val plateExpiryDate: String? = null,
    val modelId: String? = null,
    val annualTaxIdr: Long? = null,
    val frontTireBrand: String? = null,
    val frontTireSize: String? = null,
    val frontTireProductionYear: Int? = null,
    val rearTireBrand: String? = null,
    val rearTireSize: String? = null,
    val rearTireProductionYear: Int? = null,
    val tires: List<BackupMotorcycleTire> = emptyList(),
    val selectedOilProductId: String? = null,
    val selectedFinalDriveOilProductId: String? = null,
    val personalOilTargetKm: Int? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
) {
    fun toCurrentModel() = BackupMotorcycle(
        id = id,
        name = name,
        brand = brand,
        model = model,
        year = year,
        variant = variant,
        isVariantConfirmed = isVariantConfirmed,
        currentOdometerKm = currentOdometerKm,
        hasUnknownServiceHistory = hasUnknownServiceHistory,
        notes = notes,
        registrationNumber = registrationNumber,
        registrationExpiryDate = registrationExpiryDate,
        plateExpiryDate = plateExpiryDate,
        modelId = modelId,
        annualTaxIdr = annualTaxIdr,
        frontTireBrand = frontTireBrand,
        frontTireSize = frontTireSize,
        frontTireProductionYear = frontTireProductionYear,
        rearTireBrand = rearTireBrand,
        rearTireSize = rearTireSize,
        rearTireProductionYear = rearTireProductionYear,
        tires = tires,
        selectedOilProductId = selectedOilProductId,
        selectedFinalDriveOilProductId = selectedFinalDriveOilProductId,
        personalOilTargetKm = personalOilTargetKm,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

@Serializable
internal data class LegacyBackupMaintenanceRule(
    val id: Long,
    val motorcycleId: Long,
    val componentName: String,
    val activityType: ActivityType,
    val intervalType: IntervalType,
    val intervalKm: Int? = null,
    val intervalDays: Int? = null,
    val source: ScheduleSource,
    val sourceReference: String? = null,
    val baselineOdometerKm: Int? = null,
    val baselineDateEpochMillis: Long? = null,
    val personalTargetKm: Int? = null,
    val personalTargetDays: Int? = null,
    val limitKm: Int? = null,
    val limitDays: Int? = null,
    val limitSource: ScheduleSource? = null,
    val limitReference: String? = null,
    val isActive: Boolean = true
) {
    fun toCurrentModel() = BackupMaintenanceRule(
        id = id,
        motorcycleId = motorcycleId,
        componentName = componentName,
        activityType = activityType,
        intervalType = intervalType,
        intervalKm = intervalKm,
        intervalDays = intervalDays,
        source = source,
        sourceReference = sourceReference,
        baselineOdometerKm = baselineOdometerKm,
        baselineDateEpochMillis = baselineDateEpochMillis,
        personalTargetKm = personalTargetKm,
        personalTargetDays = personalTargetDays,
        limitKm = limitKm,
        limitDays = limitDays,
        limitSource = limitSource,
        limitReference = limitReference,
        isActive = isActive
    )
}

@Serializable
internal data class LegacyBackupReminderSettings(
    val maintenanceRemindersEnabled: Boolean = true,
    val odometerRemindersEnabled: Boolean = true,
    val odometerReminderIntervalDays: Int = 14
) {
    fun toCurrentModel() = BackupReminderSettings(
        maintenanceRemindersEnabled = maintenanceRemindersEnabled,
        odometerRemindersEnabled = odometerRemindersEnabled,
        odometerReminderIntervalDays = odometerReminderIntervalDays
    )
}
