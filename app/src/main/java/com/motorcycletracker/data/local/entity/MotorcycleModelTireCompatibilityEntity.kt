package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "motorcycle_model_tire_compatibility",
    primaryKeys = ["modelId", "fitmentId"],
    foreignKeys = [
        ForeignKey(
            entity = MotorcycleModelEntity::class,
            parentColumns = ["id"],
            childColumns = ["modelId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TireFitmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["fitmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("fitmentId")]
)
data class MotorcycleModelTireCompatibilityEntity(
    val modelId: String,
    val fitmentId: String,
    val isVerified: Boolean,
    val verificationNote: String?
)
