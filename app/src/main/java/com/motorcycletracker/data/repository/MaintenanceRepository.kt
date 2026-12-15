package com.motorcycletracker.data.repository

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.ENGINE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.FINAL_DRIVE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.domain.schedule.RuleValidationError
import com.motorcycletracker.domain.schedule.RuleValidationResult
import com.motorcycletracker.domain.schedule.ScheduleCalculator
import com.motorcycletracker.domain.schedule.ScheduleEvaluation
import com.motorcycletracker.domain.schedule.ScheduleSourcePolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class MaintenanceRejectionReason {
    MOTORCYCLE_NOT_FOUND,
    RULE_NOT_FOUND_FOR_MOTORCYCLE,
    BLANK_COMPONENT_NAME,
    NEGATIVE_ODOMETER,
    INVALID_EXPENSE_AMOUNT,
    BLANK_EXPENSE_TITLE
}

sealed interface AddRuleOutcome {
    data class Added(val ruleId: Long) : AddRuleOutcome
    data class Rejected(
        val validationErrors: Set<RuleValidationError> = emptySet(),
        val motorcycleNotFound: Boolean = false
    ) : AddRuleOutcome
}

sealed interface UpdateTierOutcome {
    data object Updated : UpdateTierOutcome
    data class Rejected(
        val validationErrors: Set<RuleValidationError> = emptySet(),
        val ruleNotFound: Boolean = false
    ) : UpdateTierOutcome
}

sealed interface RecordMaintenanceOutcome {
    data class Recorded(
        val recordId: Long,
        val expenseId: Long? = null
    ) : RecordMaintenanceOutcome

    data class Rejected(val reason: MaintenanceRejectionReason) : RecordMaintenanceOutcome
}

sealed interface RecordExpenseOutcome {
    data class Recorded(val expenseId: Long) : RecordExpenseOutcome
    data class Rejected(val reason: MaintenanceRejectionReason) : RecordExpenseOutcome
}

data class EvaluatedScheduleItem(
    val rule: MaintenanceRuleEntity,
    val evaluation: ScheduleEvaluation
)

interface MaintenanceRepository {
    fun observeAllActiveRules(): Flow<List<MaintenanceRuleEntity>>
    fun observeRules(motorcycleId: Long): Flow<List<MaintenanceRuleEntity>>
    fun observeRecords(motorcycleId: Long): Flow<List<MaintenanceRecordEntity>>
    fun observeExpenses(motorcycleId: Long): Flow<List<ExpenseEntity>>
    fun observeAllExpenses(): Flow<List<ExpenseEntity>>
    fun observeTotalExpensesIdr(motorcycleId: Long): Flow<Long>

    fun observeEvaluatedSchedules(
        motorcycleId: Long,
        currentOdometerKm: Int,
        nowEpochMillis: Long
    ): Flow<List<EvaluatedScheduleItem>>

    suspend fun addRule(rule: MaintenanceRuleEntity): AddRuleOutcome
    suspend fun updateRuleTier(
        ruleId: Long,
        personalTargetKm: Int?,
        personalTargetDays: Int?,
        limitKm: Int?,
        limitDays: Int?
    ): UpdateTierOutcome
    suspend fun deleteRule(ruleId: Long)

    suspend fun recordReplacement(
        motorcycleId: Long,
        ruleId: Long? = null,
        componentName: String,
        odometerKm: Int,
        performedAtEpochMillis: Long,
        notes: String? = null,
        expenseAmountIdr: Long? = null,
        expenseTitle: String? = null,
        oilProductId: String? = null
    ): RecordMaintenanceOutcome

    suspend fun recordInspection(
        motorcycleId: Long,
        ruleId: Long? = null,
        componentName: String,
        odometerKm: Int,
        performedAtEpochMillis: Long,
        outcome: InspectionOutcome,
        notes: String? = null,
        expenseAmountIdr: Long? = null,
        expenseTitle: String? = null
    ): RecordMaintenanceOutcome

    suspend fun recordStandaloneExpense(
        motorcycleId: Long,
        title: String,
        amountIdr: Long,
        incurredAtEpochMillis: Long,
        category: String,
        notes: String? = null
    ): RecordExpenseOutcome

    suspend fun deleteExpense(expenseId: Long)
}

/**
 * Local-first maintenance repository enforcing source rules, strict separation
 * between replacement schedule resets and inspection logs, and atomic IDR expenses.
 */
class LocalMaintenanceRepository(
    private val motorcycleDao: MotorcycleDao,
    private val maintenanceDao: MaintenanceDao,
    private val transactionRunner: TransactionRunner,
    private val odometerDao: OdometerDao? = null
) : MaintenanceRepository {

    override fun observeAllActiveRules(): Flow<List<MaintenanceRuleEntity>> =
        maintenanceDao.observeAllActiveRules()

    override fun observeRules(motorcycleId: Long): Flow<List<MaintenanceRuleEntity>> =
        maintenanceDao.observeRulesForMotorcycle(motorcycleId)

    override fun observeRecords(motorcycleId: Long): Flow<List<MaintenanceRecordEntity>> =
        maintenanceDao.observeRecordsForMotorcycle(motorcycleId)

    override fun observeExpenses(motorcycleId: Long): Flow<List<ExpenseEntity>> =
        maintenanceDao.observeExpensesForMotorcycle(motorcycleId)

    override fun observeAllExpenses(): Flow<List<ExpenseEntity>> =
        maintenanceDao.observeAllExpenses()

    override fun observeTotalExpensesIdr(motorcycleId: Long): Flow<Long> =
        maintenanceDao.observeTotalExpensesIdr(motorcycleId)

    override fun observeEvaluatedSchedules(
        motorcycleId: Long,
        currentOdometerKm: Int,
        nowEpochMillis: Long
    ): Flow<List<EvaluatedScheduleItem>> =
        maintenanceDao.observeRulesForMotorcycle(motorcycleId).map { rules ->
            rules.filter { it.isActive }.map { rule ->
                EvaluatedScheduleItem(
                    rule = rule,
                    evaluation = ScheduleCalculator.evaluate(
                        rule = rule,
                        currentOdometerKm = currentOdometerKm,
                        currentEpochMillis = nowEpochMillis
                    )
                )
            }
        }

    override suspend fun addRule(rule: MaintenanceRuleEntity): AddRuleOutcome {
        val validation = ScheduleSourcePolicy.validate(rule)
        if (validation is RuleValidationResult.Invalid) {
            return AddRuleOutcome.Rejected(validationErrors = validation.errors)
        }

        return transactionRunner.runInTransaction {
            if (motorcycleDao.getById(rule.motorcycleId) == null) {
                return@runInTransaction AddRuleOutcome.Rejected(motorcycleNotFound = true)
            }
            val cleaned = rule.copy(
                componentName = rule.componentName.trim(),
                sourceReference = rule.sourceReference?.trim()?.ifEmpty { null }
            )
            val ruleId = maintenanceDao.insertRule(cleaned)
            AddRuleOutcome.Added(ruleId)
        }
    }

    override suspend fun updateRuleTier(
        ruleId: Long,
        personalTargetKm: Int?,
        personalTargetDays: Int?,
        limitKm: Int?,
        limitDays: Int?
    ): UpdateTierOutcome = transactionRunner.runInTransaction {
        val existing = maintenanceDao.getRuleById(ruleId)
            ?: return@runInTransaction UpdateTierOutcome.Rejected(ruleNotFound = true)
        val updated = existing.copy(
            personalTargetKm = personalTargetKm,
            personalTargetDays = personalTargetDays,
            limitKm = limitKm,
            limitDays = limitDays,
            limitSource = if (limitKm != null || limitDays != null) {
                ScheduleSource.CUSTOM
            } else {
                null
            },
            limitReference = null
        )
        val validation = ScheduleSourcePolicy.validate(updated)
        if (validation is RuleValidationResult.Invalid) {
            return@runInTransaction UpdateTierOutcome.Rejected(
                validationErrors = validation.errors
            )
        }
        maintenanceDao.updateRule(updated)
        UpdateTierOutcome.Updated
    }

    override suspend fun deleteRule(ruleId: Long) {
        maintenanceDao.deleteRuleById(ruleId)
    }

    override suspend fun recordReplacement(
        motorcycleId: Long,
        ruleId: Long?,
        componentName: String,
        odometerKm: Int,
        performedAtEpochMillis: Long,
        notes: String?,
        expenseAmountIdr: Long?,
        expenseTitle: String?,
        oilProductId: String?
    ): RecordMaintenanceOutcome = recordMaintenanceEvent(
        motorcycleId = motorcycleId,
        ruleId = ruleId,
        componentName = componentName,
        activityType = ActivityType.REPLACEMENT,
        odometerKm = odometerKm,
        performedAtEpochMillis = performedAtEpochMillis,
        inspectionOutcome = null,
        notes = notes,
        expenseAmountIdr = expenseAmountIdr,
        expenseTitle = expenseTitle,
        oilProductId = oilProductId
    )

    override suspend fun recordInspection(
        motorcycleId: Long,
        ruleId: Long?,
        componentName: String,
        odometerKm: Int,
        performedAtEpochMillis: Long,
        outcome: InspectionOutcome,
        notes: String?,
        expenseAmountIdr: Long?,
        expenseTitle: String?
    ): RecordMaintenanceOutcome = recordMaintenanceEvent(
        motorcycleId = motorcycleId,
        ruleId = ruleId,
        componentName = componentName,
        activityType = ActivityType.INSPECTION,
        odometerKm = odometerKm,
        performedAtEpochMillis = performedAtEpochMillis,
        inspectionOutcome = outcome,
        notes = notes,
        expenseAmountIdr = expenseAmountIdr,
        expenseTitle = expenseTitle,
        oilProductId = null
    )

    override suspend fun recordStandaloneExpense(
        motorcycleId: Long,
        title: String,
        amountIdr: Long,
        incurredAtEpochMillis: Long,
        category: String,
        notes: String?
    ): RecordExpenseOutcome {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) {
            return RecordExpenseOutcome.Rejected(MaintenanceRejectionReason.BLANK_EXPENSE_TITLE)
        }
        if (amountIdr <= 0L) {
            return RecordExpenseOutcome.Rejected(MaintenanceRejectionReason.INVALID_EXPENSE_AMOUNT)
        }

        return transactionRunner.runInTransaction {
            if (motorcycleDao.getById(motorcycleId) == null) {
                return@runInTransaction RecordExpenseOutcome.Rejected(
                    MaintenanceRejectionReason.MOTORCYCLE_NOT_FOUND
                )
            }
            val expenseId = maintenanceDao.insertExpense(
                ExpenseEntity(
                    motorcycleId = motorcycleId,
                    maintenanceRecordId = null,
                    title = trimmedTitle,
                    amountIdr = amountIdr,
                    incurredAtEpochMillis = incurredAtEpochMillis,
                    category = category.trim().ifEmpty { DEFAULT_OTHER_CATEGORY },
                    notes = notes?.trim()?.ifEmpty { null }
                )
            )
            RecordExpenseOutcome.Recorded(expenseId)
        }
    }

    override suspend fun deleteExpense(expenseId: Long) {
        maintenanceDao.deleteExpenseById(expenseId)
    }

    private suspend fun recordMaintenanceEvent(
        motorcycleId: Long,
        ruleId: Long?,
        componentName: String,
        activityType: ActivityType,
        odometerKm: Int,
        performedAtEpochMillis: Long,
        inspectionOutcome: InspectionOutcome?,
        notes: String?,
        expenseAmountIdr: Long?,
        expenseTitle: String?,
        oilProductId: String?
    ): RecordMaintenanceOutcome {
        val trimmedComponent = componentName.trim()
        if (trimmedComponent.isEmpty()) {
            return RecordMaintenanceOutcome.Rejected(MaintenanceRejectionReason.BLANK_COMPONENT_NAME)
        }
        if (odometerKm < 0) {
            return RecordMaintenanceOutcome.Rejected(MaintenanceRejectionReason.NEGATIVE_ODOMETER)
        }
        if (expenseAmountIdr != null && expenseAmountIdr < 0L) {
            return RecordMaintenanceOutcome.Rejected(MaintenanceRejectionReason.INVALID_EXPENSE_AMOUNT)
        }

        return transactionRunner.runInTransaction {
            val bike = motorcycleDao.getById(motorcycleId)
                ?: return@runInTransaction RecordMaintenanceOutcome.Rejected(
                    MaintenanceRejectionReason.MOTORCYCLE_NOT_FOUND
                )

            val linkedRule = if (ruleId != null) {
                val found = maintenanceDao.getRuleById(ruleId)
                if (found == null || found.motorcycleId != motorcycleId) {
                    return@runInTransaction RecordMaintenanceOutcome.Rejected(
                        MaintenanceRejectionReason.RULE_NOT_FOUND_FOR_MOTORCYCLE
                    )
                }
                found
            } else {
                null
            }

            val recordId = maintenanceDao.insertRecord(
                MaintenanceRecordEntity(
                    motorcycleId = motorcycleId,
                    ruleId = ruleId,
                    componentName = trimmedComponent,
                    activityType = activityType,
                    performedAtEpochMillis = performedAtEpochMillis,
                    odometerKm = odometerKm,
                    inspectionOutcome = inspectionOutcome,
                    notes = notes?.trim()?.ifEmpty { null },
                    oilProductId = oilProductId
                )
            )

            if (activityType == ActivityType.REPLACEMENT &&
                trimmedComponent.equals(ENGINE_OIL_COMPONENT_NAME, ignoreCase = true) &&
                oilProductId != null
            ) {
                motorcycleDao.update(
                    bike.copy(
                        selectedOilProductId = oilProductId,
                        updatedAtEpochMillis = maxOf(bike.updatedAtEpochMillis, performedAtEpochMillis)
                    )
                )
            }
            if (activityType == ActivityType.REPLACEMENT &&
                trimmedComponent.equals(FINAL_DRIVE_OIL_COMPONENT_NAME, ignoreCase = true) &&
                oilProductId != null
            ) {
                motorcycleDao.update(
                    bike.copy(
                        selectedFinalDriveOilProductId = oilProductId,
                        updatedAtEpochMillis = maxOf(bike.updatedAtEpochMillis, performedAtEpochMillis)
                    )
                )
            }

            // Advance odometer monotonically if this maintenance event was recorded at a newer reading.
            if (odometerDao != null && odometerKm > bike.currentOdometerKm) {
                odometerDao.insert(
                    OdometerEntryEntity(
                        motorcycleId = motorcycleId,
                        readingKm = odometerKm,
                        recordedAtEpochMillis = performedAtEpochMillis,
                        isCorrection = false
                    )
                )
                motorcycleDao.updateCurrentOdometer(
                    id = motorcycleId,
                    newOdometerKm = odometerKm,
                    updatedAtEpochMillis = performedAtEpochMillis
                )
            }

            // Backfilled history is retained but cannot move either baseline dimension backward.
            if (linkedRule != null &&
                linkedRule.activityType == activityType &&
                (linkedRule.baselineOdometerKm == null || odometerKm > linkedRule.baselineOdometerKm) &&
                (linkedRule.baselineDateEpochMillis == null ||
                    performedAtEpochMillis > linkedRule.baselineDateEpochMillis)
            ) {
                maintenanceDao.updateRuleBaseline(
                    ruleId = linkedRule.id,
                    baselineOdometerKm = odometerKm,
                    baselineDateEpochMillis = performedAtEpochMillis
                )
            }

            val expenseId = if (expenseAmountIdr != null && expenseAmountIdr > 0L) {
                val resolvedCategory = if (activityType == ActivityType.REPLACEMENT) {
                    "Replacement"
                } else {
                    "Inspection"
                }
                maintenanceDao.insertExpense(
                    ExpenseEntity(
                        motorcycleId = motorcycleId,
                        maintenanceRecordId = recordId,
                        title = expenseTitle?.trim()?.ifEmpty { null } ?: trimmedComponent,
                        amountIdr = expenseAmountIdr,
                        incurredAtEpochMillis = performedAtEpochMillis,
                        category = resolvedCategory,
                        notes = notes?.trim()?.ifEmpty { null }
                    )
                )
            } else {
                null
            }

            RecordMaintenanceOutcome.Recorded(recordId = recordId, expenseId = expenseId)
        }
    }

    private companion object {
        const val DEFAULT_OTHER_CATEGORY = "Other"
    }
}
