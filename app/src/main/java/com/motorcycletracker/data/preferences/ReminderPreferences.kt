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
    val dueSoonDaysThreshold: Int = ScheduleCalculator.DEFAULT_DUE_SOON_DAYS,
    val maintenanceRemindersPreference: Boolean? = null,
    val odometerRemindersPreference: Boolean? = null,
    val odometerReminderIntervalPreference: Int? = null,
    val dueSoonKmPreference: Int? = null,
    val dueSoonDaysPreference: Int? = null,
    val languagePreferenceTag: String? = null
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
    fun setMaintenanceRemindersPreference(enabled: Boolean?)
    fun setOdometerRemindersPreference(enabled: Boolean?)
    fun setOdometerReminderIntervalPreference(days: Int?)
    fun setDueSoonKmThreshold(km: Int?)
    fun setDueSoonDaysThreshold(days: Int?)
    fun setLanguage(languageTag: String?)
}

/**
 * Persists local reminder preferences in SharedPreferences while exposing a reactive StateFlow.
 */
class ReminderPreferences(
    context: Context,
    preferencesName: String = DEFAULT_PREFERENCES_NAME
) : ReminderSettingsSource {
    private val prefs = context.applicationContext.getSharedPreferences(
        preferencesName,
        Context.MODE_PRIVATE
    )
    private val _settingsFlow = MutableStateFlow(readFromPrefs())
    override val settingsFlow: StateFlow<ReminderSettings> = _settingsFlow.asStateFlow()

    override fun currentSettings(): ReminderSettings = _settingsFlow.value

    override fun setMaintenanceRemindersEnabled(enabled: Boolean) {
        setMaintenanceRemindersPreference(enabled)
    }

    override fun setMaintenanceRemindersPreference(enabled: Boolean?) {
        prefs.edit().apply {
            if (enabled == null) remove(KEY_MAINTENANCE_ENABLED)
            else putBoolean(KEY_MAINTENANCE_ENABLED, enabled)
        }.apply()
        _settingsFlow.value = readFromPrefs()
    }

    override fun setOdometerRemindersEnabled(enabled: Boolean) {
        setOdometerRemindersPreference(enabled)
    }

    override fun setOdometerRemindersPreference(enabled: Boolean?) {
        prefs.edit().apply {
            if (enabled == null) remove(KEY_ODOMETER_ENABLED)
            else putBoolean(KEY_ODOMETER_ENABLED, enabled)
        }.apply()
        _settingsFlow.value = readFromPrefs()
    }

    override fun setOdometerReminderIntervalDays(days: Int) {
        setOdometerReminderIntervalPreference(days)
    }

    override fun setOdometerReminderIntervalPreference(days: Int?) {
        require(days == null || days >= 1) { "Reminder interval must be positive" }
        prefs.edit().apply {
            if (days == null) remove(KEY_ODOMETER_INTERVAL_DAYS)
            else putInt(KEY_ODOMETER_INTERVAL_DAYS, days)
        }.apply()
        _settingsFlow.value = readFromPrefs()
    }

    override fun setDueSoonKmThreshold(km: Int?) {
        require(km == null || km >= 0) { "Due-soon distance must not be negative" }
        prefs.edit().apply {
            if (km == null) remove(KEY_DUE_SOON_KM) else putInt(KEY_DUE_SOON_KM, km)
        }.apply()
        _settingsFlow.value = readFromPrefs()
    }

    override fun setDueSoonDaysThreshold(days: Int?) {
        require(days == null || days >= 0) { "Due-soon days must not be negative" }
        prefs.edit().apply {
            if (days == null) remove(KEY_DUE_SOON_DAYS) else putInt(KEY_DUE_SOON_DAYS, days)
        }.apply()
        _settingsFlow.value = readFromPrefs()
    }

    override fun setLanguage(languageTag: String?) {
        require(languageTag == null || languageTag in setOf("en", "id")) {
            "Unsupported language preference"
        }
        prefs.edit().apply {
            if (languageTag == null) remove(KEY_LANGUAGE)
            else putString(KEY_LANGUAGE, languageTag)
        }.apply()
        _settingsFlow.value = readFromPrefs()
    }

    private fun readFromPrefs(): ReminderSettings {
        val maintenanceEnabled = prefs.getNullableBoolean(KEY_MAINTENANCE_ENABLED)
        val odometerEnabled = prefs.getNullableBoolean(KEY_ODOMETER_ENABLED)
        val odometerInterval = prefs.getNullableInt(KEY_ODOMETER_INTERVAL_DAYS)
        val dueSoonKm = prefs.getNullableInt(KEY_DUE_SOON_KM)
        val dueSoonDays = prefs.getNullableInt(KEY_DUE_SOON_DAYS)
        val language = prefs.getString(KEY_LANGUAGE, null)
        return ReminderSettings(
            maintenanceRemindersEnabled = maintenanceEnabled ?: true,
            odometerRemindersEnabled = odometerEnabled ?: true,
            odometerReminderIntervalDays = odometerInterval
                ?: ReminderSettings.DEFAULT_ODOMETER_INTERVAL_DAYS,
            dueSoonKmThreshold = dueSoonKm ?: ScheduleCalculator.DEFAULT_DUE_SOON_KM,
            dueSoonDaysThreshold = dueSoonDays ?: ScheduleCalculator.DEFAULT_DUE_SOON_DAYS,
            maintenanceRemindersPreference = maintenanceEnabled,
            odometerRemindersPreference = odometerEnabled,
            odometerReminderIntervalPreference = odometerInterval,
            dueSoonKmPreference = dueSoonKm,
            dueSoonDaysPreference = dueSoonDays,
            languagePreferenceTag = language
        )
    }

    private fun android.content.SharedPreferences.getNullableBoolean(key: String): Boolean? =
        if (contains(key)) getBoolean(key, false) else null

    private fun android.content.SharedPreferences.getNullableInt(key: String): Int? =
        if (contains(key)) getInt(key, 0) else null

    companion object {
        const val DEFAULT_PREFERENCES_NAME = "reminder_preferences"
        const val KEY_MAINTENANCE_ENABLED = "maintenance_enabled"
        const val KEY_ODOMETER_ENABLED = "odometer_enabled"
        const val KEY_ODOMETER_INTERVAL_DAYS = "odometer_interval_days"
        const val KEY_DUE_SOON_KM = "due_soon_km"
        const val KEY_DUE_SOON_DAYS = "due_soon_days"
        const val KEY_LANGUAGE = "language"
    }
}
