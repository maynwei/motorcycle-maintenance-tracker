package com.motorcycletracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.OilCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface OilProductDao {
    @Query("SELECT * FROM oil_products ORDER BY brand ASC, productName ASC")
    fun observeAll(): Flow<List<OilProductEntity>>

    @Query("SELECT * FROM oil_products ORDER BY brand ASC, productName ASC")
    suspend fun getAll(): List<OilProductEntity>

    @Query(
        """
        SELECT oil_products.* FROM oil_products
        INNER JOIN motorcycle_model_oil_compatibility
            ON motorcycle_model_oil_compatibility.oilProductId = oil_products.id
        WHERE motorcycle_model_oil_compatibility.modelId = :modelId
          AND motorcycle_model_oil_compatibility.category = :category
          AND oil_products.category = :category
        ORDER BY oil_products.brand ASC, oil_products.productName ASC
        """
    )
    fun observeCompatible(modelId: String, category: OilCategory): Flow<List<OilProductEntity>>

    @Query(
        """
        SELECT oil_products.* FROM oil_products
        INNER JOIN motorcycle_model_oil_compatibility
            ON motorcycle_model_oil_compatibility.oilProductId = oil_products.id
        WHERE motorcycle_model_oil_compatibility.modelId = :modelId
          AND motorcycle_model_oil_compatibility.category = :category
          AND oil_products.category = :category
        ORDER BY oil_products.brand ASC, oil_products.productName ASC
        """
    )
    suspend fun getCompatible(modelId: String, category: OilCategory): List<OilProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<OilProductEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCatalogProducts(products: List<OilProductEntity>)

    @Query("UPDATE oil_products SET imageResourceName = :imageResourceName WHERE id = :productId")
    suspend fun updateImageResourceName(productId: String, imageResourceName: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompatibility(compatibility: List<MotorcycleModelOilCompatibilityEntity>)
}
