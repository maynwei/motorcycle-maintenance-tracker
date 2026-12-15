package com.motorcycletracker

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager
import com.motorcycletracker.di.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/**
 * Application entry point holding the single manual dependency container for the MVP.
 */
open class MotorcycleTrackerApp : Application() {
    protected open fun createContainer(): AppContainer = AppContainer(this)

    protected open val scheduleReminderWorkOnStartup: Boolean = true

    val container: AppContainer by lazy { createContainer() }

    override fun onCreate() {
        super.onCreate()
        runBlocking {
            withContext(Dispatchers.IO) {
                container.initializeM8Data()
            }
        }
        if (scheduleReminderWorkOnStartup) {
            WorkManager.initialize(this, Configuration.Builder().build())
            container.reminderScheduler.syncPeriodicSchedule(
                container.reminderPreferences.currentSettings()
            )
        }
    }
}
