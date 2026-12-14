package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "motorcycle_models")
data class MotorcycleModelEntity(
    @PrimaryKey
    val id: String,
    val manufacturer: String,
    val modelName: String,
    val modelCode: String?,
    val vehicleType: String,
    val manufacturerEngineOilIntervalKm: Int?,
    val manufacturerEngineOilIntervalDays: Int?,
    val defaultPersonalOilTargetKm: Int? = null,
    val engineOilChangeCapacityMl: Int?,
    val engineOilCapacityWithFilterChangeMl: Int?,
    val engineOilCapacityAfterDisassemblyMl: Int?,
    val engineOilSae: String?,
    val engineOilJaso: String?,
    val engineOilApiMinimum: String?,
    val finalDriveOilChangeIntervalKm: Int?,
    val finalDriveOilChangeIntervalDays: Int?,
    val finalDriveOilChangeCapacityMl: Int?,
    val frontTireSize: String?,
    val rearTireSize: String?,
    val specificationReference: String?
)
