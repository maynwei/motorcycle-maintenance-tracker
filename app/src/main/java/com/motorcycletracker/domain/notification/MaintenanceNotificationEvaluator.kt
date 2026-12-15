package com.motorcycletracker.domain.notification

import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.LicenseEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.RulePreferencesEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.ENGINE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.preferences.ReminderSettings
import com.motorcycletracker.domain.oil.OilChangeEvaluation
import com.motorcycletracker.domain.oil.OilChangeEvaluator
import com.motorcycletracker.domain.oil.OilChangeStatus
import com.motorcycletracker.domain.oil.toScheduleStatus
import com.motorcycletracker.domain.schedule.DueTrigger
import com.motorcycletracker.domain.schedule.ScheduleCalculator
import com.motorcycletracker.domain.schedule.ScheduleStatus
import com.motorcycletracker.domain.tire.TireScheduleEvaluator
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class MaintenanceDueAlert(
    val motorcycleId: Long,
    val motorcycleName: String,
    val ruleId: Long,
    val componentName: String,
    val status: ScheduleStatus,
    val dueTrigger: DueTrigger,
    val remainingKm: Int?,
    val remainingDays: Long?,
    val oilStatus: OilChangeStatus? = null
)

data class OdometerStaleAlert(
    val motorcycleId: Long,
    val motorcycleName: String,
    val currentOdometerKm: Int,
    val daysSinceLastEntry: Long
)

enum class ExpiryDocumentType {
    STNK,
    PLATE
}

data class RegistrationExpiryAlert(
    val motorcycleId: Long,
    val motorcycleName: String,
    val expiryDate: String,
    val daysUntilExpiry: Long,
    val documentType: ExpiryDocumentType = ExpiryDocumentType.STNK
)

data class LicenseExpiryAlert(
    val licenseId: Long,
    val holderName: String,
    val licenseType: String,
    val expiryDate: String,
    val daysUntilExpiry: Long
)

data class ReminderEvaluationReport(
    val maintenanceAlerts: List<MaintenanceDueAlert>,
    val odometerAlerts: List<OdometerStaleAlert>,
    val registrationAlerts: List<RegistrationExpiryAlert> = emptyList(),
    val plateAlerts: List<RegistrationExpiryAlert> = emptyList(),
    val licenseAlerts: List<LicenseExpiryAlert> = emptyList()
) {
    val hasAnyAlert: Boolean
        get() = maintenanceAlerts.isNotEmpty() || odometerAlerts.isNotEmpty() ||
            registrationAlerts.isNotEmpty() || plateAlerts.isNotEmpty() ||
            licenseAlerts.isNotEmpty()
}

/**
 * Pure Kotlin evaluator determining which distance/time maintenance rules and periodic
 * odometer reminders should notify the user.
 */
object MaintenanceNotificationEvaluator {
    fun isExpiryReminderDue(daysUntilExpiry: Long): Boolean = when {
        daysUntilExpiry == 30L || daysUntilExpiry == 7L || daysUntilExpiry == 0L -> true
        daysUntilExpiry < 0L -> (-(daysUntilExpiry) % 7L) == 0L
        else -> false
    }

    fun evaluate(
        motorcycles: List<MotorcycleEntity>,
        activeRules: List<MaintenanceRuleEntity>,
        odometerEntries: List<OdometerEntryEntity>,
        settings: ReminderSettings,
        nowEpochMillis: Long,
        motorcycleTires: List<MotorcycleTireEntity> = emptyList(),
        licenses: List<LicenseEntity> = emptyList(),
        oilProducts: List<OilProductEntity> = emptyList(),
        motorcycleModels: List<MotorcycleModelEntity> = emptyList(),
        motorcyclePreferences: List<MotorcyclePreferencesEntity> = emptyList(),
        rulePreferences: List<RulePreferencesEntity> = emptyList(),
        zoneId: ZoneId = ZoneId.of("Asia/Jakarta")
    ): ReminderEvaluationReport {
        val bikesById = motorcycles.associateBy { it.id }
        val tiresByBikeId = motorcycleTires.groupBy { it.motorcycleId }
        val oilProductsById = oilProducts.associateBy { it.id }
        val modelsById = motorcycleModels.associateBy { it.id }
        val preferencesByMotorcycleId = motorcyclePreferences.associateBy { it.motorcycleId }
        val preferencesByRuleId = rulePreferences.associateBy { it.ruleId }

        val maintenanceAlerts = if (!settings.maintenanceRemindersEnabled) {
            emptyList()
        } else {
            activeRules
                .asSequence()
                .filter { it.isActive }
                .mapNotNull { storedRule ->
                    val rulePreferences = preferencesByRuleId[storedRule.id]
                    val rule = storedRule.copy(
                        personalTargetKm = rulePreferences?.personalTargetKm,
                        personalTargetDays = rulePreferences?.personalTargetDays,
                        limitKm = rulePreferences?.personalLimitKm,
                        limitDays = rulePreferences?.personalLimitDays,
                        limitSource = rulePreferences?.personalLimitSource,
                        limitReference = rulePreferences?.personalLimitReference
                    )
                    val bike = bikesById[rule.motorcycleId] ?: return@mapNotNull null
                    val eval = if (rule.componentName.equals(TIRES_COMPONENT_NAME, ignoreCase = true)) {
                        val tireEvaluation = TireScheduleEvaluator.evaluate(
                            tires = tiresByBikeId[bike.id].orEmpty(),
                            currentOdometerKm = bike.currentOdometerKm,
                            today = Instant.ofEpochMilli(nowEpochMillis).atZone(zoneId).toLocalDate(),
                            intervalKm = rule.intervalKm,
                            intervalDays = rule.intervalDays
                        )
                        MaintenanceDueAlert(
                            motorcycleId = bike.id,
                            motorcycleName = bike.name,
                            ruleId = rule.id,
                            componentName = rule.componentName,
                            status = tireEvaluation.status,
                            dueTrigger = tireEvaluation.dueTrigger,
                            remainingKm = tireEvaluation.remainingKm,
                            remainingDays = tireEvaluation.remainingDays
                        )
                    } else {
                        val scheduleEvaluation = ScheduleCalculator.evaluate(
                            rule = rule,
                            currentOdometerKm = bike.currentOdometerKm,
                            currentEpochMillis = nowEpochMillis,
                            dueSoonKmThreshold = settings.dueSoonKmThreshold,
                            dueSoonDaysThreshold = settings.dueSoonDaysThreshold,
                            zoneId = zoneId
                        )
                        val oilEvaluation = if (
                            rule.componentName.equals(
                                ENGINE_OIL_COMPONENT_NAME,
                                ignoreCase = true
                            ) && rule.activityType == ActivityType.REPLACEMENT
                        ) {
                            val model = bike.modelId?.let(modelsById::get)
                            val preferences = preferencesByMotorcycleId[bike.id]
                            val oil = preferences?.preferredOilProductId?.let(oilProductsById::get)
                            OilChangeEvaluator.evaluate(
                                currentOdometerKm = bike.currentOdometerKm,
                                lastChangeOdometerKm = rule.baselineOdometerKm,
                                personalTargetKm = preferences?.personalOilTargetKm,
                                manufacturerIntervalKm = model?.manufacturerEngineOilIntervalKm
                                    ?: rule.intervalKm?.takeIf {
                                        rule.source == ScheduleSource.MANUFACTURER
                                    },
                                manufacturerIntervalDays = model?.manufacturerEngineOilIntervalDays
                                    ?: rule.intervalDays?.takeIf {
                                        rule.source == ScheduleSource.MANUFACTURER
                                    },
                                productMaximumKm = oil?.oilMaxKm,
                                baseOil = oil?.baseOil,
                                baselineDateEpochMillis = rule.baselineDateEpochMillis,
                                nowEpochMillis = nowEpochMillis
                            )
                        } else {
                            null
                        }
                        val evaluatedOil = oilEvaluation?.takeUnless {
                            it.status == OilChangeStatus.UNKNOWN_BASELINE
                        }
                        val oilStatus = oilEvaluation?.status?.takeUnless {
                            it == OilChangeStatus.GOOD ||
                                it == OilChangeStatus.UNKNOWN_BASELINE
                        }
                        MaintenanceDueAlert(
                            motorcycleId = bike.id,
                            motorcycleName = bike.name,
                            ruleId = rule.id,
                            componentName = rule.componentName,
                            status = evaluatedOil?.status?.toScheduleStatus(
                                scheduleEvaluation.status
                            ) ?: scheduleEvaluation.status,
                            dueTrigger = evaluatedOil?.toDueTrigger()
                                ?: scheduleEvaluation.dueTrigger,
                            remainingKm = evaluatedOil?.remainingKm
                                ?: scheduleEvaluation.remainingKm,
                            remainingDays = evaluatedOil?.remainingDays
                                ?: scheduleEvaluation.remainingDays,
                            oilStatus = oilStatus
                        )
                    }
                    if (eval.status == ScheduleStatus.OVERDUE ||
                        eval.status == ScheduleStatus.NEED_ATTENTION ||
                        eval.status == ScheduleStatus.DUE_SOON
                    ) {
                        eval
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
        fun expiryAlerts(
            expiryDate: (MotorcycleEntity) -> String?,
            documentType: ExpiryDocumentType
        ) = motorcycles.mapNotNull { bike ->
            val expiryValue = expiryDate(bike) ?: return@mapNotNull null
            val evaluation = RegistrationExpiryEvaluator.evaluate(expiryValue, today)
            val daysUntilExpiry = evaluation.daysUntilExpiry
            if (evaluation.status != RegistrationExpiryStatus.HIDDEN && daysUntilExpiry != null) {
                RegistrationExpiryAlert(
                    motorcycleId = bike.id,
                    motorcycleName = bike.name,
                    expiryDate = expiryValue,
                    daysUntilExpiry = daysUntilExpiry,
                    documentType = documentType
                )
            } else {
                null
            }
        }
        val registrationAlerts = expiryAlerts(
            expiryDate = MotorcycleEntity::registrationExpiryDate,
            documentType = ExpiryDocumentType.STNK
        )
        val plateAlerts = expiryAlerts(
            expiryDate = MotorcycleEntity::plateExpiryDate,
            documentType = ExpiryDocumentType.PLATE
        )
        val licenseAlerts = licenses.mapNotNull { license ->
            val evaluation = LicenseExpiryEvaluator.evaluate(license.expiryDate, today)
            if (
                evaluation.status == LicenseExpiryStatus.DUE_SOON ||
                evaluation.status == LicenseExpiryStatus.EXPIRED
            ) {
                LicenseExpiryAlert(
                    licenseId = license.id,
                    holderName = license.holderName,
                    licenseType = license.licenseType,
                    expiryDate = license.expiryDate,
                    daysUntilExpiry = requireNotNull(evaluation.daysUntilExpiry)
                )
            } else {
                null
            }
        }

        return ReminderEvaluationReport(
            maintenanceAlerts = maintenanceAlerts,
            odometerAlerts = odometerAlerts,
            registrationAlerts = registrationAlerts,
            plateAlerts = plateAlerts,
            licenseAlerts = licenseAlerts
        )
    }

    const val REGISTRATION_REMINDER_LEAD_DAYS =
        RegistrationExpiryEvaluator.REGISTRATION_REMINDER_LEAD_DAYS

    private fun OilChangeEvaluation.toDueTrigger(): DueTrigger {
        val distanceTriggered = distanceStatus.isActionable()
        val timeTriggered = timeStatus?.isActionable() == true
        return when {
            distanceTriggered && timeTriggered -> DueTrigger.BOTH
            distanceTriggered -> DueTrigger.DISTANCE
            timeTriggered -> DueTrigger.TIME
            else -> DueTrigger.NONE
        }
    }

    private fun OilChangeStatus.isActionable(): Boolean = when (this) {
        OilChangeStatus.NEED_CHANGE,
        OilChangeStatus.NEED_ATTENTION,
        OilChangeStatus.OVERDUE -> true
        OilChangeStatus.GOOD,
        OilChangeStatus.UNKNOWN_BASELINE -> false
    }
}
