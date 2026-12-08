package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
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

class M8PersonalizationUiTest {
    private var seededBikeId: Long = 0L

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun seedInitialProfile() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.clearAllTables()
                app.container.initializeM8Data()
                seededBikeId = app.container.database.motorcycleDao().getAll().single().id
            }
        }
    }

    @Test
    fun profileShowsRegistrationTiresAndOilCatalog_andConfirmsReset() {
        val context = composeTestRule.activity
        composeTestRule
            .onNodeWithTag("bike_card_$seededBikeId")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.garage_engine_oil_status,
                context.getString(R.string.oil_status_unknown)
            )
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.garage_oil_filter_status,
                context.getString(R.string.status_unknown_baseline)
            )
        ).assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.garage_genio_title))
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()

        composeTestRule.onNodeWithText(
            context.getString(R.string.label_registration, "B 3515 TDL")
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.label_rear_tire,
                "Pirelli Diablo Rosso Sport",
                "130/70-17"
            )
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("oil_selector_$seededBikeId").performClick()
        composeTestRule.onNodeWithText("Yamalube Super Sport (MA)").performClick()
        composeTestRule.onNodeWithText("Super Sport").assertIsDisplayed()

        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasText("Castrol POWER1 Ultimate 4T"))
        composeTestRule.onNodeWithText("Castrol POWER1 Ultimate 4T").assertIsDisplayed()

        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("btn_reset_vixion_profile"))
        composeTestRule.onNodeWithTag("btn_reset_vixion_profile").performClick()
        composeTestRule.onNodeWithTag("btn_confirm_reset_vixion").performClick()
        composeTestRule.onNodeWithTag("msg_reset_vixion_success")
            .assertIsDisplayed()
    }

    @Test
    fun logHistoryTabLetsUserOpenMotorcycleHistory() {
        val context = composeTestRule.activity

        composeTestRule.onNodeWithTag("tab_log_history").performClick()
        composeTestRule.onNodeWithTag("title_log_history")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("history_bike_$seededBikeId")
            .performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.empty_history))
            .assertIsDisplayed()
    }
}
