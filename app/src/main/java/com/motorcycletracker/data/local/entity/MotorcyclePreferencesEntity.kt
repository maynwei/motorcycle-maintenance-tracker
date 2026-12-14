package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "motorcycle_preferences",
    foreignKeys = [
        ForeignKey(
            entity = MotorcycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["motorcycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class MotorcyclePreferencesEntity(
    @PrimaryKey
    val motorcycleId: Long,
    val preferredOilProductId: String? = null,
    val preferredFinalDriveOilProductId: String? = null,
    val personalOilTargetKm: Int? = null
)
