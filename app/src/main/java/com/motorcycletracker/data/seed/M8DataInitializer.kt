package com.motorcycletracker.data.seed

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.MotorcycleModelDao
import com.motorcycletracker.data.local.dao.MotorcycleTireDao
import com.motorcycletracker.data.local.dao.OilProductDao
import com.motorcycletracker.data.local.dao.TireCatalogDao
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.ENGINE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.LEGACY_TIRES_AND_TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.data.repository.TransactionRunner
import java.util.Locale

class M8DataInitializer(
    private val motorcycleDao: MotorcycleDao,
    private val maintenanceDao: MaintenanceDao,
    private val oilProductDao: OilProductDao,
    private val motorcycleModelDao: MotorcycleModelDao,
    private val motorcycleTireDao: MotorcycleTireDao,
    private val tireCatalogDao: TireCatalogDao,
    private val transactionRunner: TransactionRunner
) {
    @Suppress("UNUSED_PARAMETER")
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
                modelId = MotorcycleModelIds.HONDA_GENIO_110,
                intervalKm = MotorcycleModelCatalog.GENIO_ENGINE_OIL_INTERVAL_KM,
                newIntervalDays = MotorcycleModelCatalog.GENIO_ENGINE_OIL_INTERVAL_DAYS,
                sourceReference = MotorcycleModelCatalog.GENIO_REFERENCE
            )
            motorcycleModelDao.updateModelSpecificationReferenceIfMatches(
                modelId = MotorcycleModelIds.HONDA_GENIO_110,
                oldReference = MotorcycleModelCatalog.LEGACY_GENIO_MODEL_SPECIFICATION_REFERENCE,
                newReference = MotorcycleModelCatalog.GENIO_MODEL_SPECIFICATION_REFERENCE
            )
            motorcycleModelDao.updateTemplateSpecificationTextIfMatches(
                modelId = MotorcycleModelIds.HONDA_GENIO_110,
                componentKey = "tires",
                oldText = MotorcycleModelCatalog.LEGACY_GENIO_TIRE_SPECIFICATION,
                newText = MotorcycleModelCatalog.GENIO_TIRE_SPECIFICATION
            )
            motorcycleModelDao.insertTirePressures(MotorcycleModelCatalog.tirePressures)
            motorcycleModelDao.insertOilCompatibility(MotorcycleModelCatalog.oilCompatibility)

            tireCatalogDao.insertProducts(TireCatalog.products.map { it.toEntity() })
            tireCatalogDao.insertFitments(TireCatalog.fitments)
            tireCatalogDao.insertCompatibility(TireCatalog.compatibility)
            tireCatalogDao.deleteFitment("pirelli_diablo_rosso_sport_front")
            TireCatalog.products.singleOrNull {
                it.id == "pirelli_diablo_rosso_sport"
            }?.let { product ->
                tireCatalogDao.updateProductEvidence(
                    productId = product.id,
                    confidence = product.confidence.name,
                    sourceReference = product.sourceReference
                )
            }

            migrateLegacyModelIds()
            motorcycleDao.getAll().forEach { motorcycle ->
                val modelId = motorcycle.modelId
                if (modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1 ||
                    modelId == MotorcycleModelIds.HONDA_GENIO_110
                ) {
                    ensureSplitTireRules(motorcycle.id, modelId)
                }
            }
            linkInstalledTiresToCatalog()
        }

        migrateGenioEngineOilTimeAxisOnlyWhileStillDefault()
        migrateTireTemplateSourceAndInterval()
    }

    private suspend fun migrateLegacyModelIds() {
        motorcycleDao.getAll()
            .filter { it.modelId == null }
            .forEach { motorcycle ->
                val modelId = when {
                    motorcycle.brand.equals("Yamaha", ignoreCase = true) &&
                        motorcycle.model == "3C1 V-IXION 150" &&
                        motorcycle.variant == "3C1" -> MotorcycleModelIds.YAMAHA_VIXION_3C1
                    motorcycle.brand.equals("Honda", ignoreCase = true) &&
                        motorcycle.model.equals("Genio", ignoreCase = true) -> MotorcycleModelIds.HONDA_GENIO_110
                    else -> null
                }
                if (modelId != null) {
                    motorcycleDao.update(motorcycle.copy(modelId = modelId))
                }
            }
    }

    private suspend fun linkInstalledTiresToCatalog() {
        val motorcycles = motorcycleDao.getAll().associateBy { it.id }
        val allTires = motorcycleTireDao.getAll()
        val products = tireCatalogDao.getAllProducts()
        val fitments = tireCatalogDao.getAllFitments()
        val compatibility = tireCatalogDao.getAllCompatibility()
        val catalogProducts = tireCatalogProducts(products, fitments)
        allTires.filter { it.tireProductId == null }.forEach { tire ->
            val bike = motorcycles[tire.motorcycleId] ?: return@forEach
            val compatibleProducts = compatibleTireCatalogProducts(
                products = catalogProducts,
                compatibility = compatibility,
                modelId = bike.modelId
            )
            val recordedName = listOfNotNull(
                tire.brand?.trim()?.takeIf(String::isNotEmpty),
                tire.model?.trim()?.takeIf(String::isNotEmpty)
            ).joinToString(" ").normalizeName()
            val matched = compatibleProducts.singleOrNull { product ->
                val catalogName = "${product.brand} ${product.model}".normalizeName()
                recordedName == catalogName ||
                    (product.confidence == TireCatalogConfidence.OEM_CONFIRMED &&
                        tire.model.isNullOrBlank() &&
                        tire.brand?.normalizeName() == product.brand.normalizeName())
            }
            if (matched != null) {
                motorcycleTireDao.insertAll(listOf(tire.copy(tireProductId = matched.id)))
            }
        }
    }

    private suspend fun migrateTireTemplateSourceAndInterval() {
        val previousDefaults = mapOf(
            MotorcycleModelIds.YAMAHA_VIXION_3C1 to 10_000,
            MotorcycleModelIds.HONDA_GENIO_110 to 20_000
        )
        val catalogProducts = tireCatalogProducts(
            products = tireCatalogDao.getAllProducts(),
            fitments = tireCatalogDao.getAllFitments()
        )
        val compatibility = tireCatalogDao.getAllCompatibility()
        transactionRunner.runInTransaction {
            previousDefaults.forEach { (modelId, previousDefaultKm) ->
                val compatibleProducts = compatibleTireCatalogProducts(
                    products = catalogProducts,
                    compatibility = compatibility,
                    modelId = modelId
                )
                val newDefaultKm = TireCompoundScheduleDefaults
                    .intervalForCompounds(compatibleProducts.map { it.compound })
                    ?: return@forEach
                motorcycleModelDao.updateTireTemplateIntervalIfMatches(
                    modelId = modelId,
                    oldIntervalKm = previousDefaultKm,
                    newIntervalKm = newDefaultKm,
                    intervalDays = TireCompoundScheduleDefaults.DEFAULT_AGE_INTERVAL_DAYS,
                    oldSourceReference =
                        TireCompoundScheduleDefaults.sourceReference(previousDefaultKm),
                    newSourceReference =
                        TireCompoundScheduleDefaults.genericReference(newDefaultKm)
                )
            }
        }
    }

    private suspend fun migrateGenioEngineOilTimeAxisOnlyWhileStillDefault() {
        transactionRunner.runInTransaction {
            motorcycleDao.getAll()
                .filter { it.modelId == MotorcycleModelIds.HONDA_GENIO_110 }
                .forEach { motorcycle ->
                    maintenanceDao.getRulesForMotorcycle(motorcycle.id)
                        .filter { rule ->
                            rule.componentName.equals(
                                ENGINE_OIL_COMPONENT_NAME,
                                ignoreCase = true
                            ) &&
                                rule.activityType == ActivityType.REPLACEMENT &&
                                rule.intervalType == IntervalType.DISTANCE &&
                                rule.intervalKm ==
                                MotorcycleModelCatalog.GENIO_ENGINE_OIL_INTERVAL_KM &&
                                rule.intervalDays == null &&
                                rule.source == ScheduleSource.MANUFACTURER &&
                                rule.sourceReference == MotorcycleModelCatalog.GENIO_REFERENCE
                        }
                        .forEach { rule ->
                            maintenanceDao.updateRule(
                                rule.copy(
                                    intervalType = IntervalType.HYBRID,
                                    intervalDays =
                                    MotorcycleModelCatalog.GENIO_ENGINE_OIL_INTERVAL_DAYS
                                )
                            )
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

    private fun String.normalizeName(): String =
        trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
}
