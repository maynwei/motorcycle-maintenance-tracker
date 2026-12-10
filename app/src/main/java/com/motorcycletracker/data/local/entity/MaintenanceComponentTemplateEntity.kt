package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource

@Entity(
    tableName = "maintenance_component_templates",
    primaryKeys = ["modelId", "componentKey"],
    foreignKeys = [
        ForeignKey(
            entity = MotorcycleModelEntity::class,
            parentColumns = ["id"],
            childColumns = ["modelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["modelId"])]
)
data class MaintenanceComponentTemplateEntity(
    val modelId: String,
    val componentKey: String,
    val componentName: String,
    val activityType: ActivityType,
    val intervalType: IntervalType,
    val intervalKm: Int?,
    val intervalDays: Int?,
    val source: ScheduleSource,
    val sourceReference: String?,
    val specificationText: String?
)
