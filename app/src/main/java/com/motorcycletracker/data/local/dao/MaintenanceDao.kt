package com.motorcycletracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM maintenance_rules WHERE motorcycleId = :motorcycleId ORDER BY id ASC")
    fun observeRulesForMotorcycle(motorcycleId: Long): Flow<List<MaintenanceRuleEntity>>

    @Query("SELECT * FROM maintenance_rules WHERE motorcycleId = :motorcycleId ORDER BY id ASC")
    suspend fun getRulesForMotorcycle(motorcycleId: Long): List<MaintenanceRuleEntity>

    @Query("SELECT * FROM maintenance_rules WHERE id = :ruleId")
    suspend fun getRuleById(ruleId: Long): MaintenanceRuleEntity?

    @Query("SELECT * FROM maintenance_rules WHERE isActive = 1 ORDER BY id ASC")
    fun observeAllActiveRules(): Flow<List<MaintenanceRuleEntity>>

    @Query("SELECT * FROM maintenance_rules WHERE isActive = 1 ORDER BY id ASC")
    suspend fun getAllActiveRules(): List<MaintenanceRuleEntity>

    @Insert
    suspend fun insertRule(rule: MaintenanceRuleEntity): Long

    @Update
    suspend fun updateRule(rule: MaintenanceRuleEntity)

    @Query(
        "UPDATE maintenance_rules SET baselineOdometerKm = :baselineOdometerKm, baselineDateEpochMillis = :baselineDateEpochMillis WHERE id = :ruleId"
    )
    suspend fun updateRuleBaseline(
        ruleId: Long,
        baselineOdometerKm: Int,
        baselineDateEpochMillis: Long
    )

    @Query("DELETE FROM maintenance_rules WHERE id = :ruleId")
    suspend fun deleteRuleById(ruleId: Long)

    @Query(
        "SELECT * FROM maintenance_records WHERE motorcycleId = :motorcycleId ORDER BY performedAtEpochMillis DESC, id DESC"
    )
    fun observeRecordsForMotorcycle(motorcycleId: Long): Flow<List<MaintenanceRecordEntity>>

    @Query(
        "SELECT * FROM maintenance_records WHERE motorcycleId = :motorcycleId ORDER BY performedAtEpochMillis DESC, id DESC"
    )
    suspend fun getRecordsForMotorcycle(motorcycleId: Long): List<MaintenanceRecordEntity>

    @Insert
    suspend fun insertRecord(record: MaintenanceRecordEntity): Long

    @Query(
        "SELECT * FROM expenses WHERE motorcycleId = :motorcycleId ORDER BY incurredAtEpochMillis DESC, id DESC"
    )
    fun observeExpensesForMotorcycle(motorcycleId: Long): Flow<List<ExpenseEntity>>

    @Query(
        "SELECT * FROM expenses WHERE motorcycleId = :motorcycleId ORDER BY incurredAtEpochMillis DESC, id DESC"
    )
    suspend fun getExpensesForMotorcycle(motorcycleId: Long): List<ExpenseEntity>

    @Insert
    suspend fun insertExpense(expense: ExpenseEntity): Long
}
