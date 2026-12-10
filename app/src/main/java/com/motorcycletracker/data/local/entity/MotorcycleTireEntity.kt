package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.motorcycletracker.data.model.TirePosition

@Entity(
    tableName = "motorcycle_tires",
    foreignKeys = [
        ForeignKey(
            entity = MotorcycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["motorcycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["motorcycleId", "position"], unique = true)]
)
data class MotorcycleTireEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val motorcycleId: Long,
    val position: TirePosition,
    val brand: String?,
    val model: String?,
    val tireSize: String?,
    val dotWeek: Int?,
    val dotYear: Int?,
    val installedAtOdometerKm: Int?,
    val installedAtEpochMillis: Long?
)
