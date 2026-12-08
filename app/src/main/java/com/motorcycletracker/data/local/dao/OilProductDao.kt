package com.motorcycletracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.motorcycletracker.data.local.entity.OilProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OilProductDao {
    @Query("SELECT * FROM oil_products ORDER BY brand ASC, productName ASC")
    fun observeAll(): Flow<List<OilProductEntity>>

    @Query("SELECT * FROM oil_products ORDER BY brand ASC, productName ASC")
    suspend fun getAll(): List<OilProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<OilProductEntity>)
}
