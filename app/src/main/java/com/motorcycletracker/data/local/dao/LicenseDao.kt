package com.motorcycletracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.motorcycletracker.data.local.entity.LicenseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LicenseDao {
    @Query("SELECT * FROM licenses ORDER BY holderName COLLATE NOCASE, expiryDate, id")
    fun observeAll(): Flow<List<LicenseEntity>>

    @Query("SELECT * FROM licenses ORDER BY holderName COLLATE NOCASE, expiryDate, id")
    suspend fun getAll(): List<LicenseEntity>

    @Query("SELECT * FROM licenses WHERE id = :id")
    suspend fun getById(id: Long): LicenseEntity?

    @Insert
    suspend fun insert(license: LicenseEntity): Long

    @Insert
    suspend fun insertAll(licenses: List<LicenseEntity>)

    @Update
    suspend fun update(license: LicenseEntity)

    @Query("DELETE FROM licenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM licenses")
    suspend fun deleteAll()
}
