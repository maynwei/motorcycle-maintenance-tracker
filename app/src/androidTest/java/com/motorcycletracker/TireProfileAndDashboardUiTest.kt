package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class TireProfileAndDashboardUiTest {
    private var seededBikeId: Long = 0L

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun seedInitialProfile() {
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.clearAllTables()
                app.container.initializeM8Data()
                seededBikeId = app.container.database.motorcycleDao().getAll().single().id
            }
        }
    }

    @Test
    fun profileEditsDotCodeForOneTirePosition() {
        val context = composeTestRule.activity
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()

        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("btn_update_tire_dot_front_$seededBikeId"))
        composeTestRule.onNodeWithTag("btn_update_tire_dot_front_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("input_tire_dot_profile_front")
            .performTextReplacement("35/25")
        composeTestRule.onNodeWithTag("btn_save_tire_dot_front").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app().container.database.motorcycleTireDao()
                        .getForMotorcycle(seededBikeId)
                        .any { it.position.name == "FRONT" && it.dotWeek == 35 && it.dotYear == 2025 }
                }
            }
        }
        composeTestRule.onNodeWithText(context.getString(R.string.label_front_tire_dot, "35/25"))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun dashboardShowsSeparateTireStatusCardsAndModelPressureRanges() {
        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("dashboard_tires_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_tire_pressure_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_tires_more").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_tire_pressure_more").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("tire_pressure_spec_vixion_0_90")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("tire_pressure_spec_vixion_90_110")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(
            composeTestRule.activity.getString(R.string.dashboard_tire_distance_source)
        ).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(
            composeTestRule.activity.getString(R.string.dashboard_tire_age_source)
        ).performScrollTo().assertIsDisplayed()
    }

    private fun app(): MotorcycleTrackerApp =
        composeTestRule.activity.applicationContext as MotorcycleTrackerApp
}
