package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.motorcycletracker.data.model.ScheduleSource

@Entity(
    tableName = "motorcycle_model_tire_pressures",
    foreignKeys = [
        ForeignKey(
            entity = MotorcycleModelEntity::class,
            parentColumns = ["id"],
            childColumns = ["modelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["modelId"])]
)
data class MotorcycleModelTirePressureEntity(
    @PrimaryKey
    val id: String,
    val modelId: String,
    val loadMinKg: Int?,
    val loadMaxKg: Int?,
    val sameForSoloAndPassenger: Boolean,
    val frontPressureKpa: Int,
    val rearPressureKpa: Int,
    val source: ScheduleSource,
    val sourceReference: String
)
