package com.motorcycletracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.motorcycletracker.data.local.entity.MaintenanceComponentTemplateEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelTirePressureEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MotorcycleModelDao {
    @Query("SELECT * FROM motorcycle_models ORDER BY manufacturer, modelName")
    fun observeAll(): Flow<List<MotorcycleModelEntity>>

    @Query("SELECT * FROM motorcycle_models ORDER BY manufacturer, modelName")
    suspend fun getAll(): List<MotorcycleModelEntity>

    @Query("SELECT * FROM motorcycle_models WHERE id = :modelId")
    suspend fun getById(modelId: String): MotorcycleModelEntity?

    @Query("SELECT * FROM motorcycle_models WHERE id = :modelId")
    fun observeById(modelId: String): Flow<MotorcycleModelEntity?>

    @Query("SELECT * FROM motorcycle_model_oil_compatibility")
    fun observeAllOilCompatibility(): Flow<List<MotorcycleModelOilCompatibilityEntity>>

    @Query("SELECT * FROM motorcycle_model_oil_compatibility WHERE modelId = :modelId")
    fun observeOilCompatibility(modelId: String): Flow<List<MotorcycleModelOilCompatibilityEntity>>

    @Query("SELECT * FROM motorcycle_model_tire_pressures ORDER BY modelId, loadMinKg")
    fun observeAllTirePressures(): Flow<List<MotorcycleModelTirePressureEntity>>

    @Query(
        "SELECT * FROM maintenance_component_templates WHERE modelId = :modelId ORDER BY componentName"
    )
    suspend fun getTemplates(modelId: String): List<MaintenanceComponentTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertModels(models: List<MotorcycleModelEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTemplates(templates: List<MaintenanceComponentTemplateEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTirePressures(pressures: List<MotorcycleModelTirePressureEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOilCompatibility(compatibility: List<MotorcycleModelOilCompatibilityEntity>)
}
