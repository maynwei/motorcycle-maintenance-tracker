package com.motorcycletracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.motorcycletracker.data.local.entity.MotorcycleModelTireCompatibilityEntity
import com.motorcycletracker.data.local.entity.TireFitmentEntity
import com.motorcycletracker.data.local.entity.TireProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TireCatalogDao {
    @Query("SELECT * FROM tire_products ORDER BY brand, model")
    fun observeAllProducts(): Flow<List<TireProductEntity>>

    @Query("SELECT * FROM tire_products ORDER BY brand, model")
    suspend fun getAllProducts(): List<TireProductEntity>

    @Query(
        """
        SELECT DISTINCT tire_products.* FROM tire_products
        INNER JOIN tire_fitments ON tire_fitments.tireProductId = tire_products.id
        INNER JOIN motorcycle_model_tire_compatibility
            ON motorcycle_model_tire_compatibility.fitmentId = tire_fitments.id
        WHERE motorcycle_model_tire_compatibility.modelId = :modelId
        ORDER BY tire_products.brand, tire_products.model
        """
    )
    fun observeProductsForModel(modelId: String): Flow<List<TireProductEntity>>

    @Query("SELECT * FROM tire_fitments ORDER BY tireProductId, position")
    fun observeAllFitments(): Flow<List<TireFitmentEntity>>

    @Query("SELECT * FROM tire_fitments ORDER BY tireProductId, position")
    suspend fun getAllFitments(): List<TireFitmentEntity>

    @Query("SELECT * FROM motorcycle_model_tire_compatibility")
    fun observeAllCompatibility(): Flow<List<MotorcycleModelTireCompatibilityEntity>>

    @Query("SELECT * FROM motorcycle_model_tire_compatibility")
    suspend fun getAllCompatibility(): List<MotorcycleModelTireCompatibilityEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProducts(products: List<TireProductEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFitments(fitments: List<TireFitmentEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompatibility(
        compatibility: List<MotorcycleModelTireCompatibilityEntity>
    )

    @Query("DELETE FROM tire_fitments WHERE id = :fitmentId")
    suspend fun deleteFitment(fitmentId: String)

    @Query(
        """
        UPDATE tire_products
        SET confidence = :confidence, sourceReference = :sourceReference
        WHERE id = :productId
        """
    )
    suspend fun updateProductEvidence(
        productId: String,
        confidence: String,
        sourceReference: String
    )
}
