package com.motorcycletracker.data.preferences

import android.content.Context
import com.motorcycletracker.domain.schedule.ScheduleCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ReminderSettings(
    val maintenanceRemindersEnabled: Boolean = true,
    val odometerRemindersEnabled: Boolean = true,
    val odometerReminderIntervalDays: Int = DEFAULT_ODOMETER_INTERVAL_DAYS,
    val dueSoonKmThreshold: Int = ScheduleCalculator.DEFAULT_DUE_SOON_KM,
    val dueSoonDaysThreshold: Int = ScheduleCalculator.DEFAULT_DUE_SOON_DAYS
) {
    companion object {
        const val DEFAULT_ODOMETER_INTERVAL_DAYS = 14
    }
}

interface ReminderSettingsSource {
    val settingsFlow: StateFlow<ReminderSettings>
    fun currentSettings(): ReminderSettings
    fun setMaintenanceRemindersEnabled(enabled: Boolean)
    fun setOdometerRemindersEnabled(enabled: Boolean)
    fun setOdometerReminderIntervalDays(days: Int)
}

interface GenioSeedMarker {
    fun isGenioSeeded(): Boolean
    fun markGenioSeeded()
    fun resetGenioSeeded()
}

/**
 * Persists local reminder preferences in SharedPreferences while exposing a reactive StateFlow.
 */
class ReminderPreferences(context: Context) : ReminderSettingsSource, GenioSeedMarker {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settingsFlow = MutableStateFlow(readFromPrefs())
    override val settingsFlow: StateFlow<ReminderSettings> = _settingsFlow.asStateFlow()

    override fun currentSettings(): ReminderSettings = _settingsFlow.value

    override fun setMaintenanceRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MAINTENANCE_ENABLED, enabled).apply()
        _settingsFlow.value = readFromPrefs()
    }

    override fun setOdometerRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ODOMETER_ENABLED, enabled).apply()
        _settingsFlow.value = readFromPrefs()
    }

    override fun setOdometerReminderIntervalDays(days: Int) {
        val normalized = days.coerceAtLeast(1)
        prefs.edit().putInt(KEY_ODOMETER_INTERVAL_DAYS, normalized).apply()
        _settingsFlow.value = readFromPrefs()
    }

    override fun isGenioSeeded(): Boolean = prefs.getBoolean(KEY_GENIO_SEEDED, false)

    override fun markGenioSeeded() {
        prefs.edit().putBoolean(KEY_GENIO_SEEDED, true).apply()
    }

    override fun resetGenioSeeded() {
        prefs.edit().remove(KEY_GENIO_SEEDED).apply()
    }

    private fun readFromPrefs(): ReminderSettings = ReminderSettings(
        maintenanceRemindersEnabled = prefs.getBoolean(KEY_MAINTENANCE_ENABLED, true),
        odometerRemindersEnabled = prefs.getBoolean(KEY_ODOMETER_ENABLED, true),
        odometerReminderIntervalDays = prefs.getInt(
            KEY_ODOMETER_INTERVAL_DAYS,
            ReminderSettings.DEFAULT_ODOMETER_INTERVAL_DAYS
        )
    )

    private companion object {
        const val PREFS_NAME = "reminder_preferences"
        const val KEY_MAINTENANCE_ENABLED = "maintenance_enabled"
        const val KEY_ODOMETER_ENABLED = "odometer_enabled"
        const val KEY_ODOMETER_INTERVAL_DAYS = "odometer_interval_days"
        const val KEY_GENIO_SEEDED = "genio_seeded_v2"
    }
}
