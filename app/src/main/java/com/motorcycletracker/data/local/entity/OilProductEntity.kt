package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "oil_products")
data class OilProductEntity(
    @PrimaryKey
    val id: String,
    val brand: String,
    val productName: String,
    val sae: String,
    val baseOil: String,
    val api: String,
    val jaso: String,
    val packaging: String,
    val imageResourceName: String,
    val wetClutchCompatible: Boolean,
    val oilMaxKm: Int?
)
