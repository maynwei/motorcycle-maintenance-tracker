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
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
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
    fun seedInitialProfile() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                app.resetForAndroidTest()
                app.container.initializeM8Data()
            }

            @Test
            fun instrumentationApplication_usesAnIsolatedInMemoryDatabase() {
                val app = composeTestRule.activity.applicationContext as AndroidTestApplication

                assertSame(app.testDatabase.database, app.container.database)
                assertTrue(app.testDatabase.isInMemory())
                assertNull(app.container.database.openHelper.databaseName)
            }
        }
    }

    @Test
    fun appShell_displaysTitleAndEmptyGarage() {
        val context = composeTestRule.activity
        val app = context.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                assertTrue(app.container.database.motorcycleDao().getAll().isEmpty())
                assertTrue(app.container.database.maintenanceDao().getAllRules().isEmpty())
                assertTrue(app.container.database.maintenanceDao().getAllRecords().isEmpty())
            }
        }
        composeTestRule
            .onNodeWithText(context.getString(R.string.app_name))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(R.string.empty_garage_description)
        ).assertIsDisplayed()
    }
}
