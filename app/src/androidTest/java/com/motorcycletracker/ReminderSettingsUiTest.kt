package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.repository.NewMotorcycleInput
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ReminderSettingsUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MotorcycleTrackerApp
        app.container.database.clearAllTables()
        app.container.reminderPreferences.setMaintenanceRemindersEnabled(true)
        app.container.reminderPreferences.setOdometerRemindersEnabled(true)
        app.container.reminderPreferences.setOdometerReminderIntervalDays(14)

        runBlocking {
            val bikeId = app.container.garageRepository.addMotorcycle(
                input = NewMotorcycleInput(
                    name = "Vixion 3C1",
                    brand = "Yamaha",
                    model = "3C1 V-IXION 150",
                    year = 2010,
                    initialOdometerKm = 43_000
                )
            )
            app.container.maintenanceRepository.addRule(
                MaintenanceRuleEntity(
                    motorcycleId = bikeId,
                    componentName = "Engine Oil",
                    activityType = ActivityType.REPLACEMENT,
                    intervalType = IntervalType.DISTANCE,
                    intervalKm = 2_000,
                    source = ScheduleSource.GENERIC,
                    baselineOdometerKm = 40_000
                )
            )
        }
    }

    @Test
    fun openRemindersFromMore_displaysDisclaimerAndRunsCheckNow() {
        val context = composeTestRule.activity

        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_reminders").performClick()

        composeTestRule
            .onNodeWithText(context.getString(R.string.workmanager_delay_disclaimer))
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("chip_odo_interval_7")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithTag("btn_check_reminders_now")
            .performScrollTo()
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("card_reminder_check_result").fetchSemanticsNodes().isNotEmpty()
        }

        val expectedSummary = context.getString(R.string.reminder_check_result_summary, 1, 0, 0)
        composeTestRule.onNodeWithText(expectedSummary).assertIsDisplayed()
    }
}
