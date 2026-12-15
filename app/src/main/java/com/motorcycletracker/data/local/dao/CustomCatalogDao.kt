package com.motorcycletracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.motorcycletracker.data.local.entity.CustomOilProductEntity
import com.motorcycletracker.data.local.entity.CustomTireProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomCatalogDao {
    @Query("SELECT * FROM custom_oil_products ORDER BY name ASC")
    fun observeOilProducts(): Flow<List<CustomOilProductEntity>>

    @Query("SELECT * FROM custom_oil_products ORDER BY name ASC")
    suspend fun getOilProducts(): List<CustomOilProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOilProduct(product: CustomOilProductEntity)

    @Query("DELETE FROM custom_oil_products WHERE id = :id")
    suspend fun deleteOilProduct(id: String)

    @Query("DELETE FROM custom_oil_products")
    suspend fun deleteAllOilProducts()

    @Query("SELECT * FROM custom_tire_products ORDER BY name ASC")
    fun observeTireProducts(): Flow<List<CustomTireProductEntity>>

    @Query("SELECT * FROM custom_tire_products ORDER BY name ASC")
    suspend fun getTireProducts(): List<CustomTireProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTireProduct(product: CustomTireProductEntity)

    @Query("DELETE FROM custom_tire_products WHERE id = :id")
    suspend fun deleteTireProduct(id: String)

    @Query("DELETE FROM custom_tire_products")
    suspend fun deleteAllTireProducts()
}
