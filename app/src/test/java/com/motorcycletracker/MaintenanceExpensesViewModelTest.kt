package com.motorcycletracker

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.repository.LocalGarageRepository
import com.motorcycletracker.data.repository.LocalMaintenanceRepository
import com.motorcycletracker.data.repository.NewMotorcycleInput
import com.motorcycletracker.data.repository.TransactionRunner
import com.motorcycletracker.domain.schedule.RuleValidationError
import com.motorcycletracker.domain.schedule.ScheduleStatus
import com.motorcycletracker.domain.template.MotorcycleTemplatePreset
import com.motorcycletracker.ui.garage.ExpenseCategoryOption
import com.motorcycletracker.ui.garage.GarageDashboardViewModel
import com.motorcycletracker.ui.garage.MotorcycleDetailViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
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
class MaintenanceExpensesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createRepos(): Pair<LocalGarageRepository, LocalMaintenanceRepository> {
        val store = LocalM5Store()
        val tx = object : TransactionRunner {
            override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
        }
        val garageRepo = LocalGarageRepository(
            motorcycleDao = store.motorcycleDao,
            odometerDao = store.odometerDao,
            transactionRunner = tx,
            maintenanceDao = store.maintenanceDao
        )
        val maintenanceRepo = LocalMaintenanceRepository(
            motorcycleDao = store.motorcycleDao,
            maintenanceDao = store.maintenanceDao,
            transactionRunner = tx,
            odometerDao = store.odometerDao
        )
        return garageRepo to maintenanceRepo
    }

    @Test
    fun inspectionReplaceRequired_doesNotResetRule_thenSeparateReplacementResetsAndTracksIdr() = runTest {
        val (garageRepo, maintenanceRepo) = createRepos()
        var clock = 1_000L
        val bikeId = garageRepo.addMotorcycleWithPreset(
            input = NewMotorcycleInput(
                name = "Synthetic Vixion",
                brand = "Yamaha",
                model = "Vixion",
                year = 2021,
                initialOdometerKm = 12_000
            ),
            preset = MotorcycleTemplatePreset.VIXION_GENERIC_BASELINE,
            recordedAtEpochMillis = clock
        )

        val detailVm = MotorcycleDetailViewModel(
            motorcycleId = bikeId,
            garageRepository = garageRepo,
            maintenanceRepository = maintenanceRepo,
            clockMillis = { clock }
        )
        val dashboardVm = GarageDashboardViewModel(
            garageRepository = garageRepo,
            maintenanceRepository = maintenanceRepo,
            clockMillis = { clock }
        )

        val detailJob = backgroundScope.launch { detailVm.uiState.collect() }
        val dashJob = backgroundScope.launch { dashboardVm.uiState.collect() }
        advanceUntilIdle()

        val oilRule = detailVm.uiState.value.schedules.first { it.rule.componentName == "Engine Oil" }.rule
        assertNull(oilRule.baselineOdometerKm)

        // 1. Log Inspection (REPLACE_REQUIRED) with Rp 25.000
        clock = 2_000L
        detailVm.openInspectionDialog(oilRule)
        detailVm.onInspectionOutcomeChange(InspectionOutcome.REPLACE_REQUIRED)
        detailVm.onMaintenanceExpenseChange("25000")
        detailVm.onMaintenanceNotesChange("Oli sudah hitam")
        detailVm.submitMaintenanceDialog()
        advanceUntilIdle()

        val afterInspection = detailVm.uiState.value
        assertFalse(afterInspection.maintenanceDialog.isOpen)
        assertEquals(1, afterInspection.records.size)
        assertEquals(InspectionOutcome.REPLACE_REQUIRED, afterInspection.records.first().record.inspectionOutcome)
        assertEquals(25_000L, afterInspection.totalExpensesIdr)
        val oilEvalAfterInspection = afterInspection.schedules.first { it.rule.id == oilRule.id }.evaluation
        assertEquals(ScheduleStatus.UNKNOWN_BASELINE, oilEvalAfterInspection.status)

        // 2. Log separate Replacement from inspection CTA at higher odometer with Rp 75.000
        clock = 3_000L
        detailVm.openReplacementFromInspection(afterInspection.records.first().record)
        detailVm.onMaintenanceOdometerChange("12500")
        detailVm.onMaintenanceExpenseChange("75000")
        detailVm.submitMaintenanceDialog()
        advanceUntilIdle()

        val afterReplacement = detailVm.uiState.value
        assertEquals(2, afterReplacement.records.size)
        assertEquals(12_500, afterReplacement.motorcycle?.currentOdometerKm)
        assertEquals(100_000L, afterReplacement.totalExpensesIdr)
        val oilEvalAfterReplacement = afterReplacement.schedules.first { it.rule.id == oilRule.id }.evaluation
        assertEquals(ScheduleStatus.OK, oilEvalAfterReplacement.status)
        assertEquals(14_500, oilEvalAfterReplacement.nextDueKm)

        // 3. Log standalone expense Rp 35.000
        clock = 4_000L
        detailVm.openAddExpenseDialog()
        detailVm.onExpenseTitleChange("Chain Lube")
        detailVm.onExpenseAmountChange("35000")
        detailVm.onExpenseCategoryChange(ExpenseCategoryOption.CONSUMABLES)
        detailVm.submitExpenseDialog()
        advanceUntilIdle()

        assertEquals(135_000L, detailVm.uiState.value.totalExpensesIdr)
        assertEquals(135_000L, dashboardVm.uiState.value.items.first().totalExpensesIdr)

        detailJob.cancel()
        dashJob.cancel()
    }

    @Test
    fun addRuleDialog_rejectsManufacturerWithoutReference_andAcceptsCustomRule() = runTest {
        val (garageRepo, maintenanceRepo) = createRepos()
        val bikeId = garageRepo.addMotorcycleWithPreset(
            input = NewMotorcycleInput(
                name = "Genio",
                brand = "Honda",
                model = "Genio",
                year = 2022,
                initialOdometerKm = 12_000
            ),
            preset = MotorcycleTemplatePreset.CUSTOM_EMPTY,
            recordedAtEpochMillis = 1_000L
        )

        val vm = MotorcycleDetailViewModel(
            motorcycleId = bikeId,
            garageRepository = garageRepo,
            maintenanceRepository = maintenanceRepo
        )
        val job = backgroundScope.launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.openAddRuleDialog()
        vm.onRuleComponentChange("V-Belt")
        vm.onRuleActivityTypeChange(ActivityType.REPLACEMENT)
        vm.onRuleIntervalTypeChange(IntervalType.DISTANCE)
        vm.onRuleIntervalKmChange("24000")
        vm.onRuleSourceChange(ScheduleSource.MANUFACTURER)
        vm.submitRuleDialog()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.ruleDialog.isOpen)
        assertTrue(
            RuleValidationError.MISSING_MANUFACTURER_REFERENCE in vm.uiState.value.ruleDialog.errors
        )

        vm.onRuleSourceChange(ScheduleSource.CUSTOM)
        vm.submitRuleDialog()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.ruleDialog.isOpen)
        assertEquals(1, vm.uiState.value.schedules.size)
        assertEquals(ScheduleSource.CUSTOM, vm.uiState.value.schedules.first().rule.source)
        job.cancel()
    }
}

private class LocalM5Store {
    private var nextBikeId = 1L
    private var nextOdoId = 1L
    private var nextRuleId = 1L
    private var nextRecordId = 1L
    private var nextExpenseId = 1L

    private val bikes = MutableStateFlow<List<MotorcycleEntity>>(emptyList())
    private val entries = MutableStateFlow<List<OdometerEntryEntity>>(emptyList())
    private val rules = MutableStateFlow<List<MaintenanceRuleEntity>>(emptyList())
    private val records = MutableStateFlow<List<MaintenanceRecordEntity>>(emptyList())
    private val expenses = MutableStateFlow<List<ExpenseEntity>>(emptyList())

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
        override suspend fun getAllEntries(): List<OdometerEntryEntity> = entries.value
        override suspend fun insert(entry: OdometerEntryEntity): Long {
            val id = nextOdoId++
            entries.value = entries.value + entry.copy(id = id)
            return id
        }
        override suspend fun insertAll(entries: List<OdometerEntryEntity>) {
            this@LocalM5Store.entries.value = this@LocalM5Store.entries.value + entries
        }
        override suspend fun deleteAll() {
            entries.value = emptyList()
        }
        override suspend fun deleteForMotorcycle(motorcycleId: Long) {}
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
            this@LocalM5Store.rules.value = this@LocalM5Store.rules.value + rules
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
            records.map { l -> l.filter { it.motorcycleId == motorcycleId }.sortedByDescending { it.performedAtEpochMillis } }
        override suspend fun getRecordsForMotorcycle(motorcycleId: Long): List<MaintenanceRecordEntity> =
            records.value.filter { it.motorcycleId == motorcycleId }
        override suspend fun getAllRecords(): List<MaintenanceRecordEntity> = records.value
        override suspend fun insertRecord(record: MaintenanceRecordEntity): Long {
            val id = nextRecordId++
            records.value = records.value + record.copy(id = id)
            return id
        }
        override suspend fun insertRecords(records: List<MaintenanceRecordEntity>) {
            this@LocalM5Store.records.value = this@LocalM5Store.records.value + records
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
            expenses.map { l -> l.filter { it.motorcycleId == motorcycleId }.sortedByDescending { it.incurredAtEpochMillis } }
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
            this@LocalM5Store.expenses.value = this@LocalM5Store.expenses.value + expenses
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
