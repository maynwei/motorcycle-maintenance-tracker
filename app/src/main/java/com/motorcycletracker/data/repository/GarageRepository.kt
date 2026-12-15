package com.motorcycletracker.data.repository

import androidx.room.withTransaction
import com.motorcycletracker.data.local.AppDatabase
import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.MotorcycleModelDao
import com.motorcycletracker.data.local.dao.MotorcycleTireDao
import com.motorcycletracker.data.local.dao.PersonalPreferencesDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.domain.tire.TireDotCode
import com.motorcycletracker.domain.schedule.RuleValidationResult
import com.motorcycletracker.domain.schedule.ScheduleSourcePolicy
import com.motorcycletracker.domain.template.MaintenanceTemplateCatalog
import com.motorcycletracker.domain.template.MotorcycleTemplatePreset
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluator
import kotlinx.coroutines.flow.Flow

/**
 * Abstraction for executing database operations atomically, testable without Room runtime.
 */
interface TransactionRunner {
    suspend fun <T> runInTransaction(block: suspend () -> T): T
}

class RoomTransactionRunner(
    private val database: AppDatabase
) : TransactionRunner {
    override suspend fun <T> runInTransaction(block: suspend () -> T): T =
        database.withTransaction(block)
}

data class NewMotorcycleInput(
    val name: String,
    val brand: String,
    val model: String,
    val year: Int? = null,
    val variant: String? = null,
    val isVariantConfirmed: Boolean = false,
    val initialOdometerKm: Int,
    val hasUnknownServiceHistory: Boolean = true,
    val notes: String? = null,
    val registrationNumber: String? = null,
    val registrationExpiryDate: String? = null,
    val plateExpiryDate: String? = null,
    val annualTaxIdr: Long? = null,
    val frontTireBrand: String? = null,
    val frontTireModel: String? = null,
    val frontTireSize: String? = null,
    val frontTireProductionYear: Int? = null,
    val frontTireDotCode: TireDotCode? = null,
    val rearTireBrand: String? = null,
    val rearTireModel: String? = null,
    val rearTireSize: String? = null,
    val rearTireProductionYear: Int? = null,
    val rearTireDotCode: TireDotCode? = null,
    val selectedOilProductId: String? = null,
    val selectedFinalDriveOilProductId: String? = null,
    val modelId: String? = null,
    val personalOilTargetKm: Int? = null
)

data class EditMotorcycleInput(
    val id: Long,
    val name: String,
    val brand: String,
    val model: String,
    val year: Int? = null,
    val variant: String? = null,
    val isVariantConfirmed: Boolean,
    val hasUnknownServiceHistory: Boolean,
    val notes: String? = null,
    val registrationNumber: String? = null,
    val registrationExpiryDate: String? = null,
    val plateExpiryDate: String? = null,
    val annualTaxIdr: Long? = null,
    val frontTireBrand: String? = null,
    val frontTireModel: String? = null,
    val frontTireSize: String? = null,
    val frontTireProductionYear: Int? = null,
    val frontTireDotCode: TireDotCode? = null,
    val rearTireBrand: String? = null,
    val rearTireModel: String? = null,
    val rearTireSize: String? = null,
    val rearTireProductionYear: Int? = null,
    val rearTireDotCode: TireDotCode? = null,
    val syncMotorcycleTires: Boolean = false,
    val selectedOilProductId: String? = null,
    val selectedFinalDriveOilProductId: String? = null,
    val personalOilTargetKm: Int? = null,
    val modelId: String? = null
)

interface GarageRepository {
    fun observeMotorcycles(): Flow<List<MotorcycleEntity>>
    fun observeMotorcycle(motorcycleId: Long): Flow<MotorcycleEntity?>
    fun observeOdometerHistory(motorcycleId: Long): Flow<List<OdometerEntryEntity>>

    suspend fun getMotorcycle(motorcycleId: Long): MotorcycleEntity?
    suspend fun getMotorcyclePreferences(
        motorcycleId: Long
    ): MotorcyclePreferencesEntity?

    suspend fun addMotorcycle(
        input: NewMotorcycleInput,
        recordedAtEpochMillis: Long = System.currentTimeMillis()
    ): Long

    suspend fun addMotorcycleWithPreset(
        input: NewMotorcycleInput,
        preset: MotorcycleTemplatePreset,
        recordedAtEpochMillis: Long = System.currentTimeMillis()
    ): Long

    suspend fun updateMotorcycleProfile(
        input: EditMotorcycleInput,
        updatedAtEpochMillis: Long = System.currentTimeMillis()
    ): Boolean

    suspend fun updateRegistrationExpiry(
        motorcycleId: Long,
        isoDate: String,
        updatedAtEpochMillis: Long = System.currentTimeMillis()
    ): Boolean

    suspend fun updatePlateExpiry(
        motorcycleId: Long,
        isoDate: String,
        updatedAtEpochMillis: Long = System.currentTimeMillis()
    ): Boolean

    suspend fun deleteMotorcycle(motorcycleId: Long)

    suspend fun recordOdometerReading(
        motorcycleId: Long,
        newKm: Int,
        recordedAtEpochMillis: Long = System.currentTimeMillis()
    ): OdometerUpdateOutcome

    suspend fun correctOdometerReading(
        motorcycleId: Long,
        correctedKm: Int,
        reason: String,
        recordedAtEpochMillis: Long = System.currentTimeMillis()
    ): OdometerUpdateOutcome
}

/**
 * Local-first repository backing motorcycle profiles and audited odometer history.
 */
class LocalGarageRepository(
    private val motorcycleDao: MotorcycleDao,
    private val odometerDao: OdometerDao,
    private val transactionRunner: TransactionRunner,
    private val maintenanceDao: MaintenanceDao? = null,
    private val motorcycleModelDao: MotorcycleModelDao? = null,
    private val motorcycleTireDao: MotorcycleTireDao? = null,
    private val personalPreferencesDao: PersonalPreferencesDao? = null
) : GarageRepository {

    override fun observeMotorcycles(): Flow<List<MotorcycleEntity>> =
        motorcycleDao.observeAll()

    override fun observeMotorcycle(motorcycleId: Long): Flow<MotorcycleEntity?> =
        motorcycleDao.observeById(motorcycleId)

    override fun observeOdometerHistory(motorcycleId: Long): Flow<List<OdometerEntryEntity>> =
        odometerDao.observeForMotorcycle(motorcycleId)

    override suspend fun getMotorcycle(motorcycleId: Long): MotorcycleEntity? =
        motorcycleDao.getById(motorcycleId)

    override suspend fun getMotorcyclePreferences(
        motorcycleId: Long
    ): MotorcyclePreferencesEntity? =
        personalPreferencesDao?.getMotorcyclePreferences(motorcycleId)

    override suspend fun addMotorcycle(
        input: NewMotorcycleInput,
        recordedAtEpochMillis: Long
    ): Long = addMotorcycleWithPreset(
        input = input,
        preset = MotorcycleTemplatePreset.CUSTOM_EMPTY,
        recordedAtEpochMillis = recordedAtEpochMillis
    )

    override suspend fun addMotorcycleWithPreset(
        input: NewMotorcycleInput,
        preset: MotorcycleTemplatePreset,
        recordedAtEpochMillis: Long
    ): Long {
        val trimmedName = input.name.trim()
        val trimmedBrand = input.brand.trim()
        val trimmedModel = input.model.trim()
        require(trimmedName.isNotEmpty()) { "Motorcycle name must not be blank" }
        require(trimmedBrand.isNotEmpty()) { "Motorcycle brand must not be blank" }
        require(trimmedModel.isNotEmpty()) { "Motorcycle model must not be blank" }
        require(input.initialOdometerKm >= 0) { "Initial odometer must not be negative" }
        require(input.personalOilTargetKm == null || input.personalOilTargetKm > 0) {
            "Personal oil target must be positive"
        }
        require(input.annualTaxIdr == null || input.annualTaxIdr >= 0L) { "Annual tax must not be negative" }

        return transactionRunner.runInTransaction {
            val model = input.modelId?.let { modelId ->
                requireNotNull(motorcycleModelDao) {
                    "MotorcycleModelDao is required when selecting a model"
                }.getById(modelId) ?: error("Unknown motorcycle model: $modelId")
            }
            val motorcycleId = motorcycleDao.insert(
                MotorcycleEntity(
                    name = trimmedName,
                    brand = trimmedBrand,
                    model = trimmedModel,
                    year = input.year,
                    variant = input.variant?.trim()?.ifEmpty { null },
                    isVariantConfirmed = input.isVariantConfirmed,
                    currentOdometerKm = input.initialOdometerKm,
                    hasUnknownServiceHistory = input.hasUnknownServiceHistory,
                    notes = input.notes?.trim()?.ifEmpty { null },
                    registrationNumber = input.registrationNumber?.trim()?.ifEmpty { null },
                    registrationExpiryDate = input.registrationExpiryDate?.trim()?.ifEmpty { null },
                    plateExpiryDate = input.plateExpiryDate?.trim()?.ifEmpty { null },
                    annualTaxIdr = input.annualTaxIdr,
                    frontTireBrand = input.frontTireBrand?.trim()?.ifEmpty { null },
                    frontTireSize = input.frontTireSize?.trim()?.ifEmpty { null },
                    frontTireProductionYear = input.frontTireProductionYear,
                    rearTireBrand = input.rearTireBrand?.trim()?.ifEmpty { null },
                    rearTireSize = input.rearTireSize?.trim()?.ifEmpty { null },
                    rearTireProductionYear = input.rearTireProductionYear,
                    selectedOilProductId = input.selectedOilProductId,
                    selectedFinalDriveOilProductId = input.selectedFinalDriveOilProductId,
                    modelId = input.modelId,
                    personalOilTargetKm = input.personalOilTargetKm ?: 0,
                    createdAtEpochMillis = recordedAtEpochMillis,
                    updatedAtEpochMillis = recordedAtEpochMillis
                )
            )
            personalPreferencesDao?.saveMotorcyclePreferences(
                MotorcyclePreferencesEntity(
                    motorcycleId = motorcycleId,
                    preferredOilProductId = input.selectedOilProductId,
                    preferredFinalDriveOilProductId = input.selectedFinalDriveOilProductId,
                    personalOilTargetKm = input.personalOilTargetKm
                )
            )
            odometerDao.insert(
                OdometerEntryEntity(
                    motorcycleId = motorcycleId,
                    readingKm = input.initialOdometerKm,
                    recordedAtEpochMillis = recordedAtEpochMillis,
                    isCorrection = false
                )
            )
            val initialTires = listOfNotNull(
                if (
                    input.frontTireBrand.isNullOrBlank() &&
                    input.frontTireModel.isNullOrBlank() &&
                    input.frontTireSize.isNullOrBlank() &&
                    input.frontTireDotCode == null
                ) null else MotorcycleTireEntity(
                    motorcycleId = motorcycleId,
                    position = TirePosition.FRONT,
                    brand = input.frontTireBrand?.trim()?.ifEmpty { null },
                    model = input.frontTireModel?.trim()?.ifEmpty { null },
                    tireSize = input.frontTireSize?.trim()?.ifEmpty { null },
                    dotWeek = input.frontTireDotCode?.week,
                    dotYear = input.frontTireDotCode?.year ?: input.frontTireProductionYear,
                    installedAtOdometerKm = null,
                    installedAtEpochMillis = null
                ),
                if (
                    input.rearTireBrand.isNullOrBlank() &&
                    input.rearTireModel.isNullOrBlank() &&
                    input.rearTireSize.isNullOrBlank() &&
                    input.rearTireDotCode == null
                ) null else MotorcycleTireEntity(
                    motorcycleId = motorcycleId,
                    position = TirePosition.REAR,
                    brand = input.rearTireBrand?.trim()?.ifEmpty { null },
                    model = input.rearTireModel?.trim()?.ifEmpty { null },
                    tireSize = input.rearTireSize?.trim()?.ifEmpty { null },
                    dotWeek = input.rearTireDotCode?.week,
                    dotYear = input.rearTireDotCode?.year ?: input.rearTireProductionYear,
                    installedAtOdometerKm = null,
                    installedAtEpochMillis = null
                )
            )

            if (initialTires.isNotEmpty()) {
                requireNotNull(motorcycleTireDao) {
                    "MotorcycleTireDao is required when adding tire profile data"
                }.insertAll(initialTires)
            }

            if (input.modelId != null) {
                val templates = requireNotNull(motorcycleModelDao) {
                    "MotorcycleModelDao is required when applying model templates"
                }.getTemplates(input.modelId)

                templates.map { template ->
                    MaintenanceRuleEntity(
                        motorcycleId = motorcycleId,
                        componentName = template.componentName,
                        activityType = template.activityType,
                        intervalType = template.intervalType,
                        intervalKm = template.intervalKm,
                        intervalDays = template.intervalDays,
                        source = template.source,
                        sourceReference = template.sourceReference,
                        baselineOdometerKm = null,
                        baselineDateEpochMillis = null
                    )
                }.forEach { rule ->
                    require(ScheduleSourcePolicy.validate(rule) == RuleValidationResult.Valid) {
                        "Model template failed validation: ${rule.componentName}"
                    }
                    requireNotNull(maintenanceDao).insertRule(rule)
                }
            } else if (preset != MotorcycleTemplatePreset.CUSTOM_EMPTY) {
                val ruleDao = requireNotNull(maintenanceDao) {
                    "MaintenanceDao is required when applying a preset template"
                }
                val presetRules = MaintenanceTemplateCatalog.buildRules(motorcycleId, preset)
                presetRules.forEach { rule ->
                    require(ScheduleSourcePolicy.validate(rule) == RuleValidationResult.Valid) {
                        "Preset rule failed validation: ${rule.componentName}"
                    }
                    ruleDao.insertRule(rule)
                }
            }
            motorcycleId
        }
    }

    override suspend fun updateMotorcycleProfile(
        input: EditMotorcycleInput,
        updatedAtEpochMillis: Long
    ): Boolean {
        val trimmedName = input.name.trim()
        val trimmedBrand = input.brand.trim()
        val trimmedModel = input.model.trim()
        require(trimmedName.isNotEmpty()) { "Motorcycle name must not be blank" }
        require(trimmedBrand.isNotEmpty()) { "Motorcycle brand must not be blank" }
        require(trimmedModel.isNotEmpty()) { "Motorcycle model must not be blank" }
        require(input.personalOilTargetKm == null || input.personalOilTargetKm > 0) {
            "Personal oil target must be positive"
        }
        require(input.annualTaxIdr == null || input.annualTaxIdr >= 0L) { "Annual tax must not be negative" }

        return transactionRunner.runInTransaction {
            if (input.syncMotorcycleTires && motorcycleTireDao == null) {
                return@runInTransaction false
            }
            val existing = motorcycleDao.getById(input.id) ?: return@runInTransaction false
            motorcycleDao.update(
                existing.copy(
                    name = trimmedName,
                    brand = trimmedBrand,
                    model = trimmedModel,
                    year = input.year,
                    variant = input.variant?.trim()?.ifEmpty { null },
                    isVariantConfirmed = input.isVariantConfirmed,
                    hasUnknownServiceHistory = input.hasUnknownServiceHistory,
                    notes = input.notes?.trim()?.ifEmpty { null },
                    registrationNumber = input.registrationNumber?.trim()?.ifEmpty { null },
                    registrationExpiryDate = input.registrationExpiryDate?.trim()?.ifEmpty { null },
                    plateExpiryDate = input.plateExpiryDate?.trim()?.ifEmpty { null }
                        ?: existing.plateExpiryDate,
                    annualTaxIdr = input.annualTaxIdr,
                    frontTireBrand = input.frontTireBrand?.trim()?.ifEmpty { null },
                    frontTireSize = input.frontTireSize?.trim()?.ifEmpty { null },
                    frontTireProductionYear = input.frontTireProductionYear,
                    rearTireBrand = input.rearTireBrand?.trim()?.ifEmpty { null },
                    rearTireSize = input.rearTireSize?.trim()?.ifEmpty { null },
                    rearTireProductionYear = input.rearTireProductionYear,
                    selectedOilProductId = input.selectedOilProductId,
                    selectedFinalDriveOilProductId = input.selectedFinalDriveOilProductId,
                    personalOilTargetKm = input.personalOilTargetKm ?: 0,
                    modelId = input.modelId ?: existing.modelId,
                    updatedAtEpochMillis = updatedAtEpochMillis
                )
            )
            personalPreferencesDao?.saveMotorcyclePreferences(
                MotorcyclePreferencesEntity(
                    motorcycleId = input.id,
                    preferredOilProductId = input.selectedOilProductId,
                    preferredFinalDriveOilProductId = input.selectedFinalDriveOilProductId,
                    personalOilTargetKm = input.personalOilTargetKm
                )
            )
            if (input.syncMotorcycleTires) {
                val tireDao = requireNotNull(motorcycleTireDao)
                val existingTires = tireDao.getForMotorcycle(input.id)
                    .associateBy { it.position }
                val profileTires = listOfNotNull(
                    buildProfileTire(
                        motorcycleId = input.id,
                        position = TirePosition.FRONT,
                        existing = existingTires[TirePosition.FRONT],
                        brand = input.frontTireBrand,
                        model = input.frontTireModel,
                        tireSize = input.frontTireSize,
                        productionYear = input.frontTireProductionYear,
                        dotCode = input.frontTireDotCode
                    ),
                    buildProfileTire(
                        motorcycleId = input.id,
                        position = TirePosition.REAR,
                        existing = existingTires[TirePosition.REAR],
                        brand = input.rearTireBrand,
                        model = input.rearTireModel,
                        tireSize = input.rearTireSize,
                        productionYear = input.rearTireProductionYear,
                        dotCode = input.rearTireDotCode
                    )
                )
                if (profileTires.isNotEmpty()) {
                    tireDao.insertAll(profileTires)
                }
            }
            true
        }
    }

    private fun buildProfileTire(
        motorcycleId: Long,
        position: TirePosition,
        existing: MotorcycleTireEntity?,
        brand: String?,
        model: String?,
        tireSize: String?,
        productionYear: Int?,
        dotCode: TireDotCode?
    ): MotorcycleTireEntity? {
        val cleanedBrand = brand?.trim()?.ifEmpty { null }
        val cleanedModel = model?.trim()?.ifEmpty { null }
        val cleanedSize = tireSize?.trim()?.ifEmpty { null }
        val dotWeek = dotCode?.week
        val dotYear = dotCode?.year ?: productionYear
        if (existing == null &&
            cleanedBrand == null &&
            cleanedModel == null &&
            cleanedSize == null &&
            dotWeek == null &&
            dotYear == null
        ) {
            return null
        }
        return (existing ?: MotorcycleTireEntity(
            motorcycleId = motorcycleId,
            position = position,
            brand = null,
            model = null,
            tireSize = null,
            dotWeek = null,
            dotYear = null,
            installedAtOdometerKm = null,
            installedAtEpochMillis = null
        )).copy(
            brand = cleanedBrand,
            model = cleanedModel,
            tireSize = cleanedSize,
            dotWeek = dotWeek,
            dotYear = dotYear
        )
    }

    override suspend fun updateRegistrationExpiry(
        motorcycleId: Long,
        isoDate: String,
        updatedAtEpochMillis: Long
    ): Boolean {
        require(RegistrationExpiryEvaluator.isValidIsoDate(isoDate)) {
            "Registration expiry must be a valid ISO date"
        }
        return transactionRunner.runInTransaction {
            val existing = motorcycleDao.getById(motorcycleId) ?: return@runInTransaction false
            motorcycleDao.update(
                existing.copy(
                    registrationExpiryDate = isoDate,
                    updatedAtEpochMillis = updatedAtEpochMillis
                )
            )
            true
        }
    }

    override suspend fun updatePlateExpiry(
        motorcycleId: Long,
        isoDate: String,
        updatedAtEpochMillis: Long
    ): Boolean {
        require(RegistrationExpiryEvaluator.isValidIsoDate(isoDate)) {
            "Plate expiry must be a valid ISO date"
        }
        return transactionRunner.runInTransaction {
            val existing = motorcycleDao.getById(motorcycleId) ?: return@runInTransaction false
            motorcycleDao.update(
                existing.copy(
                    plateExpiryDate = isoDate,
                    updatedAtEpochMillis = updatedAtEpochMillis
                )
            )
            true
        }
    }

    override suspend fun deleteMotorcycle(motorcycleId: Long) {
        motorcycleDao.deleteById(motorcycleId)
    }

    override suspend fun recordOdometerReading(
        motorcycleId: Long,
        newKm: Int,
        recordedAtEpochMillis: Long
    ): OdometerUpdateOutcome = applyOdometerUpdate(motorcycleId, recordedAtEpochMillis) { currentKm ->
        OdometerAuditPolicy.validateNormalReading(
            motorcycleId = motorcycleId,
            currentKm = currentKm,
            newKm = newKm,
            recordedAtEpochMillis = recordedAtEpochMillis
        )
    }

    override suspend fun correctOdometerReading(
        motorcycleId: Long,
        correctedKm: Int,
        reason: String,
        recordedAtEpochMillis: Long
    ): OdometerUpdateOutcome = applyOdometerUpdate(motorcycleId, recordedAtEpochMillis) { currentKm ->
        OdometerAuditPolicy.validateCorrection(
            motorcycleId = motorcycleId,
            currentKm = currentKm,
            correctedKm = correctedKm,
            reason = reason,
            recordedAtEpochMillis = recordedAtEpochMillis
        )
    }

    private suspend inline fun applyOdometerUpdate(
        motorcycleId: Long,
        recordedAtEpochMillis: Long,
        crossinline validate: (currentKm: Int) -> OdometerValidationResult
    ): OdometerUpdateOutcome = transactionRunner.runInTransaction {
        val motorcycle = motorcycleDao.getById(motorcycleId)
            ?: return@runInTransaction OdometerUpdateOutcome.Rejected(
                OdometerRejectionReason.MOTORCYCLE_NOT_FOUND
            )

        when (val result = validate(motorcycle.currentOdometerKm)) {
            is OdometerValidationResult.Rejected ->
                OdometerUpdateOutcome.Rejected(result.reason)

            is OdometerValidationResult.Valid -> {
                val entryId = odometerDao.insert(result.entry)
                motorcycleDao.updateCurrentOdometer(
                    id = motorcycleId,
                    newOdometerKm = result.entry.readingKm,
                    updatedAtEpochMillis = recordedAtEpochMillis
                )
                OdometerUpdateOutcome.Updated(
                    entryId = entryId,
                    newOdometerKm = result.entry.readingKm
                )
            }
        }
    }
}
