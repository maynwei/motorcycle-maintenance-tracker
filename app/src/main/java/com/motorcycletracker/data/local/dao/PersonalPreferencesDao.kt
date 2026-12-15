package com.motorcycletracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.RulePreferencesEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonalPreferencesDao {
    @Query("SELECT * FROM motorcycle_preferences ORDER BY motorcycleId")
    fun observeMotorcyclePreferences(): Flow<List<MotorcyclePreferencesEntity>>

    @Query("SELECT * FROM motorcycle_preferences WHERE motorcycleId = :motorcycleId")
    fun observeMotorcyclePreferences(motorcycleId: Long): Flow<MotorcyclePreferencesEntity?>

    @Query("SELECT * FROM motorcycle_preferences ORDER BY motorcycleId")
    suspend fun getAllMotorcyclePreferences(): List<MotorcyclePreferencesEntity>

    @Query("SELECT * FROM motorcycle_preferences WHERE motorcycleId = :motorcycleId")
    suspend fun getMotorcyclePreferences(motorcycleId: Long): MotorcyclePreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMotorcyclePreferences(preferences: MotorcyclePreferencesEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAllMotorcyclePreferences(preferences: List<MotorcyclePreferencesEntity>)

    @Query(
        """
        UPDATE motorcycle_preferences
        SET preferredOilProductId = NULL,
            preferredFinalDriveOilProductId = NULL,
            personalOilTargetKm = NULL
        WHERE motorcycleId = :motorcycleId
        """
    )
    suspend fun clearMotorcyclePreferences(motorcycleId: Long)

    @Query("SELECT * FROM rule_preferences ORDER BY ruleId")
    fun observeRulePreferences(): Flow<List<RulePreferencesEntity>>

    @Query("SELECT * FROM rule_preferences ORDER BY ruleId")
    suspend fun getAllRulePreferences(): List<RulePreferencesEntity>

    @Query("SELECT * FROM rule_preferences WHERE ruleId = :ruleId")
    suspend fun getRulePreferences(ruleId: Long): RulePreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveRulePreferences(preferences: RulePreferencesEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAllRulePreferences(preferences: List<RulePreferencesEntity>)

    @Query(
        """
        UPDATE rule_preferences
        SET personalTargetKm = NULL,
            personalTargetDays = NULL,
            personalLimitKm = NULL,
            personalLimitDays = NULL,
            personalLimitSource = NULL,
            personalLimitReference = NULL
        WHERE ruleId = :ruleId
        """
    )
    suspend fun clearRulePreferences(ruleId: Long)

    @Query(
        """
        UPDATE motorcycle_preferences
        SET preferredOilProductId = NULL,
            preferredFinalDriveOilProductId = NULL,
            personalOilTargetKm = NULL
        """
    )
    suspend fun clearAllMotorcyclePreferences()

    @Query(
        """
        UPDATE rule_preferences
        SET personalTargetKm = NULL,
            personalTargetDays = NULL,
            personalLimitKm = NULL,
            personalLimitDays = NULL,
            personalLimitSource = NULL,
            personalLimitReference = NULL
        """
    )
    suspend fun clearAllRulePreferences()
}
