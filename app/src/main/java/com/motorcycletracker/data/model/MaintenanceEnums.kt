package com.motorcycletracker.data.model

/**
 * Origin of a maintenance schedule rule.
 * MANUFACTURER must only be used when backed by an official source reference.
 */
enum class ScheduleSource {
    MANUFACTURER,
    GENERIC,
    CUSTOM
}

/**
 * Supported maintenance activity types in the MVP.
 */
enum class ActivityType {
    REPLACEMENT,
    INSPECTION
}

const val ENGINE_OIL_COMPONENT_NAME = "Engine Oil"
const val FINAL_DRIVE_OIL_COMPONENT_NAME = "Final Drive Oil"
const val TIRES_COMPONENT_NAME = "Tires"
const val TIRE_PRESSURE_COMPONENT_NAME = "Tire Pressure"
const val LEGACY_TIRES_AND_TIRE_PRESSURE_COMPONENT_NAME = "Tires & Tire Pressure"

/**
 * Inspection outcome options. Inspections do not reset replacement intervals.
 */
enum class InspectionOutcome {
    GOOD,
    NEEDS_ATTENTION,
    REPLACE_REQUIRED
}

/**
 * Rule scheduling basis: distance (km), calendar days, or whichever comes first.
 */
enum class IntervalType {
    DISTANCE,
    TIME,
    HYBRID
}
