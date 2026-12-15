package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a tracked motorcycle in the user's local-first garage.
 * The legacy tire and oil preference columns remain for SQLite schema compatibility only;
 * runtime data belongs in motorcycle_tires and motorcycle_preferences.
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
    val registrationNumber: String? = null,
    val registrationExpiryDate: String? = null,
    val plateExpiryDate: String? = null,
    val modelId: String? = null,
    val annualTaxIdr: Long? = null,
    val frontTireBrand: String? = null,
    val frontTireSize: String? = null,
    val frontTireProductionYear: Int? = null,
    val rearTireBrand: String? = null,
    val rearTireSize: String? = null,
    val rearTireProductionYear: Int? = null,
    val selectedOilProductId: String? = null,
    val selectedFinalDriveOilProductId: String? = null,
    val personalOilTargetKm: Int = 0,
    val mediaRef: String? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)
