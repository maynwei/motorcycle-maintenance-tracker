package com.motorcycletracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MotorcycleDao {
    @Query("SELECT * FROM motorcycles ORDER BY createdAtEpochMillis ASC, id ASC")
    fun observeAll(): Flow<List<MotorcycleEntity>>

    @Query("SELECT * FROM motorcycles ORDER BY createdAtEpochMillis ASC, id ASC")
    suspend fun getAll(): List<MotorcycleEntity>

    @Query("SELECT * FROM motorcycles WHERE id = :id")
    fun observeById(id: Long): Flow<MotorcycleEntity?>

    @Query("SELECT * FROM motorcycles WHERE id = :id")
    suspend fun getById(id: Long): MotorcycleEntity?

    @Insert
    suspend fun insert(motorcycle: MotorcycleEntity): Long

    @Insert
    suspend fun insertAll(motorcycles: List<MotorcycleEntity>)

    @Update
    suspend fun update(motorcycle: MotorcycleEntity)

    @Query(
        "UPDATE motorcycles SET currentOdometerKm = :newOdometerKm, updatedAtEpochMillis = :updatedAtEpochMillis WHERE id = :id"
    )
    suspend fun updateCurrentOdometer(
        id: Long,
        newOdometerKm: Int,
        updatedAtEpochMillis: Long
    )

    @Query("DELETE FROM motorcycles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM motorcycles")
    suspend fun deleteAll()
}
