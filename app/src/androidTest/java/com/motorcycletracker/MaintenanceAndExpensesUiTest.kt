package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.motorcycletracker.data.seed.OilProductCatalog
import com.motorcycletracker.data.seed.M8SeedCatalog
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.domain.template.MotorcycleTemplatePreset
import com.motorcycletracker.ui.garage.DetailTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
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
        val engineOilCardHeight = composeTestRule
            .onNodeWithTag("main_component_card_engine_oil")
            .fetchSemanticsNode()
            .boundsInRoot.height
        val engineOilCardWidth = composeTestRule
            .onNodeWithTag("main_component_card_engine_oil")
            .fetchSemanticsNode()
            .boundsInRoot.width
        val oilFilterCardHeight = composeTestRule
            .onNodeWithTag("main_component_card_oil_filter")
            .fetchSemanticsNode()
            .boundsInRoot.height

        composeTestRule.onNodeWithTag("main_component_more_engine_oil").performClick()
        composeTestRule.onNodeWithTag("main_component_details_engine_oil").assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.action_collapse)).assertIsDisplayed()
        val engineOilCardHeightAfterExpand = composeTestRule
            .onNodeWithTag("main_component_card_engine_oil")
            .fetchSemanticsNode()
            .boundsInRoot.height
        val oilFilterCardHeightAfterExpand = composeTestRule
            .onNodeWithTag("main_component_card_oil_filter")
            .fetchSemanticsNode()
            .boundsInRoot.height
        val oilDetailsWidth = composeTestRule
            .onNodeWithTag("main_component_details_engine_oil")
            .fetchSemanticsNode()
            .boundsInRoot.width
        assertEquals(engineOilCardHeight, engineOilCardHeightAfterExpand, 0.5f)
        assertEquals(oilFilterCardHeight, oilFilterCardHeightAfterExpand, 0.5f)
        assertTrue(oilDetailsWidth > engineOilCardWidth * 1.8f)
        composeTestRule.onNodeWithText(
            context.getString(R.string.dashboard_oil_personal_target, 2_000)
        ).assertIsDisplayed()

        composeTestRule.onNodeWithTag(
            "main_component_more_oil_filter",
            useUnmergedTree = true
        ).performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.action_collapse)).assertIsDisplayed()
        composeTestRule
            .onNodeWithTag("main_component_details_oil_filter")
            .performScrollTo()
            .assertIsDisplayed()
        assertTrue(
            composeTestRule
                .onAllNodesWithTag("main_component_details_engine_oil")
                .fetchSemanticsNodes()
                .isEmpty()
        )
        composeTestRule.onNodeWithTag("motorcycle_detail_list")
            .performScrollToNode(hasTestTag("main_component_card_oil_filter"))
        composeTestRule.onNodeWithTag(
            "main_component_more_oil_filter",
            useUnmergedTree = true
        ).performClick()
        assertTrue(
            composeTestRule.onAllNodesWithTag("main_component_details_oil_filter")
                .fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag("motorcycle_detail_list")
            .performScrollToNode(hasTestTag("btn_open_components"))
        composeTestRule.onNodeWithTag("btn_open_components").performClick()
        composeTestRule.onNodeWithTag("text_components_title").assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.action_back_to_dashboard))
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_back_to_bike_dashboard").performClick()

        // 1. Log Inspection (Replace Required) with Rp 25.000
        openMotorcycleActions()
        composeTestRule.onNodeWithTag("detail_action_2").performClick()
        composeTestRule.onNodeWithTag("input_maint_component").assertIsDisplayed()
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
        composeTestRule.onNodeWithTag("text_maint_component_read_only").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithTag("input_maint_component").fetchSemanticsNodes().isEmpty()
        )

        // 2. Log Replacement separately at 40,500 km with Rp 75.000
        val selectedOil = OilProductCatalog.products.first()
        val selectedOilName = "${selectedOil.brand} ${selectedOil.productName}"
        composeTestRule.onNodeWithTag("btn_select_oil_product").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_select_oil_product").performClick()
        composeTestRule.onNodeWithText(selectedOilName, substring = true).performClick()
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

        // Verify Schedules tab now shows Engine Oil next due 42,500 km (Good)
        selectDetailSection(DetailTab.SCHEDULES)
        composeTestRule.onNodeWithTag("main_component_more_engine_oil").performClick()
        val nextDueLabel = context.getString(R.string.rule_next_due_km, 42_500)
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText(nextDueLabel).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("motorcycle_detail_list")
            .performScrollToNode(hasText(nextDueLabel))
        composeTestRule.onNodeWithText(nextDueLabel).assertIsDisplayed()
        composeTestRule
            .onNodeWithContentDescription(selectedOilName)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(
                context.getString(
                    R.string.label_oil_spec,
                    selectedOil.sae,
                    selectedOil.api,
                    selectedOil.jaso
                )
            )
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithTag("main_component_more_oil_filter")
            .performScrollTo()
            .performClick()
        assertTrue(
            composeTestRule.onAllNodesWithText(nextDueLabel).fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun expensesOpensDirectlyWhenGarageHasOneMotorcycle() {
        val context = composeTestRule.activity
        composeTestRule.onNodeWithTag("fab_add_motorcycle").performClick()
        composeTestRule.onNodeWithTag("input_bike_name").performTextInput("Single Bike")
        composeTestRule.onNodeWithTag("input_bike_brand").performTextInput("Yamaha")
        composeTestRule.onNodeWithTag("input_bike_model").performTextInput("Vixion")
        composeTestRule.onNodeWithTag("input_bike_year").performTextInput("2011")
        composeTestRule.onNodeWithTag("input_initial_odometer").performTextInput("40000")
        composeTestRule.onNodeWithText(context.getString(R.string.preset_vixion_generic))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("btn_save_motorcycle")
            .performScrollTo()
            .performClick()

        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app.container.database.motorcycleDao().getAll().size == 1
                }
            }
        }
        val motorcycleId = runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.motorcycleDao().getAll().single().id
            }
        }
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_expenses").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("text_total_expenses_idr")
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            composeTestRule.onAllNodesWithTag("expenses_motorcycle_$motorcycleId")
                .fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithText("Single Bike", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun componentCardsWithLongNamesHaveEqualRowHeights() {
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
        composeTestRule.onNodeWithTag("btn_save_motorcycle").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("motorcycle_detail_list")
            .performScrollToNode(hasTestTag("btn_open_components"))

        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp
        val ruleIds = runBlocking {
            val bikeId = app.container.database.motorcycleDao().getAll().single().id
            val dao = app.container.database.maintenanceDao()
            dao.deleteRulesForMotorcycle(bikeId)
            listOf(
                "Steering & Swingarm Bearings",
                "Throttle Body & Injector"
            ).map { componentName ->
                dao.insertRule(
                    MaintenanceRuleEntity(
                        motorcycleId = bikeId,
                        componentName = componentName,
                        activityType = ActivityType.INSPECTION,
                        intervalType = IntervalType.DISTANCE,
                        intervalKm = 1_000,
                        source = ScheduleSource.GENERIC,
                        baselineOdometerKm = 40_000,
                        baselineDateEpochMillis = 1L
                    )
                )
            }
        }

        composeTestRule.onNodeWithTag("motorcycle_detail_list")
            .performScrollToNode(hasTestTag("btn_open_components"))
        composeTestRule.onNodeWithTag("btn_open_components").performClick()
        val cardTags = ruleIds.map { "component_$it" }
        cardTags.forEach { tag ->
            composeTestRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
        }
        composeTestRule
            .onNodeWithText("Steering & Swingarm Bearings")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Throttle Body & Injector").assertIsDisplayed()
        val firstHeight = composeTestRule.onNodeWithTag(cardTags[0]).fetchSemanticsNode().boundsInRoot.height
        val secondHeight = composeTestRule.onNodeWithTag(cardTags[1]).fetchSemanticsNode().boundsInRoot.height
        assertEquals(firstHeight, secondHeight, 0.5f)
        val moreLabel = context.getString(R.string.title_more)
        val collapseLabel = context.getString(R.string.action_collapse)
        composeTestRule.onNodeWithTag(cardTags[0]).performClick()
        assertEquals(1, composeTestRule.onAllNodesWithText(collapseLabel).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag(cardTags[0]).performClick()
        assertEquals(2, composeTestRule.onAllNodesWithText(moreLabel).fetchSemanticsNodes().size)
    }

    @Test
    fun finalDriveOilDialogOnlyOffersCompatibleFinalDriveProduct() {
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp
        val genioId = runBlocking {
            val database = app.container.database
            database.motorcycleModelDao().insertModels(MotorcycleModelCatalog.models)
            database.motorcycleModelDao().insertTemplates(MotorcycleModelCatalog.templates)
            database.motorcycleModelDao().insertOilCompatibility(MotorcycleModelCatalog.oilCompatibility)
            app.container.garageRepository.addMotorcycleWithPreset(
                input = M8SeedCatalog.initialGenioInput().copy(
                    name = "Genio Final Drive UI Test"
                ),
                preset = MotorcycleTemplatePreset.CUSTOM_EMPTY,
                recordedAtEpochMillis = System.currentTimeMillis()
            )
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("bike_card_$genioId")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("bike_card_$genioId").performClick()
        composeTestRule.onNodeWithTag("btn_primary_replace_final_drive_oil").performClick()
        composeTestRule.onNodeWithTag("btn_select_oil_product")
            .assertIsDisplayed()
            .assertTextContains("Castrol Scooter Gear Oil")
            .performClick()

        composeTestRule.onNodeWithTag("maintenance_oil_option_castrol_scooter_gear_oil")
            .assertIsDisplayed()
        assertTrue(
            composeTestRule
                .onAllNodesWithTag("maintenance_oil_option_castrol_power1_matic_10w30")
                .fetchSemanticsNodes().isEmpty()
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
