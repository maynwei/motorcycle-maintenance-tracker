package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Instrumentation test verifying MainActivity launches with its pre-seeded Vixion profile.
 */
class AppLaunchTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun seedInitialProfile() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.clearAllTables()
                app.container.initializeM8Data()
            }
        }
    }

    @Test
    fun appShell_displaysTitleAndSeededGarage() {
        val context = composeTestRule.activity
        composeTestRule
            .onNodeWithText(context.getString(R.string.app_name))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Vixion Merah (3C1)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Vixion Merah (3C1)").performClick()
        composeTestRule.onNodeWithTag("detail_current_odometer")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithTag("detail_current_odometer")
            .assertTextEquals(context.getString(R.string.label_odometer_km, 100_000))
    }
}
