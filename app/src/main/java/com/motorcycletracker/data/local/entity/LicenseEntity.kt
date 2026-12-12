package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "licenses")
data class LicenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val holderName: String,
    val licenseType: String,
    val expiryDate: String,
    val notes: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)
