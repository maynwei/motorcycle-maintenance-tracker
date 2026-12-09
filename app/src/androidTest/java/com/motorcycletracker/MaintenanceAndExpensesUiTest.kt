package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.motorcycletracker.data.seed.OilProductCatalog
import com.motorcycletracker.ui.garage.DetailTab
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * End-to-end Compose UI test verifying Milestone 5 flows on device:
 * logging Replace Required inspection (without resetting replacement), logging separate
 * replacement with IDR expense, adding standalone IDR expense, and verifying schedule reset.
 */
class MaintenanceAndExpensesUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun clearDatabase() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MotorcycleTrackerApp
        app.container.database.clearAllTables()
        runBlocking {
            app.container.database.oilProductDao().insertAll(OilProductCatalog.products)
        }
    }

    @Test
    fun inspectionReplaceRequired_doesNotResetSchedule_thenSeparateReplacementAndExpensesWork() {
        val context = composeTestRule.activity

        composeTestRule.onNodeWithTag("fab_add_motorcycle").performClick()
        composeTestRule.onNodeWithTag("input_bike_name").performTextInput("Vixion Harian")
        composeTestRule.onNodeWithTag("input_bike_brand").performTextInput("Yamaha")
        composeTestRule.onNodeWithTag("input_bike_model").performTextInput("Vixion")
        composeTestRule.onNodeWithTag("input_bike_year").performTextInput("2011")
        composeTestRule.onNodeWithTag("input_initial_odometer").performTextInput("40000")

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
        composeTestRule.onNodeWithTag("btn_primary_replace_engine_oil").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_primary_replace_oil_filter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_open_components").performClick()
        composeTestRule.onNodeWithTag("text_components_title").assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.action_back_to_dashboard))
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_back_to_bike_dashboard").performClick()

        // 1. Log Inspection (Replace Required) with Rp 25.000
        openMotorcycleActions()
        composeTestRule.onNodeWithTag("detail_action_2").performClick()
        composeTestRule.onNodeWithTag("input_maint_component").performTextReplacement("Engine Oil")
        composeTestRule.onNodeWithTag("chip_outcome_REPLACE_REQUIRED").performClick()
        composeTestRule.onNodeWithTag("input_maint_expense").performTextInput("25000")
        composeTestRule.onNodeWithTag("btn_confirm_maintenance").performClick()

        // Switch to History tab -> verify Replace Required appears and tap separate replacement CTA
        selectDetailSection(DetailTab.HISTORY)
        val replaceRequiredLabel = context.getString(R.string.outcome_replace_required)
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText(replaceRequiredLabel).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(replaceRequiredLabel).assertIsDisplayed()

        val logSeparateLabel = context.getString(R.string.action_log_replacement_separately)
        composeTestRule.onNodeWithText(logSeparateLabel).performClick()

        // 2. Log Replacement separately at 40,500 km with Rp 75.000
        val selectedOil = OilProductCatalog.products.first()
        val selectedOilName = "${selectedOil.brand} ${selectedOil.productName}"
        composeTestRule.onNodeWithTag("btn_select_oil_product").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_select_oil_product").performClick()
        composeTestRule.onNodeWithText(selectedOilName).performClick()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.label_oil_product_spec,
                selectedOil.sae,
                selectedOil.jaso
            )
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_maint_odometer").performTextReplacement("40500")
        composeTestRule.onNodeWithTag("input_maint_expense").performTextInput("75000")
        composeTestRule.onNodeWithTag("btn_confirm_maintenance").performClick()

        selectDetailSection(DetailTab.HISTORY)
        composeTestRule.onNodeWithText(
            context.getString(R.string.history_oil_product, selectedOilName)
        ).assertIsDisplayed()
        selectDetailSection(DetailTab.SCHEDULES)

        // 3. Add standalone IDR expense Rp 35.000
        openMotorcycleActions()
        composeTestRule.onNodeWithTag("detail_action_3").performClick()
        composeTestRule.onNodeWithTag("input_expense_title").performTextInput("Chain Lube")
        composeTestRule.onNodeWithTag("input_expense_amount").performTextInput("35000")
        composeTestRule.onNodeWithTag("btn_confirm_expense").performClick()

        // Verify Expenses tab shows total Rp 135.000
        selectDetailSection(DetailTab.EXPENSES)
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText("Rp 135.000").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("text_total_expenses_idr").assertIsDisplayed()
        composeTestRule.onNodeWithText("Chain Lube").assertIsDisplayed()

        // Verify Schedules tab now shows Engine Oil next due 42,500 km (OK)
        selectDetailSection(DetailTab.SCHEDULES)
        composeTestRule.onNodeWithTag("main_component_more_engine_oil").performClick()
        val nextDueLabel = context.getString(R.string.rule_next_due_km, 42_500)
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText(nextDueLabel).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(nextDueLabel).performScrollTo().assertIsDisplayed()
        composeTestRule
            .onNodeWithTag("main_component_more_oil_filter")
            .performScrollTo()
            .performClick()
        assertTrue(
            composeTestRule.onAllNodesWithText(nextDueLabel).fetchSemanticsNodes().isEmpty()
        )
    }

    private fun selectDetailSection(tab: DetailTab) {
        when (tab) {
            DetailTab.SCHEDULES -> {
                composeTestRule.onNodeWithTag("btn_back_to_bike_dashboard").performClick()
            }
            DetailTab.COMPONENTS -> {
                composeTestRule.onNodeWithTag("btn_open_components").performClick()
            }
            else -> {
                composeTestRule.onNodeWithTag("btn_motorcycle_more").performClick()
                composeTestRule.onNodeWithTag("detail_nav_${tab.name}").performClick()
            }
        }
    }

    private fun openMotorcycleActions() {
        composeTestRule.onNodeWithTag("btn_motorcycle_more").performClick()
    }
}
