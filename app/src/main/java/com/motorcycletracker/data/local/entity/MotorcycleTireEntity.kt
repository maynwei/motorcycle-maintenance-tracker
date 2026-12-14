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
        ),
        ForeignKey(
            entity = TireProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["tireProductId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["motorcycleId", "position"], unique = true),
        Index(value = ["tireProductId"])
    ]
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
    val installedAtEpochMillis: Long?,
    val tireProductId: String? = null
)
