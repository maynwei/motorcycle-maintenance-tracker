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

    @Query("SELECT * FROM maintenance_rules ORDER BY id ASC")
    suspend fun getAllRules(): List<MaintenanceRuleEntity>

    @Insert
    suspend fun insertRule(rule: MaintenanceRuleEntity): Long

    @Insert
    suspend fun insertRules(rules: List<MaintenanceRuleEntity>)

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

    @Query(
        "UPDATE maintenance_rules SET baselineOdometerKm = :baselineOdometerKm, baselineDateEpochMillis = :baselineDateEpochMillis WHERE id = :ruleId"
    )
    suspend fun updateRuleBaselineNullable(
        ruleId: Long,
        baselineOdometerKm: Int?,
        baselineDateEpochMillis: Long?
    )

    @Query("DELETE FROM maintenance_rules WHERE id = :ruleId")
    suspend fun deleteRuleById(ruleId: Long)

    @Query("DELETE FROM maintenance_rules")
    suspend fun deleteAllRules()

    @Query("DELETE FROM maintenance_rules WHERE motorcycleId = :motorcycleId")
    suspend fun deleteRulesForMotorcycle(motorcycleId: Long)

    @Query(
        "SELECT * FROM maintenance_records WHERE motorcycleId = :motorcycleId ORDER BY performedAtEpochMillis DESC, id DESC"
    )
    fun observeRecordsForMotorcycle(motorcycleId: Long): Flow<List<MaintenanceRecordEntity>>

    @Query(
        "SELECT * FROM maintenance_records WHERE motorcycleId = :motorcycleId ORDER BY performedAtEpochMillis DESC, id DESC"
    )
    suspend fun getRecordsForMotorcycle(motorcycleId: Long): List<MaintenanceRecordEntity>

    @Query("SELECT * FROM maintenance_records ORDER BY performedAtEpochMillis DESC, id DESC")
    suspend fun getAllRecords(): List<MaintenanceRecordEntity>

    @Insert
    suspend fun insertRecord(record: MaintenanceRecordEntity): Long

    @Insert
    suspend fun insertRecords(records: List<MaintenanceRecordEntity>)

    @Query("DELETE FROM maintenance_records")
    suspend fun deleteAllRecords()

    @Update
    suspend fun updateRecord(record: MaintenanceRecordEntity)

    @Query("DELETE FROM maintenance_records WHERE id = :recordId")
    suspend fun deleteRecordById(recordId: Long)

    @Query("DELETE FROM maintenance_records WHERE motorcycleId = :motorcycleId")
    suspend fun deleteRecordsForMotorcycle(motorcycleId: Long)

    @Query(
        "SELECT * FROM expenses WHERE motorcycleId = :motorcycleId ORDER BY incurredAtEpochMillis DESC, id DESC"
    )
    fun observeExpensesForMotorcycle(motorcycleId: Long): Flow<List<ExpenseEntity>>

    @Query(
        "SELECT * FROM expenses WHERE motorcycleId = :motorcycleId ORDER BY incurredAtEpochMillis DESC, id DESC"
    )
    suspend fun getExpensesForMotorcycle(motorcycleId: Long): List<ExpenseEntity>

    @Query("SELECT * FROM expenses ORDER BY incurredAtEpochMillis DESC, id DESC")
    fun observeAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY incurredAtEpochMillis DESC, id DESC")
    suspend fun getAllExpenses(): List<ExpenseEntity>

    @Query("SELECT COALESCE(SUM(amountIdr), 0) FROM expenses WHERE motorcycleId = :motorcycleId")
    fun observeTotalExpensesIdr(motorcycleId: Long): Flow<Long>

    @Insert
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpenseById(expenseId: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAllExpenses()

    @Query("DELETE FROM expenses WHERE motorcycleId = :motorcycleId")
    suspend fun deleteExpensesForMotorcycle(motorcycleId: Long)
}
