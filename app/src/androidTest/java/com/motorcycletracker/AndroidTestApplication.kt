package com.motorcycletracker

import com.motorcycletracker.di.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

class AndroidTestApplication : MotorcycleTrackerApp() {
    val testDatabase by lazy { AndroidTestDatabase(this) }

    override val scheduleReminderWorkOnStartup: Boolean = false

    override fun createContainer(): AppContainer = AppContainer(
        context = this,
        databaseFactory = { testDatabase.database },
        reminderPreferencesName = AndroidTestDatabase.REMINDER_PREFERENCES_NAME,
        notificationStatusPreferencesName =
            AndroidTestDatabase.NOTIFICATION_STATUS_PREFERENCES_NAME,
        scheduleRemindersOnRestore = false,
        onLanguageRestored = {}
    )

    fun resetTestState() {
        testDatabase.reset()
        container.reminderPreferences.setMaintenanceRemindersPreference(null)
        container.reminderPreferences.setOdometerRemindersPreference(null)
        container.reminderPreferences.setOdometerReminderIntervalPreference(null)
        container.reminderPreferences.setDueSoonKmThreshold(null)
        container.reminderPreferences.setDueSoonDaysThreshold(null)
        container.reminderPreferences.setLanguage(null)
        getSharedPreferences(
            AndroidTestDatabase.NOTIFICATION_STATUS_PREFERENCES_NAME,
            MODE_PRIVATE
        ).edit().clear().commit()
        runBlocking {
            withContext(Dispatchers.IO) {
                container.initializeM8Data()
            }
        }
    }
}
