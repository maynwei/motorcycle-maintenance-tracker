package com.motorcycletracker.di

import android.content.Context
import com.motorcycletracker.data.backup.BackupRepository
import com.motorcycletracker.data.backup.LocalBackupRepository
import com.motorcycletracker.data.local.AppDatabase
import com.motorcycletracker.data.preferences.ReminderPreferences
import com.motorcycletracker.data.preferences.ReminderSettingsSource
import com.motorcycletracker.data.repository.GarageRepository
import com.motorcycletracker.data.repository.LocalGarageRepository
import com.motorcycletracker.data.repository.LocalMaintenanceRepository
import com.motorcycletracker.data.repository.MaintenanceRepository
import com.motorcycletracker.data.repository.RoomTransactionRunner
import com.motorcycletracker.notifications.AndroidNotificationPoster
import com.motorcycletracker.notifications.NotificationPoster
import com.motorcycletracker.notifications.ReminderCheckRunner
import com.motorcycletracker.notifications.ReminderScheduler

/**
 * Manual dependency container for the single-user local-first MVP.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase by lazy {
        AppDatabase.create(appContext)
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

    val reminderPreferences: ReminderSettingsSource by lazy {
        ReminderPreferences(appContext)
    }

    val notificationPoster: NotificationPoster by lazy {
        AndroidNotificationPoster(appContext)
    }

    val reminderCheckRunner: ReminderCheckRunner by lazy {
        ReminderCheckRunner(
            motorcycleDao = database.motorcycleDao(),
            maintenanceDao = database.maintenanceDao(),
            odometerDao = database.odometerDao(),
            settingsSource = reminderPreferences,
            notificationPoster = notificationPoster
        )
    }

    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(appContext)
    }

    val backupRepository: BackupRepository by lazy {
        LocalBackupRepository(
            motorcycleDao = database.motorcycleDao(),
            odometerDao = database.odometerDao(),
            maintenanceDao = database.maintenanceDao(),
            transactionRunner = transactionRunner,
            reminderSettingsSource = reminderPreferences,
            onReminderSettingsRestored = { restoredSettings ->
                reminderScheduler.syncPeriodicSchedule(restoredSettings)
            }
        )
    }
}
