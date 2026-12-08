package com.motorcycletracker

import android.app.Application
import com.motorcycletracker.di.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/**
 * Application entry point holding the single manual dependency container for the MVP.
 */
class MotorcycleTrackerApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        runBlocking {
            withContext(Dispatchers.IO) {
                container.initializeM8Data()
            }
        }
        container.reminderScheduler.syncPeriodicSchedule(container.reminderPreferences.currentSettings())
    }
}
