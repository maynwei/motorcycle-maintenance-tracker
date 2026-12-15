package com.motorcycletracker

import android.content.Context
import androidx.room.Room
import com.motorcycletracker.data.local.AppDatabase
import kotlinx.coroutines.runBlocking

class AndroidTestDatabase(context: Context) {
    val database: AppDatabase = Room.inMemoryDatabaseBuilder(
        context.applicationContext,
        AppDatabase::class.java
    )
        .allowMainThreadQueries()
        .build()

    fun reset() {
        runBlocking {
            database.clearAllTables()
        }
    }

    fun isInMemory(): Boolean = database.openHelper.databaseName == null

    fun close() {
        database.close()
    }

    companion object {
        const val REMINDER_PREFERENCES_NAME = "android_test_reminder_preferences"
        const val NOTIFICATION_STATUS_PREFERENCES_NAME =
            "android_test_notification_status_preferences"
    }
}

internal fun MotorcycleTrackerApp.resetForAndroidTest() {
    val testApplication = this as? AndroidTestApplication
        ?: error("Instrumentation tests must use AndroidTestApplication")
    testApplication.resetTestState()
}
