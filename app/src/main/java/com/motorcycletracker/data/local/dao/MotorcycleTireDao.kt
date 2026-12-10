package com.motorcycletracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity

@Dao
interface MotorcycleTireDao {
    @Query("SELECT * FROM motorcycle_tires ORDER BY motorcycleId ASC, position ASC")
    suspend fun getAll(): List<MotorcycleTireEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tires: List<MotorcycleTireEntity>)

    @Query("DELETE FROM motorcycle_tires")
    suspend fun deleteAll()
}
