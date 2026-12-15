package com.motorcycletracker

import androidx.compose.material3.DatePickerDefaults
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.RulePreferencesEntity
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.seed.MotorcycleModelIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.YearMonth
import java.time.temporal.ChronoUnit

class M8PersonalizationUiTest {
    private var seededBikeId: Long = 0L
    private var seededGenioId: Long = 0L

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun seedInitialProfile() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                app.resetForAndroidTest()
                app.container.initializeM8Data()
                seededBikeId = createTestVixion(app)
                seededGenioId = createTestMotorcycle(
                    app,
                    MotorcycleModelIds.HONDA_GENIO_110,
                    "Test Genio"
                )
                val motorcycle = app.container.database.motorcycleDao().getById(seededBikeId)!!
                app.container.database.motorcycleDao().update(
                    motorcycle.copy(registrationExpiryDate = "2032-05-12")
                )
            }
        }
    }

    @Test
    fun profileDoesNotOfferResetToOriginalVixion() {
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()

        composeTestRule.onAllNodesWithText("Reset to Original Vixion Profile")
            .assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Reset ke Profil Awal Vixion")
            .assertCountEquals(0)
    }

    @Test
    fun profileShowsModelTireSpecificationAndOilCatalog() {
        val context = composeTestRule.activity
        composeTestRule
            .onNodeWithTag("bike_card_$seededBikeId")
            .assertIsDisplayed()
        val engineOilStatus = context.getString(
            R.string.garage_engine_oil_status,
            context.getString(R.string.oil_status_unknown)
        )
        val filterStatus = context.getString(
            R.string.garage_component_status,
            context.getString(R.string.component_oil_filter_element),
            context.getString(R.string.status_unknown_baseline)
        )
        composeTestRule.onNode(
            hasTestTag("bike_card_$seededBikeId") and hasAnyDescendant(hasText(engineOilStatus)),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasTestTag("bike_card_$seededBikeId") and hasAnyDescendant(hasText(filterStatus)),
            useUnmergedTree = true
        ).assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithTag("garage_genio_placeholder")
                .fetchSemanticsNodes().isEmpty()
        )

        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()

        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("profile_tire_rear_size_$seededBikeId"))
        composeTestRule.onNodeWithTag(
            "profile_tire_rear_size_$seededBikeId"
        ).assertTextEquals(
            context.getString(
                R.string.label_rear_tire_size,
                "90/90-17 49P"
            )
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("oil_selector_$seededBikeId"))
        composeTestRule.onNodeWithTag("oil_selector_$seededBikeId").performClick()
        composeTestRule.onNodeWithText("Castrol POWER1 Ultimate 4T (10W-40, MA2)").performClick()
        composeTestRule.onNodeWithText("POWER1 Ultimate", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("btn_open_oil_catalog_$seededBikeId")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.section_oil_catalog))
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("oil_catalog_list")
            .performScrollToNode(hasText("Castrol POWER1 Ultimate 4T"))
        composeTestRule.onNodeWithText("Castrol POWER1 Ultimate 4T").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Castrol POWER1 Matic").assertCountEquals(0)
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()

    }

    @Test
    fun newModelProfileHasNoPersonalOilPreferenceOrMaintenanceBaseline() {
        val app = composeTestRule.activity.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                val preferences = app.container.database.personalPreferencesDao()
                    .getMotorcyclePreferences(seededBikeId)
                assertNull(preferences?.preferredOilProductId)
                assertNull(preferences?.preferredFinalDriveOilProductId)
                assertNull(preferences?.personalOilTargetKm)
                assertTrue(
                    app.container.database.maintenanceDao()
                        .getRulesForMotorcycle(seededBikeId)
                        .all {
                            it.baselineOdometerKm == null &&
                                it.baselineDateEpochMillis == null
                        }
                )
            }
        }
    }

    @Test
    fun clearingMotorcyclePreferencesKeepsMaintenanceScheduleAndHistory() {
        val app = composeTestRule.activity.applicationContext as MotorcycleTrackerApp
        val database = app.container.database
        runBlocking {
            withContext(Dispatchers.IO) {
                database.personalPreferencesDao().saveMotorcyclePreferences(
                    MotorcyclePreferencesEntity(
                        motorcycleId = seededBikeId,
                        preferredOilProductId = "synthetic-oil",
                        personalOilTargetKm = 2_300
                    )
                )
            }

            @Test
            fun clearingRulePreferencesKeepsBaselineAndMaintenanceHistory() {
                val app = composeTestRule.activity.applicationContext as MotorcycleTrackerApp
                val database = app.container.database
                val rule = runBlocking {
                    withContext(Dispatchers.IO) {
                        database.maintenanceDao().getRulesForMotorcycle(seededBikeId)
                            .single { it.componentName == "Oil Filter Element" }
                            .also {
                                database.personalPreferencesDao().saveRulePreferences(
                                    RulePreferencesEntity(
                                        ruleId = it.id,
                                        personalTargetKm = 2_500,
                                        personalLimitKm = 5_000
                                    )
                                )
                            }
                    }
                }
                val originalRecords = runBlocking {
                    withContext(Dispatchers.IO) {
                        database.maintenanceDao().getRecordsForMotorcycle(seededBikeId)
                    }
                }

                composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
                composeTestRule.onNodeWithTag("main_component_more_oil_filter")
                    .performScrollTo()
                    .performClick()
                composeTestRule.onNodeWithTag("btn_edit_tier_${rule.id}")
                    .performScrollTo()
                    .performClick()
                composeTestRule.onNodeWithTag("dialog_rule_tier_clear").performClick()

                composeTestRule.waitUntil(timeoutMillis = 5_000L) {
                    runBlocking {
                        withContext(Dispatchers.IO) {
                            database.personalPreferencesDao().getRulePreferences(rule.id)
                                ?.let {
                                    it.personalTargetKm == null && it.personalLimitKm == null
                                } == true
                        }
                    }
                }
                val unchangedRule = runBlocking {
                    withContext(Dispatchers.IO) {
                        database.maintenanceDao().getRuleById(rule.id)
                    }
                }
                assertEquals(rule.baselineOdometerKm, unchangedRule?.baselineOdometerKm)
                assertEquals(rule.intervalKm, unchangedRule?.intervalKm)
                assertEquals(
                    originalRecords,
                    runBlocking {
                        withContext(Dispatchers.IO) {
                            database.maintenanceDao().getRecordsForMotorcycle(seededBikeId)
                        }
                    }
                )
            }
        }
        val originalRules = runBlocking {
            withContext(Dispatchers.IO) {
                database.maintenanceDao().getRulesForMotorcycle(seededBikeId)
            }
        }
        val originalRecords = runBlocking {
            withContext(Dispatchers.IO) {
                database.maintenanceDao().getRecordsForMotorcycle(seededBikeId)
            }
        }

        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()
        composeTestRule.onNodeWithTag(
            "btn_clear_motorcycle_preferences_$seededBikeId"
        ).performScrollTo().performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    database.personalPreferencesDao()
                        .getMotorcyclePreferences(seededBikeId)
                        ?.let {
                            it.personalOilTargetKm == null &&
                                it.preferredOilProductId == null
                        } == true
                }
            }
        }
        val restoredRules = runBlocking {
            withContext(Dispatchers.IO) {
                database.maintenanceDao().getRulesForMotorcycle(seededBikeId)
            }
        }
        assertEquals(originalRules, restoredRules)
        assertEquals(
            originalRecords,
            runBlocking {
                withContext(Dispatchers.IO) {
                    database.maintenanceDao().getRecordsForMotorcycle(seededBikeId)
                }
            }
        )
        assertNull(
            runBlocking {
                withContext(Dispatchers.IO) {
                    database.personalPreferencesDao()
                        .getMotorcyclePreferences(seededBikeId)?.preferredOilProductId
                }
            }
        )
    }

    @Test
    fun profileFinalDriveOilSelectorAppearsOnlyForCompatibleModel() {
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp
        val genioId = seededGenioId
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()
        assertTrue(
            composeTestRule.onAllNodesWithTag("final_drive_oil_selector_$seededBikeId")
                .fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("final_drive_oil_selector_$genioId"))
        composeTestRule.onNodeWithTag("final_drive_oil_selector_$genioId")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithText("Castrol Scooter Gear Oil", substring = true).performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app.container.database.personalPreferencesDao()
                        .getMotorcyclePreferences(genioId)
                        ?.preferredFinalDriveOilProductId == "castrol_scooter_gear_oil"
                }
            }
        }
    }

    @Test
    fun garageAndGenioDashboardUseModelSpecificSecondaryComponent() {
        val context = composeTestRule.activity
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp
        val genioId = seededGenioId

        composeTestRule.onNodeWithTag("bike_card_$genioId").performScrollTo()
        composeTestRule.onNodeWithTag(
            "garage_secondary_status_$genioId",
            useUnmergedTree = true
        )
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.garage_component_status,
                context.getString(R.string.component_final_drive_oil),
                context.getString(R.string.status_unknown_baseline)
            )
        ).assertIsDisplayed()

        composeTestRule.onNodeWithTag("bike_card_$genioId").performClick()
        composeTestRule.onNodeWithTag("main_component_card_final_drive_oil")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(R.string.component_final_drive_oil)
        ).assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithText("Oil Filter", substring = true)
                .fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun tiresCardCorrectionUpdatesProductWithoutChangingStatusAndShowsDetailsInPanel() {
        val context = composeTestRule.activity
        val app = context.applicationContext as MotorcycleTrackerApp
        val database = app.container.database
        val rule = runBlocking {
            withContext(Dispatchers.IO) {
                val tireRule = database.maintenanceDao()
                    .getRulesForMotorcycle(seededBikeId)
                    .single { it.componentName == "Tires" }
                database.motorcycleTireDao().insertAll(
                    listOf(
                        MotorcycleTireEntity(
                            motorcycleId = seededBikeId,
                            position = TirePosition.FRONT,
                            brand = "Old Brand",
                            model = "Old Model",
                            tireSize = null,
                            dotWeek = 7,
                            dotYear = 2021,
                            installedAtOdometerKm = 3_000,
                            installedAtEpochMillis = 123L
                        )
                    )
                )
                tireRule
            }
        }
        val initialBaseline = rule.baselineOdometerKm

        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag(
                "motorcycle_detail_list",
                useUnmergedTree = true
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("motorcycle_detail_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("btn_open_components"))
        composeTestRule.onNodeWithTag("btn_open_components").performClick()
        composeTestRule.onNodeWithTag("component_${rule.id}")
            .performScrollTo()
            .assertIsDisplayed()
        val initialStatus = componentStatusLabel(rule.id)
        composeTestRule.onAllNodesWithTag("component_card_btn_select_tire").assertCountEquals(0)
        composeTestRule.onNodeWithTag(
            "component_more_${rule.id}",
            useUnmergedTree = true
        ).performScrollTo().performClick()
        composeTestRule.onNodeWithTag("component_panel_btn_select_tire")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("option_tire_position_front").assertIsSelected()
        composeTestRule.onNodeWithTag("option_tire_position_rear").performClick()
        composeTestRule.onNodeWithTag("option_tire_position_rear").assertIsSelected()
        composeTestRule.onNodeWithTag(
            "option_tire_correction_pirelli_diablo_rosso_sport"
        ).performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    database.motorcycleTireDao().getForMotorcycle(seededBikeId)
                        .singleOrNull { it.position == TirePosition.REAR }
                        ?.brand == "Pirelli"
                }
            }
        }

        composeTestRule.onNodeWithTag("component_panel_btn_select_tire")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("option_tire_position_front").performClick()
        composeTestRule.onNodeWithTag("option_tire_correction_manual").performClick()
        composeTestRule.onNodeWithTag("input_tire_correction_brand")
            .performTextReplacement("Synthetic Tire")
        composeTestRule.onNodeWithTag("input_tire_correction_model")
            .performTextReplacement("Test Road")
        composeTestRule.onNodeWithTag("input_tire_correction_size")
            .performTextReplacement("110/70-17")
        composeTestRule.onNodeWithTag("btn_save_tire_correction").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    database.motorcycleTireDao().getForMotorcycle(seededBikeId)
                        .singleOrNull { it.position == TirePosition.FRONT }
                        ?.brand == "Synthetic Tire"
                }
            }
        }
        val baselineAfterCorrection = runBlocking {
            withContext(Dispatchers.IO) {
                database.maintenanceDao().getRuleById(rule.id)?.baselineOdometerKm
            }
        }
        assertEquals(initialBaseline, baselineAfterCorrection)
        assertEquals(initialStatus, componentStatusLabel(rule.id))

        val corrected = runBlocking {
            withContext(Dispatchers.IO) {
                database.motorcycleTireDao().getForMotorcycle(seededBikeId)
                    .single { it.position == TirePosition.FRONT }
            }
        }
        assertEquals("Synthetic Tire", corrected.brand)
        assertEquals("Test Road", corrected.model)
        assertEquals("110/70-17", corrected.tireSize)
        assertEquals(7, corrected.dotWeek)
        assertEquals(2021, corrected.dotYear)
        assertEquals(3_000, corrected.installedAtOdometerKm)
        assertEquals(123L, corrected.installedAtEpochMillis)

        assertTrue(
            composeTestRule.onAllNodesWithTag(
                "component_panel_tire_image_front",
                useUnmergedTree = true
            ).fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag("component_panel_btn_select_tire")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("component_specification").assertCountEquals(1)
        composeTestRule.onAllNodesWithTag("component_specification_source").assertCountEquals(1)
    }

    @Test
    fun genioFinalDriveCardKeepsSelectionInExpandedDetails() {
        val app = composeTestRule.activity.applicationContext as MotorcycleTrackerApp

        composeTestRule.onNodeWithTag("bike_card_$seededGenioId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("main_component_card_final_drive_oil")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("main_component_card_final_drive_oil")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("main_card_final_drive_oil_selector")
            .assertCountEquals(0)
        composeTestRule.onNodeWithTag("main_component_more_final_drive_oil")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("main_component_details_final_drive_oil")
            .performScrollTo()
        composeTestRule.onNodeWithTag("component_panel_final_drive_oil_selector")
            .performClick()
        assertTrue(
            composeTestRule.onAllNodesWithTag(
                "component_panel_final_drive_oil_selector_option_castrol_power1_matic_10w30"
            ).fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag(
            "component_panel_final_drive_oil_selector_option_castrol_scooter_gear_oil"
        ).performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app.container.database.personalPreferencesDao()
                        .getMotorcyclePreferences(seededGenioId)
                        ?.preferredFinalDriveOilProductId == "castrol_scooter_gear_oil"
                }
            }
        }
        composeTestRule.onNodeWithTag(
            "component_panel_final_drive_oil_selector_image",
            useUnmergedTree = true
        )
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("component_panel_final_drive_oil_selector")
            .assertIsDisplayed()
    }

    @Test
    fun expensesForMultipleMotorcyclesPromptsForTheSelectedMotorcycle() {
        val app = composeTestRule.activity.applicationContext as MotorcycleTrackerApp
        val selectedMotorcycleName = runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.motorcycleDao().getById(seededGenioId)!!.name
            }
        }
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_expenses").performClick()
        composeTestRule.onNodeWithTag("expenses_motorcycle_$seededBikeId")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag(
            "expenses_motorcycle_photo_$seededBikeId",
            useUnmergedTree = true
        )
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag(
            "expenses_motorcycle_photo_$seededGenioId",
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("expenses_motorcycle_$seededGenioId")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("expenses_motorcycle_$seededGenioId")
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("text_total_expenses_idr")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("text_total_expenses_idr").assertIsDisplayed()
        composeTestRule.onNodeWithText(selectedMotorcycleName, useUnmergedTree = true)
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
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText(context.getString(R.string.empty_history))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(context.getString(R.string.empty_history))
            .assertIsDisplayed()
    }

    @Test
    fun dashboardRegistrationUpdateUsesDatePicker() {
        val context = composeTestRule.activity
        val today = LocalDate.now(ZoneId.of("Asia/Jakarta"))
        val dueDate = today.plusDays(30)
        val selectedDate = dueDate.withDayOfMonth(15)
        val app = context.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                val dao = app.container.database.motorcycleDao()
                val motorcycle = dao.getById(seededBikeId)!!
                dao.update(motorcycle.copy(registrationExpiryDate = dueDate.toString()))
            }
        }

        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        val registrationMessage = context.getString(R.string.registration_expiry_soon, 30)
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText(
                registrationMessage,
                useUnmergedTree = true
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(
            registrationMessage,
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_update_registration").performClick()
        chooseDate("registration_expiry_input", dueDate, selectedDate)
        composeTestRule.onNodeWithTag("registration_expiry_input")
            .assertTextContains(selectedDate.toString())
        composeTestRule.onNodeWithTag("btn_save_registration_expiry").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app.container.database.motorcycleDao()
                        .getById(seededBikeId)
                        ?.registrationExpiryDate == selectedDate.toString()
                }
            }
        }
    }

    @Test
    fun profileHasPermanentRegistrationUpdateAction() {
        val context = composeTestRule.activity
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()
        composeTestRule.onNodeWithTag("btn_update_registration_$seededBikeId")
            .performClick()
        val expectedExpiryDate = LocalDate.now(ZoneId.of("Asia/Jakarta"))
            .withDayOfMonth(15)
        chooseDate(
            "registration_expiry_input",
            LocalDate.parse("2032-05-12"),
            expectedExpiryDate
        )
        composeTestRule.onNodeWithTag("btn_save_registration_expiry").performClick()
        val expectedExpiry = expectedExpiryDate.toString()
        composeTestRule.onNodeWithText(
            context.getString(R.string.label_registration_expires, expectedExpiry),
            useUnmergedTree = true
        ).assertIsDisplayed()
    }

    private fun componentStatusLabel(ruleId: Long): String {
        val context = composeTestRule.activity
        val statusTag = "component_status_$ruleId"
        val statusLabels = listOf(
            R.string.status_overdue,
            R.string.oil_status_need_attention,
            R.string.status_due_soon,
            R.string.status_ok,
            R.string.status_unknown_baseline
        ).map(context::getString)
        return statusLabels.firstOrNull { label ->
            composeTestRule.onAllNodes(
                hasTestTag(statusTag) and hasAnyDescendant(hasText(label)),
                useUnmergedTree = true
            ).fetchSemanticsNodes().isNotEmpty()
        } ?: error("No visible status text for component rule $ruleId")
    }

    @Test
    fun dashboardPlateWarningOpensMonthYearUpdateDialog() {
        val context = composeTestRule.activity
        val dueDate = LocalDate.now(ZoneId.of("Asia/Jakarta")).plusDays(20)
        val app = context.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                val dao = app.container.database.motorcycleDao()
                val motorcycle = dao.getById(seededBikeId)!!
                dao.update(motorcycle.copy(plateExpiryDate = dueDate.toString()))
            }
        }

        composeTestRule.onNodeWithText(
            context.getString(R.string.plate_expiry_soon, 20)
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_update_plate").performClick()
        val expectedPlateExpiry = dueDate.withDayOfMonth(dueDate.lengthOfMonth())
        chooseDate("plate_expiry_input", dueDate, expectedPlateExpiry)
        composeTestRule.onNodeWithTag("btn_save_plate_expiry").performClick()

        val expectedPlateExpiryString = expectedPlateExpiry.toString()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app.container.database.motorcycleDao()
                        .getById(seededBikeId)
                        ?.plateExpiryDate == expectedPlateExpiryString
                }
            }
        }
        runBlocking {
            withContext(Dispatchers.IO) {
                assertEquals(
                    expectedPlateExpiryString,
                    app.container.database.motorcycleDao().getById(seededBikeId)?.plateExpiryDate
                )
            }
        }
    }

    @Test
    fun profilePlateActionOpensExpiryEditor() {
        val context = composeTestRule.activity
        val selectedDate = LocalDate.now(ZoneId.of("Asia/Jakarta")).withDayOfMonth(15)
        val expectedExpiryDate = selectedDate.withDayOfMonth(selectedDate.lengthOfMonth())
        val expectedExpiry = expectedExpiryDate.toString()
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()
        composeTestRule.onNodeWithTag("btn_update_plate_$seededBikeId").performClick()
        chooseDate(
            "plate_expiry_input",
            LocalDate.now(ZoneId.of("Asia/Jakarta")),
            expectedExpiryDate
        )
        composeTestRule.onNodeWithTag("btn_save_plate_expiry").performClick()
        composeTestRule.onNodeWithText(
            context.getString(R.string.label_plate_expires, expectedExpiry)
        ).assertIsDisplayed()
    }

    @Test
    fun componentOrderCanBeSavedAndResetWithoutReorderingTires() {
        val app = composeTestRule.activity.applicationContext as MotorcycleTrackerApp
        val rules = runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.maintenanceDao().getRulesForMotorcycle(seededBikeId)
            }
        }
        val airFilterId = rules.single { it.componentName == "Air Filter" }.id
        val sparkPlugId = rules.single { it.componentName == "Spark Plug" }.id
        val tireRuleIds = rules.filter {
            it.componentName == "Tires" || it.componentName == "Tire Pressure"
        }.map { it.id }

        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("btn_open_components").performClick()
        composeTestRule.onNodeWithTag("btn_reorder_components").performClick()
        composeTestRule.onNodeWithTag("btn_move_component_down_$airFilterId")
            .performScrollTo()
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app.container.database.personalPreferencesDao()
                        .getRulePreferences(airFilterId)?.sortOrder == 1
                }
            }
        }
        runBlocking {
            withContext(Dispatchers.IO) {
                assertEquals(
                    0,
                    app.container.database.personalPreferencesDao()
                        .getRulePreferences(sparkPlugId)?.sortOrder
                )
            }
        }
        tireRuleIds.forEach { ruleId ->
            composeTestRule.onAllNodesWithTag("btn_move_component_up_$ruleId")
                .assertCountEquals(0)
            composeTestRule.onAllNodesWithTag("btn_move_component_down_$ruleId")
                .assertCountEquals(0)
        }

        composeTestRule.onNodeWithTag("btn_reset_component_order").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app.container.database.personalPreferencesDao()
                        .getRulePreferences(airFilterId)?.sortOrder == null
                }
            }
        }
    }

    @Test
    fun optionalComponentCanBeAddedFromApplicationTemplates() {
        val app = composeTestRule.activity.applicationContext as MotorcycleTrackerApp
        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("btn_motorcycle_more", useUnmergedTree = true).performClick()
        composeTestRule.onNodeWithTag("detail_action_4").performClick()
        composeTestRule.onNodeWithTag("btn_add_rule_template_spark_plug_inspection")
            .performScrollTo()
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app.container.database.maintenanceDao()
                        .getRulesForMotorcycle(seededBikeId)
                        .any { it.componentName == "Spark Plug Inspection" }
                }
            }
        }
    }

    private fun chooseDate(
        fieldTag: String,
        displayedDate: LocalDate,
        targetDate: LocalDate
    ) {
        composeTestRule.onNodeWithTag("${fieldTag}_open").performClick()
        composeTestRule.onNodeWithTag("${fieldTag}_calendar").assertIsDisplayed()
        val monthCount = ChronoUnit.MONTHS.between(
            YearMonth.from(displayedDate),
            YearMonth.from(targetDate)
        ).toInt()
        if (monthCount != 0) {
            val resourceName = if (monthCount > 0) {
                "m3c_date_picker_switch_to_next_month"
            } else {
                "m3c_date_picker_switch_to_previous_month"
            }
            val descriptionId = composeTestRule.activity.resources.getIdentifier(
                resourceName,
                "string",
                composeTestRule.activity.packageName
            )
            val monthChangeDescription = composeTestRule.activity.getString(descriptionId)
            repeat(kotlin.math.abs(monthCount)) {
                composeTestRule.onNodeWithContentDescription(
                    monthChangeDescription,
                    useUnmergedTree = true
                ).performClick()
            }
        }
        val targetDescription = checkNotNull(
            DatePickerDefaults.dateFormatter().formatDate(
                targetDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
                composeTestRule.activity.resources.configuration.locales[0],
                forContentDescription = true
            )
        )
        composeTestRule.onNodeWithText(
            targetDescription,
            substring = true,
            useUnmergedTree = true
        ).performClick()
        composeTestRule.onNodeWithTag("${fieldTag}_confirm").performClick()
    }

    @Test
    fun addMotorcycleModelSelectorAppliesGenioSpecification() {
        composeTestRule.onNodeWithTag("fab_add_motorcycle").performClick()
        composeTestRule.onAllNodesWithTag("input_registration_expiry_clear")
            .assertCountEquals(0)
        composeTestRule.onNodeWithTag("model_selector").performClick()
        composeTestRule.onNodeWithTag("model_option_honda_genio_110").performClick()
        composeTestRule.onNodeWithTag("input_bike_brand").assertTextContains("Honda")
        composeTestRule.onNodeWithTag("input_bike_model").assertTextContains("Genio")
        composeTestRule.onNodeWithText(
            composeTestRule.activity.getString(R.string.label_genio_tire_fitment_manual),
            useUnmergedTree = true
        ).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("input_plate_expiry")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun addGenioModel_createsProfileAndOpensItsDashboard() {
        val context = composeTestRule.activity
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp

        composeTestRule.onNodeWithTag("fab_add_motorcycle").performClick()
        composeTestRule.onNodeWithTag("model_selector").performClick()
        composeTestRule.onNodeWithTag("model_option_honda_genio_110").performClick()
        composeTestRule.onNodeWithTag("input_bike_name").performTextReplacement("Genio Test")
        composeTestRule.onNodeWithTag("input_initial_odometer")
            .performTextReplacement("1234")
        composeTestRule.onNodeWithTag("input_front_tire_dot")
            .performScrollTo()
            .performTextReplacement("1024")
        composeTestRule.onNodeWithTag("input_rear_tire_dot")
            .performScrollTo()
            .performTextReplacement("1124")
        composeTestRule.onNodeWithTag("input_engine_oil")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText("AHM MPX2 Matic (10W-30)").performClick()
        composeTestRule.onNodeWithTag("btn_save_motorcycle")
            .performScrollTo()
            .performClick()

        val genioPhotoDescription = context.getString(R.string.desc_genio_photo)
        composeTestRule.waitUntil(timeoutMillis = 8_000L) {
            composeTestRule.onAllNodesWithContentDescription(genioPhotoDescription)
                .fetchSemanticsNodes().size == 1
        }
        assertEquals(
            1,
            composeTestRule.onAllNodesWithContentDescription(genioPhotoDescription)
                .fetchSemanticsNodes().size
        )
        composeTestRule.onNodeWithContentDescription(genioPhotoDescription).assertIsDisplayed()

        val genio = runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.motorcycleDao().getAll()
                    .single { it.name == "Genio Test" }
            }
        }
        runBlocking {
            withContext(Dispatchers.IO) {
                val rules = app.container.database.maintenanceDao()
                    .getRulesForMotorcycle(genio.id)
                assertEquals(8, rules.size)
                assertEquals(
                    8,
                    rules.count {
                        it.baselineOdometerKm == null && it.baselineDateEpochMillis == null
                    }
                )
                val tires = app.container.database.motorcycleTireDao()
                    .getForMotorcycle(genio.id)
                    .associateBy { it.position }
                assertEquals(10, tires[com.motorcycletracker.data.model.TirePosition.FRONT]?.dotWeek)
                assertEquals(11, tires[com.motorcycletracker.data.model.TirePosition.REAR]?.dotWeek)
                assertEquals(null, tires[com.motorcycletracker.data.model.TirePosition.FRONT]?.installedAtOdometerKm)
                assertEquals(null, genio.selectedOilProductId)
                assertEquals(
                    "ahm_mpx2_10w30",
                    app.container.database.personalPreferencesDao()
                        .getMotorcyclePreferences(genio.id)?.preferredOilProductId
                )
                assertNull(genio.frontTireSize)
                assertNull(genio.rearTireSize)
            }
        }
    }

    @Test
    fun tieredTemplateDialog_savesValuesAndShowsValidation() {
        val context = composeTestRule.activity
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp
        val rule = runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.maintenanceDao()
                    .getRulesForMotorcycle(seededBikeId)
                    .single { it.componentName == "Oil Filter Element" }
            }
        }

        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag(
            "main_component_more_oil_filter",
            useUnmergedTree = true
        )
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("btn_edit_tier_${rule.id}")
            .performScrollTo()
            .performClick()

        composeTestRule.onNodeWithTag("dialog_rule_tier_personal_km")
            .performTextReplacement("10000")
        composeTestRule.onNodeWithTag("dialog_rule_tier_limit_km")
            .performTextReplacement("5000")
        composeTestRule.onNodeWithTag("dialog_rule_tier_save").performClick()
        composeTestRule.onNodeWithTag("dialog_rule_tier_error").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dialog_rule_tier_personal_km")
            .performTextReplacement("2000")
        composeTestRule.onNodeWithTag("dialog_rule_tier_limit_km")
            .performTextReplacement("20000")
        composeTestRule.onNodeWithTag("dialog_rule_tier_save").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app.container.database.personalPreferencesDao()
                        .getRulePreferences(rule.id)?.personalTargetKm == 2000 &&
                        app.container.database.personalPreferencesDao()
                            .getRulePreferences(rule.id)?.personalLimitKm == 20000
                }
            }
        }
        val saved = runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.maintenanceDao().getRuleById(rule.id)!!
            }
        }
        assertEquals(10_000, saved.intervalKm)
        assertEquals(ScheduleSource.MANUFACTURER, saved.source)
        assertEquals(rule.sourceReference, saved.sourceReference)
    }

    @Test
    fun tieredComponentUi_showsTiersInCardAndPanelWithUniqueStatusTag() {
        val context = composeTestRule.activity
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp
        val rule = runBlocking {
            withContext(Dispatchers.IO) {
                val ruleDao = app.container.database.maintenanceDao()
                val oilFilter = ruleDao.getRulesForMotorcycle(seededBikeId)
                    .single { it.componentName == "Oil Filter Element" }
                app.container.database.personalPreferencesDao().saveRulePreferences(
                    RulePreferencesEntity(
                        ruleId = oilFilter.id,
                        personalTargetKm = 5_000,
                        personalLimitKm = 12_000,
                        personalLimitSource = ScheduleSource.CUSTOM
                    )
                )
                val sparkPlug = ruleDao.getRulesForMotorcycle(seededBikeId)
                    .single { it.componentName == "Spark Plug" }
                app.container.database.personalPreferencesDao().saveRulePreferences(
                    RulePreferencesEntity(
                        ruleId = sparkPlug.id,
                        personalTargetKm = 3_000,
                        personalLimitKm = 8_000,
                        personalLimitSource = ScheduleSource.CUSTOM
                    )
                )
                oilFilter
            }
        }

        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("main_component_more_oil_filter", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("tier_personal_km_${rule.id}", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("tier_personal_km_${rule.id}", useUnmergedTree = true)
            .performScrollTo()
        assertTrue(
            composeTestRule.onAllNodesWithTag("tier_personal_km_${rule.id}", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        composeTestRule.onNodeWithTag("tier_limit_km_${rule.id}", useUnmergedTree = true)
            .performScrollTo()
        assertTrue(
            composeTestRule.onAllNodesWithTag("tier_limit_km_${rule.id}", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        composeTestRule.onNodeWithTag("component_status_${rule.id}")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun tieredTemplateStatusChangesAfterReplacementAndKeepsTagUnique() {
        val context = composeTestRule.activity
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp
        val rule = runBlocking {
            withContext(Dispatchers.IO) {
                val dao = app.container.database.maintenanceDao()
                val sparkPlug = dao.getRulesForMotorcycle(seededBikeId)
                    .single { it.componentName == "Spark Plug" }
                app.container.database.personalPreferencesDao().saveRulePreferences(
                    RulePreferencesEntity(
                        ruleId = sparkPlug.id,
                        personalTargetKm = 3_000,
                        personalLimitKm = 8_000,
                        personalLimitSource = ScheduleSource.CUSTOM
                    )
                )
                sparkPlug
            }
        }
        val initialOdometerKm = runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.motorcycleDao()
                    .getById(seededBikeId)!!.currentOdometerKm
            }
        }

        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("motorcycle_detail_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("btn_open_components"))
        composeTestRule.onNodeWithTag("btn_open_components").performClick()
        composeTestRule.onNodeWithTag("component_${rule.id}")
            .performScrollTo()
            .performClick()
        setComponentExpanded(rule.id, expanded = false)
        assertComponentStatus(
            rule.id,
            context.getString(R.string.status_unknown_baseline)
        )

        setComponentExpanded(rule.id, expanded = true)
        composeTestRule.onNodeWithTag("btn_log_rule_${rule.id}")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("input_maint_odometer")
            .performTextReplacement(initialOdometerKm.toString())
        composeTestRule.onNodeWithTag("btn_confirm_maintenance").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("input_maint_odometer")
                .fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("input_maint_odometer").assertDoesNotExist()

        val savedData = runBlocking {
            withContext(Dispatchers.IO) {
                val dao = app.container.database.maintenanceDao()
                dao.getRuleById(rule.id)!! to
                    dao.getRecordsForMotorcycle(seededBikeId).filter { it.ruleId == rule.id }
            }
        }
        assertEquals(initialOdometerKm, savedData.first.baselineOdometerKm)
        assertEquals(1, savedData.second.size)
        assertEquals(initialOdometerKm, savedData.second.single().odometerKm)

        setComponentExpanded(rule.id, expanded = false)
        waitForComponentStatus(rule.id, context.getString(R.string.status_ok))
        assertComponentStatus(rule.id, context.getString(R.string.status_ok))

        updateOdometerAndAssertStatus(
            ruleId = rule.id,
            newOdometerKm = initialOdometerKm + 3_000,
            statusText = context.getString(R.string.status_due_soon)
        )
        updateOdometerAndAssertStatus(
            ruleId = rule.id,
            newOdometerKm = initialOdometerKm + 6_000,
            statusText = context.getString(R.string.oil_status_need_attention)
        )
        updateOdometerAndAssertStatus(
            ruleId = rule.id,
            newOdometerKm = initialOdometerKm + 8_001,
            statusText = context.getString(R.string.status_overdue)
        )
    }

    private fun updateOdometerAndAssertStatus(
        ruleId: Long,
        newOdometerKm: Int,
        statusText: String
    ) {
        val context = composeTestRule.activity
        val expectedOdometerLabel = context.getString(R.string.label_odometer_km, newOdometerKm)

        composeTestRule.onNodeWithTag("btn_motorcycle_header_back").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("bike_card_$seededBikeId")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag(
                "motorcycle_detail_list",
                useUnmergedTree = true
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("motorcycle_detail_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("btn_update_odometer"))
        composeTestRule.onNodeWithTag("btn_update_odometer").performClick()
        composeTestRule.onNodeWithTag("input_dialog_odometer")
            .performTextReplacement(newOdometerKm.toString())
        composeTestRule.onNodeWithTag("btn_confirm_odometer").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("input_dialog_odometer")
                .fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("input_dialog_odometer").assertDoesNotExist()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText(expectedOdometerLabel)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("detail_current_odometer")
            .assertTextEquals(expectedOdometerLabel)
        composeTestRule.onNodeWithTag("motorcycle_detail_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("btn_open_components"))
        composeTestRule.onNodeWithTag("btn_open_components").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("component_$ruleId")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("motorcycle_detail_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("component_$ruleId"))
        setComponentExpanded(ruleId, expanded = false)
        waitForComponentStatus(ruleId, statusText)
        assertComponentStatus(ruleId, statusText)
    }

    private fun setComponentExpanded(ruleId: Long, expanded: Boolean) {
        val currentlyExpanded = composeTestRule
            .onAllNodesWithTag("btn_log_rule_$ruleId")
            .fetchSemanticsNodes().isNotEmpty()
        if (currentlyExpanded != expanded) {
            composeTestRule.onNodeWithTag("component_$ruleId")
                .performScrollTo()
                .performClick()
        }
    }

    private fun waitForComponentStatus(ruleId: Long, statusText: String) {
        val statusTag = "component_status_$ruleId"
        val statusMatcher = hasTestTag(statusTag) and hasAnyDescendant(hasText(statusText))
        composeTestRule.waitUntil(timeoutMillis = 10_000L) {
            composeTestRule.onAllNodes(statusMatcher, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertComponentStatus(ruleId: Long, statusText: String) {
        val statusTag = "component_status_$ruleId"
        composeTestRule.onNode(
            hasTestTag(statusTag) and hasAnyDescendant(hasText(statusText)),
            useUnmergedTree = true
        ).assertIsDisplayed()
    }
}
