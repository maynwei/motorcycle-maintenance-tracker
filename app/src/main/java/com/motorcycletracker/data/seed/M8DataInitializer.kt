package com.motorcycletracker.data.seed

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.repository.TransactionRunner

class M8DataInitializer(
    private val motorcycleDao: MotorcycleDao,
    private val odometerDao: OdometerDao,
    private val maintenanceDao: MaintenanceDao,
    private val oilProductDao: com.motorcycletracker.data.local.dao.OilProductDao,
    private val transactionRunner: TransactionRunner
) {
    suspend fun initialize(nowEpochMillis: Long = System.currentTimeMillis()) {
        oilProductDao.insertAll(OilProductCatalog.products)
        if (motorcycleDao.getAll().isNotEmpty()) return

        transactionRunner.runInTransaction {
            val bikeId = motorcycleDao.insert(M8SeedCatalog.initialVixion(nowEpochMillis))
            odometerDao.insert(
                OdometerEntryEntity(
                    motorcycleId = bikeId,
                    readingKm = 100_000,
                    recordedAtEpochMillis = nowEpochMillis
                )
            )
            maintenanceDao.insertRules(M8SeedCatalog.manufacturerRules(bikeId))
        }
    }

    suspend fun resetVixionProfile(motorcycleId: Long, nowEpochMillis: Long = System.currentTimeMillis()) {
        transactionRunner.runInTransaction {
            val existing = motorcycleDao.getById(motorcycleId)
                ?: error("Motorcycle not found")
            require(existing.brand.equals("Yamaha", ignoreCase = true) &&
                existing.model.equals(M8SeedCatalog.VIXION_MODEL, ignoreCase = true)
            ) { "Reset is only available for the seeded Yamaha Vixion 3C1 profile" }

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
