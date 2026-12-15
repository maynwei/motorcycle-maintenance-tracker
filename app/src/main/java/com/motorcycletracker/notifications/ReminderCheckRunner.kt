package com.motorcycletracker.notifications

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.dao.MotorcycleTireDao
import com.motorcycletracker.data.local.dao.LicenseDao
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.RulePreferencesEntity
import com.motorcycletracker.data.preferences.ReminderSettingsSource
import com.motorcycletracker.domain.notification.MaintenanceNotificationEvaluator
import com.motorcycletracker.domain.notification.ReminderEvaluationReport
import java.time.ZoneId

data class ReminderCheckResult(
    val report: ReminderEvaluationReport,
    val notificationsPosted: Int
)

/**
 * Coordinates reading local database state, evaluating due rules/odometer staleness,
 * and dispatching notifications.
 */
class ReminderCheckRunner(
    private val motorcycleDao: MotorcycleDao,
    private val maintenanceDao: MaintenanceDao,
    private val odometerDao: OdometerDao,
    private val motorcycleTireDao: MotorcycleTireDao,
    private val licenseDao: LicenseDao,
    private val settingsSource: ReminderSettingsSource,
    private val notificationPoster: NotificationPoster,
    private val oilProductsProvider: suspend () -> List<OilProductEntity> = { emptyList() },
    private val motorcycleModelsProvider: suspend () -> List<MotorcycleModelEntity> = {
        emptyList()
    },
    private val motorcyclePreferencesProvider: suspend () -> List<MotorcyclePreferencesEntity> = {
        emptyList()
    },
    private val rulePreferencesProvider: suspend () -> List<RulePreferencesEntity> = {
        emptyList()
    }
) {
    suspend fun runCheck(
        nowEpochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.of("Asia/Jakarta")
    ): ReminderCheckResult {
        val motorcycles = motorcycleDao.getAll()
        val activeRules = maintenanceDao.getAllActiveRules()
        val odometerEntries = odometerDao.getAllEntries()
        val settings = settingsSource.currentSettings()

        val report = MaintenanceNotificationEvaluator.evaluate(
            motorcycles = motorcycles,
            activeRules = activeRules,
            odometerEntries = odometerEntries,
            settings = settings,
            nowEpochMillis = nowEpochMillis,
            motorcycleTires = motorcycleTireDao.getAll(),
            licenses = licenseDao.getAll(),
            oilProducts = oilProductsProvider(),
            motorcycleModels = motorcycleModelsProvider(),
            motorcyclePreferences = motorcyclePreferencesProvider(),
            rulePreferences = rulePreferencesProvider(),
            zoneId = zoneId
        )

        val posted = notificationPoster.postReport(report)

        return ReminderCheckResult(
            report = report,
            notificationsPosted = posted
        )
    }
}
