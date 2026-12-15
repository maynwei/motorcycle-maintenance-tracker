package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource

/**
 * Maintenance schedule rule belonging to a motorcycle.
 * Null baseline values indicate unknown prior service history (never assumed serviced).
 * Preference columns remain mapped for SQLite compatibility; runtime values are projected
 * from rule_preferences and must not be persisted back through this entity.
 */
@Entity(
    tableName = "maintenance_rules",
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
data class MaintenanceRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val motorcycleId: Long,
    val componentName: String,
    val activityType: ActivityType,
    val intervalType: IntervalType,
    val intervalKm: Int? = null,
    val intervalDays: Int? = null,
    val source: ScheduleSource,
    val sourceReference: String? = null,
    val baselineOdometerKm: Int? = null,
    val baselineDateEpochMillis: Long? = null,
    val personalTargetKm: Int? = null,
    val personalTargetDays: Int? = null,
    val limitKm: Int? = null,
    val limitDays: Int? = null,
    val limitSource: ScheduleSource? = null,
    val limitReference: String? = null,
    val isActive: Boolean = true
)
