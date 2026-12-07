package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Instrumentation test verifying MainActivity launches and displays the Dashboard empty state.
 */
class AppLaunchTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun clearDatabase() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MotorcycleTrackerApp
        app.container.database.clearAllTables()
    }

    @Test
    fun appShell_displaysTitleAndEmptyGarageState() {
        val context = composeTestRule.activity
        composeTestRule
            .onNodeWithText(context.getString(R.string.app_name))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.empty_garage_title))
            .assertIsDisplayed()
    }
}
