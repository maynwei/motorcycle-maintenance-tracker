package com.motorcycletracker.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.ENGINE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.repository.AddRuleOutcome
import com.motorcycletracker.data.repository.EvaluatedScheduleItem
import com.motorcycletracker.data.repository.GarageRepository
import com.motorcycletracker.data.repository.MaintenanceRepository
import com.motorcycletracker.data.repository.OdometerRejectionReason
import com.motorcycletracker.data.repository.OdometerUpdateOutcome
import com.motorcycletracker.data.repository.RecordExpenseOutcome
import com.motorcycletracker.data.repository.RecordMaintenanceOutcome
import com.motorcycletracker.domain.schedule.RuleValidationError
import com.motorcycletracker.domain.schedule.ScheduleCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DetailTab {
    SCHEDULES,
    COMPONENTS,
    VEHICLE_DETAILS,
    HISTORY,
    EXPENSES,
    ODOMETER
}

enum class OdometerDialogMode {
    NONE,
    NORMAL_UPDATE,
    CORRECTION
}

enum class OdometerDialogError {
    INVALID_NUMBER,
    DECREASE_BLOCKED,
    REASON_REQUIRED
}

data class OdometerDialogState(
    val mode: OdometerDialogMode = OdometerDialogMode.NONE,
    val kmInput: String = "",
    val reasonInput: String = "",
    val error: OdometerDialogError? = null
)

data class MaintenanceDialogState(
    val isOpen: Boolean = false,
    val activityType: ActivityType = ActivityType.REPLACEMENT,
    val linkedRuleId: Long? = null,
    val componentNameInput: String = "",
    val odometerKmInput: String = "",
    val inspectionOutcome: InspectionOutcome = InspectionOutcome.GOOD,
    val expenseIdrInput: String = "",
    val notesInput: String = "",
    val oilProductId: String? = null,
    val componentError: Boolean = false,
    val odometerError: Boolean = false,
    val expenseError: Boolean = false
)

enum class ExpenseCategoryOption(val storageKey: String) {
    PARTS("Parts"),
    SERVICE_FEE("Service Fee"),
    CONSUMABLES("Consumables"),
    OTHER("Other")
}

data class ExpenseDialogState(
    val isOpen: Boolean = false,
    val titleInput: String = "",
    val amountIdrInput: String = "",
    val category: ExpenseCategoryOption = ExpenseCategoryOption.PARTS,
    val notesInput: String = "",
    val titleError: Boolean = false,
    val amountError: Boolean = false
)

data class RuleDialogState(
    val isOpen: Boolean = false,
    val componentNameInput: String = "",
    val activityType: ActivityType = ActivityType.REPLACEMENT,
    val intervalType: IntervalType = IntervalType.HYBRID,
    val intervalKmInput: String = "",
    val intervalDaysInput: String = "",
    val source: ScheduleSource = ScheduleSource.CUSTOM,
    val sourceReferenceInput: String = "",
    val errors: Set<RuleValidationError> = emptySet()
)

data class MaintenanceRecordWithExpense(
    val record: MaintenanceRecordEntity,
    val linkedExpenseIdr: Long?,
    val oilProduct: OilProductEntity? = null
)

data class MotorcycleDetailUiState(
    val isLoading: Boolean = true,
    val motorcycle: MotorcycleEntity? = null,
    val selectedTab: DetailTab = DetailTab.SCHEDULES,
    val schedules: List<EvaluatedScheduleItem> = emptyList(),
    val motorcycleModel: MotorcycleModelEntity? = null,
    val records: List<MaintenanceRecordWithExpense> = emptyList(),
    val oilProducts: List<OilProductEntity> = emptyList(),
    val oilCompatibility: List<MotorcycleModelOilCompatibilityEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val totalExpensesIdr: Long = 0L,
    val odometerHistory: List<OdometerEntryEntity> = emptyList(),
    val odometerDialog: OdometerDialogState = OdometerDialogState(),
    val maintenanceDialog: MaintenanceDialogState = MaintenanceDialogState(),
    val expenseDialog: ExpenseDialogState = ExpenseDialogState(),
    val ruleDialog: RuleDialogState = RuleDialogState(),
    val showDeleteConfirmation: Boolean = false
)

private data class DetailDataSnapshot(
    val bike: MotorcycleEntity?,
    val rules: List<MaintenanceRuleEntity>,
    val records: List<MaintenanceRecordEntity>,
    val expenses: List<ExpenseEntity>,
    val odometerHistory: List<OdometerEntryEntity>
)

private data class DetailDialogBundle(
    val selectedTab: DetailTab = DetailTab.SCHEDULES,
    val odometerDialog: OdometerDialogState = OdometerDialogState(),
    val maintenanceDialog: MaintenanceDialogState = MaintenanceDialogState(),
    val expenseDialog: ExpenseDialogState = ExpenseDialogState(),
    val ruleDialog: RuleDialogState = RuleDialogState(),
    val showDeleteConfirmation: Boolean = false
)

class MotorcycleDetailViewModel(
    private val motorcycleId: Long,
    private val garageRepository: GarageRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    initialTab: DetailTab = DetailTab.SCHEDULES,
    oilProductsFlow: Flow<List<OilProductEntity>> = flowOf(emptyList()),
    motorcycleModelsFlow: Flow<List<MotorcycleModelEntity>> = flowOf(emptyList()),
    oilCompatibilityFlow: Flow<List<MotorcycleModelOilCompatibilityEntity>> = flowOf(emptyList())
) : ViewModel() {

    private val dialogBundle = MutableStateFlow(DetailDialogBundle(selectedTab = initialTab))

    private val dataFlow = combine(
        garageRepository.observeMotorcycle(motorcycleId),
        maintenanceRepository.observeRules(motorcycleId),
        maintenanceRepository.observeRecords(motorcycleId),
        maintenanceRepository.observeExpenses(motorcycleId),
        garageRepository.observeOdometerHistory(motorcycleId)
    ) { bike, rules, records, expenses, history ->
        DetailDataSnapshot(
            bike = bike,
            rules = rules,
            records = records,
            expenses = expenses,
            odometerHistory = history
        )
    }

    val uiState: StateFlow<MotorcycleDetailUiState> = combine(
        dataFlow,
        oilProductsFlow,
        motorcycleModelsFlow,
        oilCompatibilityFlow,
        dialogBundle
    ) { snapshot, oilProducts, motorcycleModels, oilCompatibility, bundle ->
        val now = clockMillis()
        val bike = snapshot.bike
        val model = bike?.modelId?.let { modelId ->
            motorcycleModels.firstOrNull { it.id == modelId }
        }
        val evaluated = if (bike == null) {
            emptyList()
        } else {
            snapshot.rules.filter {
                it.isActive && !(
                    bike.modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1 &&
                        it.componentName.equals("Oil Filter Cleaning", ignoreCase = true)
                    )
            }.map { rule ->
                EvaluatedScheduleItem(
                    rule = rule,
                    evaluation = ScheduleCalculator.evaluate(
                        rule = rule,
                        currentOdometerKm = bike.currentOdometerKm,
                        currentEpochMillis = now
                    )
                )
            }
        }
        val expensesByRecordId = snapshot.expenses
            .filter { it.maintenanceRecordId != null }
            .groupBy { it.maintenanceRecordId!! }
            .mapValues { (_, list) -> list.sumOf { it.amountIdr } }

        val oilProductsById = oilProducts.associateBy { it.id }
        val recordsWithExpenses = snapshot.records.map { rec ->
            MaintenanceRecordWithExpense(
                record = rec,
                linkedExpenseIdr = expensesByRecordId[rec.id],
                oilProduct = rec.oilProductId?.let(oilProductsById::get)
            )
        }

        MotorcycleDetailUiState(
            isLoading = false,
            motorcycle = bike,
            selectedTab = bundle.selectedTab,
            schedules = evaluated,
            motorcycleModel = model,
            records = recordsWithExpenses,
            oilProducts = oilProducts,
            oilCompatibility = oilCompatibility,
            expenses = snapshot.expenses,
            totalExpensesIdr = snapshot.expenses.sumOf { it.amountIdr },
            odometerHistory = snapshot.odometerHistory,
            odometerDialog = bundle.odometerDialog,
            maintenanceDialog = bundle.maintenanceDialog,
            expenseDialog = bundle.expenseDialog,
            ruleDialog = bundle.ruleDialog,
            showDeleteConfirmation = bundle.showDeleteConfirmation
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MotorcycleDetailUiState()
    )

    fun selectTab(tab: DetailTab) {
        dialogBundle.update { it.copy(selectedTab = tab) }
    }

    fun updateRegistrationExpiry(isoDate: String) {
        viewModelScope.launch {
            garageRepository.updateRegistrationExpiry(motorcycleId, isoDate)
        }
    }

    fun updatePlateExpiry(isoDate: String) {
        viewModelScope.launch {
            garageRepository.updatePlateExpiry(motorcycleId, isoDate)
        }
    }

    // --- Odometer dialogs ---

    fun openNormalUpdateDialog() {
        val currentKm = uiState.value.motorcycle?.currentOdometerKm?.toString().orEmpty()
        dialogBundle.update {
            it.copy(
                odometerDialog = OdometerDialogState(
                    mode = OdometerDialogMode.NORMAL_UPDATE,
                    kmInput = currentKm
                )
            )
        }
    }

    fun openCorrectionDialog(prefillKm: String? = null) {
        val initial = prefillKm ?: uiState.value.motorcycle?.currentOdometerKm?.toString().orEmpty()
        dialogBundle.update {
            it.copy(
                odometerDialog = OdometerDialogState(
                    mode = OdometerDialogMode.CORRECTION,
                    kmInput = initial
                )
            )
        }
    }

    fun switchDecreaseToCorrection() {
        dialogBundle.update {
            it.copy(
                odometerDialog = it.odometerDialog.copy(
                    mode = OdometerDialogMode.CORRECTION,
                    error = null
                )
            )
        }
    }

    fun dismissOdometerDialog() {
        dialogBundle.update { it.copy(odometerDialog = OdometerDialogState()) }
    }

    fun onDialogKmChange(value: String) {
        dialogBundle.update {
            it.copy(odometerDialog = it.odometerDialog.copy(kmInput = value, error = null))
        }
    }

    fun onDialogReasonChange(value: String) {
        dialogBundle.update {
            it.copy(odometerDialog = it.odometerDialog.copy(reasonInput = value, error = null))
        }
    }

    fun submitOdometerDialog() {
        val currentDialog = dialogBundle.value.odometerDialog
        val parsedKm = currentDialog.kmInput.trim().toIntOrNull()?.takeIf { it >= 0 }
        if (parsedKm == null) {
            dialogBundle.update {
                it.copy(odometerDialog = currentDialog.copy(error = OdometerDialogError.INVALID_NUMBER))
            }
            return
        }

        viewModelScope.launch {
            val outcome = when (currentDialog.mode) {
                OdometerDialogMode.NORMAL_UPDATE -> garageRepository.recordOdometerReading(
                    motorcycleId = motorcycleId,
                    newKm = parsedKm,
                    recordedAtEpochMillis = clockMillis()
                )

                OdometerDialogMode.CORRECTION -> garageRepository.correctOdometerReading(
                    motorcycleId = motorcycleId,
                    correctedKm = parsedKm,
                    reason = currentDialog.reasonInput,
                    recordedAtEpochMillis = clockMillis()
                )

                OdometerDialogMode.NONE -> return@launch
            }

            when (outcome) {
                is OdometerUpdateOutcome.Updated -> dismissOdometerDialog()
                is OdometerUpdateOutcome.Rejected -> {
                    val mappedError = when (outcome.reason) {
                        OdometerRejectionReason.DECREASE_NOT_ALLOWED -> OdometerDialogError.DECREASE_BLOCKED
                        OdometerRejectionReason.MISSING_CORRECTION_REASON -> OdometerDialogError.REASON_REQUIRED
                        OdometerRejectionReason.NEGATIVE_READING -> OdometerDialogError.INVALID_NUMBER
                        OdometerRejectionReason.MOTORCYCLE_NOT_FOUND -> null
                    }
                    dialogBundle.update {
                        it.copy(odometerDialog = currentDialog.copy(error = mappedError))
                    }
                }
            }
        }
    }

    // --- Maintenance (Replacement vs Inspection) dialog ---

    fun openReplacementDialog(rule: MaintenanceRuleEntity? = null) {
        val currentKm = uiState.value.motorcycle?.currentOdometerKm?.toString().orEmpty()
        val isEngineOil = rule == null || rule.componentName
            .equals(ENGINE_OIL_COMPONENT_NAME, ignoreCase = true)
        dialogBundle.update {
            it.copy(
                maintenanceDialog = MaintenanceDialogState(
                    isOpen = true,
                    activityType = ActivityType.REPLACEMENT,
                    linkedRuleId = rule?.id,
                    componentNameInput = rule?.componentName.orEmpty(),
                    odometerKmInput = currentKm,
                    oilProductId = if (isEngineOil) {
                        uiState.value.motorcycle?.selectedOilProductId
                    } else {
                        null
                    }
                )
            )
        }
    }

    fun openReplacementFromInspection(record: MaintenanceRecordEntity) {
        val matchingRule = uiState.value.schedules
            .map { it.rule }
            .firstOrNull { rule ->
                rule.activityType == ActivityType.REPLACEMENT &&
                    (rule.id == record.ruleId || rule.componentName.equals(record.componentName, ignoreCase = true))
            }
        val currentKm = uiState.value.motorcycle?.currentOdometerKm?.toString().orEmpty()
        dialogBundle.update {
            it.copy(
                maintenanceDialog = MaintenanceDialogState(
                    isOpen = true,
                    activityType = ActivityType.REPLACEMENT,
                    linkedRuleId = matchingRule?.id,
                    componentNameInput = matchingRule?.componentName ?: record.componentName,
                    odometerKmInput = currentKm,
                    oilProductId = if (
                        (matchingRule?.componentName ?: record.componentName)
                            .equals(ENGINE_OIL_COMPONENT_NAME, ignoreCase = true)
                    ) {
                        uiState.value.motorcycle?.selectedOilProductId
                    } else {
                        null
                    }
                )
            )
        }
    }

    fun openInspectionDialog(rule: MaintenanceRuleEntity? = null) {
        val currentKm = uiState.value.motorcycle?.currentOdometerKm?.toString().orEmpty()
        dialogBundle.update {
            it.copy(
                maintenanceDialog = MaintenanceDialogState(
                    isOpen = true,
                    activityType = ActivityType.INSPECTION,
                    linkedRuleId = rule?.id,
                    componentNameInput = rule?.componentName.orEmpty(),
                    odometerKmInput = currentKm,
                    inspectionOutcome = InspectionOutcome.GOOD
                )
            )
        }
    }

    fun dismissMaintenanceDialog() {
        dialogBundle.update { it.copy(maintenanceDialog = MaintenanceDialogState()) }
    }

    fun onMaintenanceComponentChange(value: String) {
        dialogBundle.update {
            val dialog = it.maintenanceDialog
            if (dialog.linkedRuleId != null) {
                it
            } else {
                it.copy(
                    maintenanceDialog = dialog.copy(
                        componentNameInput = value,
                        componentError = false,
                        oilProductId = if (
                            value.trim().equals(ENGINE_OIL_COMPONENT_NAME, ignoreCase = true)
                        ) {
                            uiState.value.motorcycle?.selectedOilProductId
                        } else {
                            null
                        }
                    )
                )
            }
        }
    }

    fun onMaintenanceOdometerChange(value: String) {
        dialogBundle.update {
            it.copy(maintenanceDialog = it.maintenanceDialog.copy(odometerKmInput = value, odometerError = false))
        }
    }

    fun onInspectionOutcomeChange(outcome: InspectionOutcome) {
        dialogBundle.update {
            it.copy(maintenanceDialog = it.maintenanceDialog.copy(inspectionOutcome = outcome))
        }
    }

    fun onMaintenanceExpenseChange(value: String) {
        dialogBundle.update {
            it.copy(maintenanceDialog = it.maintenanceDialog.copy(expenseIdrInput = value, expenseError = false))
        }
    }

    fun onMaintenanceNotesChange(value: String) {
        dialogBundle.update {
            it.copy(maintenanceDialog = it.maintenanceDialog.copy(notesInput = value))
        }
    }

    fun onMaintenanceOilProductChange(value: String?) {
        dialogBundle.update {
            it.copy(maintenanceDialog = it.maintenanceDialog.copy(oilProductId = value))
        }
    }

    fun submitMaintenanceDialog() {
        val dlg = dialogBundle.value.maintenanceDialog
        val componentBad = dlg.linkedRuleId == null && dlg.componentNameInput.isBlank()
        val parsedKm = dlg.odometerKmInput.trim().toIntOrNull()?.takeIf { it >= 0 }
        val kmBad = parsedKm == null

        val trimmedExpense = dlg.expenseIdrInput.trim()
        val parsedExpense: Long? = if (trimmedExpense.isEmpty()) {
            null
        } else {
            trimmedExpense.toLongOrNull()?.takeIf { it >= 0L }
        }
        val expenseBad = trimmedExpense.isNotEmpty() && parsedExpense == null

        if (componentBad || kmBad || expenseBad) {
            dialogBundle.update {
                it.copy(
                    maintenanceDialog = dlg.copy(
                        componentError = componentBad,
                        odometerError = kmBad,
                        expenseError = expenseBad
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            val now = clockMillis()
            val outcome = if (dlg.activityType == ActivityType.REPLACEMENT) {
                maintenanceRepository.recordReplacement(
                    motorcycleId = motorcycleId,
                    ruleId = dlg.linkedRuleId,
                    componentName = dlg.componentNameInput,
                    odometerKm = parsedKm,
                    performedAtEpochMillis = now,
                    notes = dlg.notesInput,
                    expenseAmountIdr = parsedExpense,
                    oilProductId = dlg.oilProductId
                )
            } else {
                maintenanceRepository.recordInspection(
                    motorcycleId = motorcycleId,
                    ruleId = dlg.linkedRuleId,
                    componentName = dlg.componentNameInput,
                    odometerKm = parsedKm,
                    performedAtEpochMillis = now,
                    outcome = dlg.inspectionOutcome,
                    notes = dlg.notesInput,
                    expenseAmountIdr = parsedExpense
                )
            }

            if (outcome is RecordMaintenanceOutcome.Recorded) {
                dismissMaintenanceDialog()
            }
        }
    }

    // --- Standalone Expense dialog ---

    fun openAddExpenseDialog() {
        dialogBundle.update {
            it.copy(expenseDialog = ExpenseDialogState(isOpen = true))
        }
    }

    fun dismissExpenseDialog() {
        dialogBundle.update { it.copy(expenseDialog = ExpenseDialogState()) }
    }

    fun onExpenseTitleChange(value: String) {
        dialogBundle.update {
            it.copy(expenseDialog = it.expenseDialog.copy(titleInput = value, titleError = false))
        }
    }

    fun onExpenseAmountChange(value: String) {
        dialogBundle.update {
            it.copy(expenseDialog = it.expenseDialog.copy(amountIdrInput = value, amountError = false))
        }
    }

    fun onExpenseCategoryChange(category: ExpenseCategoryOption) {
        dialogBundle.update {
            it.copy(expenseDialog = it.expenseDialog.copy(category = category))
        }
    }

    fun onExpenseNotesChange(value: String) {
        dialogBundle.update {
            it.copy(expenseDialog = it.expenseDialog.copy(notesInput = value))
        }
    }

    fun submitExpenseDialog() {
        val dlg = dialogBundle.value.expenseDialog
        val titleBad = dlg.titleInput.isBlank()
        val parsedAmount = dlg.amountIdrInput.trim().toLongOrNull()?.takeIf { it > 0L }
        val amountBad = parsedAmount == null

        if (titleBad || amountBad) {
            dialogBundle.update {
                it.copy(expenseDialog = dlg.copy(titleError = titleBad, amountError = amountBad))
            }
            return
        }

        viewModelScope.launch {
            val outcome = maintenanceRepository.recordStandaloneExpense(
                motorcycleId = motorcycleId,
                title = dlg.titleInput,
                amountIdr = parsedAmount,
                incurredAtEpochMillis = clockMillis(),
                category = dlg.category.storageKey,
                notes = dlg.notesInput
            )
            if (outcome is RecordExpenseOutcome.Recorded) {
                dismissExpenseDialog()
            }
        }
    }

    fun deleteExpense(expenseId: Long) {
        viewModelScope.launch {
            maintenanceRepository.deleteExpense(expenseId)
        }
    }

    // --- Add Custom / Sourced Rule dialog ---

    fun openAddRuleDialog() {
        dialogBundle.update {
            it.copy(ruleDialog = RuleDialogState(isOpen = true))
        }
    }

    fun dismissRuleDialog() {
        dialogBundle.update { it.copy(ruleDialog = RuleDialogState()) }
    }

    fun onRuleComponentChange(value: String) {
        dialogBundle.update {
            it.copy(
                ruleDialog = it.ruleDialog.copy(
                    componentNameInput = value,
                    errors = it.ruleDialog.errors - RuleValidationError.BLANK_COMPONENT_NAME
                )
            )
        }
    }

    fun onRuleActivityTypeChange(activityType: ActivityType) {
        dialogBundle.update {
            it.copy(ruleDialog = it.ruleDialog.copy(activityType = activityType))
        }
    }

    fun onRuleIntervalTypeChange(intervalType: IntervalType) {
        dialogBundle.update {
            it.copy(
                ruleDialog = it.ruleDialog.copy(
                    intervalType = intervalType,
                    errors = it.ruleDialog.errors -
                        RuleValidationError.INVALID_DISTANCE_INTERVAL -
                        RuleValidationError.INVALID_TIME_INTERVAL
                )
            )
        }
    }

    fun onRuleIntervalKmChange(value: String) {
        dialogBundle.update {
            it.copy(
                ruleDialog = it.ruleDialog.copy(
                    intervalKmInput = value,
                    errors = it.ruleDialog.errors - RuleValidationError.INVALID_DISTANCE_INTERVAL
                )
            )
        }
    }

    fun onRuleIntervalDaysChange(value: String) {
        dialogBundle.update {
            it.copy(
                ruleDialog = it.ruleDialog.copy(
                    intervalDaysInput = value,
                    errors = it.ruleDialog.errors - RuleValidationError.INVALID_TIME_INTERVAL
                )
            )
        }
    }

    fun onRuleSourceChange(source: ScheduleSource) {
        dialogBundle.update {
            it.copy(
                ruleDialog = it.ruleDialog.copy(
                    source = source,
                    errors = it.ruleDialog.errors - RuleValidationError.MISSING_MANUFACTURER_REFERENCE
                )
            )
        }
    }

    fun onRuleSourceReferenceChange(value: String) {
        dialogBundle.update {
            it.copy(
                ruleDialog = it.ruleDialog.copy(
                    sourceReferenceInput = value,
                    errors = it.ruleDialog.errors - RuleValidationError.MISSING_MANUFACTURER_REFERENCE
                )
            )
        }
    }

    fun submitRuleDialog() {
        val dlg = dialogBundle.value.ruleDialog
        val intervalKm = dlg.intervalKmInput.trim().toIntOrNull()
        val intervalDays = dlg.intervalDaysInput.trim().toIntOrNull()

        val rule = MaintenanceRuleEntity(
            motorcycleId = motorcycleId,
            componentName = dlg.componentNameInput,
            activityType = dlg.activityType,
            intervalType = dlg.intervalType,
            intervalKm = intervalKm,
            intervalDays = intervalDays,
            source = dlg.source,
            sourceReference = dlg.sourceReferenceInput.trim().ifEmpty { null },
            baselineOdometerKm = null,
            baselineDateEpochMillis = null,
            isActive = true
        )

        viewModelScope.launch {
            when (val outcome = maintenanceRepository.addRule(rule)) {
                is AddRuleOutcome.Added -> dismissRuleDialog()
                is AddRuleOutcome.Rejected -> {
                    dialogBundle.update {
                        it.copy(ruleDialog = dlg.copy(errors = outcome.validationErrors))
                    }
                }
            }
        }
    }

    // --- Delete motorcycle ---

    fun requestDelete() {
        dialogBundle.update { it.copy(showDeleteConfirmation = true) }
    }

    fun dismissDelete() {
        dialogBundle.update { it.copy(showDeleteConfirmation = false) }
    }

    fun confirmDelete(onDeleted: () -> Unit) {
        dialogBundle.update { it.copy(showDeleteConfirmation = false) }
        viewModelScope.launch {
            garageRepository.deleteMotorcycle(motorcycleId)
            onDeleted()
        }
    }
}
