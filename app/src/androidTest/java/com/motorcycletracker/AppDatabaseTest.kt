package com.motorcycletracker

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
import com.motorcycletracker.data.local.entity.MotorcycleModelTireCompatibilityEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.TireFitmentEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.preferences.ReminderSettings
import com.motorcycletracker.data.preferences.ReminderSettingsSource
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
import com.motorcycletracker.data.seed.TireCompoundScheduleDefaults
import com.motorcycletracker.data.seed.tireCatalogProductsForModel
import com.motorcycletracker.domain.template.MotorcycleTemplatePreset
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
    private lateinit var testDatabase: AndroidTestDatabase
    private lateinit var repository: LocalGarageRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        testDatabase = AndroidTestDatabase(context)
        database = testDatabase.database
        repository = LocalGarageRepository(
            motorcycleDao = database.motorcycleDao(),
            odometerDao = database.odometerDao(),
            transactionRunner = RoomTransactionRunner(database),
            maintenanceDao = database.maintenanceDao(),
            motorcycleModelDao = database.motorcycleModelDao(),
            motorcycleTireDao = database.motorcycleTireDao(),
            personalPreferencesDao = database.personalPreferencesDao()
        )
    }

    private fun createM8DataInitializer() = M8DataInitializer(
        motorcycleDao = database.motorcycleDao(),
        maintenanceDao = database.maintenanceDao(),
        oilProductDao = database.oilProductDao(),
        motorcycleModelDao = database.motorcycleModelDao(),
        motorcycleTireDao = database.motorcycleTireDao(),
        tireCatalogDao = database.tireCatalogDao(),
        transactionRunner = RoomTransactionRunner(database)
    )

    private suspend fun addTestMotorcycle(modelId: String): Long {
        val model = MotorcycleModelCatalog.models.single { it.id == modelId }
        return repository.addMotorcycleWithPreset(
            input = NewMotorcycleInput(
                name = "Test Motorcycle",
                brand = model.manufacturer,
                model = model.modelName,
                modelId = model.id,
                initialOdometerKm = 0
            ),
            preset = MotorcycleTemplatePreset.CUSTOM_EMPTY,
            recordedAtEpochMillis = 1L
        )
    }

    @Test
    fun tireCatalogPersistsIndependentProductsAndModelFitmentRelations() = runTest {
        createM8DataInitializer().initialize(nowEpochMillis = 1L)

        val dao = database.tireCatalogDao()
        val products = dao.getAllProducts()
        val fitments = dao.getAllFitments()
        val compatibility = dao.getAllCompatibility()
        val vixionCatalog = tireCatalogProductsForModel(
            products,
            fitments,
            compatibility,
            MotorcycleModelIds.YAMAHA_VIXION_3C1
        )
        val genioCatalog = tireCatalogProductsForModel(
            products,
            fitments,
            compatibility,
            MotorcycleModelIds.HONDA_GENIO_110
        )

        assertEquals(listOf("pirelli_diablo_rosso_sport"), vixionCatalog.map { it.id })
        assertEquals(listOf("federal_ft_293"), genioCatalog.map { it.id })
        assertTrue(vixionCatalog.single().fitments.all {
            it.id.startsWith("pirelli_diablo_rosso_sport_")
        })
        assertTrue(genioCatalog.single().fitments.all {
            it.id.startsWith("federal_ft_293_")
        })
        database.openHelper.writableDatabase.query("PRAGMA table_info(tire_products)").use { cursor ->
            val columns = buildSet {
                while (cursor.moveToNext()) add(cursor.getString(1))
            }
            assertFalse("modelId" in columns)
        }
    }

    @Test
    fun newModelMotorcycleActivatesOnlyCoreTemplateRules() = runTest {
        createM8DataInitializer().initialize(nowEpochMillis = 1L)

        val motorcycleId = repository.addMotorcycleWithPreset(
            input = NewMotorcycleInput(
                name = "Synthetic commuter",
                brand = "Honda",
                model = "Genio",
                modelId = MotorcycleModelIds.HONDA_GENIO_110,
                initialOdometerKm = 0
            ),
            preset = MotorcycleTemplatePreset.GENERIC_COMMUTER,
            recordedAtEpochMillis = 1L
        )
        val componentNames = database.maintenanceDao()
            .getRulesForMotorcycle(motorcycleId)
            .map { it.componentName }
            .toSet()

        assertTrue("Engine Oil" in componentNames)
        assertTrue("Final Drive Oil" in componentNames)
        assertTrue("Spark Plug" in componentNames)
        assertTrue(TIRES_COMPONENT_NAME in componentNames)
        assertTrue(TIRE_PRESSURE_COMPONENT_NAME in componentNames)
        assertFalse("Spark Plug Inspection" in componentNames)
        assertFalse("Drive Belt Inspection" in componentNames)
        assertFalse("Oil Strainer" in componentNames)

        val vixionId = addTestMotorcycle(MotorcycleModelIds.YAMAHA_VIXION_3C1)
        val vixionComponents = database.maintenanceDao()
            .getRulesForMotorcycle(vixionId)
            .map { it.componentName }
            .toSet()
        val expectedVixionCore = MotorcycleModelCatalog.templates
            .filter {
                it.modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1 &&
                    it.componentKey in MotorcycleModelCatalog.coreTemplateKeys(
                        MotorcycleModelIds.YAMAHA_VIXION_3C1
                    )
            }
            .map { it.componentName }
            .toSet()
        assertEquals(expectedVixionCore, vixionComponents)
        assertFalse("Spark Plug Inspection" in vixionComponents)
        assertFalse("Valve Clearance" in vixionComponents)
    }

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
            arrayOf("Synthetic edited fitment reference", MotorcycleModelIds.HONDA_GENIO_110)
        )
        sqlite.execSQL(
            "UPDATE maintenance_component_templates SET specificationText = ? " +
                "WHERE modelId = ? AND componentKey = ?",
            arrayOf("Synthetic edited tire note", MotorcycleModelIds.HONDA_GENIO_110, "tires")
        )
        initializer.initialize(nowEpochMillis = 3L)

        assertEquals(
            "Synthetic edited fitment reference",
            database.motorcycleModelDao().getById(MotorcycleModelIds.HONDA_GENIO_110)
                ?.specificationReference
        )
        assertEquals(
            "Synthetic edited tire note",
            database.motorcycleModelDao().getTemplates(MotorcycleModelIds.HONDA_GENIO_110)
                .single { it.componentKey == "tires" }
                .specificationText
        )
    }

    @Test
    fun initializerSeedsReferenceAndProductCatalogWithoutCreatingOwnerProfiles() = runTest {
        val initializer = createM8DataInitializer()
        initializer.initialize(nowEpochMillis = 1_000L)
        assertTrue(database.motorcycleDao().getAll().isEmpty())
        assertEquals(2, database.motorcycleModelDao().getAll().size)
        assertEquals(2, database.tireCatalogDao().observeAllProducts().first().size)
        assertEquals(3, database.tireCatalogDao().observeAllFitments().first().size)
        assertEquals(3, database.tireCatalogDao().observeAllCompatibility().first().size)
    }

    @Test
    fun profileTireAndOilPreferencesUseNormalizedTablesOnly() = runTest {
        val bikeId = repository.addMotorcycle(
            NewMotorcycleInput(
                name = "Synthetic commuter",
                brand = "Example",
                model = "Commuter",
                initialOdometerKm = 1_000,
                frontTireBrand = "Synthetic front",
                frontTireSize = "110/70-17",
                frontTireProductionYear = 2023,
                selectedOilProductId = "synthetic-oil",
                selectedFinalDriveOilProductId = "synthetic-final-drive",
                personalOilTargetKm = 2_000
            ),
            recordedAtEpochMillis = 10L
        )

        val bike = database.motorcycleDao().getById(bikeId)!!
        assertNull(bike.frontTireBrand)
        assertNull(bike.frontTireSize)
        assertNull(bike.frontTireProductionYear)
        assertNull(bike.selectedOilProductId)
        assertNull(bike.selectedFinalDriveOilProductId)
        assertEquals(
            "synthetic-oil",
            database.personalPreferencesDao().getMotorcyclePreferences(bikeId)
                ?.preferredOilProductId
        )
        val frontTire = database.motorcycleTireDao().getForMotorcycle(bikeId)
            .single { it.position == TirePosition.FRONT }
        assertEquals("Synthetic front", frontTire.brand)
        assertEquals("110/70-17", frontTire.tireSize)
        assertEquals(2023, frontTire.dotYear)

        database.personalPreferencesDao().clearMotorcyclePreferences(bikeId)
        assertNull(
            database.personalPreferencesDao().getMotorcyclePreferences(bikeId)
                ?.preferredOilProductId
        )
        assertNull(
            database.personalPreferencesDao().getMotorcyclePreferences(bikeId)
                ?.preferredFinalDriveOilProductId
        )
        assertNull(
            database.personalPreferencesDao().getMotorcyclePreferences(bikeId)
                ?.personalOilTargetKm
        )
        assertEquals(
            frontTire,
            database.motorcycleTireDao().getForMotorcycle(bikeId)
                .single { it.position == TirePosition.FRONT }
        )
        assertEquals(bike, database.motorcycleDao().getById(bikeId))
    }

    @Test
    fun initializerMigratesGenioEngineOilTimeAxisOnlyWhileStillDefault() = runTest {
        val initializer = createM8DataInitializer()
        initializer.initialize(nowEpochMillis = 1_000L)
        val genioId = addTestMotorcycle(MotorcycleModelIds.HONDA_GENIO_110)
        val engineOilRule = database.maintenanceDao().getRulesForMotorcycle(genioId)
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

        val migratedRule = database.maintenanceDao().getRulesForMotorcycle(genioId)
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
            database.maintenanceDao().getRulesForMotorcycle(genioId)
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
        testDatabase.close()
    }

    @Test
    fun insertAndCascadeDelete_handlesRulesRecordsAndExpenses() = runTest {
        val motorcycleDao = database.motorcycleDao()
        val maintenanceDao = database.maintenanceDao()

        val bikeId = motorcycleDao.insert(
            MotorcycleEntity(
                name = "Synthetic Vixion",
                brand = "Yamaha",
                model = "Vixion",
                year = 2021,
                variant = null,
                isVariantConfirmed = false,
                currentOdometerKm = 12_000,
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
                odometerKm = 12_000,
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
    fun clearingPersonalPreferencesLeavesRulesBaselinesAndHistoryIntact() = runTest {
        createM8DataInitializer().initialize(nowEpochMillis = 1L)
        val bikeId = addTestMotorcycle(MotorcycleModelIds.YAMAHA_VIXION_3C1)
        val rule = database.maintenanceDao().getRulesForMotorcycle(bikeId)
            .first { it.componentName == "Spark Plug" }
            .copy(baselineOdometerKm = 2_000, baselineDateEpochMillis = 100L)
        database.maintenanceDao().updateRule(rule)
        database.personalPreferencesDao().saveMotorcyclePreferences(
            com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity(
                motorcycleId = bikeId,
                preferredOilProductId = "synthetic-oil",
                personalOilTargetKm = 1_800
            )
        )
        database.maintenanceDao().insertRecord(
            MaintenanceRecordEntity(
                motorcycleId = bikeId,
                ruleId = rule.id,
                componentName = rule.componentName,
                activityType = rule.activityType,
                performedAtEpochMillis = 100L,
                odometerKm = 2_000
            )
        )
        val maintenanceRepository = LocalMaintenanceRepository(
            motorcycleDao = database.motorcycleDao(),
            maintenanceDao = database.maintenanceDao(),
            transactionRunner = RoomTransactionRunner(database),
            personalPreferencesDao = database.personalPreferencesDao()
        )

        assertEquals(
            com.motorcycletracker.data.repository.UpdateTierOutcome.Updated,
            maintenanceRepository.updateRuleTier(
                ruleId = rule.id,
                personalTargetKm = (rule.intervalKm ?: error("Spark Plug interval missing")) / 2,
                personalTargetDays = null,
                limitKm = rule.intervalKm,
                limitDays = null
            )
        )

        database.personalPreferencesDao().clearMotorcyclePreferences(bikeId)
        val clearedRuleOutcome = maintenanceRepository.updateRuleTier(
            ruleId = rule.id,
            personalTargetKm = null,
            personalTargetDays = null,
            limitKm = null,
            limitDays = null
        )

        assertEquals(com.motorcycletracker.data.repository.UpdateTierOutcome.Updated, clearedRuleOutcome)
        assertNull(database.personalPreferencesDao().getRulePreferences(rule.id)?.personalTargetKm)
        assertNull(database.personalPreferencesDao().getRulePreferences(rule.id)?.personalLimitKm)
        assertNull(database.personalPreferencesDao().getMotorcyclePreferences(bikeId)?.preferredOilProductId)
        assertNull(database.personalPreferencesDao().getMotorcyclePreferences(bikeId)?.personalOilTargetKm)
        val persistedRule = database.maintenanceDao().getRuleById(rule.id)!!
        assertEquals(2_000, persistedRule.baselineOdometerKm)
        assertEquals(100L, persistedRule.baselineDateEpochMillis)
        assertNull(persistedRule.personalTargetKm)
        assertTrue(persistedRule.isActive)
        assertEquals(1, database.maintenanceDao().getAllRecords().size)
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
                name = "Synthetic Vixion",
                brand = "Yamaha",
                model = "Vixion",
                year = 2021,
                isVariantConfirmed = false,
                initialOdometerKm = 12_000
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
                baselineOdometerKm = 10_000,
                baselineDateEpochMillis = 10_000L
            )
        ) as AddRuleOutcome.Added

        val inspectionResult = maintenanceRepository.recordInspection(
            motorcycleId = bikeId,
            ruleId = addedRule.ruleId,
            componentName = "Engine Oil",
            odometerKm = 12_100,
            performedAtEpochMillis = 50_000L,
            outcome = InspectionOutcome.REPLACE_REQUIRED
        )
        assertTrue(inspectionResult is RecordMaintenanceOutcome.Recorded)

        val ruleAfterInspection = database.maintenanceDao().getRuleById(addedRule.ruleId)!!
        assertEquals(10_000, ruleAfterInspection.baselineOdometerKm)
        assertEquals(10_000L, ruleAfterInspection.baselineDateEpochMillis)

        val replacementResult = maintenanceRepository.recordReplacement(
            motorcycleId = bikeId,
            ruleId = addedRule.ruleId,
            componentName = "Engine Oil",
            odometerKm = 12_200,
            performedAtEpochMillis = 60_000L
        )
        assertTrue(replacementResult is RecordMaintenanceOutcome.Recorded)

        val ruleAfterReplacement = database.maintenanceDao().getRuleById(addedRule.ruleId)!!
        assertEquals(12_200, ruleAfterReplacement.baselineOdometerKm)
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
        val backupRepository = LocalBackupRepository(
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
            transactionRunner = RoomTransactionRunner(database),
            reminderSettingsSource = settingsSource,
            onReminderSettingsRestored = { syncedSettings = it }
        )

        val maintenanceRepository = LocalMaintenanceRepository(
            motorcycleDao = database.motorcycleDao(),
            maintenanceDao = database.maintenanceDao(),
            transactionRunner = RoomTransactionRunner(database)
        )

        settingsSource.setOdometerReminderIntervalPreference(7)
        val vixionId = repository.addMotorcycle(
            NewMotorcycleInput(
                name = "Synthetic Vixion",
                brand = "Yamaha",
                model = "Vixion",
                year = 2021,
                initialOdometerKm = 12_000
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
                baselineOdometerKm = 12_000,
                baselineDateEpochMillis = 10_000L
            )
        ) as AddRuleOutcome.Added
        maintenanceRepository.recordReplacement(
            motorcycleId = vixionId,
            ruleId = ruleAdded.ruleId,
            componentName = "Engine Oil",
            odometerKm = 12_500,
            performedAtEpochMillis = 20_000L,
            expenseTitle = "Synthetic Oil Product",
            expenseAmountIdr = 20_000L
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
        settingsSource.setOdometerReminderIntervalPreference(30)
        assertEquals(2, database.motorcycleDao().getAll().size)

        val valid = backupRepository.validateBackupJson(backupJson) as BackupValidationResult.Valid
        val outcome = backupRepository.restoreFromSnapshot(valid.snapshot)
        assertTrue(outcome is RestoreOutcome.Restored)

        // All Room tables and reminder settings must match the backup with zero leftover merged rows.
        val bikesAfterRestore = database.motorcycleDao().getAll()
        assertEquals(1, bikesAfterRestore.size)
        assertEquals("Synthetic Vixion", bikesAfterRestore.single().name)
        assertEquals(1, database.odometerDao().getAllEntries().size)
        assertEquals(1, database.maintenanceDao().getAllRules().size)
        assertEquals(1, database.maintenanceDao().getAllRecords().size)
        assertEquals(1, database.maintenanceDao().getAllExpenses().size)
        assertEquals(20_000L, database.maintenanceDao().getAllExpenses().single().amountIdr)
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
    fun m8InitializerSeedsOnlyReadOnlyReferenceAndProductData() = runTest {
        val initializer = createM8DataInitializer()

        initializer.initialize(nowEpochMillis = 1_000L)
        assertTrue(database.motorcycleDao().getAll().isEmpty())
        assertEquals(12, database.oilProductDao().getAll().size)
        assertEquals(2, database.tireCatalogDao().observeAllProducts().first().size)
        assertEquals(3, database.tireCatalogDao().observeAllFitments().first().size)
        assertEquals(3, database.tireCatalogDao().observeAllCompatibility().first().size)
        assertEquals(
            "oil_generic_illustration",
            database.oilProductDao().getAll()
                .single { it.id == "castrol_power1_matic_10w30" }.imageResourceName
        )
        assertEquals(9, database.oilProductDao().getCompatible("yamaha_vixion_3c1", OilCategory.ENGINE).size)
        assertEquals(2, database.oilProductDao().getCompatible("honda_genio_110", OilCategory.ENGINE).size)
        assertEquals(1, database.oilProductDao().getCompatible("honda_genio_110", OilCategory.FINAL_DRIVE).size)
        assertEquals(11, database.motorcycleModelDao().getTemplates("honda_genio_110").size)

        database.oilProductDao()
            .updateImageResourceName("castrol_power1_matic_10w30", "")
        initializer.initialize(nowEpochMillis = 2_000L)
        assertEquals(
            "oil_generic_illustration",
            database.oilProductDao().getAll()
                .single { it.id == "castrol_power1_matic_10w30" }.imageResourceName
        )
        assertTrue(database.motorcycleDao().getAll().isEmpty())
    }

    @Test
    fun initializerPreservesInstalledTiresWhileRemovingStaleFitments() = runTest {
        val initializer = createM8DataInitializer()
        initializer.initialize(nowEpochMillis = 1L)
        val bikeId = addTestMotorcycle(MotorcycleModelIds.YAMAHA_VIXION_3C1)
        database.motorcycleTireDao().insertAll(
            listOf(
                MotorcycleTireEntity(
                    motorcycleId = bikeId,
                    position = TirePosition.FRONT,
                    brand = "Synthetic Tire",
                    model = "Fixture Model",
                    tireSize = "123/45-17",
                    dotWeek = 7,
                    dotYear = 2021,
                    installedAtOdometerKm = 10_000,
                    installedAtEpochMillis = 10L
                )
            )
        )
        database.tireCatalogDao().insertFitments(
            listOf(
                TireFitmentEntity(
                    id = "pirelli_diablo_rosso_sport_front",
                    tireProductId = "pirelli_diablo_rosso_sport",
                    position = TirePosition.FRONT,
                    sizeWithRating = "123/45-17 54H",
                    ratingSource = "SUSPECTED_UNCONFIRMED"
                )
            )
        )
        database.tireCatalogDao().insertCompatibility(
            listOf(
                MotorcycleModelTireCompatibilityEntity(
                    modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
                    fitmentId = "pirelli_diablo_rosso_sport_front",
                    isVerified = true,
                    verificationNote = "Synthetic legacy fixture"
                )
            )
        )

        initializer.initialize(nowEpochMillis = 2L)

        assertTrue(
            database.tireCatalogDao().getAllFitments()
                .none { it.id == "pirelli_diablo_rosso_sport_front" }
        )
        assertTrue(
            database.tireCatalogDao().getAllCompatibility()
                .none { it.fitmentId == "pirelli_diablo_rosso_sport_front" }
        )
        val tire = database.motorcycleTireDao().getForMotorcycle(bikeId).single()
        assertEquals("Synthetic Tire", tire.brand)
        assertEquals("123/45-17", tire.tireSize)
        assertEquals(7, tire.dotWeek)
        assertEquals(2021, tire.dotYear)
        assertEquals(10_000, tire.installedAtOdometerKm)
    }

    @Test
    fun initializerPreservesPersonalMaintenanceRulesAndHistory() = runTest {
        val initializer = createM8DataInitializer()
        initializer.initialize(nowEpochMillis = 1_000L)
        val genioId = addTestMotorcycle(MotorcycleModelIds.HONDA_GENIO_110)
        val rules = database.maintenanceDao().getRulesForMotorcycle(genioId)
        val tires = rules.single { it.componentName == TIRES_COMPONENT_NAME }
        val personalTires = tires.copy(
            intervalKm = 17_500,
            intervalDays = 1_200,
            source = ScheduleSource.CUSTOM,
            sourceReference = "Synthetic personal interval",
            baselineOdometerKm = 1_234,
            baselineDateEpochMillis = 5_678
        )
        database.maintenanceDao().updateRule(personalTires)
        val personalRollerId = database.maintenanceDao().insertRule(
            MaintenanceRuleEntity(
                motorcycleId = genioId,
                componentName = "Roller Weight",
                activityType = ActivityType.INSPECTION,
                intervalType = IntervalType.HYBRID,
                intervalKm = 18_000,
                intervalDays = 540,
                source = ScheduleSource.CUSTOM,
                sourceReference = "Synthetic personal interval",
                baselineOdometerKm = 2_345,
                baselineDateEpochMillis = 6_789
            )
        )
        val personalRoller = database.maintenanceDao().getRuleById(personalRollerId)!!
        val historyId = database.maintenanceDao().insertRecord(
            MaintenanceRecordEntity(
                motorcycleId = genioId,
                ruleId = personalTires.id,
                componentName = TIRES_COMPONENT_NAME,
                activityType = ActivityType.REPLACEMENT,
                performedAtEpochMillis = 7_000L,
                odometerKm = 3_000
            )
        )

        initializer.initialize(nowEpochMillis = 2_000L)
        assertEquals(personalTires, database.maintenanceDao().getRuleById(personalTires.id))
        assertEquals(personalRoller, database.maintenanceDao().getRuleById(personalRoller.id))
        assertEquals(historyId, database.maintenanceDao().getRecordsForMotorcycle(genioId).single().id)

        initializer.initialize(nowEpochMillis = 3_000L)
        assertEquals(personalTires, database.maintenanceDao().getRuleById(personalTires.id))
        assertEquals(personalRoller, database.maintenanceDao().getRuleById(personalRoller.id))

        val editedTires = personalTires.copy(intervalKm = 16_000)
        database.maintenanceDao().updateRule(editedTires)
        initializer.initialize(nowEpochMillis = 4_000L)
        assertEquals(editedTires, database.maintenanceDao().getRuleById(editedTires.id))
        assertEquals(1, database.maintenanceDao().getRecordsForMotorcycle(genioId).size)
    }

    @Test
    fun initializerMigratesLegacyTireTemplateWithoutChangingPersonalRule() = runTest {
        val initializer = createM8DataInitializer()
        initializer.initialize(nowEpochMillis = 1_000L)
        val vixionId = addTestMotorcycle(MotorcycleModelIds.YAMAHA_VIXION_3C1)
        val tiresRule = database.maintenanceDao().getRulesForMotorcycle(vixionId)
            .single { it.componentName == TIRES_COMPONENT_NAME }
        val oldSourceReference = TireCompoundScheduleDefaults.sourceReference(10_000)
        val newSourceReference = TireCompoundScheduleDefaults.genericReference(15_000)
        val personalRule = tiresRule.copy(
            intervalKm = 10_000,
            source = ScheduleSource.CUSTOM,
            sourceReference = oldSourceReference,
            baselineOdometerKm = 2_345,
            baselineDateEpochMillis = 6_789L
        )
        database.maintenanceDao().updateRule(personalRule)
        database.openHelper.writableDatabase.execSQL(
            "UPDATE maintenance_component_templates SET intervalKm = 10000, source = 'CUSTOM', " +
                "sourceReference = ? WHERE modelId = ? AND componentKey = 'tires'",
            arrayOf(oldSourceReference, MotorcycleModelIds.YAMAHA_VIXION_3C1)
        )

        initializer.initialize(nowEpochMillis = 2_000L)

        val unchangedRule = database.maintenanceDao().getRuleById(personalRule.id)!!
        val updatedTemplate = database.motorcycleModelDao()
            .getTemplates(MotorcycleModelIds.YAMAHA_VIXION_3C1)
            .single { it.componentKey == "tires" }
        assertEquals(personalRule, unchangedRule)
        assertEquals(15_000, updatedTemplate.intervalKm)
        assertEquals(ScheduleSource.GENERIC, updatedTemplate.source)
        assertEquals(newSourceReference, updatedTemplate.sourceReference)
    }

    @Test
    fun initializerDoesNotCreateOrRecreateOwnerMotorcycles() = runTest {
        val initializer = createM8DataInitializer()
        initializer.initialize(nowEpochMillis = 1_000L)
        val bikeId = addTestMotorcycle(MotorcycleModelIds.HONDA_GENIO_110)
        val testBike = database.motorcycleDao().getById(bikeId)!!
        database.motorcycleDao().update(testBike.copy(name = "Edited Test Motorcycle"))
        initializer.initialize(nowEpochMillis = 2_000L)
        assertEquals("Edited Test Motorcycle", database.motorcycleDao().getById(bikeId)!!.name)
        assertEquals(1, database.motorcycleDao().getAll().size)
        database.motorcycleDao().deleteById(bikeId)
        initializer.initialize(nowEpochMillis = 3_000L)
        assertTrue(database.motorcycleDao().getAll().isEmpty())
    }

    @Test
    fun addingKnownModelUsesItsTemplatesWithoutAutomaticOwnerProfile() = runTest {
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

        assertEquals("Genio", database.motorcycleDao().getById(motorcycleId)!!.model)
        assertEquals(8, database.maintenanceDao().getRulesForMotorcycle(motorcycleId).size)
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
                ) VALUES (1, 'Synthetic legacy bike', 'Yamaha', 'Vixion', 2021, '3C1', 1,
                    12000, 1, NULL, 100, 100)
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
                ) VALUES (1, 'Synthetic legacy bike', 'Yamaha', 'Vixion', 1, 12500, 1, 2500, 100, 100)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO maintenance_records (
                    id, motorcycleId, ruleId, componentName, activityType,
                    performedAtEpochMillis, odometerKm, inspectionOutcome, notes
                ) VALUES (7, 1, NULL, 'Engine Oil', 'REPLACEMENT', 200, 12000, NULL, 'Synthetic legacy record')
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
                assertEquals(12_000, cursor.getInt(2))
                assertEquals("Synthetic legacy record", cursor.getString(3))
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
                    1, 'Synthetic Bike', 'Yamaha', 'Test Model', 2021, 'TEST', 1,
                    12345, 0, 'TEST-PLATE', '2032-05-12',
                    'Test Brand', '90/90-17', 2021,
                    'Test Brand', '100/80-17', 2022,
                    'synthetic-oil', 2300, 100, 200
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO oil_products (
                    id, brand, productName, sae, baseOil, api, jaso, packaging,
                    imageResourceName, wetClutchCompatible, oilMaxKm
                ) VALUES (
                    'synthetic-oil', 'Test Brand', 'Synthetic Oil', '10W-40', 'Semi-Synthetic',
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
                    7, 1, NULL, 'Engine Oil', 'REPLACEMENT', 150, 12000,
                    NULL, 'Synthetic history', 'synthetic-oil'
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
                assertEquals("2032-05-12", cursor.getString(2))
                assertEquals("Test Brand", cursor.getString(3))
                assertEquals("90/90-17", cursor.getString(4))
                assertEquals(2021, cursor.getInt(5))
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
                assertEquals("Test Brand", cursor.getString(1))
                assertTrue(cursor.isNull(2))
                assertEquals("90/90-17", cursor.getString(3))
                assertTrue(cursor.isNull(4))
                assertEquals(2021, cursor.getInt(5))
                assertTrue(cursor.isNull(6))
                assertTrue(cursor.isNull(7))

                assertTrue(cursor.moveToNext())
                assertEquals("REAR", cursor.getString(0))
                assertEquals("Test Brand", cursor.getString(1))
                assertEquals("100/80-17", cursor.getString(3))
                assertTrue(cursor.isNull(4))
                assertEquals(2022, cursor.getInt(5))
                assertTrue(cursor.isNull(6))
                assertTrue(cursor.isNull(7))
                assertFalse(cursor.moveToNext())
            }
            migrated.query("SELECT category FROM oil_products WHERE id = 'synthetic-oil'").use { cursor ->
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
                assertEquals("Synthetic history", cursor.getString(1))
                assertEquals("synthetic-oil", cursor.getString(2))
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
                    10000, 180, 'CUSTOM', 'Synthetic interval',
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
                assertEquals("Synthetic interval", cursor.getString(4))
                assertEquals(9_000, cursor.getInt(5))
                assertEquals(100L, cursor.getLong(6))
                for (index in 7..12) {
                    assertTrue(cursor.isNull(index))
                }
                assertFalse(cursor.moveToNext())
            }
        }
    }

    @Test
    fun roomV6ToV8MigrationPreservesDataAndMovesPreferencesOutOfLegacyColumns() {
            val helper = MigrationTestHelper(
                InstrumentationRegistry.getInstrumentation(),
                AppDatabase::class.java
            )
            val dbName = "synthetic-v6-v7-migration-test"
            helper.createDatabase(dbName, 6).apply {
                execSQL(
                    """
                    INSERT INTO motorcycles (
                        id, name, brand, model, modelId, isVariantConfirmed,
                        currentOdometerKm, hasUnknownServiceHistory, selectedOilProductId,
                        selectedFinalDriveOilProductId, personalOilTargetKm,
                        createdAtEpochMillis, updatedAtEpochMillis
                    ) VALUES (
                        1, 'Synthetic motorcycle', 'Yamaha', 'V-IXION 150',
                        'yamaha_vixion_3c1', 1, 2400, 1, 'synthetic_oil_id',
                        NULL, 1750, 100, 200
                    )
                    """.trimIndent()
                )
                execSQL(
                    """
                    INSERT INTO motorcycle_tires (
                        id, motorcycleId, position, brand, model, tireSize, dotWeek,
                        dotYear, installedAtOdometerKm, installedAtEpochMillis
                    ) VALUES (
                        7, 1, 'FRONT', 'Synthetic Tire', 'Test Road',
                        '110/70-17', 7, 2021, 12000, 300
                    )
                    """.trimIndent()
                )
                execSQL(
                    """
                    INSERT INTO odometer_entries (
                        id, motorcycleId, readingKm, recordedAtEpochMillis, isCorrection,
                        previousReadingKm, correctionReason
                    ) VALUES (9, 1, 2400, 200, 0, NULL, NULL)
                    """.trimIndent()
                )
                execSQL(
                    """
                    INSERT INTO maintenance_rules (
                        id, motorcycleId, componentName, activityType, intervalType,
                        intervalKm, intervalDays, source, sourceReference,
                        baselineOdometerKm, baselineDateEpochMillis, personalTargetKm,
                        personalTargetDays, limitKm, limitDays, limitSource, limitReference,
                        isActive
                    ) VALUES (
                        11, 1,                         'Synthetic component', 'REPLACEMENT', 'HYBRID',
                        5000, 365, 'MANUFACTURER', 'Synthetic source', 700, 80,
                        4000, 300, 6000, 400, 'CUSTOM', 'Synthetic limit', 0
                    )
                    """.trimIndent()
                )
                execSQL(
                    """
                    INSERT INTO maintenance_records (
                        id, motorcycleId, ruleId, componentName, activityType,
                        performedAtEpochMillis, odometerKm, inspectionOutcome, notes, oilProductId
                    ) VALUES (
                        13, 1, 11, 'Synthetic component', 'REPLACEMENT',
                        300, 500, NULL, 'Synthetic history', 'synthetic_oil_id'
                    )
                    """.trimIndent()
                )
                close()
            }

            helper.runMigrationsAndValidate(
                dbName,
                8,
                true,
                AppDatabase.MIGRATION_6_7,
                AppDatabase.MIGRATION_7_8
            ).use { migrated ->
                migrated.query(
                    """
                    SELECT preferredOilProductId, preferredFinalDriveOilProductId,
                        personalOilTargetKm
                    FROM motorcycle_preferences WHERE motorcycleId = 1
                    """.trimIndent()
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("synthetic_oil_id", cursor.getString(0))
                    assertTrue(cursor.isNull(1))
                    assertEquals(1750, cursor.getInt(2))
                }
                migrated.query(
                    """
                    SELECT personalTargetKm, personalTargetDays, personalLimitKm,
                        personalLimitDays, personalLimitSource, personalLimitReference
                    FROM rule_preferences WHERE ruleId = 11
                    """.trimIndent()
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(4000, cursor.getInt(0))
                    assertEquals(300, cursor.getInt(1))
                    assertEquals(6000, cursor.getInt(2))
                    assertEquals(400, cursor.getInt(3))
                    assertEquals("CUSTOM", cursor.getString(4))
                    assertEquals("Synthetic limit", cursor.getString(5))
                }
                migrated.query(
                    """
                    SELECT id, motorcycleId, position, tireSize, dotWeek, dotYear,
                        installedAtOdometerKm, installedAtEpochMillis, tireProductId
                    FROM motorcycle_tires WHERE id = 7
                    """.trimIndent()
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(1L, cursor.getLong(1))
                    assertEquals(TirePosition.FRONT.name, cursor.getString(2))
                    assertEquals("110/70-17", cursor.getString(3))
                    assertEquals(7, cursor.getInt(4))
                    assertEquals(2021, cursor.getInt(5))
                    assertEquals(12_000, cursor.getInt(6))
                    assertEquals(300L, cursor.getLong(7))
                    assertTrue(cursor.isNull(8))
                }
                migrated.query(
                    """
                    SELECT baselineOdometerKm, baselineDateEpochMillis, personalTargetKm,
                        personalTargetDays, limitKm, limitDays, limitSource, limitReference, isActive
                    FROM maintenance_rules WHERE id = 11
                    """.trimIndent()
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(700, cursor.getInt(0))
                    assertEquals(80L, cursor.getLong(1))
                    for (index in 2..7) assertTrue(cursor.isNull(index))
                    assertEquals(0, cursor.getInt(8))
                }
                migrated.query(
                    """
                    SELECT selectedOilProductId, selectedFinalDriveOilProductId,
                        personalOilTargetKm, frontTireBrand, frontTireSize,
                        frontTireProductionYear, rearTireBrand, rearTireSize,
                        rearTireProductionYear
                    FROM motorcycles WHERE id = 1
                    """.trimIndent()
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    for (index in 0..1) assertTrue(cursor.isNull(index))
                    assertEquals(0, cursor.getInt(2))
                    for (index in 3..8) assertTrue(cursor.isNull(index))
                }
                migrated.query("SELECT COUNT(*) FROM odometer_entries").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(1, cursor.getInt(0))
                }
                migrated.query("SELECT oilProductId FROM maintenance_records WHERE id = 13")
                    .use { cursor ->
                        assertTrue(cursor.moveToFirst())
                        assertEquals("synthetic_oil_id", cursor.getString(0))
                    }
                migrated.query("PRAGMA foreign_key_check").use { cursor ->
                    assertFalse(cursor.moveToFirst())
                }
            }
        }

    @Test
    fun roomV7ToV8MigrationMakesLegacyCopiesInertWithoutChangingNormalizedData() {
            val helper = MigrationTestHelper(
                InstrumentationRegistry.getInstrumentation(),
                AppDatabase::class.java
            )
            val dbName = "synthetic-v7-v8-migration-test"
            helper.createDatabase(dbName, 7).apply {
                execSQL(
                    """
                    INSERT INTO motorcycles (
                        id, name, brand, model, isVariantConfirmed, currentOdometerKm,
                        hasUnknownServiceHistory, frontTireBrand, frontTireSize,
                        frontTireProductionYear, selectedOilProductId,
                        selectedFinalDriveOilProductId, personalOilTargetKm,
                        createdAtEpochMillis, updatedAtEpochMillis
                    ) VALUES (
                        1, 'Synthetic motorcycle', 'Example', 'Commuter', 0, 12000,
                        1, 'Synthetic copy', '110/70-17', 2023, 'synthetic-oil',
                        NULL, 2000, 100, 200
                    )
                    """.trimIndent()
                )
                execSQL(
                    """
                    INSERT INTO motorcycle_preferences (
                        motorcycleId, preferredOilProductId,
                        preferredFinalDriveOilProductId, personalOilTargetKm
                    ) VALUES (1, 'preferred-oil', NULL, 1800)
                    """.trimIndent()
                )
                execSQL(
                    """
                    INSERT INTO motorcycle_tires (
                        id, motorcycleId, position, brand, model, tireSize, dotWeek,
                        dotYear, installedAtOdometerKm, installedAtEpochMillis, tireProductId
                    ) VALUES (2, 1, 'FRONT', 'Synthetic brand', 'Synthetic model',
                        '110/70-17', 18, 2023, 11000, 150, NULL)
                    """.trimIndent()
                )
                execSQL(
                    """
                    INSERT INTO maintenance_rules (
                        id, motorcycleId, componentName, activityType, intervalType,
                        intervalKm, source, baselineOdometerKm, baselineDateEpochMillis,
                        personalTargetKm, limitKm, limitSource, isActive
                    ) VALUES (
                        3, 1, 'Drive Chain', 'REPLACEMENT', 'DISTANCE', 5000,
                        'CUSTOM', 10000, 120, 4000, 6000, 'CUSTOM', 0
                    )
                    """.trimIndent()
                )
                execSQL(
                    """
                    INSERT INTO rule_preferences (
                        ruleId, personalTargetKm, personalLimitKm,
                        personalLimitSource, personalLimitReference
                    ) VALUES (3, 3500, 7000, 'CUSTOM', 'Synthetic preference')
                    """.trimIndent()
                )
                close()
            }

            helper.runMigrationsAndValidate(
                dbName,
                8,
                true,
                AppDatabase.MIGRATION_7_8
            ).use { migrated ->
                migrated.query(
                    """
                    SELECT preferredOilProductId, personalOilTargetKm
                    FROM motorcycle_preferences WHERE motorcycleId = 1
                    """.trimIndent()
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("preferred-oil", cursor.getString(0))
                    assertEquals(1800, cursor.getInt(1))
                }
                migrated.query(
                    """
                    SELECT tireSize, dotWeek, dotYear, installedAtOdometerKm,
                        installedAtEpochMillis
                    FROM motorcycle_tires WHERE id = 2
                    """.trimIndent()
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("110/70-17", cursor.getString(0))
                    assertEquals(18, cursor.getInt(1))
                    assertEquals(2023, cursor.getInt(2))
                    assertEquals(11000, cursor.getInt(3))
                    assertEquals(150L, cursor.getLong(4))
                }
                migrated.query(
                    """
                    SELECT personalTargetKm, personalLimitKm, personalLimitReference
                    FROM rule_preferences WHERE ruleId = 3
                    """.trimIndent()
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(3500, cursor.getInt(0))
                    assertEquals(7000, cursor.getInt(1))
                    assertEquals("Synthetic preference", cursor.getString(2))
                }
                migrated.query(
                    """
                    SELECT baselineOdometerKm, baselineDateEpochMillis, isActive,
                        personalTargetKm, limitKm
                    FROM maintenance_rules WHERE id = 3
                    """.trimIndent()
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(10000, cursor.getInt(0))
                    assertEquals(120L, cursor.getLong(1))
                    assertEquals(0, cursor.getInt(2))
                    assertTrue(cursor.isNull(3))
                    assertTrue(cursor.isNull(4))
                }
                migrated.query(
                    """
                    SELECT frontTireBrand, frontTireSize, frontTireProductionYear,
                        selectedOilProductId, personalOilTargetKm
                    FROM motorcycles WHERE id = 1
                    """.trimIndent()
                ).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    for (index in 0..3) assertTrue(cursor.isNull(index))
                    assertEquals(0, cursor.getInt(4))
                }
        }
    }

    @Test
    fun roomV8ToV9MigrationAddsNullableSortOrderWithoutChangingRulesOrHistory() {
                val helper = MigrationTestHelper(
                    InstrumentationRegistry.getInstrumentation(),
                    AppDatabase::class.java
                )
                val dbName = "synthetic-v8-v9-sort-order-migration"
                helper.createDatabase(dbName, 8).apply {
                    execSQL(
                        """
                        INSERT INTO motorcycles (
                            id, name, brand, model, isVariantConfirmed, currentOdometerKm,
                            hasUnknownServiceHistory, personalOilTargetKm,
                            createdAtEpochMillis, updatedAtEpochMillis
                        ) VALUES (1, 'Synthetic motorcycle', 'Example', 'Commuter', 0, 12000,
                            1, 0, 100, 200)
                        """.trimIndent()
                    )
                    execSQL(
                        """
                        INSERT INTO maintenance_rules (
                            id, motorcycleId, componentName, activityType, intervalType, intervalKm,
                            source, baselineOdometerKm, baselineDateEpochMillis, isActive
                        ) VALUES (3, 1, 'Engine Oil', 'REPLACEMENT', 'DISTANCE', 3000,
                            'GENERIC', 11000, 120, 1)
                        """.trimIndent()
                    )
                    execSQL(
                        """
                        INSERT INTO rule_preferences (
                            ruleId, personalTargetKm, personalLimitKm, personalLimitSource,
                            personalLimitReference
                        ) VALUES (3, 2500, 6000, 'CUSTOM', 'Synthetic preference')
                        """.trimIndent()
                    )
                    execSQL(
                        """
                        INSERT INTO maintenance_records (
                            id, motorcycleId, ruleId, componentName, activityType,
                            performedAtEpochMillis, odometerKm, inspectionOutcome, notes, oilProductId
                        ) VALUES (4, 1, 3, 'Engine Oil', 'REPLACEMENT', 130, 11000,
                            NULL, 'Synthetic history', NULL)
                        """.trimIndent()
                    )
                    close()
                }

                helper.runMigrationsAndValidate(
                    dbName,
                    9,
                    true,
                    AppDatabase.MIGRATION_8_9
                ).use { migrated ->
                    migrated.query(
                        """
                        SELECT sortOrder, personalTargetKm, personalLimitKm, personalLimitReference
                        FROM rule_preferences WHERE ruleId = 3
                        """.trimIndent()
                    ).use { cursor ->
                        assertTrue(cursor.moveToFirst())
                        assertTrue(cursor.isNull(0))
                        assertEquals(2500, cursor.getInt(1))
                        assertEquals(6000, cursor.getInt(2))
                        assertEquals("Synthetic preference", cursor.getString(3))
                    }
                    migrated.query(
                        """
                        SELECT baselineOdometerKm, baselineDateEpochMillis, isActive
                        FROM maintenance_rules WHERE id = 3
                        """.trimIndent()
                    ).use { cursor ->
                        assertTrue(cursor.moveToFirst())
                        assertEquals(11000, cursor.getInt(0))
                        assertEquals(120L, cursor.getLong(1))
                        assertEquals(1, cursor.getInt(2))
                    }
                    migrated.query(
                        "SELECT COUNT(*) FROM maintenance_records WHERE id = 4 AND ruleId = 3"
                    ).use { cursor ->
                        assertTrue(cursor.moveToFirst())
                        assertEquals(1, cursor.getInt(0))
                    }
                }
            }
        }

    @Test
    fun roomV9ToV10MigrationAddsMotorcycleMediaAndCustomCatalogTables() {
                val helper = MigrationTestHelper(
                    InstrumentationRegistry.getInstrumentation(),
                    AppDatabase::class.java
                )
                val dbName = "synthetic-v9-v10-personal-catalog-migration"
                helper.createDatabase(dbName, 9).apply {
                    execSQL(
                        """
                        INSERT INTO motorcycles (
                            id, name, brand, model, isVariantConfirmed, currentOdometerKm,
                            hasUnknownServiceHistory, personalOilTargetKm,
                            createdAtEpochMillis, updatedAtEpochMillis
                        ) VALUES (1, 'Synthetic motorcycle', 'Example', 'Commuter', 0, 12000,
                            1, 0, 100, 200)
                        """.trimIndent()
                    )
                    close()
                }
                helper.runMigrationsAndValidate(
                    dbName,
                    10,
                    true,
                    AppDatabase.MIGRATION_9_10
                ).use { migrated ->
                    migrated.query(
                        "PRAGMA table_info(motorcycles)"
                    ).use { cursor ->
                        var mediaColumnFound = false
                        while (cursor.moveToNext()) {
                            if (cursor.getString(1) == "mediaRef") mediaColumnFound = true
                        }
                        assertTrue(mediaColumnFound)
                    }
                    migrated.query(
                        "SELECT COUNT(*) FROM custom_oil_products"
                    ).use { cursor ->
                        assertTrue(cursor.moveToFirst())
                        assertEquals(0, cursor.getInt(0))
                    }
                    migrated.query(
                        "SELECT COUNT(*) FROM custom_tire_products"
                    ).use { cursor ->
                        assertTrue(cursor.moveToFirst())
                        assertEquals(0, cursor.getInt(0))
                    }
                }
}
