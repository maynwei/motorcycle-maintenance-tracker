package com.motorcycletracker.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.motorcycletracker.data.preferences.ReminderSettings
import java.util.concurrent.TimeUnit

/**
 * Schedules or cancels periodic WorkManager reminder checks.
 * Note: Android OS battery optimization (Doze/App Standby) may delay periodic work execution.
 */
class ReminderScheduler(private val context: Context) {

    fun syncPeriodicSchedule(settings: ReminderSettings) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!settings.maintenanceRemindersEnabled && !settings.odometerRemindersEnabled) {
            workManager.cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
            return
        }

        val periodicRequest = PeriodicWorkRequestBuilder<MaintenanceReminderWorker>(
            repeatInterval = 1,
            repeatIntervalTimeUnit = TimeUnit.DAYS
        ).build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRequest
        )
    }

    fun triggerImmediateWorkManagerCheck() {
        val request = OneTimeWorkRequestBuilder<MaintenanceReminderWorker>().build()
        WorkManager.getInstance(context.applicationContext).enqueue(request)
    }

    companion object {
        const val UNIQUE_PERIODIC_WORK_NAME = "motorcycle_maintenance_periodic_reminders"
    }
}
