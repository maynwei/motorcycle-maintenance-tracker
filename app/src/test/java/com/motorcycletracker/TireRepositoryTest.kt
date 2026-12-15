package com.motorcycletracker

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.MotorcycleTireDao
import com.motorcycletracker.data.local.dao.TireCatalogDao
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelTireCompatibilityEntity
import com.motorcycletracker.data.local.entity.TireFitmentEntity
import com.motorcycletracker.data.local.entity.TireProductEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.TireCompoundScheduleDefaults
import com.motorcycletracker.data.repository.LocalTireRepository
import com.motorcycletracker.data.repository.TireInstallationInput
import com.motorcycletracker.data.repository.TireRecordOutcome
import com.motorcycletracker.data.repository.TransactionRunner
import com.motorcycletracker.domain.tire.TireDotCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TireRepositoryTest {
    @Test
    fun loggingHardGenioTireUpdatesOnlyTheSeedDefaultInterval() = runTest {
        val bike = MotorcycleEntity(
            id = 4L,
            name = "Genio",
            brand = "Honda",
            model = "Genio",
            modelId = MotorcycleModelIds.HONDA_GENIO_110,
            currentOdometerKm = 15_547,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        val seededRule = MaintenanceRuleEntity(
            id = 40L,
            motorcycleId = bike.id,
            componentName = TIRES_COMPONENT_NAME,
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.HYBRID,
            intervalKm = 10_000,
            intervalDays = 1_825,
            source = ScheduleSource.CUSTOM,
            sourceReference = TireCompoundScheduleDefaults.sourceReference(10_000),
            baselineOdometerKm = 10_000,
            baselineDateEpochMillis = 2L
        )
        val motorcycleDao = TestMotorcycleDao(bike)
        val maintenanceDao = TestMaintenanceDao(listOf(seededRule))
        val repository = LocalTireRepository(
            motorcycleDao,
            TestMotorcycleTireDao(),
            maintenanceDao,
            DirectTransactionRunner,
            tireCatalogDao = federalTireCatalogDao()
        )

        val outcome = repository.recordTireChange(
            motorcycleId = bike.id,
            installations = listOf(
                TireInstallationInput(
                    position = TirePosition.FRONT,
                    brand = "Federal",
                    model = "FT 293",
                    tireSize = "100/90-12 59J",
                    dotCode = TireDotCode(7, 2021),
                    tireProductId = "federal_ft_293"
                ),
                TireInstallationInput(
                    position = TirePosition.REAR,
                    brand = "Federal",
                    model = "FT 293",
                    tireSize = "110/90-12 64J",
                    dotCode = TireDotCode(7, 2021),
                    tireProductId = "federal_ft_293"
                )
            ),
            odometerKm = bike.currentOdometerKm,
            performedAtEpochMillis = 10L
        )

        assertTrue(outcome is TireRecordOutcome.Recorded)
        val updated = maintenanceDao.getRuleById(seededRule.id)!!
        assertEquals(20_000, updated.intervalKm)
        assertEquals(TireCompoundScheduleDefaults.sourceReference(20_000), updated.sourceReference)
        assertEquals(seededRule.id, updated.id)
        assertEquals(bike.currentOdometerKm, updated.baselineOdometerKm)
        assertEquals(10L, updated.baselineDateEpochMillis)
    }

    @Test
    fun loggingTireDoesNotReplaceCustomInterval() = runTest {
        val bike = MotorcycleEntity(
            id = 5L,
            name = "Genio",
            brand = "Honda",
            model = "Genio",
            modelId = MotorcycleModelIds.HONDA_GENIO_110,
            currentOdometerKm = 15_547,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        val customRule = MaintenanceRuleEntity(
            id = 50L,
            motorcycleId = bike.id,
            componentName = TIRES_COMPONENT_NAME,
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.HYBRID,
            intervalKm = 12_000,
            intervalDays = 1_825,
            source = ScheduleSource.CUSTOM,
            sourceReference = "Synthetic custom interval",
            baselineOdometerKm = 10_000
        )
        val maintenanceDao = TestMaintenanceDao(listOf(customRule))
        val repository = LocalTireRepository(
            TestMotorcycleDao(bike),
            TestMotorcycleTireDao(),
            maintenanceDao,
            DirectTransactionRunner
        )

        repository.recordTireChange(
            motorcycleId = bike.id,
            installations = listOf(
                TireInstallationInput(
                    position = TirePosition.FRONT,
                    brand = "Federal",
                    model = "FT 293",
                    tireSize = "100/90-12 59J",
                    dotCode = TireDotCode(7, 2021)
                )
            ),
            odometerKm = bike.currentOdometerKm,
            performedAtEpochMillis = 10L
        )

        val updated = maintenanceDao.getRuleById(customRule.id)!!
        assertEquals(12_000, updated.intervalKm)
        assertEquals("Synthetic custom interval", updated.sourceReference)
        assertEquals(bike.currentOdometerKm, updated.baselineOdometerKm)
    }

    @Test
    fun loggingFrontTireChange_updatesPositionAndRuleWithoutDeletingHistoryOrRearTire() = runTest {
        val bike = MotorcycleEntity(
            id = 1L,
            name = "Vixion",
            brand = "Yamaha",
            model = "V-IXION",
            currentOdometerKm = 20_000,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        val motorcycleDao = TestMotorcycleDao(bike)
        val oldRear = MotorcycleTireEntity(
            id = 2L,
            motorcycleId = bike.id,
            position = TirePosition.REAR,
            brand = "Old Rear",
            model = "Old Model",
            tireSize = "130/70-17",
            dotWeek = null,
            dotYear = 2021,
            installedAtOdometerKm = null,
            installedAtEpochMillis = null
        )
        val tireDao = TestMotorcycleTireDao(listOf(oldRear))
        val tireRule = MaintenanceRuleEntity(
            id = 10L,
            motorcycleId = bike.id,
            componentName = TIRES_COMPONENT_NAME,
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.HYBRID,
            intervalKm = 10_000,
            intervalDays = 1_825,
            source = ScheduleSource.CUSTOM
        )
        val oldHistory = MaintenanceRecordEntity(
            id = 5L,
            motorcycleId = bike.id,
            componentName = "Tires & Tire Pressure",
            activityType = ActivityType.INSPECTION,
            performedAtEpochMillis = 2L,
            odometerKm = 15_000,
            inspectionOutcome = InspectionOutcome.GOOD
        )
        val maintenanceDao = TestMaintenanceDao(listOf(tireRule), listOf(oldHistory))
        val repository = LocalTireRepository(
            motorcycleDao,
            tireDao,
            maintenanceDao,
            DirectTransactionRunner
        )

        val outcome = repository.recordTireChange(
            motorcycleId = bike.id,
            installations = listOf(
                TireInstallationInput(
                    position = TirePosition.FRONT,
                    brand = "Pirelli",
                    model = "Diablo Rosso Sport",
                    tireSize = "110/70-17",
                    dotCode = TireDotCode(7, 2021)
                )
            ),
            odometerKm = 20_000,
            performedAtEpochMillis = 10L
        )

        assertTrue(outcome is TireRecordOutcome.Recorded)
        val tires = tireDao.getForMotorcycle(bike.id).associateBy { it.position }
        val front = tires.getValue(TirePosition.FRONT)
        assertEquals("Pirelli", front.brand)
        assertEquals(7, front.dotWeek)
        assertEquals(2021, front.dotYear)
        assertEquals(20_000, front.installedAtOdometerKm)
        assertEquals(oldRear, tires.getValue(TirePosition.REAR))
        assertEquals(2, maintenanceDao.getRecordsForMotorcycle(bike.id).size)
        assertEquals(oldHistory, maintenanceDao.getRecordsForMotorcycle(bike.id).first { it.id == oldHistory.id })
        assertEquals(20_000, maintenanceDao.getRuleById(tireRule.id)!!.baselineOdometerKm)
    }

    @Test
    fun loggingPressureStoresReadingsOdometerAndInspectionBaseline() = runTest {
        val bike = MotorcycleEntity(
            id = 2L,
            name = "Genio",
            brand = "Honda",
            model = "Genio",
            currentOdometerKm = 30_000,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        val rule = MaintenanceRuleEntity(
            id = 20L,
            motorcycleId = bike.id,
            componentName = TIRE_PRESSURE_COMPONENT_NAME,
            activityType = ActivityType.INSPECTION,
            intervalType = IntervalType.DISTANCE,
            intervalKm = 1_000,
            source = ScheduleSource.CUSTOM
        )
        val maintenanceDao = TestMaintenanceDao(listOf(rule))
        val repository = LocalTireRepository(
            TestMotorcycleDao(bike),
            TestMotorcycleTireDao(),
            maintenanceDao,
            DirectTransactionRunner
        )

        val outcome = repository.recordTirePressure(
            motorcycleId = bike.id,
            frontPressurePsi = 29.0,
            rearPressurePsi = 32.5,
            odometerKm = 30_000,
            performedAtEpochMillis = 100L
        )

        assertTrue(outcome is TireRecordOutcome.Recorded)
        val record = maintenanceDao.getRecordsForMotorcycle(bike.id).single()
        assertEquals(ActivityType.INSPECTION, record.activityType)
        assertEquals(InspectionOutcome.GOOD, record.inspectionOutcome)
        assertEquals(30_000, record.odometerKm)
        assertEquals("Front: 29 psi; Rear: 32.5 psi", record.notes)
        assertEquals(30_000, maintenanceDao.getRuleById(rule.id)!!.baselineOdometerKm)
        assertNotNull(maintenanceDao.getRuleById(rule.id)!!.baselineDateEpochMillis)
    }

    @Test
    fun updatingDotCodePreservesInstalledTireFieldsAndCanClearTheCode() = runTest {
        val bike = MotorcycleEntity(
            id = 3L,
            name = "Vixion",
            brand = "Yamaha",
            model = "V-IXION",
            currentOdometerKm = 0,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        val motorcycleDao = TestMotorcycleDao(bike)
        val tireDao = TestMotorcycleTireDao(
            listOf(
                MotorcycleTireEntity(
                    motorcycleId = bike.id,
                    position = TirePosition.FRONT,
                    brand = "Pirelli",
                    model = "Diablo Rosso Sport",
                    tireSize = "110/70-17",
                    dotWeek = null,
                    dotYear = 2021,
                    installedAtOdometerKm = 0,
                    installedAtEpochMillis = 1L
                ),
                MotorcycleTireEntity(
                    motorcycleId = bike.id,
                    position = TirePosition.REAR,
                    brand = "Pirelli",
                    model = "Diablo Rosso Sport",
                    tireSize = "130/70-17",
                    dotWeek = null,
                    dotYear = 2020,
                    installedAtOdometerKm = 0,
                    installedAtEpochMillis = 1L
                )
            )
        )
        val repository = LocalTireRepository(
            motorcycleDao,
            tireDao,
            TestMaintenanceDao(emptyList()),
            DirectTransactionRunner
        )

        assertTrue(
            repository.updateDotCode(
                bike.id,
                TirePosition.FRONT,
                TireDotCode(9, 2021),
                updatedAtEpochMillis = 10L
            )
        )
        val front = tireDao.getForMotorcycle(bike.id).single { it.position == TirePosition.FRONT }
        assertEquals("Pirelli", front.brand)
        assertEquals("110/70-17", front.tireSize)
        assertEquals(9, front.dotWeek)
        assertEquals(2021, front.dotYear)
        val rear = tireDao.getForMotorcycle(bike.id).single { it.position == TirePosition.REAR }
        assertEquals("Pirelli", rear.brand)
        assertEquals(2020, rear.dotYear)

        repository.updateDotCode(
            bike.id,
            TirePosition.FRONT,
            dotCode = null,
            updatedAtEpochMillis = 20L
        )
        val cleared = tireDao.getForMotorcycle(bike.id).single {
            it.position == TirePosition.FRONT
        }
        assertEquals(null, cleared.dotWeek)
        assertEquals(null, cleared.dotYear)
    }

    @Test
    fun correctingInstalledTirePreservesDotInstallationHistoryAndScheduleBaseline() = runTest {
        val bike = MotorcycleEntity(
            id = 8L,
            name = "Vixion",
            brand = "Yamaha",
            model = "V-IXION",
            currentOdometerKm = 20_000,
            frontTireBrand = "Old Brand",
            frontTireSize = "110/70-17",
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        val installed = MotorcycleTireEntity(
            id = 14L,
            motorcycleId = bike.id,
            position = TirePosition.FRONT,
            brand = "Old Brand",
            model = "Old Model",
            tireSize = "110/70-17",
            dotWeek = 9,
            dotYear = 2021,
            installedAtOdometerKm = 17_500,
            installedAtEpochMillis = 200L
        )
        val rule = MaintenanceRuleEntity(
            id = 81L,
            motorcycleId = bike.id,
            componentName = TIRES_COMPONENT_NAME,
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.HYBRID,
            intervalKm = 10_000,
            intervalDays = 1_825,
            source = ScheduleSource.CUSTOM,
            baselineOdometerKm = 17_500,
            baselineDateEpochMillis = 200L
        )
        val motorcycleDao = TestMotorcycleDao(bike)
        val tireDao = TestMotorcycleTireDao(listOf(installed))
        val maintenanceDao = TestMaintenanceDao(listOf(rule))
        val repository = LocalTireRepository(
            motorcycleDao,
            tireDao,
            maintenanceDao,
            DirectTransactionRunner
        )

        assertTrue(
            repository.correctInstalledTire(
                motorcycleId = bike.id,
                position = TirePosition.FRONT,
                brand = "Pirelli",
                model = "Diablo Rosso Sport",
                tireSize = "110/70-17 54H",
                updatedAtEpochMillis = 300L
            )
        )

        val corrected = tireDao.getForMotorcycle(bike.id).single { it.position == TirePosition.FRONT }
        assertEquals("Pirelli", corrected.brand)
        assertEquals("Diablo Rosso Sport", corrected.model)
        assertEquals("110/70-17", corrected.tireSize)
        assertEquals(9, corrected.dotWeek)
        assertEquals(2021, corrected.dotYear)
        assertEquals(17_500, corrected.installedAtOdometerKm)
        assertEquals(200L, corrected.installedAtEpochMillis)
        assertEquals(17_500, maintenanceDao.getRuleById(rule.id)!!.baselineOdometerKm)
        assertEquals(200L, maintenanceDao.getRuleById(rule.id)!!.baselineDateEpochMillis)
        assertTrue(maintenanceDao.getRecordsForMotorcycle(bike.id).isEmpty())
    }

    @Test
    fun correctingInstalledTireUsesCatalogSizeOnlyWhenNoSizeIsRecorded() = runTest {
        val bike = MotorcycleEntity(
            id = 9L,
            name = "Genio",
            brand = "Honda",
            model = "Genio",
            currentOdometerKm = 15_000,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )
        val motorcycleDao = TestMotorcycleDao(bike)
        val tireDao = TestMotorcycleTireDao()
        val repository = LocalTireRepository(
            motorcycleDao,
            tireDao,
            TestMaintenanceDao(emptyList()),
            DirectTransactionRunner
        )

        assertTrue(
            repository.correctInstalledTire(
                motorcycleId = bike.id,
                position = TirePosition.REAR,
                brand = "Federal",
                model = "FT 293",
                tireSize = "110/90-12 64J",
                updatedAtEpochMillis = 300L
            )
        )

        assertEquals("110/90-12 64J", tireDao.getForMotorcycle(bike.id).single().tireSize)
    }
}

private object DirectTransactionRunner : TransactionRunner {
    override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
}

private fun federalTireCatalogDao(): TireCatalogDao {
    val products = listOf(
        TireProductEntity(
            id = "federal_ft_293",
            brand = "Federal",
            model = "FT 293",
            imageResourceName = "",
            descriptionResourceName = "",
            fitmentNoteResourceName = "",
            sourceReference = "",
            confidence = "OEM_CONFIRMED",
            compound = "HARD"
        )
    )
    return object : TireCatalogDao {
        override fun observeAllProducts() = flowOf(products)
        override suspend fun getAllProducts() = products
        override fun observeProductsForModel(modelId: String) = flowOf(products)
        override fun observeAllFitments() = flowOf(emptyList<TireFitmentEntity>())
        override suspend fun getAllFitments() = emptyList<TireFitmentEntity>()
        override fun observeAllCompatibility() =
            flowOf(emptyList<MotorcycleModelTireCompatibilityEntity>())
        override suspend fun getAllCompatibility() =
            emptyList<MotorcycleModelTireCompatibilityEntity>()
        override suspend fun insertProducts(products: List<TireProductEntity>) = Unit
        override suspend fun insertFitments(fitments: List<TireFitmentEntity>) = Unit
        override suspend fun insertCompatibility(
            compatibility: List<MotorcycleModelTireCompatibilityEntity>
        ) = Unit
        override suspend fun deleteFitment(fitmentId: String) = Unit
        override suspend fun updateProductEvidence(
            productId: String,
            confidence: String,
            sourceReference: String
        ) = Unit
    }
}

private class TestMotorcycleDao(initial: MotorcycleEntity) : MotorcycleDao {
    private val bikes = MutableStateFlow(listOf(initial))

    override fun observeAll(): Flow<List<MotorcycleEntity>> = bikes
    override suspend fun getAll(): List<MotorcycleEntity> = bikes.value
    override fun observeById(id: Long): Flow<MotorcycleEntity?> =
        bikes.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun getById(id: Long): MotorcycleEntity? = bikes.value.firstOrNull { it.id == id }
    override suspend fun insert(motorcycle: MotorcycleEntity): Long = motorcycle.id
    override suspend fun insertAll(motorcycles: List<MotorcycleEntity>) {
        bikes.value = motorcycles
    }
    override suspend fun update(motorcycle: MotorcycleEntity) {
        bikes.value = bikes.value.map { if (it.id == motorcycle.id) motorcycle else it }
    }
    override suspend fun updateCurrentOdometer(id: Long, newOdometerKm: Int, updatedAtEpochMillis: Long) {
        bikes.value = bikes.value.map {
            if (it.id == id) it.copy(currentOdometerKm = newOdometerKm, updatedAtEpochMillis = updatedAtEpochMillis)
            else it
        }
    }
    override suspend fun deleteById(id: Long) {
        bikes.value = bikes.value.filterNot { it.id == id }
    }
    override suspend fun deleteAll() {
        bikes.value = emptyList()
    }
}

private class TestMotorcycleTireDao(initial: List<MotorcycleTireEntity> = emptyList()) : MotorcycleTireDao {
    private val tires = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeForMotorcycle(motorcycleId: Long): Flow<List<MotorcycleTireEntity>> =
        tires.map { list -> list.filter { it.motorcycleId == motorcycleId } }
    override suspend fun getForMotorcycle(motorcycleId: Long): List<MotorcycleTireEntity> =
        tires.value.filter { it.motorcycleId == motorcycleId }
    override fun observeAll(): Flow<List<MotorcycleTireEntity>> = tires
    override suspend fun getAll(): List<MotorcycleTireEntity> = tires.value
    override suspend fun insertAll(tires: List<MotorcycleTireEntity>) {
        this.tires.value = this.tires.value.filterNot { old ->
            tires.any { it.motorcycleId == old.motorcycleId && it.position == old.position }
        } + tires.map { tire ->
            if (tire.id == 0L) tire.copy(id = nextId++) else tire
        }
    }
    override suspend fun deleteAll() {
        tires.value = emptyList()
    }
}

private class TestMaintenanceDao(
    initialRules: List<MaintenanceRuleEntity>,
    initialRecords: List<MaintenanceRecordEntity> = emptyList()
) : MaintenanceDao {
    private val rules = MutableStateFlow(initialRules)
    private val records = MutableStateFlow(initialRecords)
    private val expenses = MutableStateFlow<List<ExpenseEntity>>(emptyList())
    private var nextRecordId = (initialRecords.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeRulesForMotorcycle(motorcycleId: Long): Flow<List<MaintenanceRuleEntity>> =
        rules.map { list -> list.filter { it.motorcycleId == motorcycleId } }
    override suspend fun getRulesForMotorcycle(motorcycleId: Long): List<MaintenanceRuleEntity> =
        rules.value.filter { it.motorcycleId == motorcycleId }
    override suspend fun getRuleById(ruleId: Long): MaintenanceRuleEntity? =
        rules.value.firstOrNull { it.id == ruleId }
    override fun observeAllActiveRules(): Flow<List<MaintenanceRuleEntity>> =
        rules.map { list -> list.filter { it.isActive } }
    override suspend fun getAllActiveRules(): List<MaintenanceRuleEntity> =
        rules.value.filter { it.isActive }
    override suspend fun getAllRules(): List<MaintenanceRuleEntity> = rules.value
    override suspend fun insertRule(rule: MaintenanceRuleEntity): Long = rule.id
    override suspend fun insertRules(rules: List<MaintenanceRuleEntity>) {}
    override suspend fun updateRule(rule: MaintenanceRuleEntity) {
        rules.value = rules.value.map { if (it.id == rule.id) rule else it }
    }
    override suspend fun updateRuleBaseline(ruleId: Long, baselineOdometerKm: Int, baselineDateEpochMillis: Long) {
        rules.value = rules.value.map {
            if (it.id == ruleId) {
                it.copy(
                    baselineOdometerKm = baselineOdometerKm,
                    baselineDateEpochMillis = baselineDateEpochMillis
                )
            } else it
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
    override suspend fun deleteRuleById(ruleId: Long) {}
    override suspend fun deleteAllRules() {}
    override suspend fun deleteRulesForMotorcycle(motorcycleId: Long) {}
    override fun observeRecordsForMotorcycle(motorcycleId: Long): Flow<List<MaintenanceRecordEntity>> =
        records.map { list -> list.filter { it.motorcycleId == motorcycleId } }
    override suspend fun getRecordsForMotorcycle(motorcycleId: Long): List<MaintenanceRecordEntity> =
        records.value.filter { it.motorcycleId == motorcycleId }
    override suspend fun getAllRecords(): List<MaintenanceRecordEntity> = records.value
    override suspend fun insertRecord(record: MaintenanceRecordEntity): Long {
        val id = nextRecordId++
        records.value = records.value + record.copy(id = id)
        return id
    }
    override suspend fun insertRecords(records: List<MaintenanceRecordEntity>) {}
    override suspend fun deleteAllRecords() {}
    override suspend fun updateRecord(record: MaintenanceRecordEntity) {
        records.value = records.value.map { if (it.id == record.id) record else it }
    }
    override suspend fun deleteRecordById(recordId: Long) {
        records.value = records.value.filterNot { it.id == recordId }
    }
    override suspend fun deleteRecordsForMotorcycle(motorcycleId: Long) {}
    override fun observeExpensesForMotorcycle(motorcycleId: Long): Flow<List<ExpenseEntity>> =
        expenses.map { list -> list.filter { it.motorcycleId == motorcycleId } }
    override suspend fun getExpensesForMotorcycle(motorcycleId: Long): List<ExpenseEntity> =
        expenses.value.filter { it.motorcycleId == motorcycleId }
    override suspend fun getAllExpenses(): List<ExpenseEntity> = expenses.value
    override fun observeAllExpenses(): Flow<List<ExpenseEntity>> = expenses
    override fun observeTotalExpensesIdr(motorcycleId: Long): Flow<Long> =
        expenses.map { list -> list.filter { it.motorcycleId == motorcycleId }.sumOf { it.amountIdr } }
    override suspend fun insertExpense(expense: ExpenseEntity): Long = 0L
    override suspend fun insertExpenses(expenses: List<ExpenseEntity>) {}
    override suspend fun deleteExpenseById(expenseId: Long) {}
    override suspend fun deleteAllExpenses() {}
    override suspend fun deleteExpensesForMotorcycle(motorcycleId: Long) {}
}
