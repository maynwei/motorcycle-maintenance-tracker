package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.motorcycletracker.data.model.OilCategory

@Entity(
    tableName = "motorcycle_model_oil_compatibility",
    primaryKeys = ["modelId", "oilProductId", "category"],
    foreignKeys = [
        ForeignKey(
            entity = MotorcycleModelEntity::class,
            parentColumns = ["id"],
            childColumns = ["modelId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = OilProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["oilProductId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("oilProductId"),
        Index("modelId")
    ]
)
data class MotorcycleModelOilCompatibilityEntity(
    val modelId: String,
    val oilProductId: String,
    val category: OilCategory,
    val isVerified: Boolean,
    val verificationNote: String?
)
