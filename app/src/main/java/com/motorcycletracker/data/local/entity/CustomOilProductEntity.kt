package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_oil_products")
data class CustomOilProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val brand: String = "",
    val sae: String = "",
    val api: String = "",
    val jaso: String = "",
    val description: String = "",
    val mediaRef: String? = null,
    val updatedAtEpochMillis: Long
)
