package com.motorcycletracker.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.motorcycletracker.MainActivity
import com.motorcycletracker.R
import com.motorcycletracker.domain.notification.MaintenanceDueAlert
import com.motorcycletracker.domain.notification.MaintenanceNotificationEvaluator
import com.motorcycletracker.domain.notification.LicenseExpiryAlert
import com.motorcycletracker.domain.notification.OdometerStaleAlert
import com.motorcycletracker.domain.notification.ReminderEvaluationReport
import com.motorcycletracker.domain.notification.RegistrationExpiryAlert
import com.motorcycletracker.domain.schedule.DueTrigger
import com.motorcycletracker.domain.schedule.ScheduleStatus

interface NotificationPoster {
    fun postReport(report: ReminderEvaluationReport): Int
}

/**
 * Manages NotificationChannels and posts distance/time maintenance and odometer notifications.
 */
class AndroidNotificationPoster(
    private val context: Context,
    statusPreferencesName: String = DEFAULT_STATUS_PREFERENCES_NAME,
    private val notificationPermissionCheck: (Context) -> Boolean =
        AndroidNotificationPoster::canPostNotifications
) : NotificationPoster {
    private val maintenanceStatusPrefs = context.applicationContext
        .getSharedPreferences(statusPreferencesName, Context.MODE_PRIVATE)

    override fun postReport(report: ReminderEvaluationReport): Int {
        if (!notificationPermissionCheck(context)) return 0

        val registrationAlertsToPost = filterExpiryAlerts(
            prefix = "expiry_stnk",
            alerts = report.registrationAlerts.map { it.motorcycleId.toString() to it.daysUntilExpiry },
            allowedIds = report.registrationAlerts.map { it.motorcycleId }
        ).let { allowed ->
            report.registrationAlerts.filter { it.motorcycleId in allowed }
        }
        val plateAlertsToPost = filterExpiryAlerts(
            prefix = "expiry_plate",
            alerts = report.plateAlerts.map { it.motorcycleId.toString() to it.daysUntilExpiry },
            allowedIds = report.plateAlerts.map { it.motorcycleId }
        ).let { allowed ->
            report.plateAlerts.filter { it.motorcycleId in allowed }
        }
        val licenseAlertsToPost = filterLicenseExpiryAlerts(report.licenseAlerts)

        ensureChannels()
        val activeMaintenanceStatuses = report.maintenanceAlerts.associate {
            it.ruleId to it.status.name
        }
        val editor = maintenanceStatusPrefs.edit()
        maintenanceStatusPrefs.all.keys
            .filter { it.startsWith(MAINTENANCE_STATUS_PREFIX) }
            .forEach { key ->
                val ruleId = key.removePrefix(MAINTENANCE_STATUS_PREFIX).toLongOrNull()
                if (ruleId == null || activeMaintenanceStatuses[ruleId] == null) {
                    editor.remove(key)
                }
            }
        val maintenanceAlertsToPost = report.maintenanceAlerts.filter { alert ->
            val key = "$MAINTENANCE_STATUS_PREFIX${alert.ruleId}"
            val changed = maintenanceStatusPrefs.getString(key, null) != alert.status.name
            if (changed) {
                editor.putString(key, alert.status.name)
            }
            changed
        }
        editor.apply()

        val manager = NotificationManagerCompat.from(context)
        var postedCount = 0

        if (maintenanceAlertsToPost.isNotEmpty()) {
            val content = formatMaintenanceSummary(maintenanceAlertsToPost)
            val title = context.getString(
                R.string.notif_maintenance_summary_title,
                maintenanceAlertsToPost.size
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_MAINTENANCE_DUE)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(content)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(launchAppIntent())
                .build()
            manager.notify(NOTIFICATION_ID_MAINTENANCE, notification)
            postedCount++
        }

        if (report.odometerAlerts.isNotEmpty()) {
            val content = formatOdometerSummary(report.odometerAlerts)
            val title = context.getString(R.string.notif_odometer_summary_title)
            val notification = NotificationCompat.Builder(context, CHANNEL_ODOMETER_REMINDER)
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setContentTitle(title)
                .setContentText(content)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setAutoCancel(true)
                .setContentIntent(launchAppIntent())
                .build()
            manager.notify(NOTIFICATION_ID_ODOMETER, notification)
            postedCount++
        }

        if (registrationAlertsToPost.isNotEmpty()) {
            val content = formatExpirySummary(
                alerts = registrationAlertsToPost,
                lineResource = R.string.notif_stnk_expiry_line,
                expiredLineResource = R.string.notif_stnk_expired_line
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_REGISTRATION_EXPIRY)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(context.getString(R.string.notif_stnk_expiry_title))
                .setContentText(content)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(launchAppIntent())
                .build()
            manager.notify(NOTIFICATION_ID_REGISTRATION, notification)
            postedCount++
        }

        if (plateAlertsToPost.isNotEmpty()) {
            val content = formatExpirySummary(
                alerts = plateAlertsToPost,
                lineResource = R.string.notif_plate_expiry_line,
                expiredLineResource = R.string.notif_plate_expired_line
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_REGISTRATION_EXPIRY)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(context.getString(R.string.notif_plate_expiry_title))
                .setContentText(content)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(launchAppIntent())
                .build()
            manager.notify(NOTIFICATION_ID_PLATE, notification)
            postedCount++
        }

        if (licenseAlertsToPost.isNotEmpty()) {
            val content = formatLicenseExpirySummary(licenseAlertsToPost)
            val notification = NotificationCompat.Builder(context, CHANNEL_REGISTRATION_EXPIRY)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(context.getString(R.string.notif_license_expiry_title))
                .setContentText(content)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(launchAppIntent())
                .build()
            manager.notify(NOTIFICATION_ID_LICENSE, notification)
            postedCount++
        }

        return postedCount
    }

    private fun filterExpiryAlerts(
        prefix: String,
        alerts: List<Pair<String, Long>>,
        allowedIds: List<Long>
    ): Set<Long> {
        val editor = maintenanceStatusPrefs.edit()
        val allowed = mutableSetOf<Long>()
        alerts.forEach { (id, daysUntilExpiry) ->
            val numericId = id.toLongOrNull() ?: return@forEach
            if (numericId in allowedIds &&
                MaintenanceNotificationEvaluator.isExpiryReminderDue(daysUntilExpiry)
            ) {
                val key = "${prefix}_$numericId"
                val point = daysUntilExpiry.toString()
                if (maintenanceStatusPrefs.getString(key, null) != point) {
                    editor.putString(key, point)
                    allowed += numericId
                }
            }
        }
        editor.apply()
        return allowed
    }

    private fun filterLicenseExpiryAlerts(
        alerts: List<LicenseExpiryAlert>
    ): List<LicenseExpiryAlert> {
        val editor = maintenanceStatusPrefs.edit()
        val allowed = mutableListOf<LicenseExpiryAlert>()
        alerts.forEach { alert ->
            if (MaintenanceNotificationEvaluator.isExpiryReminderDue(alert.daysUntilExpiry)) {
                val key = "expiry_license_${alert.licenseId}"
                val point = alert.daysUntilExpiry.toString()
                if (maintenanceStatusPrefs.getString(key, null) != point) {
                    editor.putString(key, point)
                    allowed += alert
                }
            }
        }
        editor.apply()
        return allowed
    }

    private fun ensureChannels() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val maintenanceChannel = NotificationChannel(
            CHANNEL_MAINTENANCE_DUE,
            context.getString(R.string.notif_channel_maintenance_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_maintenance_desc)
        }
        val odometerChannel = NotificationChannel(
            CHANNEL_ODOMETER_REMINDER,
            context.getString(R.string.notif_channel_odometer_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_odometer_desc)
        }
        val registrationChannel = NotificationChannel(
            CHANNEL_REGISTRATION_EXPIRY,
            context.getString(R.string.notif_channel_registration_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_registration_desc)
        }
        manager.createNotificationChannel(maintenanceChannel)
        manager.createNotificationChannel(odometerChannel)
        manager.createNotificationChannel(registrationChannel)
    }

    private fun launchAppIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun formatMaintenanceSummary(alerts: List<MaintenanceDueAlert>): String =
        alerts.take(4).joinToString(separator = "\n") { alert ->
            val statusResource = when (alert.oilStatus) {
                com.motorcycletracker.domain.oil.OilChangeStatus.NEED_CHANGE ->
                    R.string.oil_status_need_change
                com.motorcycletracker.domain.oil.OilChangeStatus.NEED_ATTENTION ->
                    R.string.oil_status_need_attention
                com.motorcycletracker.domain.oil.OilChangeStatus.OVERDUE ->
                    R.string.oil_status_overdue
                else -> when (alert.status) {
                    ScheduleStatus.OVERDUE -> R.string.status_overdue
                    ScheduleStatus.NEED_ATTENTION -> R.string.oil_status_need_attention
                    ScheduleStatus.DUE_SOON -> R.string.status_due_soon
                    else -> R.string.status_due_soon
                }
            }
            val statusLabel = context.getString(statusResource)
            val triggerLabel = when (alert.dueTrigger) {
                DueTrigger.DISTANCE -> context.getString(R.string.due_trigger_distance)
                DueTrigger.TIME -> context.getString(R.string.due_trigger_time)
                DueTrigger.BOTH -> context.getString(R.string.due_trigger_both)
                DueTrigger.NONE -> ""
            }
            "${alert.motorcycleName}: ${alert.componentName} ($statusLabel • $triggerLabel)"
        }

    private fun formatOdometerSummary(alerts: List<OdometerStaleAlert>): String =
        alerts.take(3).joinToString(separator = "\n") { alert ->
            context.getString(
                R.string.notif_odometer_line,
                alert.motorcycleName,
                alert.daysSinceLastEntry.toInt()
            )
        }

    private fun formatExpirySummary(
        alerts: List<RegistrationExpiryAlert>,
        lineResource: Int,
        expiredLineResource: Int
    ): String =
        alerts.take(3).joinToString(separator = "\n") { alert ->
            if (alert.daysUntilExpiry < 0) {
                context.getString(
                    expiredLineResource,
                    alert.motorcycleName,
                    alert.expiryDate,
                    (-alert.daysUntilExpiry).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                )
            } else {
                context.getString(
                    lineResource,
                    alert.motorcycleName,
                    alert.expiryDate,
                    alert.daysUntilExpiry.toInt()
                )
            }
        }

    private fun formatLicenseExpirySummary(alerts: List<LicenseExpiryAlert>): String =
        alerts.take(3).joinToString(separator = "\n") { alert ->
            if (alert.daysUntilExpiry < 0) {
                context.getString(
                    R.string.notif_license_expired_line,
                    alert.holderName,
                    alert.licenseType,
                    alert.expiryDate,
                    (-alert.daysUntilExpiry).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                )
            } else {
                context.getString(
                    R.string.notif_license_expiry_line,
                    alert.holderName,
                    alert.licenseType,
                    alert.expiryDate,
                    alert.daysUntilExpiry.toInt()
                )
            }
        }

    companion object {
        private const val MAINTENANCE_STATUS_PREFIX = "rule_status_"
        const val DEFAULT_STATUS_PREFERENCES_NAME = "maintenance_status_notifications"
        const val CHANNEL_MAINTENANCE_DUE = "maintenance_due"
        const val CHANNEL_ODOMETER_REMINDER = "odometer_reminder"
        const val CHANNEL_REGISTRATION_EXPIRY = "registration_expiry"
        private const val NOTIFICATION_ID_MAINTENANCE = 1001
        private const val NOTIFICATION_ID_ODOMETER = 1002
        private const val NOTIFICATION_ID_REGISTRATION = 1003
        private const val NOTIFICATION_ID_PLATE = 1004
        private const val NOTIFICATION_ID_LICENSE = 1005

        fun canPostNotifications(context: Context): Boolean {
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                return false
            }
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }
    }
}
