package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * End-to-end Compose UI test for Milestone 4 onboarding, unconfirmed variant labeling,
 * generic preset rules, normal odometer decrease rejection, and audited correction.
 */
class GarageFlowUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun clearDatabase() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MotorcycleTrackerApp
        app.resetForAndroidTest()
    }

    @Test
    fun addBikeWithVixionPreset_blocksDecreaseThenRecordsAuditedCorrection() {
        val context = composeTestRule.activity

        composeTestRule.onNodeWithTag("fab_add_motorcycle").performClick()

        composeTestRule.onNodeWithTag("input_bike_name").performTextInput("Synthetic Vixion")
        composeTestRule.onNodeWithTag("input_bike_brand").performTextInput("Yamaha")
        composeTestRule.onNodeWithTag("input_bike_model").performTextInput("Vixion")
        composeTestRule.onNodeWithTag("input_bike_year").performTextInput("2021")
        composeTestRule.onNodeWithTag("input_initial_odometer").performTextInput("12000")

        composeTestRule
            .onNodeWithText(context.getString(R.string.preset_vixion_generic))
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithTag("btn_save_motorcycle")
            .performScrollTo()
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText("Engine Oil").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule
            .onNodeWithText("Engine Oil")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("detail_bike_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_primary_replace_engine_oil").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_primary_replace_oil_filter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_motorcycle_more").performClick()
        composeTestRule.onNodeWithTag("detail_nav_VEHICLE_DETAILS").performClick()
        composeTestRule
            .onNodeWithText(context.getString(R.string.badge_variant_unconfirmed))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.badge_unknown_history))
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_back_to_bike_dashboard").performClick()

        // Attempt normal decreasing odometer reading (must be blocked).
        composeTestRule.onNodeWithTag("btn_update_odometer").performClick()
        composeTestRule.onNodeWithTag("input_dialog_odometer").performTextReplacement("11500")
        Espresso.closeSoftKeyboard()
        composeTestRule.onNodeWithTag("btn_confirm_odometer").performClick()

        composeTestRule
            .onNodeWithTag("btn_switch_to_correction")
            .assertIsDisplayed()
            .performClick()

        composeTestRule
            .onNodeWithTag("input_dialog_reason")
            .performTextInput("Salah baca digit awal")
        composeTestRule.onNodeWithTag("btn_confirm_odometer").performClick()

        val correctedLabel = context.getString(R.string.label_odometer_km, 11_500)
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText(correctedLabel).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule
            .onNodeWithTag("detail_current_odometer")
            .assertTextEquals(correctedLabel)

        // Navigate back to Dashboard and verify bike appears with updated odometer.
        composeTestRule
            .onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText("Synthetic Vixion").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Synthetic Vixion").assertIsDisplayed()
        composeTestRule.onNodeWithText("Synthetic Vixion").performClick()
        composeTestRule
            .onNodeWithTag("detail_current_odometer")
            .assertTextEquals(correctedLabel)
    }

    @Test
    fun maintenanceDialogLetsUserChooseThePerformedDate() {
        val context = composeTestRule.activity

        composeTestRule.onNodeWithTag("fab_add_motorcycle").performClick()
        composeTestRule.onNodeWithTag("input_bike_name").performTextInput("Synthetic Vixion")
        composeTestRule.onNodeWithTag("input_bike_brand").performTextInput("Yamaha")
        composeTestRule.onNodeWithTag("input_bike_model").performTextInput("Vixion")
        composeTestRule.onNodeWithTag("input_bike_year").performTextInput("2021")
        composeTestRule.onNodeWithTag("input_initial_odometer").performTextInput("12000")
        composeTestRule
            .onNodeWithText(context.getString(R.string.preset_vixion_generic))
            .performScrollTo()
            .performClick()
        Espresso.closeSoftKeyboard()
        composeTestRule.onNodeWithTag("btn_save_motorcycle").performScrollTo().performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText("Engine Oil").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("btn_primary_replace_engine_oil").performClick()
        composeTestRule.onNodeWithTag("btn_select_service_date").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("picker_service_date").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_confirm_service_date").performClick()
        composeTestRule.onNodeWithTag("btn_select_service_date").assertIsDisplayed()
    }
}
