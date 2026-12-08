package com.motorcycletracker.domain.notification

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.preferences.ReminderSettings
import com.motorcycletracker.domain.schedule.DueTrigger
import com.motorcycletracker.domain.schedule.ScheduleCalculator
import com.motorcycletracker.domain.schedule.ScheduleStatus
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeParseException

data class MaintenanceDueAlert(
    val motorcycleId: Long,
    val motorcycleName: String,
    val ruleId: Long,
    val componentName: String,
    val status: ScheduleStatus,
    val dueTrigger: DueTrigger,
    val remainingKm: Int?,
    val remainingDays: Long?
)

data class OdometerStaleAlert(
    val motorcycleId: Long,
    val motorcycleName: String,
    val currentOdometerKm: Int,
    val daysSinceLastEntry: Long
)

data class RegistrationExpiryAlert(
    val motorcycleId: Long,
    val motorcycleName: String,
    val expiryDate: String,
    val daysUntilExpiry: Long
)

data class ReminderEvaluationReport(
    val maintenanceAlerts: List<MaintenanceDueAlert>,
    val odometerAlerts: List<OdometerStaleAlert>,
    val registrationAlerts: List<RegistrationExpiryAlert> = emptyList()
) {
    val hasAnyAlert: Boolean
        get() = maintenanceAlerts.isNotEmpty() || odometerAlerts.isNotEmpty() ||
            registrationAlerts.isNotEmpty()
}

/**
 * Pure Kotlin evaluator determining which distance/time maintenance rules and periodic
 * odometer reminders should notify the user.
 */
object MaintenanceNotificationEvaluator {

    fun evaluate(
        motorcycles: List<MotorcycleEntity>,
        activeRules: List<MaintenanceRuleEntity>,
        odometerEntries: List<OdometerEntryEntity>,
        settings: ReminderSettings,
        nowEpochMillis: Long,
        zoneId: ZoneId = ZoneId.of("Asia/Jakarta")
    ): ReminderEvaluationReport {
        val bikesById = motorcycles.associateBy { it.id }

        val maintenanceAlerts = if (!settings.maintenanceRemindersEnabled) {
            emptyList()
        } else {
            activeRules
                .asSequence()
                .filter { it.isActive }
                .mapNotNull { rule ->
                    val bike = bikesById[rule.motorcycleId] ?: return@mapNotNull null
                    val eval = ScheduleCalculator.evaluate(
                        rule = rule,
                        currentOdometerKm = bike.currentOdometerKm,
                        currentEpochMillis = nowEpochMillis,
                        dueSoonKmThreshold = settings.dueSoonKmThreshold,
                        dueSoonDaysThreshold = settings.dueSoonDaysThreshold,
                        zoneId = zoneId
                    )
                    if (eval.status == ScheduleStatus.OVERDUE || eval.status == ScheduleStatus.DUE_SOON) {
                        MaintenanceDueAlert(
                            motorcycleId = bike.id,
                            motorcycleName = bike.name,
                            ruleId = rule.id,
                            componentName = rule.componentName,
                            status = eval.status,
                            dueTrigger = eval.dueTrigger,
                            remainingKm = eval.remainingKm,
                            remainingDays = eval.remainingDays
                        )
                    } else {
                        null
                    }
                }
                .sortedWith(
                    compareBy<MaintenanceDueAlert> { it.status.ordinal }
                        .thenBy { it.motorcycleId }
                        .thenBy { it.ruleId }
                )
                .toList()
        }

        val odometerAlerts = if (!settings.odometerRemindersEnabled) {
            emptyList()
        } else {
            val latestEntryMillisByBike = odometerEntries
                .groupBy { it.motorcycleId }
                .mapValues { (_, entries) -> entries.maxOf { it.recordedAtEpochMillis } }
            val currentDate = Instant.ofEpochMilli(nowEpochMillis).atZone(zoneId).toLocalDate()
            val thresholdDays = settings.odometerReminderIntervalDays.toLong().coerceAtLeast(1L)

            motorcycles.mapNotNull { bike ->
                val lastMillis = latestEntryMillisByBike[bike.id] ?: bike.updatedAtEpochMillis
                val lastDate = Instant.ofEpochMilli(lastMillis).atZone(zoneId).toLocalDate()
                val elapsedDays = ChronoUnit.DAYS.between(lastDate, currentDate)
                if (elapsedDays >= thresholdDays) {
                    OdometerStaleAlert(
                        motorcycleId = bike.id,
                        motorcycleName = bike.name,
                        currentOdometerKm = bike.currentOdometerKm,
                        daysSinceLastEntry = elapsedDays
                    )
                } else {
                    null
                }
            }
        }

        val today = Instant.ofEpochMilli(nowEpochMillis).atZone(zoneId).toLocalDate()
        val registrationAlerts = motorcycles.mapNotNull { bike ->
            val expiryValue = bike.registrationExpiryDate ?: return@mapNotNull null
            val expiryDate = try {
                java.time.LocalDate.parse(expiryValue)
            } catch (_: DateTimeParseException) {
                return@mapNotNull null
            }
            val daysUntilExpiry = ChronoUnit.DAYS.between(today, expiryDate)
            if (daysUntilExpiry <= REGISTRATION_REMINDER_LEAD_DAYS) {
                RegistrationExpiryAlert(
                    motorcycleId = bike.id,
                    motorcycleName = bike.name,
                    expiryDate = expiryValue,
                    daysUntilExpiry = daysUntilExpiry
                )
            } else {
                null
            }
        }

        return ReminderEvaluationReport(
            maintenanceAlerts = maintenanceAlerts,
            odometerAlerts = odometerAlerts,
            registrationAlerts = registrationAlerts
        )
    }

    const val REGISTRATION_REMINDER_LEAD_DAYS = 30L
}
