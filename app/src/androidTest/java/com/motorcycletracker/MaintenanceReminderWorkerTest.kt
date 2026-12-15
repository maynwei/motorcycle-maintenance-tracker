package com.motorcycletracker

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.preferences.ReminderSettings
import com.motorcycletracker.data.repository.NewMotorcycleInput
import com.motorcycletracker.notifications.MaintenanceReminderWorker
import com.motorcycletracker.notifications.ReminderScheduler
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MaintenanceReminderWorkerTest {

    private lateinit var app: MotorcycleTrackerApp

    @Before
    fun setUp() {
        app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MotorcycleTrackerApp
        app.resetForAndroidTest()
        val config = Configuration.Builder().build()
        WorkManagerTestInitHelper.initializeTestWorkManager(app, config)
    }

    @After
    fun tearDown() {
        app.resetForAndroidTest()
    }

    @Test
    fun worker_runsReminderEvaluationAgainstDatabaseAndSucceeds() = runTest {
        val bikeId = app.container.garageRepository.addMotorcycle(
            input = NewMotorcycleInput(
                name = "Synthetic Vixion",
                brand = "Yamaha",
                model = "3C1 V-IXION 150",
                year = 2021,
                initialOdometerKm = 12_300
            ),
            recordedAtEpochMillis = 1_000L
        )
        app.container.maintenanceRepository.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Engine Oil",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 2_000,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 10_000
            )
        )

        val worker = TestListenableWorkerBuilder<MaintenanceReminderWorker>(app).build()
        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.success(), result)
    }

    @Test
    fun scheduler_enqueuesAndCancelsUniquePeriodicReminderWork() {
        val scheduler = ReminderScheduler(app)
        val workManager = WorkManager.getInstance(app)

        scheduler.syncPeriodicSchedule(
            ReminderSettings(
                maintenanceRemindersEnabled = true,
                odometerRemindersEnabled = true
            )
        )

        val activeInfos = workManager
            .getWorkInfosForUniqueWork(ReminderScheduler.UNIQUE_PERIODIC_WORK_NAME)
            .get()
        assertEquals(1, activeInfos.size)
        val activeState = activeInfos.first().state
        assertTrue(activeState == WorkInfo.State.ENQUEUED || activeState == WorkInfo.State.RUNNING)

        scheduler.syncPeriodicSchedule(
            ReminderSettings(
                maintenanceRemindersEnabled = false,
                odometerRemindersEnabled = false
            )
        )

        val cancelledInfos = workManager
            .getWorkInfosForUniqueWork(ReminderScheduler.UNIQUE_PERIODIC_WORK_NAME)
            .get()
        assertTrue(cancelledInfos.isEmpty() || cancelledInfos.first().state == WorkInfo.State.CANCELLED)
    }
}
