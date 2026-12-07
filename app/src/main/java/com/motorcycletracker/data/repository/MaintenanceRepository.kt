package com.motorcycletracker.data.repository

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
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
    NEGATIVE_ODOMETER
}

sealed interface AddRuleOutcome {
    data class Added(val ruleId: Long) : AddRuleOutcome
    data class Rejected(
        val validationErrors: Set<RuleValidationError> = emptySet(),
        val motorcycleNotFound: Boolean = false
    ) : AddRuleOutcome
}

sealed interface RecordMaintenanceOutcome {
    data class Recorded(val recordId: Long) : RecordMaintenanceOutcome
    data class Rejected(val reason: MaintenanceRejectionReason) : RecordMaintenanceOutcome
}

data class EvaluatedScheduleItem(
    val rule: MaintenanceRuleEntity,
    val evaluation: ScheduleEvaluation
)

interface MaintenanceRepository {
    fun observeAllActiveRules(): Flow<List<MaintenanceRuleEntity>>
    fun observeRules(motorcycleId: Long): Flow<List<MaintenanceRuleEntity>>
    fun observeRecords(motorcycleId: Long): Flow<List<MaintenanceRecordEntity>>
    fun observeEvaluatedSchedules(
        motorcycleId: Long,
        currentOdometerKm: Int,
        nowEpochMillis: Long
    ): Flow<List<EvaluatedScheduleItem>>

    suspend fun addRule(rule: MaintenanceRuleEntity): AddRuleOutcome

    suspend fun recordReplacement(
        motorcycleId: Long,
        ruleId: Long? = null,
        componentName: String,
        odometerKm: Int,
        performedAtEpochMillis: Long,
        notes: String? = null
    ): RecordMaintenanceOutcome

    suspend fun recordInspection(
        motorcycleId: Long,
        ruleId: Long? = null,
        componentName: String,
        odometerKm: Int,
        performedAtEpochMillis: Long,
        outcome: InspectionOutcome,
        notes: String? = null
    ): RecordMaintenanceOutcome
}

/**
 * Local-first maintenance repository enforcing source rules and strict separation
 * between replacement schedule resets and inspection logs.
 */
class LocalMaintenanceRepository(
    private val motorcycleDao: MotorcycleDao,
    private val maintenanceDao: MaintenanceDao,
    private val transactionRunner: TransactionRunner
) : MaintenanceRepository {

    override fun observeAllActiveRules(): Flow<List<MaintenanceRuleEntity>> =
        maintenanceDao.observeAllActiveRules()

    override fun observeRules(motorcycleId: Long): Flow<List<MaintenanceRuleEntity>> =
        maintenanceDao.observeRulesForMotorcycle(motorcycleId)

    override fun observeRecords(motorcycleId: Long): Flow<List<MaintenanceRecordEntity>> =
        maintenanceDao.observeRecordsForMotorcycle(motorcycleId)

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

    override suspend fun recordReplacement(
        motorcycleId: Long,
        ruleId: Long?,
        componentName: String,
        odometerKm: Int,
        performedAtEpochMillis: Long,
        notes: String?
    ): RecordMaintenanceOutcome = recordMaintenanceEvent(
        motorcycleId = motorcycleId,
        ruleId = ruleId,
        componentName = componentName,
        activityType = ActivityType.REPLACEMENT,
        odometerKm = odometerKm,
        performedAtEpochMillis = performedAtEpochMillis,
        inspectionOutcome = null,
        notes = notes
    )

    override suspend fun recordInspection(
        motorcycleId: Long,
        ruleId: Long?,
        componentName: String,
        odometerKm: Int,
        performedAtEpochMillis: Long,
        outcome: InspectionOutcome,
        notes: String?
    ): RecordMaintenanceOutcome = recordMaintenanceEvent(
        motorcycleId = motorcycleId,
        ruleId = ruleId,
        componentName = componentName,
        activityType = ActivityType.INSPECTION,
        odometerKm = odometerKm,
        performedAtEpochMillis = performedAtEpochMillis,
        inspectionOutcome = outcome,
        notes = notes
    )

    private suspend fun recordMaintenanceEvent(
        motorcycleId: Long,
        ruleId: Long?,
        componentName: String,
        activityType: ActivityType,
        odometerKm: Int,
        performedAtEpochMillis: Long,
        inspectionOutcome: InspectionOutcome?,
        notes: String?
    ): RecordMaintenanceOutcome {
        val trimmedComponent = componentName.trim()
        if (trimmedComponent.isEmpty()) {
            return RecordMaintenanceOutcome.Rejected(MaintenanceRejectionReason.BLANK_COMPONENT_NAME)
        }
        if (odometerKm < 0) {
            return RecordMaintenanceOutcome.Rejected(MaintenanceRejectionReason.NEGATIVE_ODOMETER)
        }

        return transactionRunner.runInTransaction {
            if (motorcycleDao.getById(motorcycleId) == null) {
                return@runInTransaction RecordMaintenanceOutcome.Rejected(
                    MaintenanceRejectionReason.MOTORCYCLE_NOT_FOUND
                )
            }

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
                    notes = notes?.trim()?.ifEmpty { null }
                )
            )

            // Only a replacement event resets the matching replacement rule baseline.
            // Inspections (even REPLACE_REQUIRED) never reset replacement schedules.
            if (activityType == ActivityType.REPLACEMENT &&
                linkedRule != null &&
                linkedRule.activityType == ActivityType.REPLACEMENT
            ) {
                maintenanceDao.updateRuleBaseline(
                    ruleId = linkedRule.id,
                    baselineOdometerKm = odometerKm,
                    baselineDateEpochMillis = performedAtEpochMillis
                )
            }

            RecordMaintenanceOutcome.Recorded(recordId)
        }
    }
}
