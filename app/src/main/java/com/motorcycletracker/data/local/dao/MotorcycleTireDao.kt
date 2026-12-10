package com.motorcycletracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MotorcycleTireDao {
    @Query("SELECT * FROM motorcycle_tires WHERE motorcycleId = :motorcycleId ORDER BY position ASC")
    fun observeForMotorcycle(motorcycleId: Long): Flow<List<MotorcycleTireEntity>>

    @Query("SELECT * FROM motorcycle_tires WHERE motorcycleId = :motorcycleId ORDER BY position ASC")
    suspend fun getForMotorcycle(motorcycleId: Long): List<MotorcycleTireEntity>

    @Query("SELECT * FROM motorcycle_tires ORDER BY motorcycleId ASC, position ASC")
    fun observeAll(): Flow<List<MotorcycleTireEntity>>

    @Query("SELECT * FROM motorcycle_tires ORDER BY motorcycleId ASC, position ASC")
    suspend fun getAll(): List<MotorcycleTireEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tires: List<MotorcycleTireEntity>)

    @Query("DELETE FROM motorcycle_tires")
    suspend fun deleteAll()
}
