package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_tire_products")
data class CustomTireProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val brand: String = "",
    val size: String = "",
    val description: String = "",
    val mediaRef: String? = null,
    val updatedAtEpochMillis: Long
)
