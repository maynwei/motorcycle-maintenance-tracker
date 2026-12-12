package com.motorcycletracker.data.seed

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.MotorcycleModelDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.LEGACY_TIRES_AND_TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.preferences.GenioSeedMarker
import com.motorcycletracker.data.repository.GarageRepository
import com.motorcycletracker.data.seed.MotorcycleModelIds.HONDA_GENIO_110
import com.motorcycletracker.data.seed.MotorcycleModelIds.YAMAHA_VIXION_3C1
import com.motorcycletracker.data.repository.TransactionRunner
import com.motorcycletracker.domain.template.MotorcycleTemplatePreset

class M8DataInitializer(
    private val motorcycleDao: MotorcycleDao,
    private val odometerDao: OdometerDao,
    private val maintenanceDao: MaintenanceDao,
    private val oilProductDao: com.motorcycletracker.data.local.dao.OilProductDao,
    private val motorcycleModelDao: MotorcycleModelDao,
    private val transactionRunner: TransactionRunner,
    private val garageRepository: GarageRepository,
    private val genioSeedMarker: GenioSeedMarker
) {
    suspend fun initialize(nowEpochMillis: Long = System.currentTimeMillis()) {
        transactionRunner.runInTransaction {
            motorcycleModelDao.insertModels(MotorcycleModelCatalog.models)
            oilProductDao.insertCatalogProducts(OilProductCatalog.products)
            OilProductCatalog.products
                .filter { it.imageResourceName.isNotBlank() }
                .forEach { product ->
                    oilProductDao.updateImageResourceName(product.id, product.imageResourceName)
                }
            motorcycleModelDao.insertTemplates(MotorcycleModelCatalog.templates)
            motorcycleModelDao.updateGenioEngineOilTemplateIntervalIfMatches(
                modelId = HONDA_GENIO_110,
                intervalKm = MotorcycleModelCatalog.GENIO_ENGINE_OIL_INTERVAL_KM,
                newIntervalDays = MotorcycleModelCatalog.GENIO_ENGINE_OIL_INTERVAL_DAYS,
                sourceReference = MotorcycleModelCatalog.GENIO_REFERENCE
            )
            motorcycleModelDao.updateModelSpecificationReferenceIfMatches(
                modelId = HONDA_GENIO_110,
                oldReference = MotorcycleModelCatalog.LEGACY_GENIO_MODEL_SPECIFICATION_REFERENCE,
                newReference = MotorcycleModelCatalog.GENIO_MODEL_SPECIFICATION_REFERENCE
            )
            motorcycleModelDao.updateTemplateSpecificationTextIfMatches(
                modelId = HONDA_GENIO_110,
                componentKey = "tires",
                oldText = MotorcycleModelCatalog.LEGACY_GENIO_TIRE_SPECIFICATION,
                newText = MotorcycleModelCatalog.GENIO_TIRE_SPECIFICATION
            )
            motorcycleModelDao.insertTirePressures(MotorcycleModelCatalog.tirePressures)
            motorcycleModelDao.insertOilCompatibility(MotorcycleModelCatalog.oilCompatibility)

            val motorcycles = motorcycleDao.getAll()
            if (motorcycles.isEmpty()) {
                val bikeId = motorcycleDao.insert(M8SeedCatalog.initialVixion(nowEpochMillis))
                odometerDao.insert(
                    OdometerEntryEntity(
                        motorcycleId = bikeId,
                        readingKm = 100_000,
                        recordedAtEpochMillis = nowEpochMillis
                    )
                )
                maintenanceDao.insertRules(
                    M8SeedCatalog.modelRules(bikeId, MotorcycleModelIds.YAMAHA_VIXION_3C1)
                )
            } else {
                motorcycles
                    .filter {
                        it.modelId == null &&
                            it.brand.equals("Yamaha", ignoreCase = true) &&
                            it.model == "3C1 V-IXION 150" &&
                            it.variant == "3C1"
                    }
                    .forEach { motorcycle ->
                        motorcycleDao.update(
                            motorcycle.copy(modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1)
                        )
                    }
                motorcycles.forEach { motorcycle ->
                    val modelId = when {
                        motorcycle.modelId != null -> motorcycle.modelId
                        motorcycle.brand.equals("Yamaha", ignoreCase = true) &&
                            motorcycle.model == "3C1 V-IXION 150" &&
                            motorcycle.variant == "3C1" -> YAMAHA_VIXION_3C1
                        else -> null
                    }
                    if (modelId == YAMAHA_VIXION_3C1 || modelId == HONDA_GENIO_110) {
                        ensureSplitTireRules(motorcycle.id, modelId)
                    }
                }
            }

        }

        migrateSeededGenioPersonalOilTarget(nowEpochMillis)
        migrateGenioScheduleRuleDefaults()
        migrateTireCompoundScheduleRuleDefaults()
        seedGenioIfNeeded(nowEpochMillis)
        refreshGenioFinalDriveOilSelection(nowEpochMillis)
    }

    suspend fun seedGenioAfterRestore(nowEpochMillis: Long = System.currentTimeMillis()) {
        GenioOneTimeSeeder(genioSeedMarker).seedAfterRestore(
            genioAlreadyExists = { hasGenio() },
            seedGenio = { insertSeededGenio(nowEpochMillis) }
        )
        migrateGenioScheduleRuleDefaults()
        refreshGenioFinalDriveOilSelection(nowEpochMillis)
    }

    private suspend fun seedGenioIfNeeded(nowEpochMillis: Long) {
        GenioOneTimeSeeder(genioSeedMarker).seedIfNeeded(
            genioAlreadyExists = { hasGenio() },
            seedGenio = { insertSeededGenio(nowEpochMillis) }
        )
    }

    private suspend fun hasGenio(): Boolean =
        motorcycleDao.getAll().any { it.modelId == HONDA_GENIO_110 }

    private suspend fun insertSeededGenio(nowEpochMillis: Long) {
        garageRepository.addMotorcycleWithPreset(
            input = M8SeedCatalog.initialGenioInput(),
            preset = MotorcycleTemplatePreset.CUSTOM_EMPTY,
            recordedAtEpochMillis = nowEpochMillis
        )
    }

    private suspend fun refreshGenioFinalDriveOilSelection(nowEpochMillis: Long) {
        transactionRunner.runInTransaction {
            motorcycleDao.getAll()
                .filter(::shouldSetDefaultGenioFinalDriveOil)
                .forEach { motorcycle ->
                    motorcycleDao.update(
                        motorcycle.copy(
                            selectedFinalDriveOilProductId = DEFAULT_GENIO_FINAL_DRIVE_OIL_PRODUCT_ID,
                            updatedAtEpochMillis = maxOf(motorcycle.updatedAtEpochMillis, nowEpochMillis)
                        )
                    )
                }
        }
    }

    private suspend fun migrateSeededGenioPersonalOilTarget(nowEpochMillis: Long) {
        if (genioSeedMarker.isGenioSeeded()) return

        val targetKm = MotorcycleModelCatalog.models
            .single { it.id == HONDA_GENIO_110 }
            .defaultPersonalOilTargetKm ?: return
        motorcycleDao.getAll()
            .filter(::shouldUpdateGenioPersonalOilTarget)
            .forEach { motorcycle ->
                motorcycleDao.update(
                    motorcycle.copy(
                        personalOilTargetKm = targetKm,
                        updatedAtEpochMillis = nowEpochMillis
                    )
                )
            }
    }

    private suspend fun migrateGenioScheduleRuleDefaults() {
        transactionRunner.runInTransaction {
            motorcycleDao.getAll()
                .filter { it.modelId == HONDA_GENIO_110 }
                .forEach { motorcycle ->
                    maintenanceDao.getRulesForMotorcycle(motorcycle.id)
                        .forEach { rule ->
                            val updatedRule =
                                GenioScheduleRuleDefaults.updateIfStillSeedDefault(rule)
                            if (updatedRule != null) {
                                maintenanceDao.updateRule(updatedRule)
                            }
                        }
                }
        }
    }

    private suspend fun migrateTireCompoundScheduleRuleDefaults() {
        val previousDefaults = mapOf(
            YAMAHA_VIXION_3C1 to 10_000,
            HONDA_GENIO_110 to 20_000
        )
        transactionRunner.runInTransaction {
            previousDefaults.forEach { (modelId, previousDefaultKm) ->
                val newDefaultKm = TireCompoundScheduleDefaults
                    .intervalForModel(modelId) ?: return@forEach
                if (newDefaultKm != previousDefaultKm) {
                    motorcycleModelDao.updateTireTemplateIntervalIfMatches(
                        modelId = modelId,
                        oldIntervalKm = previousDefaultKm,
                        newIntervalKm = newDefaultKm,
                        intervalDays = TireCompoundScheduleDefaults.DEFAULT_AGE_INTERVAL_DAYS,
                        oldSourceReference =
                            TireCompoundScheduleDefaults.sourceReference(previousDefaultKm),
                        newSourceReference =
                            TireCompoundScheduleDefaults.sourceReference(newDefaultKm)
                    )
                }
            }
            motorcycleDao.getAll()
                .forEach { motorcycle ->
                    val modelId = motorcycle.modelId ?: return@forEach
                    val previousDefaultKm = previousDefaults[modelId] ?: return@forEach
                    val newDefaultKm = TireCompoundScheduleDefaults
                        .intervalForModel(modelId) ?: return@forEach
                    maintenanceDao.getRulesForMotorcycle(motorcycle.id)
                        .forEach { rule ->
                            val updated = TireCompoundScheduleDefaults.updateIfStillDefault(
                                rule = rule,
                                previousDefaultKm = previousDefaultKm,
                                newDefaultKm = newDefaultKm
                            )
                            if (updated != null) maintenanceDao.updateRule(updated)
                        }
                }
        }
    }

    private suspend fun ensureSplitTireRules(motorcycleId: Long, modelId: String) {
        val rules = maintenanceDao.getRulesForMotorcycle(motorcycleId)
        rules.filter {
            it.isActive &&
                it.componentName.equals(LEGACY_TIRES_AND_TIRE_PRESSURE_COMPONENT_NAME, ignoreCase = true) &&
                it.activityType == ActivityType.INSPECTION &&
                it.intervalKm == 3_000 &&
                it.intervalDays == 365 &&
                it.source == ScheduleSource.MANUFACTURER &&
                it.sourceReference?.contains("3C1-F8199-B3") == true
        }.forEach { legacyRule ->
            maintenanceDao.updateRule(legacyRule.copy(isActive = false))
        }

        val expected = M8SeedCatalog.modelRules(motorcycleId, modelId)
            .filter {
                it.componentName == TIRES_COMPONENT_NAME ||
                    it.componentName == TIRE_PRESSURE_COMPONENT_NAME
            }
        expected.forEach { seededRule ->
            val alreadyExists = rules.any {
                it.isActive &&
                it.componentName.equals(seededRule.componentName, ignoreCase = true) &&
                    it.activityType == seededRule.activityType
            }
            if (!alreadyExists) maintenanceDao.insertRule(seededRule)
        }
    }

    suspend fun resetSeededModelProfile(
        motorcycleId: Long,
        nowEpochMillis: Long = System.currentTimeMillis()
    ) {
        transactionRunner.runInTransaction {
            val existing = motorcycleDao.getById(motorcycleId)
                ?: error("Motorcycle not found")
            require(existing.modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1) {
                "Reset is only available for a seeded model profile"
            }

            maintenanceDao.deleteExpensesForMotorcycle(motorcycleId)
            maintenanceDao.deleteRecordsForMotorcycle(motorcycleId)
            maintenanceDao.deleteRulesForMotorcycle(motorcycleId)
            odometerDao.deleteForMotorcycle(motorcycleId)
            motorcycleDao.update(
                M8SeedCatalog.initialVixion(nowEpochMillis).copy(
                    id = motorcycleId,
                    createdAtEpochMillis = existing.createdAtEpochMillis
                )
            )
            odometerDao.insert(
                OdometerEntryEntity(
                    motorcycleId = motorcycleId,
                    readingKm = 100_000,
                    recordedAtEpochMillis = nowEpochMillis
                )
            )
            maintenanceDao.insertRules(
                M8SeedCatalog.modelRules(motorcycleId, MotorcycleModelIds.YAMAHA_VIXION_3C1)
            )
        }
    }

}

fun shouldUpdateGenioPersonalOilTarget(motorcycle: MotorcycleEntity): Boolean =
    motorcycle.modelId == HONDA_GENIO_110 &&
        motorcycle.name == M8SeedCatalog.GENIO_SEED_NAME &&
        motorcycle.selectedOilProductId == "castrol_power1_matic_10w30" &&
        motorcycle.personalOilTargetKm == 3_000

const val DEFAULT_GENIO_FINAL_DRIVE_OIL_PRODUCT_ID = "castrol_scooter_gear_oil"

fun shouldSetDefaultGenioFinalDriveOil(motorcycle: MotorcycleEntity): Boolean =
    motorcycle.modelId == HONDA_GENIO_110 &&
        motorcycle.selectedFinalDriveOilProductId == null
