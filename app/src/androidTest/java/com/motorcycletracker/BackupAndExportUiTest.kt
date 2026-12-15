package com.motorcycletracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.motorcycletracker.data.backup.LocalBackupRepository
import com.motorcycletracker.data.backup.AppBackupSnapshot
import com.motorcycletracker.data.backup.BackupMotorcycle
import com.motorcycletracker.data.backup.BackupMotorcycleTire
import com.motorcycletracker.data.backup.BackupReminderSettings
import com.motorcycletracker.data.backup.BackupValidationResult
import com.motorcycletracker.data.backup.BackupValidator
import com.motorcycletracker.data.backup.RestoreMode
import com.motorcycletracker.data.backup.RestoreOutcome
import com.motorcycletracker.data.local.AppDatabase
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.LicenseEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.preferences.ReminderSettings
import com.motorcycletracker.data.preferences.ReminderSettingsSource
import com.motorcycletracker.data.repository.AddRuleOutcome
import com.motorcycletracker.data.repository.LocalGarageRepository
import com.motorcycletracker.data.repository.LocalMaintenanceRepository
import com.motorcycletracker.data.repository.NewMotorcycleInput
import com.motorcycletracker.data.repository.RoomTransactionRunner
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.ui.backup.BackupAndExportScreen
import com.motorcycletracker.ui.backup.BackupAndExportViewModel
import com.motorcycletracker.ui.theme.MotorcycleMaintenanceTrackerTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class BackupAndExportUiTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: AppDatabase
    private lateinit var backupRepository: LocalBackupRepository
    private lateinit var garageRepository: LocalGarageRepository
    private lateinit var maintenanceRepository: LocalMaintenanceRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        runBlocking {
            database.motorcycleModelDao().insertModels(MotorcycleModelCatalog.models)
            database.motorcycleModelDao().insertTemplates(MotorcycleModelCatalog.templates)
        }
        val txRunner = RoomTransactionRunner(database)
        garageRepository = LocalGarageRepository(
            motorcycleDao = database.motorcycleDao(),
            odometerDao = database.odometerDao(),
            transactionRunner = txRunner,
            maintenanceDao = database.maintenanceDao(),
            motorcycleModelDao = database.motorcycleModelDao(),
            motorcycleTireDao = database.motorcycleTireDao()
        )
        maintenanceRepository = LocalMaintenanceRepository(
            motorcycleDao = database.motorcycleDao(),
            maintenanceDao = database.maintenanceDao(),
            transactionRunner = txRunner
        )
        val settingsState = MutableStateFlow(ReminderSettings())
        val settingsSource = object : ReminderSettingsSource {
            override val settingsFlow: StateFlow<ReminderSettings> = settingsState.asStateFlow()
            override fun currentSettings(): ReminderSettings = settingsState.value
            override fun setMaintenanceRemindersEnabled(enabled: Boolean) {
                settingsState.value = settingsState.value.copy(maintenanceRemindersEnabled = enabled)
            }
            override fun setOdometerRemindersEnabled(enabled: Boolean) {
                settingsState.value = settingsState.value.copy(odometerRemindersEnabled = enabled)
            }
            override fun setOdometerReminderIntervalDays(days: Int) {
                settingsState.value = settingsState.value.copy(odometerReminderIntervalDays = days)
            }
            override fun setMaintenanceRemindersPreference(enabled: Boolean?) {
                settingsState.value = settingsState.value.copy(
                    maintenanceRemindersEnabled = enabled ?: true,
                    maintenanceRemindersPreference = enabled
                )
            }
            override fun setOdometerRemindersPreference(enabled: Boolean?) {
                settingsState.value = settingsState.value.copy(
                    odometerRemindersEnabled = enabled ?: true,
                    odometerRemindersPreference = enabled
                )
            }
            override fun setOdometerReminderIntervalPreference(days: Int?) {
                settingsState.value = settingsState.value.copy(
                    odometerReminderIntervalDays =
                        days ?: ReminderSettings.DEFAULT_ODOMETER_INTERVAL_DAYS,
                    odometerReminderIntervalPreference = days
                )
            }
            override fun setDueSoonKmThreshold(km: Int?) {
                settingsState.value = settingsState.value.copy(
                    dueSoonKmThreshold = km ?: ReminderSettings().dueSoonKmThreshold,
                    dueSoonKmPreference = km
                )
            }
            override fun setDueSoonDaysThreshold(days: Int?) {
                settingsState.value = settingsState.value.copy(
                    dueSoonDaysThreshold = days ?: ReminderSettings().dueSoonDaysThreshold,
                    dueSoonDaysPreference = days
                )
            }
            override fun setLanguage(languageTag: String?) {
                settingsState.value = settingsState.value.copy(languagePreferenceTag = languageTag)
            }
        }
        backupRepository = LocalBackupRepository(
            motorcycleDao = database.motorcycleDao(),
            motorcycleTireDao = database.motorcycleTireDao(),
            odometerDao = database.odometerDao(),
            maintenanceDao = database.maintenanceDao(),
            oilProductDao = database.oilProductDao(),
            licenseDao = database.licenseDao(),
            personalPreferencesDao = database.personalPreferencesDao(),
            templatesForModel = { modelId ->
                database.motorcycleModelDao().getTemplates(modelId)
            },
            transactionRunner = txRunner,
            reminderSettingsSource = settingsSource
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun restoreFlow_rejectsInvalidJson_showsPreviewAndBackupFirstThenReplacesAndExportsCsv() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val validSnapshotJson = runBlocking {
            val bikeId = garageRepository.addMotorcycle(
                NewMotorcycleInput(
                    name = "Synthetic Vixion",
                    brand = "Yamaha",
                    model = "Vixion",
                    year = 2021,
                    initialOdometerKm = 12_000
                )
            )
            val ruleOutcome = maintenanceRepository.addRule(
                MaintenanceRuleEntity(
                    motorcycleId = bikeId,
                    componentName = "Engine Oil",
                    activityType = ActivityType.REPLACEMENT,
                    intervalType = IntervalType.HYBRID,
                    intervalKm = 2_000,
                    intervalDays = 60,
                    source = ScheduleSource.GENERIC,
                    baselineOdometerKm = 12_000,
                    baselineDateEpochMillis = 10_000L
                )
            ) as AddRuleOutcome.Added
            maintenanceRepository.recordReplacement(
                motorcycleId = bikeId,
                ruleId = ruleOutcome.ruleId,
                componentName = "Engine Oil",
                odometerKm = 12_200,
                performedAtEpochMillis = 20_000L,
                expenseTitle = "Synthetic Oil Product",
                expenseAmountIdr = 25_000L
            )
            val json = backupRepository.exportBackupJson(nowEpochMillis = 1_704_067_200_000L)

            // Add an extra bike that should be backed up when requested, then wiped on restore.
            garageRepository.addMotorcycle(
                NewMotorcycleInput(
                    name = "Motor Sementara",
                    brand = "Honda",
                    model = "Genio",
                    year = 2022,
                    initialOdometerKm = 1_000
                )
            )
            json
        }

        var nextJsonToPick = "{malformed json"
        var capturedBackupBeforeRestore = ""
        var capturedCsv = ""

        val viewModel = BackupAndExportViewModel(backupRepository)
        composeTestRule.setContent {
            MotorcycleMaintenanceTrackerTheme {
                BackupAndExportScreen(
                    viewModel = viewModel,
                    onNavigateBack = {},
                    onLaunchCreateJson = { _, onResult ->
                        onResult { json -> capturedBackupBeforeRestore = json }
                    },
                    onLaunchOpenJson = { onResult ->
                        onResult { nextJsonToPick }
                    },
                    onLaunchCreateCsv = { _, onResult ->
                        onResult { csv -> capturedCsv = csv }
                    }
                )
            }
        }

        // 1. Malformed JSON is rejected cleanly without opening the confirmation dialog.
        composeTestRule.onNodeWithTag("btn_choose_restore_json").performScrollTo().performClick()
        composeTestRule.waitUntil(5_000L) {
            composeTestRule.onAllNodesWithTag("card_backup_status").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule
            .onNodeWithText(context.getString(R.string.error_backup_validation_header))
            .assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithTag("dialog_confirm_restore").fetchSemanticsNodes().isEmpty()
        )

        // 2. Valid JSON opens confirmation dialog with summary preview.
        nextJsonToPick = validSnapshotJson
        composeTestRule.onNodeWithTag("btn_choose_restore_json").performScrollTo().performClick()
        composeTestRule.waitUntil(5_000L) {
            composeTestRule.onAllNodesWithTag("dialog_confirm_restore").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("txt_restore_summary").assertIsDisplayed()
        composeTestRule.onNodeWithTag("restore_mode_my_data")
            .assertIsDisplayed()
            .assertIsSelected()
        composeTestRule.onNodeWithTag("restore_mode_complete").performClick()
        composeTestRule.onNodeWithTag("restore_mode_complete").assertIsSelected()
        composeTestRule.onNodeWithTag("restore_mode_my_data").assertIsNotSelected()

        // 3. "Backup Current Data First" saves both bikes without dismissing dialog.
        composeTestRule.onNodeWithTag("btn_backup_current_first").performClick()
        composeTestRule.waitUntil(5_000L) {
            composeTestRule.onAllNodesWithTag("txt_restore_backup_first_done").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("card_backup_status")
            .assertIsDisplayed()
        assertTrue(capturedBackupBeforeRestore.contains("Motor Sementara"))
        assertTrue(capturedBackupBeforeRestore.contains("Synthetic Vixion"))

        // 4. Confirming restore replaces DB atomically with zero merge.
        composeTestRule.onNodeWithTag("btn_confirm_replace_all").performClick()
        composeTestRule.waitUntil(5_000L) {
            composeTestRule.onAllNodesWithText(
                context.getString(
                    R.string.msg_restore_success,
                    1,
                    1,
                    1,
                    context.getString(R.string.restore_mode_complete)
                )
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("dialog_confirm_restore").assertDoesNotExist()

        runBlocking {
            val bikes = database.motorcycleDao().getAll()
            assertEquals(1, bikes.size)
            assertTrue(bikes.any { it.name == "Synthetic Vixion" })
            assertEquals(0, bikes.count { it.modelId == "honda_genio_110" })
            assertFalse(bikes.any { it.name == "Motor Sementara" })
        }

        // 5. CSV export reflects restored maintenance and linked expense without double counting.
        composeTestRule.onNodeWithTag("btn_export_csv").performScrollTo().performClick()
        composeTestRule.waitUntil(5_000L) {
            capturedCsv.isNotBlank()
        }
        assertTrue(capturedCsv.contains("MAINTENANCE,Synthetic Vixion"))
        assertTrue(capturedCsv.contains(",25000,"))
        assertFalse(capturedCsv.contains("Motor Sementara"))
    }

    @Test
    fun restorePreservesTireDotCodesFromBackup() = runBlocking {
        val snapshot = AppBackupSnapshot(
            schemaVersion = AppBackupSnapshot.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMillis = 100L,
            motorcycles = listOf(
                BackupMotorcycle(
                    id = 77L,
                    name = "Genio backup",
                    brand = "Honda",
                    model = "Genio",
                    currentOdometerKm = 0,
                    modelId = "honda_genio_110",
                    createdAtEpochMillis = 1L,
                    updatedAtEpochMillis = 1L,
                    tires = listOf(
                        BackupMotorcycleTire(
                            id = 771L,
                            position = TirePosition.FRONT,
                            brand = "Federal",
                            model = "FT 293",
                            tireSize = "100/90-12 59J",
                            dotWeek = 7,
                            dotYear = 2021
                        ),
                        BackupMotorcycleTire(
                            id = 772L,
                            position = TirePosition.REAR,
                            brand = "Federal",
                            model = "FT 293",
                            tireSize = "110/90-12 64J",
                            dotWeek = 8,
                            dotYear = 2021
                        )
                    )
                )
            ),
            odometerEntries = emptyList(),
            maintenanceRules = emptyList(),
            maintenanceRecords = emptyList(),
            expenses = emptyList(),
            reminderSettings = BackupReminderSettings(true, true, 14)
        )

        val outcome = backupRepository.restoreFromSnapshot(snapshot, RestoreMode.COMPLETE)

        assertTrue(outcome is RestoreOutcome.Restored)
        val restoredTires = database.motorcycleTireDao().getForMotorcycle(77L)
        assertEquals(7, restoredTires.single { it.position == TirePosition.FRONT }.dotWeek)
        assertEquals(2021, restoredTires.single { it.position == TirePosition.FRONT }.dotYear)
        assertEquals(8, restoredTires.single { it.position == TirePosition.REAR }.dotWeek)
        assertEquals(2021, restoredTires.single { it.position == TirePosition.REAR }.dotYear)
    }

    @Test
    fun restoringV4BackupWithoutLicensesPreservesExistingLicenseDocuments() = runBlocking {
        val existingLicense = LicenseEntity(
            id = database.licenseDao().insert(
                LicenseEntity(
                    holderName = "Test Holder",
                    licenseType = "C",
                    expiryDate = "2030-05-10",
                    notes = "Retain on older restore",
                    createdAt = 10L,
                    updatedAt = 20L
                )
            ),
            holderName = "Test Holder",
            licenseType = "C",
            expiryDate = "2030-05-10",
            notes = "Retain on older restore",
            createdAt = 10L,
            updatedAt = 20L
        )
        val v4BackupJson = """
            {
              "schemaVersion": 4,
              "exportedAtEpochMillis": 100,
              "motorcycles": [],
              "odometerEntries": [],
              "maintenanceRules": [],
              "maintenanceRecords": [],
              "expenses": [],
              "reminderSettings": {
                "maintenanceRemindersEnabled": true,
                "odometerRemindersEnabled": true,
                "odometerReminderIntervalDays": 14
              }
            }
        """.trimIndent()

        val valid = backupRepository.validateBackupJson(v4BackupJson)
            as BackupValidationResult.Valid
        assertTrue(valid.snapshot.licenses.isEmpty())
        val restored = backupRepository.restoreFromSnapshot(valid.snapshot, RestoreMode.COMPLETE)

        assertTrue(restored is RestoreOutcome.Restored)
        assertEquals(listOf(existingLicense), database.licenseDao().getAll())
    }
}
