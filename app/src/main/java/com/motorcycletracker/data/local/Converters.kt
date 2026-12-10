package com.motorcycletracker.data.local

import androidx.room.TypeConverter
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TirePosition

/**
 * Room type converters for domain enums stored as stable enum names.
 */
class Converters {
    @TypeConverter
    fun fromScheduleSource(value: ScheduleSource): String = value.name

    @TypeConverter
    fun toScheduleSource(value: String): ScheduleSource = ScheduleSource.valueOf(value)

    @TypeConverter
    fun fromActivityType(value: ActivityType): String = value.name

    @TypeConverter
    fun toActivityType(value: String): ActivityType = ActivityType.valueOf(value)

    @TypeConverter
    fun fromInspectionOutcome(value: InspectionOutcome?): String? = value?.name

    @TypeConverter
    fun toInspectionOutcome(value: String?): InspectionOutcome? =
        value?.let { InspectionOutcome.valueOf(it) }

    @TypeConverter
    fun fromIntervalType(value: IntervalType): String = value.name

    @TypeConverter
    fun toIntervalType(value: String): IntervalType = IntervalType.valueOf(value)

    @TypeConverter
    fun fromTirePosition(value: TirePosition): String = value.name

    @TypeConverter
    fun toTirePosition(value: String): TirePosition = TirePosition.valueOf(value)

    @TypeConverter
    fun fromOilCategory(value: OilCategory): String = value.name

    @TypeConverter
    fun toOilCategory(value: String): OilCategory = OilCategory.valueOf(value)
}
