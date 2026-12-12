package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.motorcycletracker.data.backup.AppBackupSnapshot
import com.motorcycletracker.data.backup.BackupMotorcycle
import com.motorcycletracker.data.backup.BackupMotorcycleTire
import com.motorcycletracker.data.backup.BackupReminderSettings
import com.motorcycletracker.data.backup.BackupValidationResult
import com.motorcycletracker.data.backup.BackupValidator
import com.motorcycletracker.data.backup.RestoreMode
import com.motorcycletracker.data.backup.RestoreOutcome
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.preferences.GenioSeedMarker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue

class TireProfileAndDashboardUiTest {
    private var seededBikeId: Long = 0L
    private var genioBikeId: Long = 0L
    private var sparkPlugRuleId: Long = 0L

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun seedInitialProfile() {
        val app = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as MotorcycleTrackerApp
        runBlocking {
            withContext(Dispatchers.IO) {
                (app.container.reminderPreferences as GenioSeedMarker).resetGenioSeeded()
                app.container.database.clearAllTables()
                app.container.initializeM8Data()
                seededBikeId = app.container.database.motorcycleDao().getAll()
                    .single { it.modelId == "yamaha_vixion_3c1" }
                    .id
                genioBikeId = app.container.database.motorcycleDao().getAll()
                    .single { it.modelId == "honda_genio_110" }
                    .id
                sparkPlugRuleId = app.container.database.maintenanceDao()
                    .getRulesForMotorcycle(seededBikeId)
                    .single { it.componentName == "Spark Plug" }
                    .id
            }
        }
    }

    @Test
    fun profileEditsDotCodeForOneTirePosition() {
        val context = composeTestRule.activity
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()

        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("btn_update_tire_dot_front_$seededBikeId"))
        composeTestRule.onNodeWithTag("btn_update_tire_dot_front_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("input_tire_dot_profile_front")
            .performTextReplacement("35/25")
        composeTestRule.onNodeWithTag("btn_save_tire_dot_front").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app().container.database.motorcycleTireDao()
                        .getForMotorcycle(seededBikeId)
                        .any { it.position.name == "FRONT" && it.dotWeek == 35 && it.dotYear == 2025 }
                }
            }
        }
        composeTestRule.onNodeWithText(context.getString(R.string.label_front_tire_dot, "35/25"))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun restoredBackupWithoutTireRatingCodesStillShowsCatalogRatingAndPreservesSizes() {
        val context = composeTestRule.activity
        val app = app()
        val backup = AppBackupSnapshot(
            schemaVersion = AppBackupSnapshot.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMillis = 100L,
            motorcycles = listOf(
                BackupMotorcycle(
                    id = 9_001L,
                    name = "Restored Vixion",
                    brand = "Yamaha",
                    model = "Vixion",
                    currentOdometerKm = 86_000,
                    modelId = "yamaha_vixion_3c1",
                    tires = listOf(
                        BackupMotorcycleTire(
                            id = 9_011L,
                            position = TirePosition.FRONT,
                            brand = "Pirelli",
                            model = "Diablo Rosso Sport",
                            tireSize = "90/80-17"
                        ),
                        BackupMotorcycleTire(
                            id = 9_012L,
                            position = TirePosition.REAR,
                            brand = "Pirelli",
                            model = "Diablo Rosso Sport",
                            tireSize = "130/70-17"
                        )
                    ),
                    createdAtEpochMillis = 1L,
                    updatedAtEpochMillis = 1L
                )
            ),
            odometerEntries = emptyList(),
            maintenanceRules = emptyList(),
            maintenanceRecords = emptyList(),
            expenses = emptyList(),
            reminderSettings = BackupReminderSettings(true, true, 14)
        )

        val restored = runBlocking {
            withContext(Dispatchers.IO) {
                val validation = app.container.backupRepository.validateBackupJson(
                    BackupValidator.encode(backup)
                )
                val validBackup = validation as? BackupValidationResult.Valid
                    ?: error("Backup fixture should validate: $validation")
                app.container.backupRepository.restoreFromSnapshot(
                    validBackup.snapshot,
                    RestoreMode.COMPLETE
                )
            }
        }
        assertTrue(restored is RestoreOutcome.Restored)

        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_tire_info").performClick()
        composeTestRule.onNodeWithTag("tire_info_front_size_9001")
            .assertTextContains(
                context.getString(R.string.label_front_tire_size, "90/80-17")
            )
        composeTestRule.onNodeWithTag("tire_info_rear_size_9001")
            .assertTextContains(
                context.getString(R.string.label_rear_tire_size, "130/70-17")
            )
        composeTestRule.onNodeWithTag("tire_information_list")
            .performScrollToNode(hasTestTag("tire_info_front_rating_9001"))
        composeTestRule.onNodeWithTag("tire_info_front_rating_9001")
            .assertTextContains(
                context.getString(
                    R.string.label_tire_rating_details,
                    "46S",
                    159,
                    180,
                    context.getString(R.string.label_tire_fitment_source_owner_confirmed)
                )
            )
        composeTestRule.onNodeWithTag("tire_info_rear_rating_9001")
            .assertTextContains(
                context.getString(
                    R.string.label_tire_rating_details,
                    "62S",
                    265,
                    180,
                    context.getString(R.string.label_tire_fitment_source_product_listing)
                )
            )
    }

    @Test
    fun dashboardHidesTiresCardAndKeepsTirePressureCard() {
        val context = composeTestRule.activity
        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        assertTrue(
            composeTestRule.onAllNodesWithTag("dashboard_tires_card")
                .fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodesWithTag("dashboard_tires_warning")
                .fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag("dashboard_tire_pressure_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_tire_pressure_last_check_unknown")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_tire_pressure_remaining_unknown")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_tire_pressure_more").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("tire_pressure_spec_vixion_0_90")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("tire_pressure_spec_vixion_90_110")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.dashboard_tire_pressure_values,
                context.getString(R.string.label_tire_pressure_kpa_psi, 200, 29),
                context.getString(R.string.label_tire_pressure_kpa_psi, 225, 33)
            )
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun dashboardShowsTireWarningOnlyWhenDueOrOverdue() {
        val app = app()
        runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.motorcycleTireDao().insertAll(
                    listOf(
                        MotorcycleTireEntity(
                            motorcycleId = seededBikeId,
                            position = TirePosition.FRONT,
                            brand = null,
                            model = null,
                            tireSize = null,
                            dotWeek = null,
                            dotYear = null,
                            installedAtOdometerKm = 86_000,
                            installedAtEpochMillis = null
                        )
                    )
                )
            }
        }

        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("dashboard_tires_warning").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            composeTestRule.activity.getString(R.string.dashboard_tires_due_soon)
        ).assertIsDisplayed()

        runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.motorcycleTireDao().insertAll(
                    listOf(
                        MotorcycleTireEntity(
                            motorcycleId = seededBikeId,
                            position = TirePosition.FRONT,
                            brand = null,
                            model = null,
                            tireSize = null,
                            dotWeek = null,
                            dotYear = null,
                            installedAtOdometerKm = 85_000,
                            installedAtEpochMillis = null
                        )
                    )
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText(
                composeTestRule.activity.getString(R.string.dashboard_tires_overdue)
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(
            composeTestRule.activity.getString(R.string.dashboard_tires_overdue)
        ).assertIsDisplayed()
    }

    @Test
    fun profileGroupsOilAndTireCatalogByCompatibleModelAndRimSize() {
        val context = composeTestRule.activity
        val vixionOilGroup = context.getString(
            R.string.label_oil_catalog_engine_group,
            "10W-40",
            "MA/MA2"
        )
        val twentyW40Group = context.getString(
            R.string.label_oil_catalog_engine_group,
            "20W-40",
            "MA2"
        )
        val genioOilGroup = context.getString(
            R.string.label_oil_catalog_engine_group_matic,
            "10W-30",
            "MB"
        )
        val finalDriveGroup = context.getString(R.string.label_oil_category_final_drive)
        val genioTireGroup = context.getString(R.string.label_tire_catalog_rim_size, 12)
        val vixionTireGroup = context.getString(R.string.label_tire_catalog_rim_size, 17)
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_oil_catalog").performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.section_oil_catalog))
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("oil_catalog_list")
            .performScrollToNode(hasTestTag("oil_catalog_group_all_engine_10w40"))
        composeTestRule.onNodeWithTag("oil_catalog_group_all_engine_10w40")
            .assertTextContains(vixionOilGroup)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("oil_catalog_list")
            .performScrollToNode(hasTestTag("oil_catalog_group_all_engine_10w30"))
        composeTestRule.onNodeWithTag("oil_catalog_group_all_engine_10w30")
            .assertTextContains(genioOilGroup)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("oil_catalog_list")
            .performScrollToNode(hasTestTag("oil_catalog_group_all_final_drive"))
        composeTestRule.onNodeWithTag("oil_catalog_group_all_final_drive")
            .assertTextContains(finalDriveGroup)
            .assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Yamaha V-IXION 150").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Honda Genio").assertCountEquals(0)

        composeTestRule.onNodeWithTag("oil_catalog_list")
            .performScrollToNode(hasTestTag("oil_catalog_group_all_engine_20w40"))
        composeTestRule.onNodeWithTag("oil_catalog_group_all_engine_20w40")
            .assertTextContains(twentyW40Group)
            .assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_tire_info").performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.title_tire_information))
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("tire_info_front_size_$seededBikeId")
            .assertTextContains(context.getString(R.string.label_front_tire_size, "90/80-17 46S"))
        composeTestRule.onNodeWithTag("tire_info_rear_size_$seededBikeId")
            .assertTextContains(context.getString(R.string.label_rear_tire_size, "130/70-17 62S"))
        composeTestRule.onNodeWithTag("tire_information_list")
            .performScrollToNode(hasTestTag("tire_info_front_rating_$seededBikeId"))
        composeTestRule.onNodeWithTag("tire_info_front_rating_$seededBikeId")
            .assertTextContains(
                context.getString(
                    R.string.label_tire_rating_details,
                    "46S",
                    159,
                    180,
                    context.getString(R.string.label_tire_fitment_source_owner_confirmed)
                )
            )
        composeTestRule.onNodeWithTag("tire_info_rear_rating_$seededBikeId")
            .assertTextContains(
                context.getString(
                    R.string.label_tire_rating_details,
                    "62S",
                    265,
                    180,
                    context.getString(R.string.label_tire_fitment_source_product_listing)
                )
            )
        composeTestRule.onNodeWithTag("tire_information_list")
            .performScrollToNode(hasTestTag("tire_info_front_rating_$genioBikeId"))
        composeTestRule.onNodeWithTag("tire_info_front_rating_$genioBikeId")
            .assertTextContains(
                context.getString(
                    R.string.label_tire_rating_details,
                    "59J",
                    243,
                    100,
                    context.getString(R.string.label_tire_fitment_source_owner_manual)
                )
            )
        composeTestRule.onNodeWithTag("tire_info_rear_rating_$genioBikeId")
            .assertTextContains(
                context.getString(
                    R.string.label_tire_rating_details,
                    "64J",
                    280,
                    100,
                    context.getString(R.string.label_tire_fitment_source_owner_manual)
                )
            )
        composeTestRule.onNodeWithTag("tire_information_list")
            .performScrollToNode(hasTestTag("tire_catalog_rim_12"))
        composeTestRule.onNodeWithTag("tire_catalog_rim_12")
            .assertTextContains(genioTireGroup)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("tire_information_list")
            .performScrollToNode(hasText("Federal FT 293"))
        composeTestRule.onNodeWithText("Federal FT 293").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tire_information_list")
            .performScrollToNode(hasTestTag("tire_catalog_rim_17"))
        composeTestRule.onNodeWithTag("tire_catalog_rim_17")
            .assertTextContains(vixionTireGroup)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("tire_information_list")
            .performScrollToNode(hasTestTag("tire_catalog_pirelli_diablo_rosso_sport_vixion"))
        val mediumCompound = context.getString(
            R.string.label_tire_compound,
            context.getString(R.string.tire_compound_medium)
        )
        composeTestRule.onNodeWithTag(
            "tire_catalog_compound_pirelli_diablo_rosso_sport_vixion"
        ).assertTextContains(mediumCompound)
        val speedRating = context.getString(R.string.label_tire_speed_rating, "S", 180)
        composeTestRule.onNodeWithTag(
            "tire_catalog_speed_rating_pirelli_diablo_rosso_sport_vixion"
        ).assertTextContains(speedRating)
        composeTestRule.onNodeWithText(
            context.getString(
                R.string.label_source,
                context.getString(R.string.source_pirelli_listing)
            ),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("tire_information_list")
            .performScrollToNode(hasTestTag("tire_catalog_federal_ft_293_genio"))
        val hardCompound = context.getString(
            R.string.label_tire_compound,
            context.getString(R.string.tire_compound_hard)
        )
        composeTestRule.onNodeWithTag("tire_catalog_compound_federal_ft_293_genio")
            .assertTextContains(hardCompound)
        val federalSpeedRating = context.getString(R.string.label_tire_speed_rating, "J", 100)
        composeTestRule.onNodeWithTag("tire_catalog_speed_rating_federal_ft_293_genio")
            .assertTextContains(federalSpeedRating)
        composeTestRule.onAllNodesWithText(
            "Owner classification, not manufacturer data",
            useUnmergedTree = true
        ).assertCountEquals(0)
        composeTestRule.onAllNodesWithText(
            "Speed rating: not confirmed",
            useUnmergedTree = true
        ).assertCountEquals(0)
        composeTestRule.onNodeWithTag("tire_information_list")
            .performScrollToNode(hasText("Pirelli Diablo Rosso Sport"))
        composeTestRule.onNodeWithText("Pirelli Diablo Rosso Sport").assertIsDisplayed()

        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()
        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()
        assertTrue(
            composeTestRule.onAllNodesWithTag("tire_catalog_rim_12")
                .fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("btn_open_oil_catalog_$seededBikeId"))
        composeTestRule.onNodeWithTag("btn_open_oil_catalog_$seededBikeId").performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.section_oil_catalog))
            .assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.action_back))
            .performClick()

        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("btn_log_tire_change_profile_$seededBikeId"))
        composeTestRule.onNodeWithTag("btn_log_tire_change_profile_$seededBikeId")
            .performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.dialog_log_tire_change))
            .assertIsDisplayed()
    }

    @Test
    fun componentPanelShowsSpecificationAndManualSource() {
        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("motorcycle_detail_list")
            .performScrollToNode(hasTestTag("btn_open_components"))
        composeTestRule.onNodeWithTag("btn_open_components").performClick()
        composeTestRule.onNodeWithTag("motorcycle_detail_list")
            .performScrollToNode(hasTestTag("component_$sparkPlugRuleId"))
        composeTestRule.onNodeWithTag("component_$sparkPlugRuleId").performClick()

        composeTestRule.onNodeWithTag("component_specification").assertIsDisplayed()
        composeTestRule.onNodeWithTag("component_specification_source").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "NGK CR8E / DENSO U24ESR-N; spark plug gap 0.7-0.8 mm."
        ).assertIsDisplayed()
    }

    private fun app(): MotorcycleTrackerApp =
        composeTestRule.activity.applicationContext as MotorcycleTrackerApp
}
