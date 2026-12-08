package com.motorcycletracker.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.motorcycletracker.data.preferences.ReminderSettings
import com.motorcycletracker.data.preferences.ReminderSettingsSource
import com.motorcycletracker.notifications.ReminderCheckResult
import com.motorcycletracker.notifications.ReminderCheckRunner
import com.motorcycletracker.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReminderSettingsUiState(
    val settings: ReminderSettings = ReminderSettings(),
    val isCheckingNow: Boolean = false,
    val lastCheckResult: ReminderCheckResult? = null
)

class ReminderSettingsViewModel(
    private val settingsSource: ReminderSettingsSource,
    private val checkRunner: ReminderCheckRunner,
    private val syncSchedule: (ReminderSettings) -> Unit
) : ViewModel() {

    constructor(
        settingsSource: ReminderSettingsSource,
        checkRunner: ReminderCheckRunner,
        scheduler: ReminderScheduler
    ) : this(
        settingsSource = settingsSource,
        checkRunner = checkRunner,
        syncSchedule = { scheduler.syncPeriodicSchedule(it) }
    )

    private val isChecking = MutableStateFlow(false)
    private val lastResult = MutableStateFlow<ReminderCheckResult?>(null)

    val uiState: StateFlow<ReminderSettingsUiState> = combine(
        settingsSource.settingsFlow,
        isChecking,
        lastResult
    ) { settings, checking, result ->
        ReminderSettingsUiState(
            settings = settings,
            isCheckingNow = checking,
            lastCheckResult = result
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReminderSettingsUiState(settings = settingsSource.currentSettings())
    )

    fun onMaintenanceRemindersToggle(enabled: Boolean) {
        settingsSource.setMaintenanceRemindersEnabled(enabled)
        syncSchedule(settingsSource.currentSettings())
    }

    fun onOdometerRemindersToggle(enabled: Boolean) {
        settingsSource.setOdometerRemindersEnabled(enabled)
        syncSchedule(settingsSource.currentSettings())
    }

    fun onOdometerIntervalSelected(days: Int) {
        settingsSource.setOdometerReminderIntervalDays(days)
        syncSchedule(settingsSource.currentSettings())
    }

    fun checkRemindersNow() {
        if (isChecking.value) return
        isChecking.value = true
        viewModelScope.launch {
            val result = checkRunner.runCheck()
            lastResult.value = result
            isChecking.value = false
        }
    }
}
