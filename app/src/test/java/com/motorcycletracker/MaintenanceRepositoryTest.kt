package com.motorcycletracker

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.PersonalPreferencesDao
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.RulePreferencesEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.ENGINE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.FINAL_DRIVE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.repository.AddRuleOutcome
import com.motorcycletracker.data.repository.LocalMaintenanceRepository
import com.motorcycletracker.data.repository.MaintenanceRejectionReason
import com.motorcycletracker.data.repository.RecordExpenseOutcome
import com.motorcycletracker.data.repository.RecordMaintenanceOutcome
import com.motorcycletracker.data.repository.TransactionRunner
import com.motorcycletracker.data.repository.UpdateTierOutcome
import com.motorcycletracker.domain.schedule.RuleValidationError
import com.motorcycletracker.domain.schedule.ScheduleStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying source policy enforcement, replacement-only schedule resets,
 * and strict separation of inspections from replacement records/baselines.
 */
class MaintenanceRepositoryTest {

    private data class Fixture(
        val repository: LocalMaintenanceRepository,
        val motorcycleId: Long,
        val motorcycleDao: InMemoryMotorcycleDao,
        val preferencesDao: TestPersonalPreferencesDao,
        val maintenanceDao: InMemoryMaintenanceDao
    )

    private fun createFixture(): Fixture {
        val motorcycleDao = InMemoryMotorcycleDao()
        val maintenanceDao = InMemoryMaintenanceDao()
        val preferencesDao = TestPersonalPreferencesDao()
        val tx = object : TransactionRunner {
            override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
        }
        val repo = LocalMaintenanceRepository(
            motorcycleDao,
            maintenanceDao,
            tx,
            personalPreferencesDao = preferencesDao
        )
        val bikeId = motorcycleDao.seedBike(
            MotorcycleEntity(
                name = "Synthetic Vixion",
                brand = "Yamaha",
                model = "Vixion",
                year = 2021,
                isVariantConfirmed = false,
                currentOdometerKm = 12_000,
                hasUnknownServiceHistory = true,
                createdAtEpochMillis = 1_000L,
                updatedAtEpochMillis = 1_000L
            )
        )
        return Fixture(repo, bikeId, motorcycleDao, preferencesDao, maintenanceDao)
    }

    @Test
    fun addRule_rejectsManufacturerSourceWithoutOfficialReference() = runTest {
        val (repo, bikeId) = createFixture()

        val outcome = repo.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Engine Oil",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.HYBRID,
                intervalKm = 2_000,
                intervalDays = 60,
                source = ScheduleSource.MANUFACTURER,
                sourceReference = null
            )
        )

        assertTrue(outcome is AddRuleOutcome.Rejected)
        val rejected = outcome as AddRuleOutcome.Rejected
        assertTrue(RuleValidationError.MISSING_MANUFACTURER_REFERENCE in rejected.validationErrors)
        assertTrue(repo.observeRules(bikeId).first().isEmpty())
    }

    @Test
    fun updateRuleTier_preservesTemplateIntervalSourceAndReference() = runTest {
        val (repo, bikeId) = createFixture()
        val added = repo.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Drive Chain",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 1_000,
                source = ScheduleSource.MANUFACTURER,
                sourceReference = "Owner manual p. 10"
            )
        )
        val ruleId = (added as AddRuleOutcome.Added).ruleId

        val updated = repo.updateRuleTier(
            ruleId = ruleId,
            personalTargetKm = 500,
            personalTargetDays = null,
            limitKm = 2_000,
            limitDays = null
        )
        assertTrue(updated is UpdateTierOutcome.Updated)

        val rule = repo.observeRules(bikeId).first().single()
        assertEquals(1_000, rule.intervalKm)
        assertEquals(ScheduleSource.MANUFACTURER, rule.source)
        assertEquals("Owner manual p. 10", rule.sourceReference)
        assertEquals(500, rule.personalTargetKm)
        assertEquals(2_000, rule.limitKm)
        assertEquals(ScheduleSource.CUSTOM, rule.limitSource)
        assertNull(rule.limitReference)
    }

    @Test
    fun observeAllActiveRulesProjectsNormalizedPreferences() = runTest {
        val (repo, bikeId, _, preferencesDao) = createFixture()
        val ruleId = (repo.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Spark Plug",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 8_000,
                source = ScheduleSource.GENERIC
            )
        ) as AddRuleOutcome.Added).ruleId
        preferencesDao.saveRulePreferences(
            RulePreferencesEntity(
                ruleId = ruleId,
                personalTargetKm = 6_000,
                personalLimitKm = 10_000
            )
        )

        val rule = repo.observeAllActiveRules().first().single()

        assertEquals(6_000, rule.personalTargetKm)
        assertEquals(10_000, rule.limitKm)
    }

    @Test
    fun recordReplacement_resetsOnlyMatchingReplacementRuleBaseline() = runTest {
        val (repo, bikeId, _, preferencesDao) = createFixture()

        val oilRuleId = (repo.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Engine Oil",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.HYBRID,
                intervalKm = 2_000,
                intervalDays = 60,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 8_000,
                baselineDateEpochMillis = 10_000L
            )
        ) as AddRuleOutcome.Added).ruleId

        val plugRuleId = (repo.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Spark Plug",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 8_000,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 5_000,
                baselineDateEpochMillis = 5_000L
            )
        ) as AddRuleOutcome.Added).ruleId

        val outcome = repo.recordReplacement(
            motorcycleId = bikeId,
            ruleId = oilRuleId,
            componentName = "Engine Oil",
            odometerKm = 12_150,
            performedAtEpochMillis = 90_000L,
            notes = "Synthetic replacement fixture",
            oilProductId = "oil-product-1"
        )

        assertTrue(outcome is RecordMaintenanceOutcome.Recorded)
        val rules = repo.observeRules(bikeId).first()
        val oilRule = rules.first { it.id == oilRuleId }
        val plugRule = rules.first { it.id == plugRuleId }

        assertEquals(12_150, oilRule.baselineOdometerKm)
        assertEquals(90_000L, oilRule.baselineDateEpochMillis)
        assertEquals(5_000, plugRule.baselineOdometerKm)
        assertEquals(5_000L, plugRule.baselineDateEpochMillis)

        val records = repo.observeRecords(bikeId).first()
        assertEquals(1, records.size)
        assertEquals(ActivityType.REPLACEMENT, records.first().activityType)
        assertNull(records.first().inspectionOutcome)
        assertEquals("oil-product-1", records.first().oilProductId)
        assertEquals(
            "oil-product-1",
            preferencesDao.getMotorcyclePreferences(bikeId)?.preferredOilProductId
        )
    }

    @Test
    fun recordReplacement_withNullOilProductId_preservesSelectedOilProductId() = runTest {
        val (repo, bikeId, _, preferencesDao) = createFixture()
        val selectedOilProductId = "oil-product-previous"
        preferencesDao.saveMotorcyclePreferences(
            MotorcyclePreferencesEntity(
                motorcycleId = bikeId,
                preferredOilProductId = selectedOilProductId
            )
        )

        val outcome = repo.recordReplacement(
            motorcycleId = bikeId,
            componentName = ENGINE_OIL_COMPONENT_NAME,
            odometerKm = 12_100,
            performedAtEpochMillis = 20_000L
        )

        assertTrue(outcome is RecordMaintenanceOutcome.Recorded)
        assertNull(repo.observeRecords(bikeId).first().single().oilProductId)
        assertEquals(
            selectedOilProductId,
            preferencesDao.getMotorcyclePreferences(bikeId)?.preferredOilProductId
        )
    }

    @Test
    fun recordFinalDriveOilReplacement_updatesSelection_andNullPreservesIt() = runTest {
        val (repo, bikeId, _, preferencesDao) = createFixture()

        val outcome = repo.recordReplacement(
            motorcycleId = bikeId,
            componentName = FINAL_DRIVE_OIL_COMPONENT_NAME,
            odometerKm = 12_100,
            performedAtEpochMillis = 20_000L,
            oilProductId = "castrol_scooter_gear_oil"
        )

        assertTrue(outcome is RecordMaintenanceOutcome.Recorded)
        assertEquals(
            "castrol_scooter_gear_oil",
            preferencesDao.getMotorcyclePreferences(bikeId)?.preferredFinalDriveOilProductId
        )

        val nullProductOutcome = repo.recordReplacement(
            motorcycleId = bikeId,
            componentName = FINAL_DRIVE_OIL_COMPONENT_NAME,
            odometerKm = 12_200,
            performedAtEpochMillis = 30_000L
        )
        assertTrue(nullProductOutcome is RecordMaintenanceOutcome.Recorded)
        assertNull(repo.observeRecords(bikeId).first().last().oilProductId)
        assertEquals(
            "castrol_scooter_gear_oil",
            preferencesDao.getMotorcyclePreferences(bikeId)?.preferredFinalDriveOilProductId
        )
    }

    @Test
    fun recordInspection_includingReplaceRequired_neverResetsReplacementOrCreatesReplacement() = runTest {
        val (repo, bikeId, motorcycleDao) = createFixture()

        val brakeReplacementRuleId = (repo.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Brake Pad",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 10_000,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 1_000,
                baselineDateEpochMillis = 10_000L
            )
        ) as AddRuleOutcome.Added).ruleId

        val outcome = repo.recordInspection(
            motorcycleId = bikeId,
            ruleId = brakeReplacementRuleId,
            componentName = "Brake Pad",
            odometerKm = 12_500,
            performedAtEpochMillis = 100_000L,
            outcome = InspectionOutcome.REPLACE_REQUIRED,
            notes = "Kampas tipis, perlu ganti terpisah"
        )

        assertTrue(outcome is RecordMaintenanceOutcome.Recorded)

        val ruleAfterInspection = repo.observeRules(bikeId).first().first { it.id == brakeReplacementRuleId }
        assertEquals(1_000, ruleAfterInspection.baselineOdometerKm)
        assertEquals(10_000L, ruleAfterInspection.baselineDateEpochMillis)

        val records = repo.observeRecords(bikeId).first()
        assertEquals(1, records.size)
        assertEquals(ActivityType.INSPECTION, records.first().activityType)
        assertEquals(InspectionOutcome.REPLACE_REQUIRED, records.first().inspectionOutcome)
        assertNull(records.first().oilProductId)
        assertNull(motorcycleDao.getById(bikeId)!!.selectedOilProductId)
    }

    @Test
    fun recordInspection_resetsMatchingInspectionRuleForEveryOutcome() = runTest {
        val outcomes = listOf(
            InspectionOutcome.GOOD,
            InspectionOutcome.NEEDS_ATTENTION,
            InspectionOutcome.REPLACE_REQUIRED
        )

        outcomes.forEachIndexed { index, outcome ->
            val (repo, bikeId) = createFixture()
            val ruleId = (repo.addRule(
                MaintenanceRuleEntity(
                    motorcycleId = bikeId,
                    componentName = "Brake Pad",
                    activityType = ActivityType.INSPECTION,
                    intervalType = IntervalType.HYBRID,
                    intervalKm = 2_000,
                    intervalDays = 30,
                    source = ScheduleSource.GENERIC,
                    baselineOdometerKm = 8_000,
                    baselineDateEpochMillis = 10_000L
                )
            ) as AddRuleOutcome.Added).ruleId

            val result = repo.recordInspection(
                motorcycleId = bikeId,
                ruleId = ruleId,
                componentName = "Brake Pad",
                odometerKm = 12_100 + index,
                performedAtEpochMillis = 20_000L + index,
                outcome = outcome
            )

            assertTrue(result is RecordMaintenanceOutcome.Recorded)
            val updatedRule = repo.observeRules(bikeId).first().single()
            assertEquals(12_100 + index, updatedRule.baselineOdometerKm)
            assertEquals(20_000L + index, updatedRule.baselineDateEpochMillis)
        }
    }

    @Test
    fun recordReplacement_doesNotResetInspectionRuleBaseline() = runTest {
        val (repo, bikeId) = createFixture()
        val ruleId = (repo.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Brake Pad",
                activityType = ActivityType.INSPECTION,
                intervalType = IntervalType.HYBRID,
                intervalKm = 2_000,
                intervalDays = 30,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 8_000,
                baselineDateEpochMillis = 10_000L
            )
        ) as AddRuleOutcome.Added).ruleId

        val result = repo.recordReplacement(
            motorcycleId = bikeId,
            ruleId = ruleId,
            componentName = "Brake Pad",
            odometerKm = 12_100,
            performedAtEpochMillis = 20_000L
        )

        assertTrue(result is RecordMaintenanceOutcome.Recorded)
        val unchangedRule = repo.observeRules(bikeId).first().single()
        assertEquals(8_000, unchangedRule.baselineOdometerKm)
        assertEquals(10_000L, unchangedRule.baselineDateEpochMillis)
    }

    @Test
    fun recordInspection_olderHistoryDoesNotOverwriteNewerBaseline() = runTest {
        val (repo, bikeId) = createFixture()
        val ruleId = (repo.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Brake Pad",
                activityType = ActivityType.INSPECTION,
                intervalType = IntervalType.HYBRID,
                intervalKm = 2_000,
                intervalDays = 30,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 9_000,
                baselineDateEpochMillis = 30_000L
            )
        ) as AddRuleOutcome.Added).ruleId

        val result = repo.recordInspection(
            motorcycleId = bikeId,
            ruleId = ruleId,
            componentName = "Brake Pad",
            odometerKm = 8_000,
            performedAtEpochMillis = 20_000L,
            outcome = InspectionOutcome.GOOD
        )

        assertTrue(result is RecordMaintenanceOutcome.Recorded)
        val unchangedRule = repo.observeRules(bikeId).first().single()
        assertEquals(9_000, unchangedRule.baselineOdometerKm)
        assertEquals(30_000L, unchangedRule.baselineDateEpochMillis)
    }

    @Test
    fun recordMaintenance_backfilledOdometerDoesNotAdvanceBaselineEvenWithNewerDate() = runTest {
        val (repo, bikeId) = createFixture()
        val ruleId = (repo.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Brake Pad",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 2_000,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 9_000,
                baselineDateEpochMillis = 30_000L
            )
        ) as AddRuleOutcome.Added).ruleId

        val outcome = repo.recordReplacement(
            motorcycleId = bikeId,
            ruleId = ruleId,
            componentName = "Brake Pad",
            odometerKm = 8_000,
            performedAtEpochMillis = 40_000L
        )

        assertTrue(outcome is RecordMaintenanceOutcome.Recorded)
        val unchangedRule = repo.observeRules(bikeId).first().single()
        assertEquals(9_000, unchangedRule.baselineOdometerKm)
        assertEquals(30_000L, unchangedRule.baselineDateEpochMillis)
        assertEquals(1, repo.observeRecords(bikeId).first().size)
    }

    @Test
    fun recordMaintenance_backfilledDateDoesNotAdvanceBaselineEvenWithNewerOdometer() = runTest {
        val (repo, bikeId) = createFixture()
        val ruleId = (repo.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Brake Pad",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 2_000,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 9_000,
                baselineDateEpochMillis = 30_000L
            )
        ) as AddRuleOutcome.Added).ruleId

        val outcome = repo.recordReplacement(
            motorcycleId = bikeId,
            ruleId = ruleId,
            componentName = "Brake Pad",
            odometerKm = 10_000,
            performedAtEpochMillis = 20_000L
        )

        assertTrue(outcome is RecordMaintenanceOutcome.Recorded)
        val unchangedRule = repo.observeRules(bikeId).first().single()
        assertEquals(9_000, unchangedRule.baselineOdometerKm)
        assertEquals(30_000L, unchangedRule.baselineDateEpochMillis)
        assertEquals(1, repo.observeRecords(bikeId).first().size)
    }

    @Test
    fun recordMaintenance_equalDateDoesNotAdvanceBaseline() = runTest {
        val (repo, bikeId) = createFixture()
        val ruleId = (repo.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Brake Pad",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 2_000,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 9_000,
                baselineDateEpochMillis = 30_000L
            )
        ) as AddRuleOutcome.Added).ruleId

        val outcome = repo.recordReplacement(
            motorcycleId = bikeId,
            ruleId = ruleId,
            componentName = "Brake Pad",
            odometerKm = 10_000,
            performedAtEpochMillis = 30_000L
        )

        assertTrue(outcome is RecordMaintenanceOutcome.Recorded)
        val unchangedRule = repo.observeRules(bikeId).first().single()
        assertEquals(9_000, unchangedRule.baselineOdometerKm)
        assertEquals(30_000L, unchangedRule.baselineDateEpochMillis)
        assertEquals(1, repo.observeRecords(bikeId).first().size)
    }

    @Test
    fun observeEvaluatedSchedules_evaluatesUnknownAndUpdatedRules() = runTest {
        val (repo, bikeId) = createFixture()
        repo.addRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Air Filter",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 12_000,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = null
            )
        )

        val items = repo.observeEvaluatedSchedules(
            motorcycleId = bikeId,
            currentOdometerKm = 12_000,
            nowEpochMillis = 200_000L
        ).first()

        assertEquals(1, items.size)
        assertEquals(ScheduleStatus.UNKNOWN_BASELINE, items.first().evaluation.status)
    }

    @Test
    fun recordMaintenance_rejectsRuleFromDifferentMotorcycle() = runTest {
        val (repo, bikeId) = createFixture()
        val outcome = repo.recordReplacement(
            motorcycleId = bikeId,
            ruleId = 999L,
            componentName = "Oil",
            odometerKm = 12_000,
            performedAtEpochMillis = 10_000L
        )
        assertEquals(
            RecordMaintenanceOutcome.Rejected(MaintenanceRejectionReason.RULE_NOT_FOUND_FOR_MOTORCYCLE),
            outcome
        )
    }

    @Test
    fun recordMaintenanceAndStandaloneExpense_trackIdrTotalsAndDeletion() = runTest {
        val (repo, bikeId) = createFixture()

        val inspOutcome = repo.recordInspection(
            motorcycleId = bikeId,
            componentName = "Brake Pad",
            odometerKm = 12_000,
            performedAtEpochMillis = 20_000L,
            outcome = InspectionOutcome.NEEDS_ATTENTION,
            expenseAmountIdr = 25_000L
        )
        assertTrue(inspOutcome is RecordMaintenanceOutcome.Recorded)
        assertTrue((inspOutcome as RecordMaintenanceOutcome.Recorded).expenseId != null)

        val repOutcome = repo.recordReplacement(
            motorcycleId = bikeId,
            componentName = "Engine Oil",
            odometerKm = 12_100,
            performedAtEpochMillis = 30_000L,
            expenseAmountIdr = 85_000L
        )
        assertTrue(repOutcome is RecordMaintenanceOutcome.Recorded)

        val standaloneOutcome = repo.recordStandaloneExpense(
            motorcycleId = bikeId,
            title = "Chain Lube",
            amountIdr = 40_000L,
            incurredAtEpochMillis = 40_000L,
            category = "Consumables"
        )
        assertTrue(standaloneOutcome is RecordExpenseOutcome.Recorded)
        assertEquals(150_000L, repo.observeTotalExpensesIdr(bikeId).first())

        val badExpense = repo.recordStandaloneExpense(
            motorcycleId = bikeId,
            title = " ",
            amountIdr = 0L,
            incurredAtEpochMillis = 50_000L,
            category = "Other"
        )
        assertEquals(
            RecordExpenseOutcome.Rejected(MaintenanceRejectionReason.BLANK_EXPENSE_TITLE),
            badExpense
        )

        repo.deleteExpense((standaloneOutcome as RecordExpenseOutcome.Recorded).expenseId)
        assertEquals(110_000L, repo.observeTotalExpensesIdr(bikeId).first())
    }

    @Test
    fun editAndDeleteRecordRecomputeReplacementBaselineFromRemainingHistory() = runTest {
        val fixture = createFixture()
        val ruleOutcome = fixture.repository.addRule(
            MaintenanceRuleEntity(
                motorcycleId = fixture.motorcycleId,
                componentName = "Engine Oil",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.HYBRID,
                intervalKm = 2_000,
                intervalDays = 90,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = null,
                baselineDateEpochMillis = null
            )
        ) as AddRuleOutcome.Added

        val first = fixture.repository.recordReplacement(
            motorcycleId = fixture.motorcycleId,
            ruleId = ruleOutcome.ruleId,
            componentName = "Engine Oil",
            odometerKm = 10_000,
            performedAtEpochMillis = 100L
        ) as RecordMaintenanceOutcome.Recorded
        val second = fixture.repository.recordReplacement(
            motorcycleId = fixture.motorcycleId,
            ruleId = ruleOutcome.ruleId,
            componentName = "Engine Oil",
            odometerKm = 12_000,
            performedAtEpochMillis = 200L
        ) as RecordMaintenanceOutcome.Recorded

        val secondRecord = fixture.maintenanceDao.getAllRecords()
            .first { it.id == second.recordId }
        fixture.repository.updateMaintenanceRecord(
            secondRecord.copy(odometerKm = 11_000, performedAtEpochMillis = 150L)
        )
        assertEquals(
            11_000,
            fixture.maintenanceDao.getRuleById(ruleOutcome.ruleId)?.baselineOdometerKm
        )
        assertEquals(
            150L,
            fixture.maintenanceDao.getRuleById(ruleOutcome.ruleId)?.baselineDateEpochMillis
        )

        fixture.repository.deleteMaintenanceRecord(second.recordId)
        assertEquals(
            10_000,
            fixture.maintenanceDao.getRuleById(ruleOutcome.ruleId)?.baselineOdometerKm
        )
        assertEquals(
            100L,
            fixture.maintenanceDao.getRuleById(ruleOutcome.ruleId)?.baselineDateEpochMillis
        )

        fixture.repository.deleteMaintenanceRecord(first.recordId)
        val ruleAfterAllDeleted = fixture.maintenanceDao.getRuleById(ruleOutcome.ruleId)
        assertNull(ruleAfterAllDeleted?.baselineOdometerKm)
        assertNull(ruleAfterAllDeleted?.baselineDateEpochMillis)
    }
}

private class InMemoryMotorcycleDao : MotorcycleDao {
    private var nextId = 1L
    private val bikes = MutableStateFlow<List<MotorcycleEntity>>(emptyList())

    fun seedBike(entity: MotorcycleEntity): Long {
        val id = nextId++
        bikes.value = bikes.value + entity.copy(id = id)
        return id
    }

    override fun observeAll(): Flow<List<MotorcycleEntity>> = bikes
    override suspend fun getAll(): List<MotorcycleEntity> = bikes.value
    override fun observeById(id: Long): Flow<MotorcycleEntity?> = bikes.map { it.firstOrNull { b -> b.id == id } }
    override suspend fun getById(id: Long): MotorcycleEntity? = bikes.value.firstOrNull { it.id == id }
    override suspend fun insert(motorcycle: MotorcycleEntity): Long = seedBike(motorcycle)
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
        if (maxId >= nextId) nextId = maxId + 1
    }
    override suspend fun deleteAll() {
        bikes.value = emptyList()
    }
}

private class InMemoryMaintenanceDao : MaintenanceDao {
    private var nextRuleId = 1L
    private var nextRecordId = 1L
    private var nextExpenseId = 1L
    private val rules = MutableStateFlow<List<MaintenanceRuleEntity>>(emptyList())
    private val records = MutableStateFlow<List<MaintenanceRecordEntity>>(emptyList())
    private val expenses = MutableStateFlow<List<ExpenseEntity>>(emptyList())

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

    override suspend fun insertRule(rule: MaintenanceRuleEntity): Long {
        val id = nextRuleId++
        rules.value = rules.value + rule.copy(id = id)
        return id
    }

    override suspend fun insertRules(rules: List<MaintenanceRuleEntity>) {
        this.rules.value = this.rules.value + rules
    }

    override suspend fun updateRule(rule: MaintenanceRuleEntity) {
        rules.value = rules.value.map { if (it.id == rule.id) rule else it }
    }

    override suspend fun updateRuleBaseline(
        ruleId: Long,
        baselineOdometerKm: Int,
        baselineDateEpochMillis: Long
    ) {
        rules.value = rules.value.map {
            if (it.id == ruleId) {
                it.copy(
                    baselineOdometerKm = baselineOdometerKm,
                    baselineDateEpochMillis = baselineDateEpochMillis
                )
            } else {
                it
            }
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
        records.map { list -> list.filter { it.motorcycleId == motorcycleId } }

    override suspend fun getRecordsForMotorcycle(motorcycleId: Long): List<MaintenanceRecordEntity> =
        records.value.filter { it.motorcycleId == motorcycleId }

    override suspend fun getAllRecords(): List<MaintenanceRecordEntity> = records.value

    override suspend fun insertRecord(record: MaintenanceRecordEntity): Long {
        val id = nextRecordId++
        records.value = records.value + record.copy(id = id)
        return id
    }

    override suspend fun insertRecords(records: List<MaintenanceRecordEntity>) {
        this.records.value = this.records.value + records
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
        expenses.map { list -> list.filter { it.motorcycleId == motorcycleId } }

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
        this.expenses.value = this.expenses.value + expenses
    }

    override suspend fun deleteExpenseById(expenseId: Long) {
        expenses.value = expenses.value.filterNot { it.id == expenseId }
    }

    override suspend fun deleteAllExpenses() {
        expenses.value = emptyList()
    }
    override suspend fun deleteExpensesForMotorcycle(motorcycleId: Long) {}
}

private class TestPersonalPreferencesDao : PersonalPreferencesDao {
    private val motorcycles = MutableStateFlow<List<MotorcyclePreferencesEntity>>(emptyList())
    private val rules = MutableStateFlow<List<RulePreferencesEntity>>(emptyList())

    override fun observeMotorcyclePreferences(): Flow<List<MotorcyclePreferencesEntity>> =
        motorcycles

    override fun observeMotorcyclePreferences(
        motorcycleId: Long
    ): Flow<MotorcyclePreferencesEntity?> =
        motorcycles.map { list -> list.firstOrNull { it.motorcycleId == motorcycleId } }

    override suspend fun getAllMotorcyclePreferences(): List<MotorcyclePreferencesEntity> =
        motorcycles.value

    override suspend fun getMotorcyclePreferences(motorcycleId: Long): MotorcyclePreferencesEntity? =
        motorcycles.value.firstOrNull { it.motorcycleId == motorcycleId }

    override suspend fun saveMotorcyclePreferences(preferences: MotorcyclePreferencesEntity) {
        motorcycles.value = motorcycles.value.filterNot {
            it.motorcycleId == preferences.motorcycleId
        } + preferences
    }

    override suspend fun saveAllMotorcyclePreferences(preferences: List<MotorcyclePreferencesEntity>) {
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

    override fun observeRulePreferences(): Flow<List<RulePreferencesEntity>> = rules

    override suspend fun getAllRulePreferences(): List<RulePreferencesEntity> = rules.value

    override suspend fun getRulePreferences(ruleId: Long): RulePreferencesEntity? =
        rules.value.firstOrNull { it.ruleId == ruleId }

    override suspend fun saveRulePreferences(preferences: RulePreferencesEntity) {
        rules.value = rules.value.filterNot { it.ruleId == preferences.ruleId } + preferences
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
        motorcycles.value = motorcycles.value.map {
            it.copy(
                preferredOilProductId = null,
                preferredFinalDriveOilProductId = null,
                personalOilTargetKm = null
            )
        }
    }

    override suspend fun clearAllRulePreferences() {
        rules.value = rules.value.map {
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
