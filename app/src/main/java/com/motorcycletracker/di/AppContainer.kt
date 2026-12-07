package com.motorcycletracker.di

import android.content.Context
import com.motorcycletracker.data.local.AppDatabase
import com.motorcycletracker.data.repository.GarageRepository
import com.motorcycletracker.data.repository.LocalGarageRepository
import com.motorcycletracker.data.repository.LocalMaintenanceRepository
import com.motorcycletracker.data.repository.MaintenanceRepository
import com.motorcycletracker.data.repository.RoomTransactionRunner

/**
 * Manual dependency container for the single-user local-first MVP.
 */
class AppContainer(context: Context) {
    val database: AppDatabase by lazy {
        AppDatabase.create(context)
    }

    private val transactionRunner: RoomTransactionRunner by lazy {
        RoomTransactionRunner(database)
    }

    val garageRepository: GarageRepository by lazy {
        LocalGarageRepository(
            motorcycleDao = database.motorcycleDao(),
            odometerDao = database.odometerDao(),
            transactionRunner = transactionRunner,
            maintenanceDao = database.maintenanceDao()
        )
    }

    val maintenanceRepository: MaintenanceRepository by lazy {
        LocalMaintenanceRepository(
            motorcycleDao = database.motorcycleDao(),
            maintenanceDao = database.maintenanceDao(),
            transactionRunner = transactionRunner,
            odometerDao = database.odometerDao()
        )
    }
}
