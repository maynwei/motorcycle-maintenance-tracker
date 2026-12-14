package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.motorcycletracker.data.model.TirePosition

@Entity(
    tableName = "tire_fitments",
    foreignKeys = [
        ForeignKey(
            entity = TireProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["tireProductId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tireProductId")]
)
data class TireFitmentEntity(
    @PrimaryKey
    val id: String,
    val tireProductId: String,
    val position: TirePosition,
    val sizeWithRating: String,
    val ratingSource: String,
    val noteResourceName: String? = null
)
