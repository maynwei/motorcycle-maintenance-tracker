package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tire_products")
data class TireProductEntity(
    @PrimaryKey
    val id: String,
    val brand: String,
    val model: String,
    val imageResourceName: String,
    val descriptionResourceName: String,
    val fitmentNoteResourceName: String,
    val sourceReference: String,
    val confidence: String,
    val compound: String
)
