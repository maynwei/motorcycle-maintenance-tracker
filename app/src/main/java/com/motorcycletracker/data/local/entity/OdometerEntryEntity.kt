package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Audit-capable odometer reading entry.
 * Normal readings disallow decreases; legitimate corrections require [isCorrection] and [correctionReason].
 */
@Entity(
    tableName = "odometer_entries",
    foreignKeys = [
        ForeignKey(
            entity = MotorcycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["motorcycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["motorcycleId"])]
)
data class OdometerEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val motorcycleId: Long,
    val readingKm: Int,
    val recordedAtEpochMillis: Long,
    val isCorrection: Boolean = false,
    val previousReadingKm: Int? = null,
    val correctionReason: String? = null
)
