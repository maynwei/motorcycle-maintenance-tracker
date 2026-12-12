package com.motorcycletracker

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.motorcycletracker.data.backup.BackupValidationResult
import com.motorcycletracker.data.backup.LocalBackupRepository
import com.motorcycletracker.data.backup.RestoreOutcome
import com.motorcycletracker.data.local.AppDatabase
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.data.preferences.ReminderSettings
import com.motorcycletracker.data.preferences.ReminderSettingsSource
import com.motorcycletracker.data.preferences.GenioSeedMarker
import com.motorcycletracker.data.repository.AddRuleOutcome
import com.motorcycletracker.data.repository.LocalGarageRepository
import com.motorcycletracker.data.repository.LocalMaintenanceRepository
import com.motorcycletracker.data.repository.NewMotorcycleInput
import com.motorcycletracker.data.repository.OdometerRejectionReason
import com.motorcycletracker.data.repository.OdometerUpdateOutcome
import com.motorcycletracker.data.repository.RecordMaintenanceOutcome
import com.motorcycletracker.data.repository.RoomTransactionRunner
import com.motorcycletracker.data.seed.M8DataInitializer
import com.motorcycletracker.data.seed.M8SeedCatalog
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.data.seed.MotorcycleModelIds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumentation tests verifying Room schema, enum converters, cascading deletes,
 * and transactional odometer auditing on SQLite.
 */
@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: LocalGarageRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LocalGarageRepository(
            motorcycleDao = database.motorcycleDao(),
            odometerDao = database.odometerDao(),
            transactionRunner = RoomTransactionRunner(database),
            maintenanceDao = database.maintenanceDao(),
            motorcycleModelDao = database.motorcycleModelDao(),
            motorcycleTireDao = database.motorcycleTireDao()
        )
    }

    private fun createM8DataInitializer(
        marker: GenioSeedMarker = TestGenioSeedMarker()
    ) = M8DataInitializer(
        motorcycleDao = database.motorcycleDao(),
        odometerDao = database.odometerDao(),
        maintenanceDao = database.maintenanceDao(),
        oilProductDao = database.oilProductDao(),
        motorcycleModelDao = database.motorcycleModelDao(),
        transactionRunner = RoomTransactionRunner(database),
        garageRepository = repository,
        genioSeedMarker = marker
    )

    @Test
    fun initializerMigratesOnlyLegacyGenioFitmentReferences() = runTest {
        val initializer = createM8DataInitializer()
        initializer.initialize(nowEpochMillis = 1L)
        val sqlite = database.openHelper.writableDatabase
        sqlite.execSQL(
            "UPDATE motorcycle_models SET specificationReference = ? WHERE id = ?",
            arrayOf(
                MotorcycleModelCatalog.LEGACY_GENIO_MODEL_SPECIFICATION_REFERENCE,
                MotorcycleModelIds.HONDA_GENIO_110
            )
        )
        sqlite.execSQL(
            "UPDATE maintenance_component_templates SET specificationText = ? " +
                "WHERE modelId = ? AND componentKey = ?",
            arrayOf(
                MotorcycleModelCatalog.LEGACY_GENIO_TIRE_SPECIFICATION,
                MotorcycleModelIds.HONDA_GENIO_110,
                "tires"
            )
        )

        initializer.initialize(nowEpochMillis = 2L)
        assertEquals(
            MotorcycleModelCatalog.GENIO_MODEL_SPECIFICATION_REFERENCE,
            database.motorcycleModelDao().getById(MotorcycleModelIds.HONDA_GENIO_110)
                ?.specificationReference
        )
        assertEquals(
            MotorcycleModelCatalog.GENIO_TIRE_SPECIFICATION,
            database.motorcycleModelDao().getTemplates(MotorcycleModelIds.HONDA_GENIO_110)
                .single { it.componentKey == "tires" }
                .specificationText
        )

        sqlite.execSQL(
            "UPDATE motorcycle_models SET specificationReference = ? WHERE id = ?",
            arrayOf("Owner-edited fitment reference", MotorcycleModelIds.HONDA_GENIO_110)
        )
        sqlite.execSQL(
            "UPDATE maintenance_component_templates SET specificationText = ? " +
                "WHERE modelId = ? AND componentKey = ?",
            arrayOf("Owner-edited tire note", MotorcycleModelIds.HONDA_GENIO_110, "tires")
        )
        initializer.initialize(nowEpochMillis = 3L)

        assertEquals(
            "Owner-edited fitment reference",
            database.motorcycleModelDao().getById(MotorcycleModelIds.HONDA_GENIO_110)
                ?.specificationReference
        )
        assertEquals(
            "Owner-edited tire note",
            database.motorcycleModelDao().getTemplates(MotorcycleModelIds.HONDA_GENIO_110)
                .single { it.componentKey == "tires" }
                .specificationText
        )
    }

    @Test
    fun initializerDefaultsGenioFinalDriveOilIdempotentlyWithoutChangingOwnerSelection() = runTest {
        val initializer = createM8DataInitializer()
        initializer.initialize(nowEpochMillis = 1_000L)

        val genio = database.motorcycleDao().getAll()
            .single { it.modelId == MotorcycleModelIds.HONDA_GENIO_110 }
        val vixion = database.motorcycleDao().getAll()
            .single { it.modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1 }
        assertEquals("castrol_scooter_gear_oil", genio.selectedFinalDriveOilProductId)
        assertNull(vixion.selectedFinalDriveOilProductId)

        database.motorcycleDao().update(genio.copy(selectedFinalDriveOilProductId = null))
        initializer.seedGenioAfterRestore(nowEpochMillis = 2_000L)
        val refreshed = database.motorcycleDao().getById(genio.id)!!
        assertEquals("castrol_scooter_gear_oil", refreshed.selectedFinalDriveOilProductId)

        database.motorcycleDao().update(
            refreshed.copy(selectedFinalDriveOilProductId = "owner-selected-oil")
        )
        initializer.seedGenioAfterRestore(nowEpochMillis = 3_000L)
        assertEquals(
            "owner-selected-oil",
            database.motorcycleDao().getById(genio.id)!!.selectedFinalDriveOilProductId
        )
    }

    @Test
    fun initializerMigratesGenioEngineOilTimeAxisOnlyWhileStillDefault() = runTest {
        val initializer = createM8DataInitializer()
        initializer.initialize(nowEpochMillis = 1_000L)
        val genio = database.motorcycleDao().getAll()
            .single { it.modelId == MotorcycleModelIds.HONDA_GENIO_110 }
        val engineOilRule = database.maintenanceDao().getRulesForMotorcycle(genio.id)
            .single { it.componentName == "Engine Oil" }

        database.maintenanceDao().updateRule(
            engineOilRule.copy(intervalType = IntervalType.DISTANCE, intervalDays = null)
        )
        database.openHelper.writableDatabase.execSQL(
            "UPDATE maintenance_component_templates SET intervalType = 'DISTANCE', intervalDays = NULL " +
                "WHERE modelId = ? AND componentKey = 'engine_oil'",
            arrayOf(MotorcycleModelIds.HONDA_GENIO_110)
        )
        initializer.initialize(nowEpochMillis = 2_000L)

        val migratedRule = database.maintenanceDao().getRulesForMotorcycle(genio.id)
            .single { it.componentName == "Engine Oil" }
        val migratedTemplate = database.motorcycleModelDao()
            .getTemplates(MotorcycleModelIds.HONDA_GENIO_110)
            .single { it.componentKey == "engine_oil" }
        assertEquals(IntervalType.HYBRID, migratedRule.intervalType)
        assertEquals(120, migratedRule.intervalDays)
        assertEquals(IntervalType.HYBRID, migratedTemplate.intervalType)
        assertEquals(120, migratedTemplate.intervalDays)

        database.maintenanceDao().updateRule(migratedRule.copy(intervalDays = 90))
        database.openHelper.writableDatabase.execSQL(
            "UPDATE maintenance_component_templates SET intervalDays = 90 " +
                "WHERE modelId = ? AND componentKey = 'engine_oil'",
            arrayOf(MotorcycleModelIds.HONDA_GENIO_110)
        )
        initializer.initialize(nowEpochMillis = 3_000L)
        assertEquals(
            90,
            database.maintenanceDao().getRulesForMotorcycle(genio.id)
                .single { it.componentName == "Engine Oil" }.intervalDays
        )
        assertEquals(
            90,
            database.motorcycleModelDao().getTemplates(MotorcycleModelIds.HONDA_GENIO_110)
                .single { it.componentKey == "engine_oil" }.intervalDays
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndCascadeDelete_handlesRulesRecordsAndExpenses() = runTest {
        val motorcycleDao = database.motorcycleDao()
        val maintenanceDao = database.maintenanceDao()

        val bikeId = motorcycleDao.insert(
            MotorcycleEntity(
                name = "Vixion 2011",
                brand = "Yamaha",
                model = "Vixion",
                year = 2011,
                variant = null,
                isVariantConfirmed = false,
                currentOdometerKm = 40_000,
                hasUnknownServiceHistory = true,
                createdAtEpochMillis = 1_000L,
                updatedAtEpochMillis = 1_000L
            )
        )

        val ruleId = maintenanceDao.insertRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Engine Oil",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.HYBRID,
                intervalKm = 2_000,
                intervalDays = 60,
                source = ScheduleSource.GENERIC,
                sourceReference = "Generic 4-stroke commuter interval",
                baselineOdometerKm = null,
                baselineDateEpochMillis = null
            )
        )

        val recordId = maintenanceDao.insertRecord(
            MaintenanceRecordEntity(
                motorcycleId = bikeId,
                ruleId = ruleId,
                componentName = "Brake Pad Check",
                activityType = ActivityType.INSPECTION,
                performedAtEpochMillis = 2_000L,
                odometerKm = 40_000,
                inspectionOutcome = InspectionOutcome.REPLACE_REQUIRED,
                notes = "Pad worn thin"
            )
        )

        maintenanceDao.insertExpense(
            ExpenseEntity(
                motorcycleId = bikeId,
                maintenanceRecordId = recordId,
                title = "Inspection fee",
                amountIdr = 25_000L,
                incurredAtEpochMillis = 2_000L,
                category = "Inspection"
            )
        )

        val rules = maintenanceDao.getRulesForMotorcycle(bikeId)
        val records = maintenanceDao.getRecordsForMotorcycle(bikeId)
        val expenses = maintenanceDao.getExpensesForMotorcycle(bikeId)

        assertEquals(1, rules.size)
        assertEquals(ScheduleSource.GENERIC, rules.first().source)
        assertNull(rules.first().baselineOdometerKm)
        assertEquals(InspectionOutcome.REPLACE_REQUIRED, records.first().inspectionOutcome)
        assertEquals(25_000L, expenses.first().amountIdr)

        motorcycleDao.deleteById(bikeId)

        assertTrue(maintenanceDao.getRulesForMotorcycle(bikeId).isEmpty())
        assertTrue(maintenanceDao.getRecordsForMotorcycle(bikeId).isEmpty())
        assertTrue(maintenanceDao.getExpensesForMotorcycle(bikeId).isEmpty())
    }

    @Test
    fun garageRepository_persistsAndAuditsOdometerInRoomTransaction() = runTest {
        val bikeId = repository.addMotorcycle(
            input = NewMotorcycleInput(
                name = "Genio Harian",
                brand = "Honda",
                model = "Genio",
                year = 2022,
                isVariantConfirmed = false,
                initialOdometerKm = 15_000,
                hasUnknownServiceHistory = true
            ),
            recordedAtEpochMillis = 1_000L
        )

        val rejected = repository.recordOdometerReading(bikeId, 14_800, 2_000L)
        assertEquals(
            OdometerUpdateOutcome.Rejected(OdometerRejectionReason.DECREASE_NOT_ALLOWED),
            rejected
        )

        val updated = repository.recordOdometerReading(bikeId, 15_450, 3_000L)
        assertTrue(updated is OdometerUpdateOutcome.Updated)

        val corrected = repository.correctOdometerReading(
            motorcycleId = bikeId,
            correctedKm = 15_150,
            reason = "Salah baca angka ratusan",
            recordedAtEpochMillis = 4_000L
        )
        assertTrue(corrected is OdometerUpdateOutcome.Updated)

        val savedBike = database.motorcycleDao().getById(bikeId)!!
        val history = repository.observeOdometerHistory(bikeId).first()

        assertEquals(15_150, savedBike.currentOdometerKm)
        assertEquals(3, history.size)
        assertTrue(history.first().isCorrection)
        assertEquals(15_450, history.first().previousReadingKm)
        assertEquals("Salah baca angka ratusan", history.first().correctionReason)
    }

    @Test
    fun maintenanceRepository_separatesReplacementResetFromInspectionInRoom() = runTest {
        val maintenanceRepository = LocalMaintenanceRepository(
            motorcycleDao = database.motorcycleDao(),
            maintenanceDao = database.maintenanceDao(),
            transactionRunner = RoomTransactionRunner(database)
        )

        val bikeId = repository.addMotorcycle(
            input = NewMotorcycleInput(
                name = "Vixion",
                brand = "Yamaha",
                model = "Vixion",
                year = 2011,
                isVariantConfirmed = false,
                initialOdometerKm = 40_000
            ),
            recordedAtEpochMillis = 1_000L
        )

        val rejected = maintenanceRepository.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Engine Oil",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 2_000,
                source = ScheduleSource.MANUFACTURER,
                sourceReference = null
            )
        )
        assertTrue(rejected is AddRuleOutcome.Rejected)

        val addedRule = maintenanceRepository.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Engine Oil",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.HYBRID,
                intervalKm = 2_000,
                intervalDays = 60,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 38_000,
                baselineDateEpochMillis = 10_000L
            )
        ) as AddRuleOutcome.Added

        val inspectionResult = maintenanceRepository.recordInspection(
            motorcycleId = bikeId,
            ruleId = addedRule.ruleId,
            componentName = "Engine Oil",
            odometerKm = 40_100,
            performedAtEpochMillis = 50_000L,
            outcome = InspectionOutcome.REPLACE_REQUIRED
        )
        assertTrue(inspectionResult is RecordMaintenanceOutcome.Recorded)

        val ruleAfterInspection = database.maintenanceDao().getRuleById(addedRule.ruleId)!!
        assertEquals(38_000, ruleAfterInspection.baselineOdometerKm)
        assertEquals(10_000L, ruleAfterInspection.baselineDateEpochMillis)

        val replacementResult = maintenanceRepository.recordReplacement(
            motorcycleId = bikeId,
            ruleId = addedRule.ruleId,
            componentName = "Engine Oil",
            odometerKm = 40_200,
            performedAtEpochMillis = 60_000L
        )
        assertTrue(replacementResult is RecordMaintenanceOutcome.Recorded)

        val ruleAfterReplacement = database.maintenanceDao().getRuleById(addedRule.ruleId)!!
        assertEquals(40_200, ruleAfterReplacement.baselineOdometerKm)
        assertEquals(60_000L, ruleAfterReplacement.baselineDateEpochMillis)
    }

    @Test
    fun backupExportAndRestore_replacesAllRoomTablesWithoutMerging() = runTest {
        val settingsState = MutableStateFlow(ReminderSettings())
        var syncedSettings: ReminderSettings? = null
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
        }
        val backupRepository = LocalBackupRepository(
            motorcycleDao = database.motorcycleDao(),
            motorcycleTireDao = database.motorcycleTireDao(),
            odometerDao = database.odometerDao(),
            maintenanceDao = database.maintenanceDao(),
            oilProductDao = database.oilProductDao(),
            licenseDao = database.licenseDao(),
            templatesForModel = { modelId ->
                database.motorcycleModelDao().getTemplates(modelId)
            },
            transactionRunner = RoomTransactionRunner(database),
            reminderSettingsSource = settingsSource,
            onReminderSettingsRestored = { syncedSettings = it }
        )

        val maintenanceRepository = LocalMaintenanceRepository(
            motorcycleDao = database.motorcycleDao(),
            maintenanceDao = database.maintenanceDao(),
            transactionRunner = RoomTransactionRunner(database)
        )

        settingsSource.setOdometerReminderIntervalDays(7)
        val vixionId = repository.addMotorcycle(
            NewMotorcycleInput(
                name = "Vixion 3C1",
                brand = "Yamaha",
                model = "Vixion",
                year = 2010,
                initialOdometerKm = 40_000
            )
        )
        val ruleAdded = maintenanceRepository.addRule(
            MaintenanceRuleEntity(
                motorcycleId = vixionId,
                componentName = "Engine Oil",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.HYBRID,
                intervalKm = 2_000,
                intervalDays = 60,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 40_000,
                baselineDateEpochMillis = 10_000L
            )
        ) as AddRuleOutcome.Added
        maintenanceRepository.recordReplacement(
            motorcycleId = vixionId,
            ruleId = ruleAdded.ruleId,
            componentName = "Engine Oil",
            odometerKm = 40_500,
            performedAtEpochMillis = 20_000L,
            expenseTitle = "Yamahalube Super Sport",
            expenseAmountIdr = 92_000L
        )

        val backupJson = backupRepository.exportBackupJson(nowEpochMillis = 123_456L)

        // Mutate database after backup with an unrelated second bike & changed settings.
        repository.addMotorcycle(
            NewMotorcycleInput(
                name = "Temp Bike To Overwrite",
                brand = "Honda",
                model = "Genio",
                year = 2022,
                initialOdometerKm = 1_500
            )
        )
        settingsSource.setMaintenanceRemindersEnabled(false)
        settingsSource.setOdometerReminderIntervalDays(30)
        assertEquals(2, database.motorcycleDao().getAll().size)

        val valid = backupRepository.validateBackupJson(backupJson) as BackupValidationResult.Valid
        val outcome = backupRepository.restoreFromSnapshot(valid.snapshot)
        assertTrue(outcome is RestoreOutcome.Restored)

        // All Room tables and reminder settings must match the backup with zero leftover merged rows.
        val bikesAfterRestore = database.motorcycleDao().getAll()
        assertEquals(1, bikesAfterRestore.size)
        assertEquals("Vixion 3C1", bikesAfterRestore.single().name)
        assertEquals(1, database.odometerDao().getAllEntries().size)
        assertEquals(1, database.maintenanceDao().getAllRules().size)
        assertEquals(1, database.maintenanceDao().getAllRecords().size)
        assertEquals(1, database.maintenanceDao().getAllExpenses().size)
        assertEquals(92_000L, database.maintenanceDao().getAllExpenses().single().amountIdr)
        assertTrue(settingsSource.currentSettings().maintenanceRemindersEnabled)
        assertEquals(7, settingsSource.currentSettings().odometerReminderIntervalDays)
        assertEquals(settingsSource.currentSettings(), syncedSettings)

        // Reject invalid snapshot without corrupting restored SQLite data.
        val rejected = backupRepository.restoreFromSnapshot(
            valid.snapshot.copy(schemaVersion = 999)
        )
        assertTrue(rejected is RestoreOutcome.Rejected)
        assertFalse(database.motorcycleDao().getAll().isEmpty())
    }

    @Test
    fun m8InitializerSeedsCatalogOnceAndResetPreservesOtherMotorcycles() = runTest {
        val initializer = createM8DataInitializer()

        initializer.initialize(nowEpochMillis = 1_000L)
        val motorcycles = database.motorcycleDao().getAll()
        assertEquals(2, motorcycles.size)
        val seeded = motorcycles.single { it.modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1 }
        assertEquals("3C1 V-IXION 150", seeded.model)
        assertEquals("yamaha_vixion_3c1", seeded.modelId)
        assertEquals(100_000, seeded.currentOdometerKm)
        val genio = motorcycles.single { it.modelId == MotorcycleModelIds.HONDA_GENIO_110 }
        assertEquals(0, genio.currentOdometerKm)
        assertTrue(genio.hasUnknownServiceHistory)
        assertTrue(genio.notes!!.contains("Odometer belum diisi"))
        assertEquals("castrol_power1_matic_10w30", genio.selectedOilProductId)
        assertEquals("2027-06-30", genio.plateExpiryDate)
        assertEquals("2027-06-13", genio.registrationExpiryDate)
        assertEquals(12, database.maintenanceDao().getRulesForMotorcycle(genio.id).size)
        assertTrue(database.maintenanceDao().getRulesForMotorcycle(genio.id).all {
            it.baselineOdometerKm == null && it.baselineDateEpochMillis == null
        })
        assertEquals(0, database.odometerDao().getForMotorcycle(genio.id).single().readingKm)
        val genioTires = database.motorcycleTireDao().getForMotorcycle(genio.id)
        assertEquals(2, genioTires.size)
        assertTrue(genioTires.all {
            it.installedAtOdometerKm == null && it.installedAtEpochMillis == null
        })
        assertEquals(12, database.oilProductDao().getAll().size)
        assertEquals(
            "oil_castrol_power1_matic_10w30",
            database.oilProductDao().getAll()
                .single { it.id == "castrol_power1_matic_10w30" }.imageResourceName
        )
        assertEquals(9, database.oilProductDao().getCompatible("yamaha_vixion_3c1", OilCategory.ENGINE).size)
        assertEquals(2, database.oilProductDao().getCompatible("honda_genio_110", OilCategory.ENGINE).size)
        assertEquals(1, database.oilProductDao().getCompatible("honda_genio_110", OilCategory.FINAL_DRIVE).size)
        assertEquals(12, database.motorcycleModelDao().getTemplates("honda_genio_110").size)
        val seededRules = database.maintenanceDao().getRulesForMotorcycle(seeded.id)
        assertEquals(14, seededRules.size)
        assertEquals(26, database.maintenanceDao().getAllRules().size)
        val tireComponents = setOf(TIRES_COMPONENT_NAME, TIRE_PRESSURE_COMPONENT_NAME)
        assertTrue(seededRules.filterNot { it.componentName in tireComponents }.all {
            it.source == ScheduleSource.MANUFACTURER && it.sourceReference?.contains("3C1-F8199-B3") == true
        })
        assertTrue(seededRules.filter { it.componentName in tireComponents }.all {
            it.source == ScheduleSource.CUSTOM
        })

        database.oilProductDao()
            .updateImageResourceName("castrol_power1_matic_10w30", "")
        initializer.initialize(nowEpochMillis = 2_000L)
        assertEquals(
            "oil_castrol_power1_matic_10w30",
            database.oilProductDao().getAll()
                .single { it.id == "castrol_power1_matic_10w30" }.imageResourceName
        )
        assertEquals(2, database.motorcycleDao().getAll().size)
        assertEquals(26, database.maintenanceDao().getAllRules().size)
        initializer.resetSeededModelProfile(seeded.id, nowEpochMillis = 3_000L)

        val bikes = database.motorcycleDao().getAll()
        assertEquals(2, bikes.size)
        assertEquals(0, database.motorcycleDao().getById(genio.id)!!.currentOdometerKm)
        assertEquals(100_000, database.motorcycleDao().getById(seeded.id)!!.currentOdometerKm)
        assertEquals(1, database.odometerDao().getForMotorcycle(seeded.id).size)
        assertEquals(14, database.maintenanceDao().getRulesForMotorcycle(seeded.id).size)
        assertTrue(database.maintenanceDao().getRecordsForMotorcycle(seeded.id).isEmpty())
        assertTrue(database.maintenanceDao().getExpensesForMotorcycle(seeded.id).isEmpty())
    }

    @Test
    fun genioScheduleDefaultsUpdateOnlyLegacySeedValuesAndPreserveHistory() = runTest {
        val initializer = createM8DataInitializer()
        initializer.initialize(nowEpochMillis = 1_000L)
        val genio = database.motorcycleDao().getAll()
            .single { it.modelId == MotorcycleModelIds.HONDA_GENIO_110 }
        val rules = database.maintenanceDao().getRulesForMotorcycle(genio.id)
        val tires = rules.single { it.componentName == TIRES_COMPONENT_NAME }
        val roller = rules.single { it.componentName == "Roller Weight" }
        val legacyTires = tires.copy(
            intervalKm = 10_000,
            sourceReference =
                "Distance 10,000 km since installation: Custom; tire age 5 years from DOT week/year: Generic",
            baselineOdometerKm = 1_234,
            baselineDateEpochMillis = 5_678
        )
        val legacyRoller = roller.copy(
            intervalType = IntervalType.DISTANCE,
            intervalKm = null,
            intervalDays = null,
            source = ScheduleSource.GENERIC,
            sourceReference = "Manual interval not found",
            baselineOdometerKm = 2_345,
            baselineDateEpochMillis = 6_789
        )
        database.maintenanceDao().updateRule(legacyTires)
        database.maintenanceDao().updateRule(legacyRoller)
        val historyId = database.maintenanceDao().insertRecord(
            MaintenanceRecordEntity(
                motorcycleId = genio.id,
                ruleId = legacyTires.id,
                componentName = TIRES_COMPONENT_NAME,
                activityType = ActivityType.REPLACEMENT,
                performedAtEpochMillis = 7_000L,
                odometerKm = 3_000
            )
        )

        initializer.initialize(nowEpochMillis = 2_000L)

        var updatedRules = database.maintenanceDao().getRulesForMotorcycle(genio.id)
        var updatedTires = updatedRules.single { it.componentName == TIRES_COMPONENT_NAME }
        var updatedRoller = updatedRules.single { it.componentName == "Roller Weight" }
        assertEquals(20_000, updatedTires.intervalKm)
        assertEquals(1_825, updatedTires.intervalDays)
        assertEquals(ScheduleSource.CUSTOM, updatedTires.source)
        assertEquals(1_234, updatedTires.baselineOdometerKm)
        assertEquals(5_678L, updatedTires.baselineDateEpochMillis)
        assertEquals(IntervalType.HYBRID, updatedRoller.intervalType)
        assertEquals(25_000, updatedRoller.intervalKm)
        assertEquals(730, updatedRoller.intervalDays)
        assertEquals(ScheduleSource.CUSTOM, updatedRoller.source)
        assertEquals(2_345, updatedRoller.baselineOdometerKm)
        assertEquals(6_789L, updatedRoller.baselineDateEpochMillis)
        assertEquals(historyId, database.maintenanceDao().getRecordsForMotorcycle(genio.id).single().id)

        initializer.initialize(nowEpochMillis = 3_000L)
        updatedRules = database.maintenanceDao().getRulesForMotorcycle(genio.id)
        updatedTires = updatedRules.single { it.componentName == TIRES_COMPONENT_NAME }
        updatedRoller = updatedRules.single { it.componentName == "Roller Weight" }
        assertEquals(20_000, updatedTires.intervalKm)
        assertEquals(25_000, updatedRoller.intervalKm)

        val ownerTires = updatedTires.copy(intervalKm = 17_500, sourceReference = "Owner adjusted")
        val ownerRoller = updatedRoller.copy(
            intervalKm = 18_000,
            source = ScheduleSource.GENERIC,
            sourceReference = "Owner adjusted"
        )
        database.maintenanceDao().updateRule(ownerTires)
        database.maintenanceDao().updateRule(ownerRoller)
        initializer.initialize(nowEpochMillis = 4_000L)
        assertEquals(ownerTires, database.maintenanceDao().getRuleById(ownerTires.id))
        assertEquals(ownerRoller, database.maintenanceDao().getRuleById(ownerRoller.id))
        assertEquals(1, database.maintenanceDao().getRecordsForMotorcycle(genio.id).size)
    }

    @Test
    fun genioScheduleDefaultsUpdateAfterRestore() = runTest {
        val initializer = createM8DataInitializer()
        initializer.initialize(nowEpochMillis = 1_000L)
        val genio = database.motorcycleDao().getAll()
            .single { it.modelId == MotorcycleModelIds.HONDA_GENIO_110 }
        val rules = database.maintenanceDao().getRulesForMotorcycle(genio.id)
        val tires = rules.single { it.componentName == TIRES_COMPONENT_NAME }
        val roller = rules.single { it.componentName == "Roller Weight" }
        database.maintenanceDao().updateRule(
            tires.copy(
                intervalKm = 10_000,
                sourceReference =
                    "Distance 10,000 km since installation: Custom; tire age 5 years from DOT week/year: Generic"
            )
        )
        database.maintenanceDao().updateRule(
            roller.copy(
                intervalType = IntervalType.DISTANCE,
                intervalKm = null,
                intervalDays = null,
                source = ScheduleSource.GENERIC,
                sourceReference = "Manual interval not found"
            )
        )

        initializer.seedGenioAfterRestore(nowEpochMillis = 2_000L)

        val restoredRules = database.maintenanceDao().getRulesForMotorcycle(genio.id)
        assertEquals(20_000, restoredRules.single { it.componentName == TIRES_COMPONENT_NAME }.intervalKm)
        val restoredRoller = restoredRules.single { it.componentName == "Roller Weight" }
        assertEquals(25_000, restoredRoller.intervalKm)
        assertEquals(730, restoredRoller.intervalDays)
        assertEquals(ScheduleSource.CUSTOM, restoredRoller.source)
    }

    @Test
    fun vixionTireCompoundDefaultUpdatesOnlyLegacyScheduleAndTemplate() = runTest {
        val initializer = createM8DataInitializer()
        initializer.initialize(nowEpochMillis = 1_000L)
        val vixion = database.motorcycleDao().getAll()
            .single { it.modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1 }
        val tiresRule = database.maintenanceDao().getRulesForMotorcycle(vixion.id)
            .single { it.componentName == TIRES_COMPONENT_NAME }
        val oldSourceReference = "Distance 10,000 km since installation: Custom; " +
            "tire age 5 years from DOT week/year: Generic"
        val newSourceReference = "Distance 15,000 km since installation: Custom; " +
            "tire age 5 years from DOT week/year: Generic"
        database.maintenanceDao().updateRule(
            tiresRule.copy(
                intervalKm = 10_000,
                sourceReference = oldSourceReference,
                baselineOdometerKm = 12_345,
                baselineDateEpochMillis = 6_789L
            )
        )
        database.openHelper.writableDatabase.execSQL(
            "UPDATE maintenance_component_templates SET intervalKm = 10000, sourceReference = ? " +
                "WHERE modelId = ? AND componentKey = 'tires'",
            arrayOf(oldSourceReference, MotorcycleModelIds.YAMAHA_VIXION_3C1)
        )
        val historyId = database.maintenanceDao().insertRecord(
            MaintenanceRecordEntity(
                motorcycleId = vixion.id,
                ruleId = tiresRule.id,
                componentName = TIRES_COMPONENT_NAME,
                activityType = ActivityType.REPLACEMENT,
                performedAtEpochMillis = 7_000L,
                odometerKm = 12_345
            )
        )

        initializer.initialize(nowEpochMillis = 2_000L)

        var updatedRule = database.maintenanceDao().getRuleById(tiresRule.id)!!
        var updatedTemplate = database.motorcycleModelDao()
            .getTemplates(MotorcycleModelIds.YAMAHA_VIXION_3C1)
            .single { it.componentKey == "tires" }
        assertEquals(15_000, updatedRule.intervalKm)
        assertEquals(newSourceReference, updatedRule.sourceReference)
        assertEquals(12_345, updatedRule.baselineOdometerKm)
        assertEquals(6_789L, updatedRule.baselineDateEpochMillis)
        assertEquals(15_000, updatedTemplate.intervalKm)
        assertEquals(newSourceReference, updatedTemplate.sourceReference)
        assertEquals(historyId, database.maintenanceDao().getRecordsForMotorcycle(vixion.id).single().id)

        initializer.initialize(nowEpochMillis = 3_000L)
        updatedRule = database.maintenanceDao().getRuleById(tiresRule.id)!!
        updatedTemplate = database.motorcycleModelDao()
            .getTemplates(MotorcycleModelIds.YAMAHA_VIXION_3C1)
            .single { it.componentKey == "tires" }
        assertEquals(15_000, updatedRule.intervalKm)
        assertEquals(15_000, updatedTemplate.intervalKm)

        val ownerRule = updatedRule.copy(intervalKm = 12_500, sourceReference = "Owner interval")
        database.maintenanceDao().updateRule(ownerRule)
        database.openHelper.writableDatabase.execSQL(
            "UPDATE maintenance_component_templates SET intervalKm = 12500, sourceReference = ? " +
                "WHERE modelId = ? AND componentKey = 'tires'",
            arrayOf("Owner interval", MotorcycleModelIds.YAMAHA_VIXION_3C1)
        )
        initializer.initialize(nowEpochMillis = 4_000L)
        assertEquals(ownerRule, database.maintenanceDao().getRuleById(tiresRule.id))
        assertEquals(
            12_500,
            database.motorcycleModelDao().getTemplates(MotorcycleModelIds.YAMAHA_VIXION_3C1)
                .single { it.componentKey == "tires" }.intervalKm
        )
        assertEquals(1, database.maintenanceDao().getRecordsForMotorcycle(vixion.id).size)
    }

    @Test
    fun genioSeedDoesNotOverwriteExistingDataOrReseedAfterDeletion() = runTest {
        val marker = TestGenioSeedMarker()
        val initializer = createM8DataInitializer(marker)
        initializer.initialize(nowEpochMillis = 1_000L)

        val genio = database.motorcycleDao().getAll()
            .single { it.modelId == MotorcycleModelIds.HONDA_GENIO_110 }
        database.motorcycleDao().update(genio.copy(name = "Owner edited Genio"))
        initializer.initialize(nowEpochMillis = 2_000L)
        assertEquals("Owner edited Genio", database.motorcycleDao().getById(genio.id)!!.name)
        assertEquals(
            1,
            database.motorcycleDao().getAll().count { it.modelId == MotorcycleModelIds.HONDA_GENIO_110 }
        )

        database.motorcycleDao().deleteById(genio.id)
        initializer.initialize(nowEpochMillis = 3_000L)
        assertTrue(database.motorcycleDao().getAll().none {
            it.modelId == MotorcycleModelIds.HONDA_GENIO_110
        })
    }

    @Test
    fun genioPersonalOilTargetMigrationOnlyChangesSeedDefaultOnce() = runTest {
        val marker = TestGenioSeedMarker()
        val initializer = createM8DataInitializer(marker)
        initializer.initialize(nowEpochMillis = 1_000L)

        var genio = database.motorcycleDao().getAll()
            .single { it.modelId == MotorcycleModelIds.HONDA_GENIO_110 }
        assertEquals(2_000, genio.personalOilTargetKm)

        database.motorcycleDao().update(genio.copy(personalOilTargetKm = 3_000))
        marker.resetGenioSeeded()
        initializer.initialize(nowEpochMillis = 2_000L)

        genio = database.motorcycleDao().getById(genio.id)!!
        assertEquals(2_000, genio.personalOilTargetKm)

        database.motorcycleDao().update(genio.copy(personalOilTargetKm = 3_000))
        initializer.initialize(nowEpochMillis = 3_000L)
        assertEquals(3_000, database.motorcycleDao().getById(genio.id)!!.personalOilTargetKm)
    }

    @Test
    fun addingKnownModelUsesItsPersonalTargetAndTemplates() = runTest {
        createM8DataInitializer().initialize(nowEpochMillis = 1_000L)

        val motorcycleId = repository.addMotorcycle(
            NewMotorcycleInput(
                name = "Genio",
                brand = "Honda",
                model = "Genio",
                modelId = "honda_genio_110",
                initialOdometerKm = 0
            ),
            recordedAtEpochMillis = 2_000L
        )

        assertEquals(2_000, database.motorcycleDao().getById(motorcycleId)!!.personalOilTargetKm)
        assertEquals(12, database.maintenanceDao().getRulesForMotorcycle(motorcycleId).size)
    }

    private class TestGenioSeedMarker(
        private var seeded: Boolean = false
    ) : GenioSeedMarker {
        override fun isGenioSeeded(): Boolean = seeded

        override fun markGenioSeeded() {
            seeded = true
        }

        override fun resetGenioSeeded() {
            seeded = false
        }
    }

    @Test
    fun roomV1MigrationPreservesMotorcycleAndAddsM8Defaults() {
        val helper = MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppDatabase::class.java
        )
        val dbName = "m8-v1-migration-test"
        helper.createDatabase(dbName, 1).apply {
            execSQL(
                """
                INSERT INTO motorcycles (
                    id, name, brand, model, year, variant, isVariantConfirmed,
                    currentOdometerKm, hasUnknownServiceHistory, notes,
                    createdAtEpochMillis, updatedAtEpochMillis
                ) VALUES (1, 'Old Vixion', 'Yamaha', 'Vixion', 2010, '3C1', 1,
                    45000, 1, NULL, 100, 100)
                """.trimIndent()
            )
            close()
        }

        helper.runMigrationsAndValidate(
            dbName,
            2,
            true,
            AppDatabase.MIGRATION_1_2
        ).use { migrated ->
            migrated.query(
                "SELECT registrationNumber, personalOilTargetKm FROM motorcycles WHERE id = 1"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.isNull(0))
                assertEquals(2_000, cursor.getInt(1))
            }
            migrated.query("SELECT COUNT(*) FROM oil_products").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
        }
    }

    @Test
    fun roomV2MigrationAddsOilProductIdWithoutChangingExistingMaintenanceRecords() {
        val helper = MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppDatabase::class.java
        )
        val dbName = "m10-v2-migration-test"
        helper.createDatabase(dbName, 2).apply {
            execSQL(
                """
                INSERT INTO motorcycles (
                    id, name, brand, model, isVariantConfirmed, currentOdometerKm,
                    hasUnknownServiceHistory, personalOilTargetKm,
                    createdAtEpochMillis, updatedAtEpochMillis
                ) VALUES (1, 'Old Vixion', 'Yamaha', 'Vixion', 1, 45000, 1, 2000, 100, 100)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO maintenance_records (
                    id, motorcycleId, ruleId, componentName, activityType,
                    performedAtEpochMillis, odometerKm, inspectionOutcome, notes
                ) VALUES (7, 1, NULL, 'Engine Oil', 'REPLACEMENT', 200, 44000, NULL, 'Legacy record')
                """.trimIndent()
            )
            close()
        }

        helper.runMigrationsAndValidate(
            dbName,
            3,
            true,
            AppDatabase.MIGRATION_2_3
        ).use { migrated ->
            migrated.query(
                "SELECT id, componentName, odometerKm, notes, oilProductId FROM maintenance_records"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(7L, cursor.getLong(0))
                assertEquals("Engine Oil", cursor.getString(1))
                assertEquals(44_000, cursor.getInt(2))
                assertEquals("Legacy record", cursor.getString(3))
                assertTrue(cursor.isNull(4))
                assertFalse(cursor.moveToNext())
            }
        }
    }

    @Test
    fun roomV3MigrationAddsModelAndPlateFieldsAndPreservesLegacyTireData() {
        val helper = MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppDatabase::class.java
        )
        val dbName = "m12-v3-migration-test"
        helper.createDatabase(dbName, 3).apply {
            execSQL(
                """
                INSERT INTO motorcycles (
                    id, name, brand, model, year, variant, isVariantConfirmed,
                    currentOdometerKm, hasUnknownServiceHistory, registrationNumber,
                    registrationExpiryDate, frontTireBrand, frontTireSize,
                    frontTireProductionYear, rearTireBrand, rearTireSize,
                    rearTireProductionYear, selectedOilProductId, personalOilTargetKm,
                    createdAtEpochMillis, updatedAtEpochMillis
                ) VALUES (
                    1, 'Vixion merah', 'Yamaha', 'Vixion', 2010, '3C1', 1,
                    100000, 0, 'B 3515 TDL', '2027-08-02',
                    'Pirelli Diablo Rosso Sport', '90/80-17', 2025,
                    'Pirelli Diablo Rosso Sport', '130/70-17', 2024,
                    'oil-castrol-power1', 2000, 100, 200
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO oil_products (
                    id, brand, productName, sae, baseOil, api, jaso, packaging,
                    imageResourceName, wetClutchCompatible, oilMaxKm
                ) VALUES (
                    'legacy-oil', 'Castrol', 'POWER1', '10W-40', 'Semi-Synthetic',
                    'SN', 'MA2', '1L', '', 1, NULL
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO maintenance_records (
                    id, motorcycleId, ruleId, componentName, activityType,
                    performedAtEpochMillis, odometerKm, inspectionOutcome, notes, oilProductId
                ) VALUES (
                    7, 1, NULL, 'Engine Oil', 'REPLACEMENT', 150, 99000,
                    NULL, 'Keep history', 'oil-castrol-power1'
                )
                """.trimIndent()
            )
            close()
        }

        helper.runMigrationsAndValidate(
            dbName,
            4,
            true,
            AppDatabase.MIGRATION_3_4
        ).use { migrated ->
            migrated.query(
                """
                SELECT modelId, plateExpiryDate, registrationExpiryDate,
                    frontTireBrand, frontTireSize, frontTireProductionYear
                FROM motorcycles WHERE id = 1
                """.trimIndent()
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.isNull(0))
                assertTrue(cursor.isNull(1))
                assertEquals("2027-08-02", cursor.getString(2))
                assertEquals("Pirelli Diablo Rosso Sport", cursor.getString(3))
                assertEquals("90/80-17", cursor.getString(4))
                assertEquals(2025, cursor.getInt(5))
            }

            migrated.query(
                """
                SELECT position, brand, model, tireSize, dotWeek, dotYear,
                    installedAtOdometerKm, installedAtEpochMillis
                FROM motorcycle_tires ORDER BY position
                """.trimIndent()
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("FRONT", cursor.getString(0))
                assertEquals("Pirelli Diablo Rosso Sport", cursor.getString(1))
                assertTrue(cursor.isNull(2))
                assertEquals("90/80-17", cursor.getString(3))
                assertTrue(cursor.isNull(4))
                assertEquals(2025, cursor.getInt(5))
                assertTrue(cursor.isNull(6))
                assertTrue(cursor.isNull(7))

                assertTrue(cursor.moveToNext())
                assertEquals("REAR", cursor.getString(0))
                assertEquals("Pirelli Diablo Rosso Sport", cursor.getString(1))
                assertEquals("130/70-17", cursor.getString(3))
                assertTrue(cursor.isNull(4))
                assertEquals(2024, cursor.getInt(5))
                assertTrue(cursor.isNull(6))
                assertTrue(cursor.isNull(7))
                assertFalse(cursor.moveToNext())
            }
            migrated.query("SELECT category FROM oil_products WHERE id = 'legacy-oil'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("ENGINE", cursor.getString(0))
            }
            migrated.query(
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = 'motorcycle_model_oil_compatibility'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }

            migrated.query(
                "SELECT componentName, notes, oilProductId FROM maintenance_records WHERE id = 7"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Engine Oil", cursor.getString(0))
                assertEquals("Keep history", cursor.getString(1))
                assertEquals("oil-castrol-power1", cursor.getString(2))
            }
        }
    }

    @Test
    fun roomV4MigrationAddsFinalDriveSelectionAndLicensesWithoutChangingExistingData() {
        val helper = MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppDatabase::class.java
        )
        val dbName = "m24-v4-migration-test"
        helper.createDatabase(dbName, 4).apply {
            execSQL(
                """
                INSERT INTO motorcycles (
                    id, name, brand, model, isVariantConfirmed, currentOdometerKm,
                    hasUnknownServiceHistory, selectedOilProductId, personalOilTargetKm,
                    createdAtEpochMillis, updatedAtEpochMillis
                ) VALUES (
                    73, 'Legacy Genio', 'Honda', 'Genio', 1, 12000,
                    0, 'old-engine-oil', 2000, 100, 200
                )
                """.trimIndent()
            )
            close()
        }

        helper.runMigrationsAndValidate(
            dbName,
            5,
            true,
            AppDatabase.MIGRATION_4_5
        ).use { migrated ->
            migrated.query(
                """
                SELECT name, currentOdometerKm, selectedOilProductId,
                    selectedFinalDriveOilProductId
                FROM motorcycles WHERE id = 73
                """.trimIndent()
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Legacy Genio", cursor.getString(0))
                assertEquals(12_000, cursor.getInt(1))
                assertEquals("old-engine-oil", cursor.getString(2))
                assertTrue(cursor.isNull(3))
                assertFalse(cursor.moveToNext())
            }

            migrated.query("SELECT COUNT(*) FROM licenses").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
            migrated.query("PRAGMA table_info(licenses)").use { cursor ->
                val columns = buildList {
                    while (cursor.moveToNext()) add(cursor.getString(1))
                }
                assertEquals(
                    listOf("id", "holderName", "licenseType", "expiryDate", "notes", "createdAt", "updatedAt"),
                    columns
                )
            }
        }
    }

    @Test
    fun roomV5MigrationAddsNullableTieredStatusColumnsWithoutChangingExistingData() {
        val helper = MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppDatabase::class.java
        )
        val dbName = "m25-v5-migration-test"
        helper.createDatabase(dbName, 5).apply {
            execSQL(
                """
                INSERT INTO motorcycles (
                    id, name, brand, model, isVariantConfirmed, currentOdometerKm,
                    hasUnknownServiceHistory, personalOilTargetKm,
                    createdAtEpochMillis, updatedAtEpochMillis
                ) VALUES (
                    81, 'Legacy Motor', 'Yamaha', 'Vixion', 1, 12000,
                    0, 2000, 100, 200
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO maintenance_rules (
                    id, motorcycleId, componentName, activityType, intervalType,
                    intervalKm, intervalDays, source, sourceReference,
                    baselineOdometerKm, baselineDateEpochMillis, isActive
                ) VALUES (
                    9, 81, 'Drive Chain', 'REPLACEMENT', 'HYBRID',
                    10000, 180, 'CUSTOM', 'Owner interval',
                    9000, 100, 1
                )
                """.trimIndent()
            )
            close()
        }

        helper.runMigrationsAndValidate(
            dbName,
            6,
            true,
            AppDatabase.MIGRATION_5_6
        ).use { migrated ->
            migrated.query(
                """
                SELECT componentName, intervalKm, intervalDays, source,
                    sourceReference, baselineOdometerKm, baselineDateEpochMillis,
                    personalTargetKm, personalTargetDays, limitKm, limitDays,
                    limitSource, limitReference
                FROM maintenance_rules WHERE id = 9
                """.trimIndent()
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Drive Chain", cursor.getString(0))
                assertEquals(10_000, cursor.getInt(1))
                assertEquals(180, cursor.getInt(2))
                assertEquals("CUSTOM", cursor.getString(3))
                assertEquals("Owner interval", cursor.getString(4))
                assertEquals(9_000, cursor.getInt(5))
                assertEquals(100L, cursor.getLong(6))
                for (index in 7..12) {
                    assertTrue(cursor.isNull(index))
                }
                assertFalse(cursor.moveToNext())
            }
        }
    }
}
