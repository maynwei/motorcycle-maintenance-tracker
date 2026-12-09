package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome

/**
 * Logged replacement or inspection event.
 */
@Entity(
    tableName = "maintenance_records",
    foreignKeys = [
        ForeignKey(
            entity = MotorcycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["motorcycleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MaintenanceRuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["ruleId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["motorcycleId"]),
        Index(value = ["ruleId"])
    ]
)
data class MaintenanceRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val motorcycleId: Long,
    val ruleId: Long? = null,
    val componentName: String,
    val activityType: ActivityType,
    val performedAtEpochMillis: Long,
    val odometerKm: Int,
    val inspectionOutcome: InspectionOutcome? = null,
    val notes: String? = null,
    val oilProductId: String? = null
)
