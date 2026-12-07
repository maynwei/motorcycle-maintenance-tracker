package com.motorcycletracker.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.repository.GarageRepository
import com.motorcycletracker.data.repository.MaintenanceRepository
import com.motorcycletracker.domain.schedule.ScheduleCalculator
import com.motorcycletracker.domain.schedule.ScheduleStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class MotorcycleDashboardItem(
    val motorcycle: MotorcycleEntity,
    val overdueCount: Int,
    val dueSoonCount: Int,
    val unknownBaselineCount: Int,
    val okCount: Int,
    val totalRules: Int,
    val totalExpensesIdr: Long
)

data class GarageDashboardUiState(
    val isLoading: Boolean = true,
    val items: List<MotorcycleDashboardItem> = emptyList()
)

class GarageDashboardViewModel(
    garageRepository: GarageRepository,
    maintenanceRepository: MaintenanceRepository,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    val uiState: StateFlow<GarageDashboardUiState> = combine(
        garageRepository.observeMotorcycles(),
        maintenanceRepository.observeAllActiveRules(),
        maintenanceRepository.observeAllExpenses()
    ) { bikes, activeRules, allExpenses ->
        val now = clockMillis()
        val rulesByBike = activeRules.groupBy { it.motorcycleId }
        val expensesByBike = allExpenses.groupBy { it.motorcycleId }
        val items = bikes.map { bike ->
            val bikeRules = rulesByBike[bike.id].orEmpty()
            val statuses = bikeRules.map { rule ->
                ScheduleCalculator.evaluate(
                    rule = rule,
                    currentOdometerKm = bike.currentOdometerKm,
                    currentEpochMillis = now
                ).status
            }
            val totalSpent = expensesByBike[bike.id].orEmpty().sumOf { it.amountIdr }
            MotorcycleDashboardItem(
                motorcycle = bike,
                overdueCount = statuses.count { it == ScheduleStatus.OVERDUE },
                dueSoonCount = statuses.count { it == ScheduleStatus.DUE_SOON },
                unknownBaselineCount = statuses.count { it == ScheduleStatus.UNKNOWN_BASELINE },
                okCount = statuses.count { it == ScheduleStatus.OK },
                totalRules = bikeRules.size,
                totalExpensesIdr = totalSpent
            )
        }
        GarageDashboardUiState(isLoading = false, items = items)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GarageDashboardUiState()
    )
}
