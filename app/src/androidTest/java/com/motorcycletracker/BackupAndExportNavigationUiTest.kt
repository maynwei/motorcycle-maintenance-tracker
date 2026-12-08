package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class BackupAndExportNavigationUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun clearDatabase() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MotorcycleTrackerApp
        app.container.database.clearAllTables()
    }

    @Test
    fun openBackupExportFromMore_displaysAllBackupAndExportActions() {
        val context = composeTestRule.activity

        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_backup_export").performClick()

        composeTestRule
            .onNodeWithText(context.getString(R.string.title_backup_export))
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("btn_export_json")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("btn_choose_restore_json")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("btn_export_csv")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
