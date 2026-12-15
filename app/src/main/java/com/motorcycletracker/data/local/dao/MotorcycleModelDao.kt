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

    @Query(
        "SELECT * FROM maintenance_component_templates ORDER BY modelId, componentName"
    )
    fun observeAllTemplates(): Flow<List<MaintenanceComponentTemplateEntity>>

    @Query("SELECT * FROM motorcycle_models ORDER BY manufacturer, modelName")
    suspend fun getAll(): List<MotorcycleModelEntity>

    @Query("SELECT * FROM motorcycle_models WHERE id = :modelId")
    suspend fun getById(modelId: String): MotorcycleModelEntity?

    @Query(
        "UPDATE motorcycle_models SET specificationReference = :newReference " +
            "WHERE id = :modelId AND specificationReference = :oldReference"
    )
    suspend fun updateModelSpecificationReferenceIfMatches(
        modelId: String,
        oldReference: String,
        newReference: String
    ): Int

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

    @Query(
        "UPDATE maintenance_component_templates SET specificationText = :newText " +
            "WHERE modelId = :modelId AND componentKey = :componentKey " +
            "AND specificationText = :oldText"
    )
    suspend fun updateTemplateSpecificationTextIfMatches(
        modelId: String,
        componentKey: String,
        oldText: String,
        newText: String
    ): Int

    @Query(
        "UPDATE maintenance_component_templates SET intervalType = 'HYBRID', " +
            "intervalDays = :newIntervalDays " +
            "WHERE modelId = :modelId AND componentKey = 'engine_oil' " +
            "AND intervalType = 'DISTANCE' AND intervalKm = :intervalKm " +
            "AND intervalDays IS NULL AND source = 'MANUFACTURER' " +
            "AND sourceReference = :sourceReference"
    )
    suspend fun updateGenioEngineOilTemplateIntervalIfMatches(
        modelId: String,
        intervalKm: Int,
        newIntervalDays: Int,
        sourceReference: String
    ): Int

    @Query(
        "UPDATE maintenance_component_templates SET intervalKm = :newIntervalKm, " +
            "source = 'GENERIC', " +
            "sourceReference = :newSourceReference " +
            "WHERE modelId = :modelId AND componentKey = 'tires' " +
            "AND intervalType = 'HYBRID' AND intervalKm = :oldIntervalKm " +
            "AND intervalDays = :intervalDays AND source = 'CUSTOM' " +
            "AND sourceReference = :oldSourceReference"
    )
    suspend fun updateTireTemplateIntervalIfMatches(
        modelId: String,
        oldIntervalKm: Int,
        newIntervalKm: Int,
        intervalDays: Int,
        oldSourceReference: String,
        newSourceReference: String
    ): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertModels(models: List<MotorcycleModelEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTemplates(templates: List<MaintenanceComponentTemplateEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTirePressures(pressures: List<MotorcycleModelTirePressureEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOilCompatibility(compatibility: List<MotorcycleModelOilCompatibilityEntity>)
}
