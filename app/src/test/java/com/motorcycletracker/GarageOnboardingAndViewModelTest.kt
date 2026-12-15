package com.motorcycletracker

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.MotorcycleModelDao
import com.motorcycletracker.data.local.dao.MotorcycleTireDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.dao.PersonalPreferencesDao
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceComponentTemplateEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelTirePressureEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.local.entity.RulePreferencesEntity
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.domain.schedule.ScheduleStatus
import com.motorcycletracker.data.repository.EditMotorcycleInput
import com.motorcycletracker.data.repository.LocalGarageRepository
import com.motorcycletracker.data.repository.LocalMaintenanceRepository
import com.motorcycletracker.data.repository.LocalTireRepository
import com.motorcycletracker.data.repository.NewMotorcycleInput
import com.motorcycletracker.data.repository.TransactionRunner
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.OilProductCatalog
import com.motorcycletracker.domain.template.MotorcycleTemplatePreset
import com.motorcycletracker.domain.tire.TireDotCodeParser
import com.motorcycletracker.ui.garage.AddEditFieldError
import com.motorcycletracker.ui.garage.AddEditMotorcycleViewModel
import com.motorcycletracker.ui.garage.evaluateDashboardSecondaryComponent
import com.motorcycletracker.ui.garage.MotorcycleDetailViewModel
import com.motorcycletracker.ui.garage.OdometerDialogError
import com.motorcycletracker.ui.garage.OdometerDialogMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GarageOnboardingAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createRepos(): Triple<LocalGarageRepository, LocalMaintenanceRepository, TestGarageStore> {
        val store = TestGarageStore()
        val tx = object : TransactionRunner {
            override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
        }
        val garageRepo = LocalGarageRepository(
            motorcycleDao = store.motorcycleDao,
            odometerDao = store.odometerDao,
            transactionRunner = tx,
            maintenanceDao = store.maintenanceDao,
            motorcycleModelDao = store.motorcycleModelDao,
            motorcycleTireDao = store.motorcycleTireDao,
            personalPreferencesDao = store.personalPreferencesDao
        )
        val maintenanceRepo = LocalMaintenanceRepository(
            motorcycleDao = store.motorcycleDao,
            maintenanceDao = store.maintenanceDao,
            transactionRunner = tx,
            personalPreferencesDao = store.personalPreferencesDao
        )
        return Triple(garageRepo, maintenanceRepo, store)
    }

    @Test
    fun addMotorcycleWithVixionPreset_createsGenericRulesAndUpdatesProfileWithoutLosingOdometer() = runTest {
        val (garageRepo, maintenanceRepo, _) = createRepos()

        val bikeId = garageRepo.addMotorcycleWithPreset(
            input = NewMotorcycleInput(
                name = "Synthetic Vixion",
                brand = "Yamaha",
                model = "Vixion",
                year = 2021,
                isVariantConfirmed = false,
                initialOdometerKm = 12_400,
                hasUnknownServiceHistory = true
            ),
            preset = MotorcycleTemplatePreset.VIXION_GENERIC_BASELINE,
            recordedAtEpochMillis = 1_000L
        )

        val rules = maintenanceRepo.observeRules(bikeId).first()
        assertEquals(6, rules.size)
        assertTrue(rules.all { it.source == ScheduleSource.GENERIC })

        garageRepo.updateMotorcycleProfile(
            EditMotorcycleInput(
                id = bikeId,
                name = "Synthetic Vixion Updated",
                brand = "Yamaha",
                model = "Vixion",
                year = 2021,
                variant = "Old Vixion",
                isVariantConfirmed = true,
                hasUnknownServiceHistory = false,
                notes = "Synthetic profile fixture"
            ),
            updatedAtEpochMillis = 2_000L
        )

        val updated = garageRepo.getMotorcycle(bikeId)!!
        assertEquals("Synthetic Vixion Updated", updated.name)
        assertEquals(12_400, updated.currentOdometerKm)
        assertTrue(updated.isVariantConfirmed)
        assertFalse(updated.hasUnknownServiceHistory)
    }

    @Test
    fun dashboardSecondaryComponentUsesModelTemplateAndRequiresMatchingRule() {
        fun ruleFor(modelId: String): MaintenanceRuleEntity {
            val template = MotorcycleModelCatalog.garageSecondaryComponentTemplate(modelId)!!
            return MaintenanceRuleEntity(
                motorcycleId = 1L,
                componentName = template.componentName,
                activityType = template.activityType,
                intervalType = template.intervalType,
                intervalKm = template.intervalKm,
                intervalDays = template.intervalDays,
                source = template.source,
                sourceReference = template.sourceReference
            )
        }

        val vixion = evaluateDashboardSecondaryComponent(
            modelId = MotorcycleModelIds.YAMAHA_VIXION_3C1,
            rules = listOf(ruleFor(MotorcycleModelIds.YAMAHA_VIXION_3C1)),
            currentOdometerKm = 12_000,
            nowEpochMillis = 1_000L
        )
        assertEquals("oil_filter_element", vixion?.componentKey)
        assertEquals("Oil Filter Element", vixion?.componentName)
        assertEquals(ScheduleStatus.UNKNOWN_BASELINE, vixion?.status)

        val genio = evaluateDashboardSecondaryComponent(
            modelId = MotorcycleModelIds.HONDA_GENIO_110,
            rules = listOf(ruleFor(MotorcycleModelIds.HONDA_GENIO_110)),
            currentOdometerKm = 0,
            nowEpochMillis = 1_000L
        )
        assertEquals("final_drive_oil", genio?.componentKey)
        assertEquals("Final Drive Oil", genio?.componentName)
        assertEquals(ScheduleStatus.UNKNOWN_BASELINE, genio?.status)

        assertNull(
            evaluateDashboardSecondaryComponent(
                modelId = MotorcycleModelIds.HONDA_GENIO_110,
                rules = emptyList(),
                currentOdometerKm = 0,
                nowEpochMillis = 1_000L
            )
        )
    }

    @Test
    fun addEditViewModel_validatesRequiredFieldsAndSavesWithPreset() = runTest {
        val (garageRepo, maintenanceRepo, _) = createRepos()
        val vm = AddEditMotorcycleViewModel(motorcycleId = null, garageRepository = garageRepo)

        assertEquals("", vm.uiState.value.registrationExpiryDate)

        var savedId: Long? = null
        vm.save { savedId = it }
        assertEquals(AddEditFieldError.REQUIRED, vm.uiState.value.nameError)
        assertEquals(AddEditFieldError.INVALID_ODOMETER, vm.uiState.value.odometerError)
        assertEquals(null, savedId)

        vm.onNameChange("Genio Harian")
        vm.onBrandChange("Honda")
        vm.onModelChange("Genio")
        vm.onYearChange("2022")
        vm.onInitialOdometerChange("12300")
        vm.onPresetSelected(MotorcycleTemplatePreset.GENERIC_COMMUTER)

        vm.save { savedId = it }
        advanceUntilIdle()

        assertTrue(savedId != null)
        val nonNullSavedId = savedId!!
        val savedBike = garageRepo.getMotorcycle(nonNullSavedId)!!
        assertFalse(savedBike.isVariantConfirmed)
        assertTrue(savedBike.hasUnknownServiceHistory)
        assertEquals(7, maintenanceRepo.observeRules(nonNullSavedId).first().size)
    }

    @Test
    fun addMotorcycleFromGenioModel_keepsInstalledTireDataEmptyUntilEntered() = runTest {
        val (garageRepo, maintenanceRepo, store) = createRepos()
        val vm = AddEditMotorcycleViewModel(
            motorcycleId = null,
            garageRepository = garageRepo,
            motorcycleModelsFlow = flowOf(MotorcycleModelCatalog.models),
            oilProductsFlow = flowOf(OilProductCatalog.products),
            oilCompatibilityFlow = flowOf(MotorcycleModelCatalog.oilCompatibility)
        )
        advanceUntilIdle()

        vm.onModelSelected(MotorcycleModelIds.HONDA_GENIO_110)
        assertEquals("Honda", vm.uiState.value.brand)
        assertEquals("Genio", vm.uiState.value.model)
        assertEquals("", vm.uiState.value.frontTireSize)
        assertEquals("", vm.uiState.value.rearTireSize)
        assertFalse(vm.uiState.value.isVariantConfirmed)

        vm.onNameChange("Genio Harian")
        vm.onInitialOdometerChange("14000")
        vm.onFrontTireDotChange("1722")
        vm.onRearTireDotChange("1622")
        vm.onSelectedOilProductChange("ahm_mpx2_10w30")
        var savedId: Long? = null
        vm.save { savedId = it }
        advanceUntilIdle()

        assertTrue(savedId != null)
        val bikeId = savedId!!
        val bike = garageRepo.getMotorcycle(bikeId)!!
        assertEquals(MotorcycleModelIds.HONDA_GENIO_110, bike.modelId)
        assertEquals(
            "ahm_mpx2_10w30",
            garageRepo.getMotorcyclePreferences(bikeId)?.preferredOilProductId
        )
        assertNull(bike.frontTireProductionYear)
        assertNull(bike.rearTireProductionYear)
        val rules = maintenanceRepo.observeRules(bikeId).first()
        assertEquals(8, rules.size)
        assertTrue(rules.all { it.baselineOdometerKm == null && it.baselineDateEpochMillis == null })

        val tires = store.motorcycleTireDao.getForMotorcycle(bikeId).associateBy { it.position }
        assertEquals(17, tires[TirePosition.FRONT]?.dotWeek)
        assertEquals(16, tires[TirePosition.REAR]?.dotWeek)
        assertEquals(2_022, tires[TirePosition.FRONT]?.dotYear)
        assertEquals(null, tires[TirePosition.FRONT]?.installedAtOdometerKm)
        assertEquals(null, tires[TirePosition.REAR]?.installedAtEpochMillis)
    }

    @Test
    fun updateMotorcycleProfileSynchronizesTireFieldsWithoutLosingInstallationBaseline() = runTest {
        val (garageRepo, _, store) = createRepos()
        val bikeId = garageRepo.addMotorcycle(
            NewMotorcycleInput(
                name = "Synthetic Commuter",
                brand = "Example",
                model = "Commuter",
                initialOdometerKm = 12_000
            ),
            recordedAtEpochMillis = 1_000L
        )
        store.motorcycleTireDao.insertAll(
            listOf(
                MotorcycleTireEntity(
                    motorcycleId = bikeId,
                    position = TirePosition.FRONT,
                    brand = "Old Tire",
                    model = "Old Road",
                    tireSize = "110/70-17",
                    dotWeek = 7,
                    dotYear = 2021,
                    installedAtOdometerKm = 10_000,
                    installedAtEpochMillis = 500L
                )
            )
        )

        val updated = garageRepo.updateMotorcycleProfile(
            EditMotorcycleInput(
                id = bikeId,
                name = "Synthetic Commuter",
                brand = "Example",
                model = "Commuter",
                isVariantConfirmed = false,
                hasUnknownServiceHistory = true,
                frontTireBrand = "Updated Tire",
                frontTireModel = "Updated Road",
                frontTireSize = "100/80-17",
                frontTireProductionYear = 2024,
                frontTireDotCode = TireDotCodeParser.parse("20/24"),
                syncMotorcycleTires = true
            ),
            updatedAtEpochMillis = 2_000L
        )

        assertTrue(updated)
        val tire = store.motorcycleTireDao.getForMotorcycle(bikeId).single()
        assertEquals("Updated Tire", tire.brand)
        assertEquals("Updated Road", tire.model)
        assertEquals("100/80-17", tire.tireSize)
        assertEquals(20, tire.dotWeek)
        assertEquals(2024, tire.dotYear)
        assertEquals(10_000, tire.installedAtOdometerKm)
        assertEquals(500L, tire.installedAtEpochMillis)
    }

    @Test
    fun editMotorcycleViewModelLoadsTireProfileFromMotorcycleTires() = runTest {
        val (garageRepo, _, store) = createRepos()
        val bikeId = garageRepo.addMotorcycle(
            NewMotorcycleInput(
                name = "Synthetic Commuter",
                brand = "Example",
                model = "Commuter",
                initialOdometerKm = 12_000
            ),
            recordedAtEpochMillis = 1_000L
        )
        store.motorcycleTireDao.insertAll(
            listOf(
                MotorcycleTireEntity(
                    motorcycleId = bikeId,
                    position = TirePosition.FRONT,
                    brand = "Example Tire",
                    model = "Road One",
                    tireSize = "110/70-17",
                    dotWeek = 7,
                    dotYear = 2021,
                    installedAtOdometerKm = 10_000,
                    installedAtEpochMillis = 500L
                )
            )
        )
        val transactionRunner = object : TransactionRunner {
            override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
        }
        val tireRepository = LocalTireRepository(
            motorcycleDao = store.motorcycleDao,
            motorcycleTireDao = store.motorcycleTireDao,
            maintenanceDao = store.maintenanceDao,
            transactionRunner = transactionRunner
        )
        val viewModel = AddEditMotorcycleViewModel(
            motorcycleId = bikeId,
            garageRepository = garageRepo,
            tireRepository = tireRepository
        )

        advanceUntilIdle()

        assertEquals("Example Tire", viewModel.uiState.value.frontTireBrand)
        assertEquals("Road One", viewModel.uiState.value.frontTireModel)
        assertEquals("110/70-17", viewModel.uiState.value.frontTireSize)
        assertEquals("07/21", viewModel.uiState.value.frontTireDotText)
    }

    @Test
    fun detailViewModel_blocksNormalDecreaseThenCommitsAuditedCorrection() = runTest {
        val (garageRepo, maintenanceRepo, _) = createRepos()
        val bikeId = garageRepo.addMotorcycleWithPreset(
            input = NewMotorcycleInput(
                name = "Vixion",
                brand = "Yamaha",
                model = "Vixion",
                year = 2021,
                initialOdometerKm = 12_000
            ),
            preset = MotorcycleTemplatePreset.VIXION_GENERIC_BASELINE,
            recordedAtEpochMillis = 1_000L
        )

        val vm = MotorcycleDetailViewModel(
            motorcycleId = bikeId,
            garageRepository = garageRepo,
            maintenanceRepository = maintenanceRepo,
            clockMillis = { 5_000L }
        )
        val collector = backgroundScope.launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.openNormalUpdateDialog()
        vm.onDialogKmChange("11500")
        vm.submitOdometerDialog()
        advanceUntilIdle()

        assertEquals(OdometerDialogMode.NORMAL_UPDATE, vm.uiState.value.odometerDialog.mode)
        assertEquals(OdometerDialogError.DECREASE_BLOCKED, vm.uiState.value.odometerDialog.error)

        vm.switchDecreaseToCorrection()
        advanceUntilIdle()
        assertEquals(OdometerDialogMode.CORRECTION, vm.uiState.value.odometerDialog.mode)
        vm.submitOdometerDialog()
        advanceUntilIdle()
        assertEquals(OdometerDialogError.REASON_REQUIRED, vm.uiState.value.odometerDialog.error)

        vm.onDialogReasonChange("Synthetic correction reason")
        vm.submitOdometerDialog()
        advanceUntilIdle()

        assertEquals(OdometerDialogMode.NONE, vm.uiState.value.odometerDialog.mode)
        assertEquals(11_500, vm.uiState.value.motorcycle?.currentOdometerKm)
        val latestAudit = vm.uiState.value.odometerHistory.first()
        assertTrue(latestAudit.isCorrection)
        assertEquals(12_000, latestAudit.previousReadingKm)
        assertEquals("Synthetic correction reason", latestAudit.correctionReason)
        collector.cancel()
    }

    @Test
    fun detailViewModel_persistsAndResetsPerMotorComponentOrder() = runTest {
        val (garageRepo, maintenanceRepo, store) = createRepos()
        store.personalPreferencesDao.saveRulePreferences(
            RulePreferencesEntity(ruleId = 20L, personalTargetKm = 2_500)
        )
        store.personalPreferencesDao.saveRulePreferences(
            RulePreferencesEntity(ruleId = 99L, sortOrder = 8)
        )
        val vm = MotorcycleDetailViewModel(
            motorcycleId = 1L,
            garageRepository = garageRepo,
            maintenanceRepository = maintenanceRepo,
            personalPreferencesDao = store.personalPreferencesDao
        )

        vm.moveComponent(listOf(10L, 20L, 30L), ruleId = 20L, direction = -1)
        advanceUntilIdle()

        assertEquals(1, store.personalPreferencesDao.getRulePreferences(10L)?.sortOrder)
        assertEquals(0, store.personalPreferencesDao.getRulePreferences(20L)?.sortOrder)
        assertEquals(2_500, store.personalPreferencesDao.getRulePreferences(20L)?.personalTargetKm)
        assertEquals(2, store.personalPreferencesDao.getRulePreferences(30L)?.sortOrder)

        vm.resetComponentOrder(listOf(10L, 20L, 30L))
        advanceUntilIdle()

        assertNull(store.personalPreferencesDao.getRulePreferences(10L)?.sortOrder)
        assertNull(store.personalPreferencesDao.getRulePreferences(20L)?.sortOrder)
        assertNull(store.personalPreferencesDao.getRulePreferences(30L)?.sortOrder)
        assertEquals(8, store.personalPreferencesDao.getRulePreferences(99L)?.sortOrder)
    }
}

private class TestGarageStore {
    private var nextBikeId = 1L
    private var nextOdoId = 1L
    private var nextRuleId = 1L
    private var nextRecordId = 1L
    private var nextExpenseId = 1L

    private val bikes = MutableStateFlow<List<MotorcycleEntity>>(emptyList())
    private val entries = MutableStateFlow<List<OdometerEntryEntity>>(emptyList())
    private val tires = MutableStateFlow<List<MotorcycleTireEntity>>(emptyList())
    private val rules = MutableStateFlow<List<MaintenanceRuleEntity>>(emptyList())
    private val records = MutableStateFlow<List<MaintenanceRecordEntity>>(emptyList())
    private val expenses = MutableStateFlow<List<ExpenseEntity>>(emptyList())
    private val motorcyclePreferences =
        MutableStateFlow<List<MotorcyclePreferencesEntity>>(emptyList())
    private val rulePreferences = MutableStateFlow<List<RulePreferencesEntity>>(emptyList())

    val personalPreferencesDao = object : PersonalPreferencesDao {
        override fun observeMotorcyclePreferences(): Flow<List<MotorcyclePreferencesEntity>> =
            motorcyclePreferences

        override fun observeMotorcyclePreferences(
            motorcycleId: Long
        ): Flow<MotorcyclePreferencesEntity?> =
            motorcyclePreferences.map { list -> list.firstOrNull { it.motorcycleId == motorcycleId } }

        override suspend fun getAllMotorcyclePreferences(): List<MotorcyclePreferencesEntity> =
            motorcyclePreferences.value

        override suspend fun getMotorcyclePreferences(
            motorcycleId: Long
        ): MotorcyclePreferencesEntity? =
            motorcyclePreferences.value.firstOrNull { it.motorcycleId == motorcycleId }

        override suspend fun saveMotorcyclePreferences(preferences: MotorcyclePreferencesEntity) {
            motorcyclePreferences.value = motorcyclePreferences.value.filterNot {
                it.motorcycleId == preferences.motorcycleId
            } + preferences
        }

        override suspend fun saveAllMotorcyclePreferences(
            preferences: List<MotorcyclePreferencesEntity>
        ) {
            preferences.forEach { saveMotorcyclePreferences(it) }
        }

        override suspend fun clearMotorcyclePreferences(motorcycleId: Long) {
            val current = getMotorcyclePreferences(motorcycleId) ?: return
            saveMotorcyclePreferences(
                current.copy(
                    preferredOilProductId = null,
                    preferredFinalDriveOilProductId = null,
                    personalOilTargetKm = null
                )
            )
        }

        override fun observeRulePreferences(): Flow<List<RulePreferencesEntity>> = rulePreferences

        override suspend fun getAllRulePreferences(): List<RulePreferencesEntity> =
            rulePreferences.value

        override suspend fun getRulePreferences(ruleId: Long): RulePreferencesEntity? =
            rulePreferences.value.firstOrNull { it.ruleId == ruleId }

        override suspend fun saveRulePreferences(preferences: RulePreferencesEntity) {
            rulePreferences.value = rulePreferences.value.filterNot {
                it.ruleId == preferences.ruleId
            } + preferences
        }

        override suspend fun saveAllRulePreferences(preferences: List<RulePreferencesEntity>) {
            preferences.forEach { saveRulePreferences(it) }
        }

        override suspend fun clearRulePreferences(ruleId: Long) {
            val current = getRulePreferences(ruleId) ?: return
            saveRulePreferences(
                current.copy(
                    personalTargetKm = null,
                    personalTargetDays = null,
                    personalLimitKm = null,
                    personalLimitDays = null,
                    personalLimitSource = null,
                    personalLimitReference = null
                )
            )
        }

        override suspend fun clearAllMotorcyclePreferences() {
            motorcyclePreferences.value = motorcyclePreferences.value.map {
                it.copy(
                    preferredOilProductId = null,
                    preferredFinalDriveOilProductId = null,
                    personalOilTargetKm = null
                )
            }
        }

        override suspend fun clearAllRulePreferences() {
            rulePreferences.value = rulePreferences.value.map {
                it.copy(
                    personalTargetKm = null,
                    personalTargetDays = null,
                    personalLimitKm = null,
                    personalLimitDays = null,
                    personalLimitSource = null,
                    personalLimitReference = null
                )
            }
        }
    }

    val motorcycleDao = object : MotorcycleDao {
        override fun observeAll(): Flow<List<MotorcycleEntity>> = bikes
        override suspend fun getAll(): List<MotorcycleEntity> = bikes.value
        override fun observeById(id: Long): Flow<MotorcycleEntity?> = bikes.map { l -> l.firstOrNull { it.id == id } }
        override suspend fun getById(id: Long): MotorcycleEntity? = bikes.value.firstOrNull { it.id == id }
        override suspend fun insert(motorcycle: MotorcycleEntity): Long {
            val id = nextBikeId++
            bikes.value = bikes.value + motorcycle.copy(id = id)
            return id
        }
        override suspend fun update(motorcycle: MotorcycleEntity) {
            bikes.value = bikes.value.map { if (it.id == motorcycle.id) motorcycle else it }
        }
        override suspend fun updateCurrentOdometer(id: Long, newOdometerKm: Int, updatedAtEpochMillis: Long) {
            bikes.value = bikes.value.map {
                if (it.id == id) it.copy(currentOdometerKm = newOdometerKm, updatedAtEpochMillis = updatedAtEpochMillis) else it
            }
        }
        override suspend fun deleteById(id: Long) {
            bikes.value = bikes.value.filterNot { it.id == id }
        }
        override suspend fun insertAll(motorcycles: List<MotorcycleEntity>) {
            bikes.value = bikes.value + motorcycles
            val maxId = motorcycles.maxOfOrNull { it.id } ?: 0L
            if (maxId >= nextBikeId) nextBikeId = maxId + 1
        }
        override suspend fun deleteAll() {
            bikes.value = emptyList()
        }
    }

    val odometerDao = object : OdometerDao {
        override fun observeForMotorcycle(motorcycleId: Long): Flow<List<OdometerEntryEntity>> =
            entries.map { list ->
                list.filter { it.motorcycleId == motorcycleId }
                    .sortedWith(compareByDescending<OdometerEntryEntity> { it.recordedAtEpochMillis }.thenByDescending { it.id })
            }
        override suspend fun getForMotorcycle(motorcycleId: Long): List<OdometerEntryEntity> =
            entries.value.filter { it.motorcycleId == motorcycleId }
                .sortedWith(compareByDescending<OdometerEntryEntity> { it.recordedAtEpochMillis }.thenByDescending { it.id })
        override suspend fun getAllEntries(): List<OdometerEntryEntity> = entries.value
        override suspend fun insert(entry: OdometerEntryEntity): Long {
            val id = nextOdoId++
            entries.value = entries.value + entry.copy(id = id)
            return id
        }
        override suspend fun insertAll(entries: List<OdometerEntryEntity>) {
            this@TestGarageStore.entries.value = this@TestGarageStore.entries.value + entries
            val maxId = entries.maxOfOrNull { it.id } ?: 0L
            if (maxId >= nextOdoId) nextOdoId = maxId + 1
        }
        override suspend fun deleteAll() {
            entries.value = emptyList()
        }
        override suspend fun deleteForMotorcycle(motorcycleId: Long) {}
    }

    val motorcycleModelDao = object : MotorcycleModelDao {
        override fun observeAll(): Flow<List<MotorcycleModelEntity>> =
            flowOf(MotorcycleModelCatalog.models)
        override fun observeAllTemplates(): Flow<List<MaintenanceComponentTemplateEntity>> =
            flowOf(MotorcycleModelCatalog.templates)
        override suspend fun getAll(): List<MotorcycleModelEntity> = MotorcycleModelCatalog.models
        override suspend fun getById(modelId: String): MotorcycleModelEntity? =
            MotorcycleModelCatalog.models.firstOrNull { it.id == modelId }
        override suspend fun updateModelSpecificationReferenceIfMatches(
            modelId: String,
            oldReference: String,
            newReference: String
        ): Int = 0
        override fun observeById(modelId: String): Flow<MotorcycleModelEntity?> =
            flowOf(MotorcycleModelCatalog.models.firstOrNull { it.id == modelId })
        override fun observeAllOilCompatibility(): Flow<List<MotorcycleModelOilCompatibilityEntity>> =
            flowOf(MotorcycleModelCatalog.oilCompatibility)
        override fun observeOilCompatibility(
            modelId: String
        ): Flow<List<MotorcycleModelOilCompatibilityEntity>> =
            flowOf(MotorcycleModelCatalog.oilCompatibility.filter { it.modelId == modelId })
        override fun observeAllTirePressures(): Flow<List<MotorcycleModelTirePressureEntity>> =
            flowOf(MotorcycleModelCatalog.tirePressures)
        override suspend fun getTemplates(modelId: String): List<MaintenanceComponentTemplateEntity> =
            MotorcycleModelCatalog.templates.filter { it.modelId == modelId }
        override suspend fun updateTemplateSpecificationTextIfMatches(
            modelId: String,
            componentKey: String,
            oldText: String,
            newText: String
        ): Int = 0
        override suspend fun updateGenioEngineOilTemplateIntervalIfMatches(
            modelId: String,
            intervalKm: Int,
            newIntervalDays: Int,
            sourceReference: String
        ): Int = 0
        override suspend fun updateTireTemplateIntervalIfMatches(
            modelId: String,
            oldIntervalKm: Int,
            newIntervalKm: Int,
            intervalDays: Int,
            oldSourceReference: String,
            newSourceReference: String
        ): Int = 0
        override suspend fun insertModels(models: List<MotorcycleModelEntity>) = Unit
        override suspend fun insertTemplates(templates: List<MaintenanceComponentTemplateEntity>) = Unit
        override suspend fun insertTirePressures(pressures: List<MotorcycleModelTirePressureEntity>) = Unit
        override suspend fun insertOilCompatibility(
            compatibility: List<MotorcycleModelOilCompatibilityEntity>
        ) = Unit
    }

    val motorcycleTireDao = object : MotorcycleTireDao {
        override fun observeForMotorcycle(motorcycleId: Long): Flow<List<MotorcycleTireEntity>> =
            tires.map { all -> all.filter { it.motorcycleId == motorcycleId } }
        override suspend fun getForMotorcycle(motorcycleId: Long): List<MotorcycleTireEntity> =
            tires.value.filter { it.motorcycleId == motorcycleId }
        override fun observeAll(): Flow<List<MotorcycleTireEntity>> = tires
        override suspend fun getAll(): List<MotorcycleTireEntity> = tires.value
        override suspend fun insertAll(tires: List<MotorcycleTireEntity>) {
            this@TestGarageStore.tires.value = this@TestGarageStore.tires.value
                .filterNot { existing ->
                    tires.any {
                        it.motorcycleId == existing.motorcycleId && it.position == existing.position
                    }
                } + tires
        }
        override suspend fun deleteAll() {
            tires.value = emptyList()
        }
    }

    val maintenanceDao = object : MaintenanceDao {
        override fun observeRulesForMotorcycle(motorcycleId: Long): Flow<List<MaintenanceRuleEntity>> =
            rules.map { l -> l.filter { it.motorcycleId == motorcycleId } }
        override suspend fun getRulesForMotorcycle(motorcycleId: Long): List<MaintenanceRuleEntity> =
            rules.value.filter { it.motorcycleId == motorcycleId }
        override suspend fun getRuleById(ruleId: Long): MaintenanceRuleEntity? =
            rules.value.firstOrNull { it.id == ruleId }
        override fun observeAllActiveRules(): Flow<List<MaintenanceRuleEntity>> =
            rules.map { l -> l.filter { it.isActive } }
        override suspend fun getAllActiveRules(): List<MaintenanceRuleEntity> =
            rules.value.filter { it.isActive }
        override suspend fun getAllRules(): List<MaintenanceRuleEntity> = rules.value
        override suspend fun insertRule(rule: MaintenanceRuleEntity): Long {
            val id = nextRuleId++
            rules.value = rules.value + rule.copy(id = id)
            return id
        }
        override suspend fun insertRules(rules: List<MaintenanceRuleEntity>) {
            this@TestGarageStore.rules.value = this@TestGarageStore.rules.value + rules
        }
        override suspend fun updateRule(rule: MaintenanceRuleEntity) {
            rules.value = rules.value.map { if (it.id == rule.id) rule else it }
        }
        override suspend fun updateRuleBaseline(ruleId: Long, baselineOdometerKm: Int, baselineDateEpochMillis: Long) {
            rules.value = rules.value.map {
                if (it.id == ruleId) it.copy(baselineOdometerKm = baselineOdometerKm, baselineDateEpochMillis = baselineDateEpochMillis) else it
            }
        }
        override suspend fun updateRuleBaselineNullable(
            ruleId: Long,
            baselineOdometerKm: Int?,
            baselineDateEpochMillis: Long?
        ) {
            rules.value = rules.value.map {
                if (it.id == ruleId) it.copy(
                    baselineOdometerKm = baselineOdometerKm,
                    baselineDateEpochMillis = baselineDateEpochMillis
                ) else it
            }
        }
        override suspend fun deleteRuleById(ruleId: Long) {
            rules.value = rules.value.filterNot { it.id == ruleId }
        }
        override suspend fun deleteAllRules() {
            rules.value = emptyList()
        }
        override suspend fun deleteRulesForMotorcycle(motorcycleId: Long) {}
        override fun observeRecordsForMotorcycle(motorcycleId: Long): Flow<List<MaintenanceRecordEntity>> =
            records.map { l -> l.filter { it.motorcycleId == motorcycleId } }
        override suspend fun getRecordsForMotorcycle(motorcycleId: Long): List<MaintenanceRecordEntity> =
            records.value.filter { it.motorcycleId == motorcycleId }
        override suspend fun getAllRecords(): List<MaintenanceRecordEntity> = records.value
        override suspend fun insertRecord(record: MaintenanceRecordEntity): Long {
            val id = nextRecordId++
            records.value = records.value + record.copy(id = id)
            return id
        }
        override suspend fun insertRecords(records: List<MaintenanceRecordEntity>) {
            this@TestGarageStore.records.value = this@TestGarageStore.records.value + records
        }
        override suspend fun deleteAllRecords() {
            records.value = emptyList()
        }
        override suspend fun updateRecord(record: MaintenanceRecordEntity) {
            records.value = records.value.map { if (it.id == record.id) record else it }
        }
        override suspend fun deleteRecordById(recordId: Long) {
            records.value = records.value.filterNot { it.id == recordId }
        }
        override suspend fun deleteRecordsForMotorcycle(motorcycleId: Long) {}
        override fun observeExpensesForMotorcycle(motorcycleId: Long): Flow<List<ExpenseEntity>> =
            expenses.map { l -> l.filter { it.motorcycleId == motorcycleId } }
        override suspend fun getExpensesForMotorcycle(motorcycleId: Long): List<ExpenseEntity> =
            expenses.value.filter { it.motorcycleId == motorcycleId }
        override suspend fun getAllExpenses(): List<ExpenseEntity> = expenses.value
        override fun observeAllExpenses(): Flow<List<ExpenseEntity>> = expenses
        override fun observeTotalExpensesIdr(motorcycleId: Long): Flow<Long> =
            expenses.map { list -> list.filter { it.motorcycleId == motorcycleId }.sumOf { it.amountIdr } }
        override suspend fun insertExpense(expense: ExpenseEntity): Long {
            val id = nextExpenseId++
            expenses.value = expenses.value + expense.copy(id = id)
            return id
        }
        override suspend fun insertExpenses(expenses: List<ExpenseEntity>) {
            this@TestGarageStore.expenses.value = this@TestGarageStore.expenses.value + expenses
        }
        override suspend fun deleteExpenseById(expenseId: Long) {
            expenses.value = expenses.value.filterNot { it.id == expenseId }
        }
        override suspend fun deleteAllExpenses() {
            expenses.value = emptyList()
        }
        override suspend fun deleteExpensesForMotorcycle(motorcycleId: Long) {}
    }
}
