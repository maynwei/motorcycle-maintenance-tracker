package com.motorcycletracker.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.motorcycletracker.MotorcycleTrackerApp

/**
 * Periodic WorkManager worker evaluating distance/time maintenance schedules and
 * odometer update reminders. Android may defer execution for battery optimization.
 */
class MaintenanceReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MotorcycleTrackerApp ?: return Result.failure()
        app.container.reminderCheckRunner.runCheck()
        return Result.success()
    }
}
