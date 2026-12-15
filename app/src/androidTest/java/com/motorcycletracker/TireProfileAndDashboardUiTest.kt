package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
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
import com.motorcycletracker.data.repository.OdometerUpdateOutcome
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.domain.tire.TirePressureConverter
import com.motorcycletracker.domain.tire.TireScheduleEvaluator
import com.motorcycletracker.ui.education.EducationArticleIds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue
import java.time.LocalDate
import java.time.Period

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
                app.resetForAndroidTest()
                app.container.initializeM8Data()
                seededBikeId = createTestVixion(app)
                genioBikeId = createTestMotorcycle(app, MotorcycleModelIds.HONDA_GENIO_110)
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
            .performTextReplacement("18/23")
        composeTestRule.onNodeWithTag("btn_save_tire_dot_front").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app().container.database.motorcycleTireDao()
                        .getForMotorcycle(seededBikeId)
                        .any { it.position.name == "FRONT" && it.dotWeek == 18 && it.dotYear == 2023 }
                }
            }
        }
        composeTestRule.onNodeWithTag("profile_tire_front_dot_$seededBikeId")
            .assertIsDisplayed()
    }

    @Test
    fun editMotorcycleUsesAndUpdatesTheInstalledTireRecord() {
        val app = app()
        runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.motorcycleTireDao().insertAll(
                    listOf(
                        MotorcycleTireEntity(
                            motorcycleId = seededBikeId,
                            position = TirePosition.FRONT,
                            brand = "Old Tire",
                            model = "Old Road",
                            tireSize = "90/80-17",
                            dotWeek = 18,
                            dotYear = 2023,
                            installedAtOdometerKm = 10_000,
                            installedAtEpochMillis = 500L
                        )
                    )
                )
                assertTrue(
                    app.container.database.motorcycleTireDao()
                        .getForMotorcycle(seededBikeId)
                        .single { it.position == TirePosition.FRONT }
                        .brand == "Old Tire"
                )
            }
        }

        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("btn_motorcycle_more").performClick()
        composeTestRule.onNodeWithText(
            composeTestRule.activity.getString(R.string.action_edit)
        ).performClick()
        composeTestRule.onNodeWithTag("input_front_tire_brand")
            .performTextReplacement("Updated Tire")
        composeTestRule.onNodeWithTag("input_front_tire_model")
            .performTextReplacement("Updated Road")
        composeTestRule.onNodeWithTag("input_front_tire_size")
            .performTextReplacement("100/80-17")
        composeTestRule.onNodeWithTag("input_front_tire_dot")
            .performTextReplacement("20/24")
        composeTestRule.onNodeWithTag("btn_save_motorcycle").performScrollTo().performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            runBlocking {
                withContext(Dispatchers.IO) {
                    app.container.database.motorcycleTireDao()
                        .getForMotorcycle(seededBikeId)
                        .singleOrNull { it.position == TirePosition.FRONT }
                        ?.let {
                            it.brand == "Updated Tire" &&
                                it.model == "Updated Road" &&
                                it.tireSize == "100/80-17" &&
                                it.dotWeek == 20 &&
                                it.dotYear == 2024
                        } == true
                }
            }
        }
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
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()
        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("profile_tire_specs_9001"))
        composeTestRule.onNodeWithTag("profile_tire_front_size_9001")
            .assertTextContains(
                context.getString(R.string.label_front_tire_size, "90/80-17")
            )
        composeTestRule.onNodeWithTag("profile_tire_rear_size_9001")
            .assertTextContains(
                context.getString(R.string.label_rear_tire_size, "130/70-17")
            )
        composeTestRule.onNodeWithTag("profile_tire_front_rating_9001")
            .assertTextContains(
                context.getString(
                    R.string.label_tire_rating_details,
                    "46S",
                    159,
                    180,
                    context.getString(R.string.label_tire_fitment_source_owner_confirmed)
                )
            )
        composeTestRule.onNodeWithTag("profile_tire_rear_rating_9001")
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
    fun profileShowsInstalledTireSpecificationsAndLearnLinks() {
        val context = composeTestRule.activity
        val app = app()
        val front = MotorcycleTireEntity(
            motorcycleId = seededBikeId,
            position = TirePosition.FRONT,
            brand = "Pirelli",
            model = "Diablo Rosso Sport",
            tireSize = "90/90-17",
            dotWeek = 18,
            dotYear = 2023,
            installedAtOdometerKm = 12_000,
            installedAtEpochMillis = 1L
        )
        val rear = MotorcycleTireEntity(
            motorcycleId = seededBikeId,
            position = TirePosition.REAR,
            brand = "Pirelli",
            model = "Diablo Rosso Sport",
            tireSize = "100/80-17",
            dotWeek = 19,
            dotYear = 2023,
            installedAtOdometerKm = 13_000,
            installedAtEpochMillis = 2L
        )
        runBlocking {
            withContext(Dispatchers.IO) {
                app.container.database.motorcycleTireDao().insertAll(listOf(front, rear))
            }
        }

        composeTestRule.onNodeWithTag("tab_more").performClick()
        composeTestRule.onNodeWithTag("more_motorcycle_profile").performClick()
        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("profile_tire_specs_$seededBikeId"))

        composeTestRule.onNodeWithTag("profile_tire_front_product_$seededBikeId")
            .assertTextEquals(
                context.getString(R.string.profile_tire_product, "Pirelli Diablo Rosso Sport")
            )
        val dotStart = TireScheduleEvaluator.dotWeekStartDate(18, 2023)!!
        val dotAge = Period.between(dotStart, LocalDate.now())
        composeTestRule.onNodeWithTag("profile_tire_front_dot_$seededBikeId")
            .assertTextEquals(
                context.getString(
                    R.string.profile_tire_dot_age,
                    "18/23",
                    context.getString(R.string.profile_tire_age, dotAge.years, dotAge.months)
                )
            )
        composeTestRule.onNodeWithTag("profile_tire_front_installed_odometer_$seededBikeId")
            .assertTextEquals(
                context.getString(
                    R.string.profile_tire_installed_odometer,
                    context.getString(R.string.profile_tire_distance_value, 12_000)
                )
            )
        composeTestRule.onNodeWithTag("profile_tire_front_compound_$seededBikeId")
            .assertTextEquals(
                context.getString(
                    R.string.label_tire_compound,
                    context.getString(R.string.tire_compound_medium)
                )
            )
        composeTestRule.onNodeWithTag("profile_tire_front_compound_limit_$seededBikeId")
            .assertTextEquals(
                context.getString(
                    R.string.profile_tire_compound_limit,
                    context.getString(R.string.profile_tire_distance_value, 15_000)
                )
            )
        val pressureText = context.getString(
            R.string.profile_tire_pressure,
            context.getString(R.string.profile_tire_pressure_load_range, 0, 90),
            context.getString(
                R.string.label_tire_pressure_kpa_psi,
                175,
                TirePressureConverter.psiFromKpa(175)
            )
        )
        composeTestRule.onNodeWithTag("profile_tire_front_pressure_${seededBikeId}_vixion_0_90")
            .assertTextEquals(pressureText)
        composeTestRule.onNodeWithTag(
            "profile_tire_front_pressure_source_${seededBikeId}_vixion_0_90"
        ).assertTextEquals(
            context.getString(
                R.string.label_source,
                "Yamaha V-IXION Owner Manual 3C1-F8199-B3 (pp. 6-16, 8-2)"
            )
        )
        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("btn_profile_tire_learn_$seededBikeId"))
        composeTestRule.onNodeWithTag("btn_profile_tire_learn_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag(
            "profile_tire_learn_${EducationArticleIds.TIRE_RATINGS}_$seededBikeId"
        ).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag(
            "profile_tire_learn_${EducationArticleIds.TIRE_RATINGS}_$seededBikeId"
        ).performClick()
        composeTestRule.onNodeWithTag(
            "guide_article_title_${EducationArticleIds.TIRE_RATINGS}"
        ).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(
            context.getString(R.string.action_back)
        ).performClick()
        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("profile_tire_specs_$seededBikeId"))
        composeTestRule.onNodeWithTag("profile_tire_specs_$seededBikeId").assertIsDisplayed()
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
                val odometerUpdate = app.container.garageRepository.recordOdometerReading(
                    motorcycleId = seededBikeId,
                    newKm = 100_000,
                    recordedAtEpochMillis = 1_000L
                )
                assertTrue(odometerUpdate is OdometerUpdateOutcome.Updated)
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
        val vixionOilGroup = "10W-40"
        val twentyW40Group = "20W-40"
        val genioOilGroup = "10W-30"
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
            .performScrollToNode(hasTestTag("tire_catalog_pirelli_diablo_rosso_sport"))
        val mediumCompound = context.getString(
            R.string.label_tire_compound,
            context.getString(R.string.tire_compound_medium)
        )
        composeTestRule.onNodeWithTag(
            "tire_catalog_compound_pirelli_diablo_rosso_sport"
        ).assertTextContains(mediumCompound)
        composeTestRule.onNodeWithTag(
            "tire_catalog_speed_rating_pirelli_diablo_rosso_sport_0"
        ).assertTextEquals(
            context.getString(R.string.label_tire_speed_rating, "46S", 180)
        )
        composeTestRule.onNodeWithTag(
            "tire_catalog_speed_rating_pirelli_diablo_rosso_sport_1"
        ).assertTextEquals(
            context.getString(R.string.label_tire_speed_rating, "62S", 180)
        )
        composeTestRule.onNodeWithTag(
            "tire_catalog_source_pirelli_diablo_rosso_sport"
        ).assertTextEquals(
            context.getString(
                R.string.label_tire_catalog_source,
                "Pirelli Diablo Rosso Sport listing; front rating confirmed by owner"
            )
        )
        composeTestRule.onNodeWithTag("tire_information_list")
            .performScrollToNode(hasTestTag("tire_catalog_federal_ft_293"))
        val hardCompound = context.getString(
            R.string.label_tire_compound,
            context.getString(R.string.tire_compound_hard)
        )
        composeTestRule.onNodeWithTag("tire_catalog_compound_federal_ft_293")
            .assertTextContains(hardCompound)
        composeTestRule.onNodeWithTag("tire_catalog_speed_rating_federal_ft_293_0")
            .assertTextEquals(
                context.getString(R.string.label_tire_speed_rating, "59J", 100)
            )
        composeTestRule.onNodeWithTag("tire_catalog_speed_rating_federal_ft_293_1")
            .assertTextEquals(
                context.getString(R.string.label_tire_speed_rating, "64J", 100)
            )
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
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText(
                context.getString(R.string.dialog_log_tire_change)
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(context.getString(R.string.dialog_log_tire_change))
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_select_tire_catalog")
            .assertTextEquals(context.getString(R.string.label_manual_tire_entry))
    }

    @Test
    fun componentPanelShowsSpecificationAndManualSource() {
        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("motorcycle_detail_list", useUnmergedTree = true)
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

    @Test
    fun dashboardSummarizesOtherOverdueComponentsAndOpensComponents() {
        val context = composeTestRule.activity
        val app = app()
        runBlocking {
            withContext(Dispatchers.IO) {
                val database = app.container.database
                val bike = database.motorcycleDao().getAll().single { it.id == seededBikeId }
                val ruleDao = database.maintenanceDao()
                val rules = ruleDao.getRulesForMotorcycle(seededBikeId)
                val engineOil = rules.single { it.componentName == "Engine Oil" }
                val oilFilter = rules.single { it.componentName == "Oil Filter Element" }
                val sparkPlug = rules.single { it.componentName == "Spark Plug" }
                val overdueElapsedKm = maxOf(
                    sparkPlug.intervalKm ?: 0,
                    sparkPlug.limitKm ?: 0
                ) + 1

                ruleDao.updateRule(
                    engineOil.copy(
                        baselineOdometerKm = bike.currentOdometerKm,
                        baselineDateEpochMillis = System.currentTimeMillis()
                    )
                )
                ruleDao.updateRule(
                    oilFilter.copy(baselineOdometerKm = bike.currentOdometerKm)
                )
                ruleDao.updateRule(
                    sparkPlug.copy(
                        baselineOdometerKm = bike.currentOdometerKm - overdueElapsedKm
                    )
                )
            }
        }

        composeTestRule.onNodeWithTag("bike_card_$seededBikeId").performClick()
        composeTestRule.onNodeWithTag("dashboard_other_components_summary")
            .assertIsDisplayed()
            .assertTextContains(context.getString(R.string.status_overdue), substring = true)
            .performClick()
        composeTestRule.onNodeWithTag("text_components_title").assertIsDisplayed()
    }

    private fun app(): MotorcycleTrackerApp =
        composeTestRule.activity.applicationContext as MotorcycleTrackerApp
}
