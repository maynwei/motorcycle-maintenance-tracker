package com.motorcycletracker

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.motorcycletracker.domain.notification.MaintenanceDueAlert
import com.motorcycletracker.domain.notification.ReminderEvaluationReport
import com.motorcycletracker.domain.schedule.DueTrigger
import com.motorcycletracker.domain.schedule.ScheduleStatus
import com.motorcycletracker.notifications.AndroidNotificationPoster
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationPosterIsolationTest {
    @Test
    fun missingNotificationPermission_doesNotPersistMaintenanceAlertStatus() {
        val context = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext
        val preferencesName = "notification_poster_permission_test"
        context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        val poster = AndroidNotificationPoster(
            context = context,
            statusPreferencesName = preferencesName,
            notificationPermissionCheck = { false }
        )

        val posted = poster.postReport(
            ReminderEvaluationReport(
                maintenanceAlerts = listOf(
                    MaintenanceDueAlert(
                        motorcycleId = 1L,
                        motorcycleName = "Test Motorcycle",
                        ruleId = 1L,
                        componentName = "Engine Oil",
                        status = ScheduleStatus.OVERDUE,
                        dueTrigger = DueTrigger.DISTANCE,
                        remainingKm = -1,
                        remainingDays = null
                    )
                ),
                odometerAlerts = emptyList()
            )
        )

        assertEquals(0, posted)
        assertTrue(
            context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
                .all
                .isEmpty()
        )
    }
}
