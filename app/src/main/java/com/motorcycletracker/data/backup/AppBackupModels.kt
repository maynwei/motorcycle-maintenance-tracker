package com.motorcycletracker.data.backup

import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.LicenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.preferences.ReminderSettings
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

const val LICENSES_SINCE_SCHEMA_VERSION = 5
const val CURRENT_APP_CATALOG_VERSION = 1

@Serializable
data class AppBackupSnapshot(
    val schemaVersion: Int,
    val exportedAtEpochMillis: Long,
    val personalData: BackupPersonalData,
    val personalPreferences: BackupPersonalPreferences,
    val appCatalogVersion: Int = CURRENT_APP_CATALOG_VERSION
) {
    val motorcycles: List<BackupMotorcycle> get() = personalData.motorcycles
    val odometerEntries: List<BackupOdometerEntry> get() = personalData.odometerEntries
    val maintenanceRules: List<BackupMaintenanceRule> get() = personalData.maintenanceRules
    val maintenanceRecords: List<BackupMaintenanceRecord> get() = personalData.maintenanceRecords
    val expenses: List<BackupExpense> get() = personalData.expenses
    val licenses: List<BackupLicense> get() = personalData.licenses
    val reminderSettings: BackupReminderSettings get() = personalPreferences.reminderSettings

    companion object {
        const val CURRENT_SCHEMA_VERSION = 7
    }

    constructor(
        schemaVersion: Int,
        exportedAtEpochMillis: Long,
        motorcycles: List<BackupMotorcycle>,
        odometerEntries: List<BackupOdometerEntry>,
        maintenanceRules: List<BackupMaintenanceRule>,
        maintenanceRecords: List<BackupMaintenanceRecord>,
        expenses: List<BackupExpense>,
        reminderSettings: BackupReminderSettings,
        licenses: List<BackupLicense> = emptyList()
    ) : this(
        schemaVersion = schemaVersion,
        exportedAtEpochMillis = exportedAtEpochMillis,
        personalData = BackupPersonalData(
            motorcycles = motorcycles,
            odometerEntries = odometerEntries,
            maintenanceRules = maintenanceRules,
            maintenanceRecords = maintenanceRecords,
            expenses = expenses,
            licenses = licenses
        ),
        personalPreferences = BackupPersonalPreferences.fromLegacyFields(
            motorcycles = motorcycles,
            maintenanceRules = maintenanceRules,
            reminderSettings = reminderSettings
        )
    )
}

@Serializable
data class BackupPersonalData(
    val motorcycles: List<BackupMotorcycle> = emptyList(),
    val odometerEntries: List<BackupOdometerEntry> = emptyList(),
    val maintenanceRules: List<BackupMaintenanceRule> = emptyList(),
    val maintenanceRecords: List<BackupMaintenanceRecord> = emptyList(),
    val expenses: List<BackupExpense> = emptyList(),
    val licenses: List<BackupLicense> = emptyList()
)

@Serializable
data class BackupPersonalPreferences(
    val motorcycles: List<BackupMotorcyclePreferences> = emptyList(),
    val maintenanceRules: List<BackupRulePreferences> = emptyList(),
    val reminderSettings: BackupReminderSettings = BackupReminderSettings()
) {
    companion object {
        fun fromLegacyFields(
            motorcycles: List<BackupMotorcycle>,
            maintenanceRules: List<BackupMaintenanceRule>,
            reminderSettings: BackupReminderSettings
        ) = BackupPersonalPreferences(
            motorcycles = motorcycles.map { bike ->
                BackupMotorcyclePreferences(
                    motorcycleId = bike.id,
                    preferredOilProductId = bike.selectedOilProductId,
                    preferredFinalDriveOilProductId = bike.selectedFinalDriveOilProductId,
                    personalOilTargetKm = bike.personalOilTargetKm
                )
            },
            maintenanceRules = maintenanceRules.map { rule ->
                BackupRulePreferences(
                    ruleId = rule.id,
                    personalTargetKm = rule.personalTargetKm,
                    personalTargetDays = rule.personalTargetDays,
                    personalLimitKm = rule.limitKm,
                    personalLimitDays = rule.limitDays,
                    personalLimitSource = rule.limitSource,
                    personalLimitReference = rule.limitReference
                )
            },
            reminderSettings = reminderSettings
        )
    }
}

@Serializable
data class BackupMotorcyclePreferences(
    val motorcycleId: Long,
    val preferredOilProductId: String? = null,
    val preferredFinalDriveOilProductId: String? = null,
    val personalOilTargetKm: Int? = null
)

@Serializable
data class BackupRulePreferences(
    val ruleId: Long,
    val personalTargetKm: Int? = null,
    val personalTargetDays: Int? = null,
    val personalLimitKm: Int? = null,
    val personalLimitDays: Int? = null,
    val personalLimitSource: ScheduleSource? = null,
    val personalLimitReference: String? = null
)

@Serializable
data class BackupMotorcycle(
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
    @Transient val selectedOilProductId: String? = null,
    @Transient val selectedFinalDriveOilProductId: String? = null,
    @Transient val personalOilTargetKm: Int? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Serializable
data class BackupMotorcycleTire(
    val id: Long = 0L,
    val position: TirePosition,
    val brand: String? = null,
    val model: String? = null,
    val tireSize: String? = null,
    val dotWeek: Int? = null,
    val dotYear: Int? = null,
    val installedAtOdometerKm: Int? = null,
    val installedAtEpochMillis: Long? = null,
    val tireProductId: String? = null
)

@Serializable
data class BackupOdometerEntry(
    val id: Long,
    val motorcycleId: Long,
    val readingKm: Int,
    val recordedAtEpochMillis: Long,
    val isCorrection: Boolean = false,
    val previousReadingKm: Int? = null,
    val correctionReason: String? = null
)

@Serializable
data class BackupMaintenanceRule(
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
    @Transient val personalTargetKm: Int? = null,
    @Transient val personalTargetDays: Int? = null,
    @Transient val limitKm: Int? = null,
    @Transient val limitDays: Int? = null,
    @Transient val limitSource: ScheduleSource? = null,
    @Transient val limitReference: String? = null,
    val isActive: Boolean = true
)

@Serializable
data class BackupMaintenanceRecord(
    val id: Long,
    val motorcycleId: Long,
    val ruleId: Long? = null,
    val componentName: String,
    val activityType: ActivityType,
    val performedAtEpochMillis: Long,
    val odometerKm: Int,
    val inspectionOutcome: InspectionOutcome? = null,
    val notes: String? = null,
    val oilProductId: String? = null
)

@Serializable
data class BackupExpense(
    val id: Long,
    val motorcycleId: Long,
    val maintenanceRecordId: Long? = null,
    val title: String,
    val amountIdr: Long,
    val incurredAtEpochMillis: Long,
    val category: String,
    val notes: String? = null
)

@Serializable
data class BackupReminderSettings(
    val maintenanceRemindersEnabled: Boolean? = null,
    val odometerRemindersEnabled: Boolean? = null,
    val odometerReminderIntervalDays: Int? = null,
    val language: String? = null,
    val dueSoonKmThreshold: Int? = null,
    val dueSoonDaysThreshold: Int? = null
)

@Serializable
data class BackupLicense(
    val id: Long,
    val holderName: String,
    val licenseType: String,
    val expiryDate: String,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

fun MotorcycleEntity.toBackup(
    tires: List<MotorcycleTireEntity> = emptyList()
) = BackupMotorcycle(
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
    tires = tires.map { it.toBackup() },
    selectedOilProductId = selectedOilProductId,
    selectedFinalDriveOilProductId = selectedFinalDriveOilProductId,
    personalOilTargetKm = personalOilTargetKm,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

fun BackupMotorcycle.toEntity() = MotorcycleEntity(
    id = id,
    name = name.trim(),
    brand = brand.trim(),
    model = model.trim(),
    year = year,
    variant = variant?.trim()?.ifEmpty { null },
    isVariantConfirmed = isVariantConfirmed,
    currentOdometerKm = currentOdometerKm,
    hasUnknownServiceHistory = hasUnknownServiceHistory,
    notes = notes?.trim()?.ifEmpty { null },
    registrationNumber = registrationNumber?.trim()?.ifEmpty { null },
    registrationExpiryDate = registrationExpiryDate?.trim()?.ifEmpty { null },
    plateExpiryDate = plateExpiryDate?.trim()?.ifEmpty { null },
    modelId = modelId?.trim()?.ifEmpty { null },
    annualTaxIdr = annualTaxIdr,
    frontTireBrand = frontTireBrand?.trim()?.ifEmpty { null },
    frontTireSize = frontTireSize?.trim()?.ifEmpty { null },
    frontTireProductionYear = frontTireProductionYear,
    rearTireBrand = rearTireBrand?.trim()?.ifEmpty { null },
    rearTireSize = rearTireSize?.trim()?.ifEmpty { null },
    rearTireProductionYear = rearTireProductionYear,
    selectedOilProductId = selectedOilProductId?.trim()?.ifEmpty { null },
    selectedFinalDriveOilProductId = selectedFinalDriveOilProductId?.trim()?.ifEmpty { null },
    personalOilTargetKm = personalOilTargetKm ?: 0,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis
)

fun LicenseEntity.toBackup() = BackupLicense(
    id = id,
    holderName = holderName,
    licenseType = licenseType,
    expiryDate = expiryDate,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun BackupLicense.toEntity() = LicenseEntity(
    id = id,
    holderName = holderName.trim(),
    licenseType = licenseType.trim(),
    expiryDate = expiryDate,
    notes = notes?.trim()?.ifEmpty { null },
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MotorcycleTireEntity.toBackup() = BackupMotorcycleTire(
    id = id,
    position = position,
    brand = brand,
    model = model,
    tireSize = tireSize,
    dotWeek = dotWeek,
    dotYear = dotYear,
    installedAtOdometerKm = installedAtOdometerKm,
    installedAtEpochMillis = installedAtEpochMillis,
    tireProductId = tireProductId
)

fun BackupMotorcycle.toTireEntities(): List<MotorcycleTireEntity> {
    if (tires.isNotEmpty()) {
        return tires.map { it.toEntity(motorcycleId = id) }
    }

    return listOfNotNull(
        legacyTire(
            position = TirePosition.FRONT,
            brand = frontTireBrand,
            tireSize = frontTireSize,
            dotYear = frontTireProductionYear
        ),
        legacyTire(
            position = TirePosition.REAR,
            brand = rearTireBrand,
            tireSize = rearTireSize,
            dotYear = rearTireProductionYear
        )
    )
}

private fun BackupMotorcycle.legacyTire(
    position: TirePosition,
    brand: String?,
    tireSize: String?,
    dotYear: Int?
): MotorcycleTireEntity? {
    if (brand == null && tireSize == null && dotYear == null) return null
    return MotorcycleTireEntity(
        motorcycleId = id,
        position = position,
        brand = brand?.trim()?.ifEmpty { null },
        model = null,
        tireSize = tireSize?.trim()?.ifEmpty { null },
        dotWeek = null,
        dotYear = dotYear,
        installedAtOdometerKm = null,
        installedAtEpochMillis = null,
        tireProductId = null
    )
}

fun BackupMotorcycleTire.toEntity(motorcycleId: Long) = MotorcycleTireEntity(
    id = id,
    motorcycleId = motorcycleId,
    position = position,
    brand = brand?.trim()?.ifEmpty { null },
    model = model?.trim()?.ifEmpty { null },
    tireSize = tireSize?.trim()?.ifEmpty { null },
    dotWeek = dotWeek,
    dotYear = dotYear,
    installedAtOdometerKm = installedAtOdometerKm,
    installedAtEpochMillis = installedAtEpochMillis,
    tireProductId = tireProductId
)

fun OdometerEntryEntity.toBackup() = BackupOdometerEntry(
    id = id,
    motorcycleId = motorcycleId,
    readingKm = readingKm,
    recordedAtEpochMillis = recordedAtEpochMillis,
    isCorrection = isCorrection,
    previousReadingKm = previousReadingKm,
    correctionReason = correctionReason
)

fun BackupOdometerEntry.toEntity() = OdometerEntryEntity(
    id = id,
    motorcycleId = motorcycleId,
    readingKm = readingKm,
    recordedAtEpochMillis = recordedAtEpochMillis,
    isCorrection = isCorrection,
    previousReadingKm = previousReadingKm,
    correctionReason = correctionReason?.trim()?.ifEmpty { null }
)

fun MaintenanceRuleEntity.toBackup() = BackupMaintenanceRule(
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

fun BackupMaintenanceRule.toEntity() = MaintenanceRuleEntity(
    id = id,
    motorcycleId = motorcycleId,
    componentName = componentName.trim(),
    activityType = activityType,
    intervalType = intervalType,
    intervalKm = intervalKm,
    intervalDays = intervalDays,
    source = source,
    sourceReference = sourceReference?.trim()?.ifEmpty { null },
    baselineOdometerKm = baselineOdometerKm,
    baselineDateEpochMillis = baselineDateEpochMillis,
    personalTargetKm = personalTargetKm,
    personalTargetDays = personalTargetDays,
    limitKm = limitKm,
    limitDays = limitDays,
    limitSource = limitSource,
    limitReference = limitReference?.trim()?.ifEmpty { null },
    isActive = isActive
)

fun MaintenanceRecordEntity.toBackup() = BackupMaintenanceRecord(
    id = id,
    motorcycleId = motorcycleId,
    ruleId = ruleId,
    componentName = componentName,
    activityType = activityType,
    performedAtEpochMillis = performedAtEpochMillis,
    odometerKm = odometerKm,
    inspectionOutcome = inspectionOutcome,
    notes = notes,
    oilProductId = oilProductId
)

fun BackupMaintenanceRecord.toEntity() = MaintenanceRecordEntity(
    id = id,
    motorcycleId = motorcycleId,
    ruleId = ruleId,
    componentName = componentName.trim(),
    activityType = activityType,
    performedAtEpochMillis = performedAtEpochMillis,
    odometerKm = odometerKm,
    inspectionOutcome = inspectionOutcome,
    notes = notes?.trim()?.ifEmpty { null },
    oilProductId = oilProductId
)

fun ExpenseEntity.toBackup() = BackupExpense(
    id = id,
    motorcycleId = motorcycleId,
    maintenanceRecordId = maintenanceRecordId,
    title = title,
    amountIdr = amountIdr,
    incurredAtEpochMillis = incurredAtEpochMillis,
    category = category,
    notes = notes
)

fun BackupExpense.toEntity() = ExpenseEntity(
    id = id,
    motorcycleId = motorcycleId,
    maintenanceRecordId = maintenanceRecordId,
    title = title.trim(),
    amountIdr = amountIdr,
    incurredAtEpochMillis = incurredAtEpochMillis,
    category = category.trim().ifEmpty { "Other" },
    notes = notes?.trim()?.ifEmpty { null }
)

fun ReminderSettings.toBackup() = BackupReminderSettings(
    maintenanceRemindersEnabled = maintenanceRemindersPreference,
    odometerRemindersEnabled = odometerRemindersPreference,
    odometerReminderIntervalDays = odometerReminderIntervalPreference,
    language = languagePreferenceTag,
    dueSoonKmThreshold = dueSoonKmPreference,
    dueSoonDaysThreshold = dueSoonDaysPreference
)
