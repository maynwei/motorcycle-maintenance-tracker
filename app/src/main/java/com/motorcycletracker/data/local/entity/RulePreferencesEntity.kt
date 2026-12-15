package com.motorcycletracker.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.motorcycletracker.data.model.ScheduleSource

@Entity(
    tableName = "rule_preferences",
    foreignKeys = [
        ForeignKey(
            entity = MaintenanceRuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["ruleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("ruleId")]
)
data class RulePreferencesEntity(
    @PrimaryKey
    val ruleId: Long,
    val personalTargetKm: Int? = null,
    val personalTargetDays: Int? = null,
    val personalLimitKm: Int? = null,
    val personalLimitDays: Int? = null,
    val personalLimitSource: ScheduleSource? = null,
    val personalLimitReference: String? = null,
    val sortOrder: Int? = null
)
