package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a tracked motorcycle in the user's local-first garage.
 */
@Entity(tableName = "motorcycles")
data class MotorcycleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val brand: String,
    val model: String,
    val year: Int? = null,
    val variant: String? = null,
    val isVariantConfirmed: Boolean = false,
    val currentOdometerKm: Int,
    val hasUnknownServiceHistory: Boolean = true,
    val notes: String? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)
