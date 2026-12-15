package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Instrumentation test verifying a fresh installation opens with an empty garage.
 */
class AppLaunchTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetIsolatedDatabase() {
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as AndroidTestApplication
        app.resetTestState()
    }

    @Test
    fun freshInstallHasNoPersonalRecordsAndShowsModelCatalog() {
        val context = composeTestRule.activity
        val app = context.applicationContext as AndroidTestApplication
        val database = app.container.database

        assertTrue(app.testDatabase.isInMemory())
        runBlocking {
            assertTrue(database.motorcycleDao().getAll().isEmpty())
            assertTrue(database.maintenanceDao().getAllRules().isEmpty())
            assertTrue(database.maintenanceDao().getAllRecords().isEmpty())
            assertTrue(database.motorcycleTireDao().getAll().isEmpty())
            assertTrue(database.personalPreferencesDao().getAllMotorcyclePreferences().isEmpty())
            assertTrue(database.personalPreferencesDao().getAllRulePreferences().isEmpty())
            assertTrue(database.licenseDao().getAll().isEmpty())
            assertTrue(database.motorcycleModelDao().getAll().size >= 2)
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.app_name))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(R.string.empty_garage_description)
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("empty_garage_add_motorcycle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("empty_garage_restore_backup").assertIsDisplayed()
    }

    @Test
    fun emptyGarageOffersCatalogCreationAndJsonRestore() {
        val context = composeTestRule.activity

        composeTestRule.onNodeWithTag("empty_garage_add_motorcycle").performClick()
        composeTestRule.onNodeWithTag("model_selector").performClick()
        composeTestRule.onNodeWithTag("model_option_custom").assertIsDisplayed()
        composeTestRule.onNodeWithTag("model_option_yamaha_vixion_3c1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("model_option_honda_genio_110").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("empty_garage_restore_backup").performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.title_backup_export))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.action_choose_backup_json))
            .assertIsDisplayed()
    }
}
