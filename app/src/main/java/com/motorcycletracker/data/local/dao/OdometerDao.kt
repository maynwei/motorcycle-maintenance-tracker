package com.motorcycletracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OdometerDao {
    @Query(
        "SELECT * FROM odometer_entries WHERE motorcycleId = :motorcycleId ORDER BY recordedAtEpochMillis DESC, id DESC"
    )
    fun observeForMotorcycle(motorcycleId: Long): Flow<List<OdometerEntryEntity>>

    @Query(
        "SELECT * FROM odometer_entries WHERE motorcycleId = :motorcycleId ORDER BY recordedAtEpochMillis DESC, id DESC"
    )
    suspend fun getForMotorcycle(motorcycleId: Long): List<OdometerEntryEntity>

    @Query("SELECT * FROM odometer_entries ORDER BY recordedAtEpochMillis DESC, id DESC")
    suspend fun getAllEntries(): List<OdometerEntryEntity>

    @Insert
    suspend fun insert(entry: OdometerEntryEntity): Long

    @Insert
    suspend fun insertAll(entries: List<OdometerEntryEntity>)

    @Query("DELETE FROM odometer_entries")
    suspend fun deleteAll()

    @Query("DELETE FROM odometer_entries WHERE motorcycleId = :motorcycleId")
    suspend fun deleteForMotorcycle(motorcycleId: Long)
}
