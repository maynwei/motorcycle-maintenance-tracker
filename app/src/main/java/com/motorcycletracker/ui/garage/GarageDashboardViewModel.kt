package com.motorcycletracker.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewModelScope
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.repository.GarageRepository
import com.motorcycletracker.data.repository.MaintenanceRepository
import com.motorcycletracker.data.repository.TireRepository
import com.motorcycletracker.domain.schedule.ScheduleCalculator
import com.motorcycletracker.domain.schedule.ScheduleStatus
import com.motorcycletracker.domain.oil.OilChangeEvaluation
import com.motorcycletracker.domain.oil.OilChangeEvaluator
import com.motorcycletracker.domain.tire.TireScheduleEvaluator
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.data.seed.MotorcycleModelIds
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

data class MotorcycleDashboardItem(
    val motorcycle: MotorcycleEntity,
    val overdueCount: Int,
    val dueSoonCount: Int,
    val unknownBaselineCount: Int,
    val okCount: Int,
    val totalRules: Int,
    val totalExpensesIdr: Long,
    val oilChange: OilChangeEvaluation,
    val secondaryComponent: DashboardSecondaryComponent?,
    val overallStatus: ScheduleStatus?
)

data class DashboardSecondaryComponent(
    val componentKey: String,
    val componentName: String,
    val status: ScheduleStatus
)

data class GarageDashboardUiState(
    val isLoading: Boolean = true,
    val items: List<MotorcycleDashboardItem> = emptyList()
)

class GarageDashboardViewModel(
    private val garageRepository: GarageRepository,
    maintenanceRepository: MaintenanceRepository,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    oilProductsFlow: Flow<List<OilProductEntity>> = flowOf(emptyList()),
    motorcycleModelsFlow: Flow<List<MotorcycleModelEntity>> = flowOf(emptyList()),
    motorcyclePreferencesFlow: Flow<List<MotorcyclePreferencesEntity>> = flowOf(emptyList()),
    tireRepository: TireRepository? = null
) : ViewModel() {

    private val dashboardData = combine(
        garageRepository.observeMotorcycles(),
        maintenanceRepository.observeAllActiveRules(),
        maintenanceRepository.observeAllExpenses(),
        oilProductsFlow,
        motorcycleModelsFlow,
    ) { bikes, activeRules, allExpenses, oilProducts, models ->
        DashboardData(bikes, activeRules, allExpenses, oilProducts, models)
    }.combine(motorcyclePreferencesFlow) { data, preferences ->
        data.copy(motorcyclePreferences = preferences)
    }

    val uiState: StateFlow<GarageDashboardUiState> = combine(
        dashboardData,
        tireRepository?.observeAllTires() ?: flowOf(emptyList())
    ) { data, allTires ->
        val bikes = data.bikes
        val activeRules = data.activeRules
        val allExpenses = data.expenses
        val oilProducts = data.oilProducts
        val models = data.models
        val preferencesByMotorcycle = data.motorcyclePreferences.associateBy {
            it.motorcycleId
        }
        val now = clockMillis()
        val modelsById = models.associateBy { it.id }
        val rulesByBike = activeRules.groupBy { it.motorcycleId }
        val tiresByBike = allTires.groupBy { it.motorcycleId }
        val expensesByBike = allExpenses.groupBy { it.motorcycleId }
        val items = bikes.map { bike ->
            val bikeRules = rulesByBike[bike.id].orEmpty()
            val statuses = bikeRules.map { rule ->
                if (
                    rule.componentName.equals(TIRES_COMPONENT_NAME, ignoreCase = true) &&
                    rule.activityType == ActivityType.REPLACEMENT
                ) {
                    TireScheduleEvaluator.evaluate(
                        tires = tiresByBike[bike.id].orEmpty(),
                        currentOdometerKm = bike.currentOdometerKm,
                        today = Instant.ofEpochMilli(now)
                            .atZone(ZoneId.of("Asia/Jakarta"))
                            .toLocalDate(),
                        intervalKm = rule.intervalKm,
                        intervalDays = rule.intervalDays
                    ).status
                } else {
                    ScheduleCalculator.evaluate(
                        rule = rule,
                        currentOdometerKm = bike.currentOdometerKm,
                        currentEpochMillis = now
                    ).status
                }
            }
            val totalSpent = expensesByBike[bike.id].orEmpty().sumOf { it.amountIdr }
            val oilRule = bikeRules.firstOrNull {
                it.componentName.equals("Engine Oil", ignoreCase = true) &&
                    it.activityType == ActivityType.REPLACEMENT
            }
            val secondaryComponent = evaluateDashboardSecondaryComponent(
                modelId = bike.modelId,
                rules = bikeRules,
                currentOdometerKm = bike.currentOdometerKm,
                nowEpochMillis = now
            )
            val motorcyclePreferences = preferencesByMotorcycle[bike.id]
            val selectedOilId = motorcyclePreferences?.preferredOilProductId
            val selectedOil = oilProducts.firstOrNull { it.id == selectedOilId }
            MotorcycleDashboardItem(
                motorcycle = bike,
                overdueCount = statuses.count { it == ScheduleStatus.OVERDUE },
                dueSoonCount = statuses.count { it == ScheduleStatus.DUE_SOON },
                unknownBaselineCount = statuses.count { it == ScheduleStatus.UNKNOWN_BASELINE },
                okCount = statuses.count { it == ScheduleStatus.OK },
                totalRules = bikeRules.size,
                totalExpensesIdr = totalSpent,
                oilChange = OilChangeEvaluator.evaluate(
                    currentOdometerKm = bike.currentOdometerKm,
                    lastChangeOdometerKm = oilRule?.baselineOdometerKm,
                    personalTargetKm = motorcyclePreferences?.personalOilTargetKm,
                    manufacturerIntervalKm = bike.modelId
                        ?.let(modelsById::get)
                        ?.manufacturerEngineOilIntervalKm
                        ?: oilRule?.takeIf { it.source == ScheduleSource.MANUFACTURER }?.intervalKm,
                    manufacturerIntervalDays = bike.modelId
                        ?.let(modelsById::get)
                        ?.manufacturerEngineOilIntervalDays
                        ?: oilRule?.takeIf { it.source == ScheduleSource.MANUFACTURER }?.intervalDays,
                    productMaximumKm = selectedOil?.oilMaxKm,
                    baseOil = selectedOil?.baseOil,
                    baselineDateEpochMillis = oilRule?.baselineDateEpochMillis,
                    nowEpochMillis = now
                ),
                secondaryComponent = secondaryComponent,
                overallStatus = evaluateNonCatalogOverallStatus(bike.modelId, statuses)
            )

        }

        GarageDashboardUiState(isLoading = false, items = items)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GarageDashboardUiState()
    )

    fun updatePlateExpiry(motorcycleId: Long, isoDate: String?) {
        viewModelScope.launch {
            garageRepository.updatePlateExpiry(motorcycleId, isoDate)
        }
    }

}

fun evaluateNonCatalogOverallStatus(
    modelId: String?,
    activeRuleStatuses: Iterable<ScheduleStatus>
): ScheduleStatus? {
    if (
        modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1 ||
        modelId == MotorcycleModelIds.HONDA_GENIO_110
    ) {
        return null
    }
    return ScheduleStatus.worstOf(activeRuleStatuses)
}

private data class DashboardData(
    val bikes: List<MotorcycleEntity>,
    val activeRules: List<MaintenanceRuleEntity>,
    val expenses: List<ExpenseEntity>,
    val oilProducts: List<OilProductEntity>,
    val models: List<MotorcycleModelEntity>,
    val motorcyclePreferences: List<MotorcyclePreferencesEntity> = emptyList()
)

fun evaluateDashboardSecondaryComponent(
    modelId: String?,
    rules: List<MaintenanceRuleEntity>,
    currentOdometerKm: Int,
    nowEpochMillis: Long
): DashboardSecondaryComponent? {
    val template = modelId?.let(MotorcycleModelCatalog::garageSecondaryComponentTemplate)
    if (modelId != null && template == null) return null
    val rule = if (template != null) {
        rules.firstOrNull {
            it.isActive &&
                it.componentName.equals(template.componentName, ignoreCase = true) &&
                it.activityType == template.activityType
        }
    } else {
        rules.firstOrNull {
            it.isActive &&
                it.componentName.equals("Oil Filter", ignoreCase = true) &&
                it.activityType == ActivityType.REPLACEMENT
        }
    } ?: return null
    val status = ScheduleCalculator.evaluate(
        rule = rule,
        currentOdometerKm = currentOdometerKm,
        currentEpochMillis = nowEpochMillis
    ).status
    return DashboardSecondaryComponent(
        componentKey = template?.componentKey ?: "oil_filter",
        componentName = template?.componentName ?: rule.componentName,
        status = status
    )
}
