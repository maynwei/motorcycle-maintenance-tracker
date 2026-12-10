package com.motorcycletracker.data.seed

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.MotorcycleModelDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.repository.TransactionRunner

class M8DataInitializer(
    private val motorcycleDao: MotorcycleDao,
    private val odometerDao: OdometerDao,
    private val maintenanceDao: MaintenanceDao,
    private val oilProductDao: com.motorcycletracker.data.local.dao.OilProductDao,
    private val motorcycleModelDao: MotorcycleModelDao,
    private val transactionRunner: TransactionRunner
) {
    suspend fun initialize(nowEpochMillis: Long = System.currentTimeMillis()) {
        transactionRunner.runInTransaction {
            motorcycleModelDao.insertModels(MotorcycleModelCatalog.models)
            oilProductDao.insertCatalogProducts(OilProductCatalog.products)
            motorcycleModelDao.insertTemplates(MotorcycleModelCatalog.templates)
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
                maintenanceDao.insertRules(M8SeedCatalog.manufacturerRules(bikeId))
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
            }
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
            maintenanceDao.insertRules(M8SeedCatalog.manufacturerRules(motorcycleId))
        }
    }
}
