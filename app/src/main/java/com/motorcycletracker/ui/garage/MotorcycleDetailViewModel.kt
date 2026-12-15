package com.motorcycletracker.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MaintenanceComponentTemplateEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelTirePressureEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.local.entity.RulePreferencesEntity
import com.motorcycletracker.data.local.dao.PersonalPreferencesDao
import com.motorcycletracker.data.seed.TireCatalogProduct
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.ENGINE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.FINAL_DRIVE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.fitmentSizeFor
import com.motorcycletracker.data.repository.AddRuleOutcome
import com.motorcycletracker.data.repository.EvaluatedScheduleItem
import com.motorcycletracker.data.repository.GarageRepository
import com.motorcycletracker.data.repository.EditMotorcycleInput
import com.motorcycletracker.data.repository.MaintenanceRepository
import com.motorcycletracker.data.repository.OdometerRejectionReason
import com.motorcycletracker.data.repository.OdometerUpdateOutcome
import com.motorcycletracker.data.repository.RecordExpenseOutcome
import com.motorcycletracker.data.repository.RecordMaintenanceOutcome
import com.motorcycletracker.data.repository.TireInstallationInput
import com.motorcycletracker.data.repository.TireRecordOutcome
import com.motorcycletracker.data.repository.TireRepository
import com.motorcycletracker.data.repository.UpdateTierOutcome
import com.motorcycletracker.domain.tire.TireDotCodeParser
import com.motorcycletracker.domain.tire.TireScheduleEvaluator
import com.motorcycletracker.domain.tire.toScheduleEvaluation
import com.motorcycletracker.domain.schedule.RuleValidationError
import com.motorcycletracker.domain.schedule.ComponentOrderEntry
import com.motorcycletracker.domain.schedule.ComponentOrdering
import com.motorcycletracker.domain.schedule.ScheduleCalculator
import com.motorcycletracker.domain.template.MaintenanceTemplateCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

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
    val editingRecordId: Long? = null,
    val activityType: ActivityType = ActivityType.REPLACEMENT,
    val linkedRuleId: Long? = null,
    val componentNameInput: String = "",
    val odometerKmInput: String = "",
    val performedAtEpochMillis: Long = 0L,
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
    val personalTargetKmInput: String = "",
    val personalTargetDaysInput: String = "",
    val limitKmInput: String = "",
    val limitDaysInput: String = "",
    val source: ScheduleSource = ScheduleSource.CUSTOM,
    val sourceReferenceInput: String = "",
    val errors: Set<RuleValidationError> = emptySet(),
    val templateAddFailed: Boolean = false
)

data class RuleTierDialogState(
    val isOpen: Boolean = false,
    val ruleId: Long? = null,
    val componentName: String = "",
    val intervalKm: Int? = null,
    val intervalDays: Int? = null,
    val personalTargetKmInput: String = "",
    val personalTargetDaysInput: String = "",
    val limitKmInput: String = "",
    val limitDaysInput: String = "",
    val errors: Set<RuleValidationError> = emptySet()
)

enum class TireChangePositionSelection(val positions: List<TirePosition>) {
    FRONT(listOf(TirePosition.FRONT)),
    REAR(listOf(TirePosition.REAR)),
    BOTH(listOf(TirePosition.FRONT, TirePosition.REAR))
}

enum class TireManualField {
    BRAND,
    MODEL,
    SIZE
}

data class TireChangeDialogState(
    val isOpen: Boolean = false,
    val positionSelection: TireChangePositionSelection = TireChangePositionSelection.BOTH,
    val catalogProductId: String? = null,
    val frontBrandInput: String = "",
    val frontModelInput: String = "",
    val frontSizeInput: String = "",
    val frontDotInput: String = "",
    val rearBrandInput: String = "",
    val rearModelInput: String = "",
    val rearSizeInput: String = "",
    val rearDotInput: String = "",
    val odometerKm: Int = 0,
    val frontBrandError: Boolean = false,
    val frontModelError: Boolean = false,
    val frontDotError: Boolean = false,
    val rearBrandError: Boolean = false,
    val rearModelError: Boolean = false,
    val rearDotError: Boolean = false,
    val submissionError: Boolean = false
)

data class TirePressureDialogState(
    val isOpen: Boolean = false,
    val frontPressureInput: String = "",
    val rearPressureInput: String = "",
    val odometerKm: Int = 0,
    val frontPressureError: Boolean = false,
    val rearPressureError: Boolean = false,
    val submissionError: Boolean = false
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
    val motorcyclePreferences: MotorcyclePreferencesEntity? = null,
    val records: List<MaintenanceRecordWithExpense> = emptyList(),
    val oilProducts: List<OilProductEntity> = emptyList(),
    val oilCompatibility: List<MotorcycleModelOilCompatibilityEntity> = emptyList(),
    val motorcycleTires: List<MotorcycleTireEntity> = emptyList(),
    val tireCatalogProducts: List<TireCatalogProduct> = emptyList(),
    val tirePressureSpecifications: List<MotorcycleModelTirePressureEntity> = emptyList(),
    val componentSortOrders: Map<Long, Int> = emptyMap(),
    val applicationRuleTemplates: List<ApplicationRuleTemplate> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val totalExpensesIdr: Long = 0L,
    val odometerHistory: List<OdometerEntryEntity> = emptyList(),
    val odometerDialog: OdometerDialogState = OdometerDialogState(),
    val maintenanceDialog: MaintenanceDialogState = MaintenanceDialogState(),
    val tireChangeDialog: TireChangeDialogState = TireChangeDialogState(),
    val tirePressureDialog: TirePressureDialogState = TirePressureDialogState(),
    val expenseDialog: ExpenseDialogState = ExpenseDialogState(),
    val ruleDialog: RuleDialogState = RuleDialogState(),
    val ruleTierDialog: RuleTierDialogState = RuleTierDialogState(),
    val showDeleteConfirmation: Boolean = false
)

data class ApplicationRuleTemplate(
    val componentKey: String?,
    val rule: MaintenanceRuleEntity
)

private data class DetailDataSnapshot(
    val bike: MotorcycleEntity?,
    val rules: List<MaintenanceRuleEntity>,
    val records: List<MaintenanceRecordEntity>,
    val expenses: List<ExpenseEntity>,
    val odometerHistory: List<OdometerEntryEntity>,
    val tireSnapshot: DetailTireSnapshot,
    val tireCatalogProducts: List<TireCatalogProduct> = emptyList(),
    val componentTemplates: List<MaintenanceComponentTemplateEntity> = emptyList(),
    val motorcyclePreferences: MotorcyclePreferencesEntity? = null,
    val componentSortOrders: Map<Long, Int> = emptyMap()
)

private data class DetailTireSnapshot(
    val tires: List<MotorcycleTireEntity>,
    val pressureSpecifications: List<MotorcycleModelTirePressureEntity>
)

private data class DetailAuxSnapshot(
    val odometerHistory: List<OdometerEntryEntity>,
    val tireSnapshot: DetailTireSnapshot
)

private data class DetailDialogBundle(
    val selectedTab: DetailTab = DetailTab.SCHEDULES,
    val odometerDialog: OdometerDialogState = OdometerDialogState(),
    val maintenanceDialog: MaintenanceDialogState = MaintenanceDialogState(),
    val tireChangeDialog: TireChangeDialogState = TireChangeDialogState(),
    val tirePressureDialog: TirePressureDialogState = TirePressureDialogState(),
    val expenseDialog: ExpenseDialogState = ExpenseDialogState(),
    val ruleDialog: RuleDialogState = RuleDialogState(),
    val ruleTierDialog: RuleTierDialogState = RuleTierDialogState(),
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
    oilCompatibilityFlow: Flow<List<MotorcycleModelOilCompatibilityEntity>> = flowOf(emptyList()),
    componentTemplatesFlow: Flow<List<MaintenanceComponentTemplateEntity>> = flowOf(emptyList()),
    private val tireRepository: TireRepository? = null,
    tirePressureSpecificationsFlow: Flow<List<MotorcycleModelTirePressureEntity>> = flowOf(emptyList()),
    private val personalPreferencesDao: PersonalPreferencesDao? = null
) : ViewModel() {

    private val dialogBundle = MutableStateFlow(DetailDialogBundle(selectedTab = initialTab))

    private val tireDataFlow = combine(
        tireRepository?.observeTires(motorcycleId) ?: flowOf(emptyList()),
        tirePressureSpecificationsFlow
    ) { tires, pressureSpecifications ->
        DetailTireSnapshot(tires, pressureSpecifications)
    }

    private val auxDataFlow = combine(
        garageRepository.observeOdometerHistory(motorcycleId),
        tireDataFlow
    ) { history, tireSnapshot ->
        DetailAuxSnapshot(history, tireSnapshot)
    }

    private val dataFlow = combine(
        garageRepository.observeMotorcycle(motorcycleId),
        maintenanceRepository.observeRules(motorcycleId),
        maintenanceRepository.observeRecords(motorcycleId),
        maintenanceRepository.observeExpenses(motorcycleId),
        auxDataFlow
    ) { bike, rules, records, expenses, aux ->
        DetailDataSnapshot(
            bike = bike,
            rules = rules,
            records = records,
            expenses = expenses,
            odometerHistory = aux.odometerHistory,
            tireSnapshot = aux.tireSnapshot
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val catalogFlow = garageRepository.observeMotorcycle(motorcycleId)
        .flatMapLatest { bike ->
            tireRepository?.observeCompatibleCatalog(bike?.modelId) ?: flowOf(emptyList())
        }

    private val dataWithCatalogFlow = combine(
        dataFlow,
        catalogFlow,
        componentTemplatesFlow
    ) { data, products, componentTemplates ->
        data.copy(
            tireCatalogProducts = products,
            componentTemplates = componentTemplates
        )
    }

    private val dataWithPreferencesFlow = combine(
        dataWithCatalogFlow,
        garageRepository.observeMotorcyclePreferences(motorcycleId)
    ) { data, preferences ->
        data.copy(motorcyclePreferences = preferences)
    }

    private val ruleSortOrdersFlow = personalPreferencesDao
        ?.observeRulePreferences()
        ?.map { preferences ->
            preferences.mapNotNull { preference ->
                preference.sortOrder?.let { preference.ruleId to it }
            }.toMap()
        }
        ?: flowOf(emptyMap())

    private val dataWithSortOrdersFlow = combine(
        dataWithPreferencesFlow,
        ruleSortOrdersFlow
    ) { data, sortOrders ->
        data.copy(componentSortOrders = sortOrders)
    }

    val uiState: StateFlow<MotorcycleDetailUiState> = combine(
        dataWithSortOrdersFlow,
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
                val evaluation = if (
                    rule.componentName.equals(TIRES_COMPONENT_NAME, ignoreCase = true) &&
                    rule.activityType == ActivityType.REPLACEMENT
                ) {
                    TireScheduleEvaluator.evaluate(
                        tires = snapshot.tireSnapshot.tires,
                        currentOdometerKm = bike.currentOdometerKm,
                        today = Instant.ofEpochMilli(now)
                            .atZone(ZoneId.of("Asia/Jakarta"))
                            .toLocalDate(),
                        intervalKm = rule.intervalKm,
                        intervalDays = rule.intervalDays
                    ).toScheduleEvaluation(rule)
                } else {
                    ScheduleCalculator.evaluate(
                        rule = rule,
                        currentOdometerKm = bike.currentOdometerKm,
                        currentEpochMillis = now
                    )
                }
                EvaluatedScheduleItem(
                    rule = rule,
                    evaluation = evaluation
                )
            }
        }
        val expensesByRecordId = snapshot.expenses
            .filter { it.maintenanceRecordId != null }
            .groupBy { it.maintenanceRecordId!! }
            .mapValues { (_, list) -> list.sumOf { it.amountIdr } }

        val oilProductsById = oilProducts.associateBy { it.id }
        val activeTemplateKeys = snapshot.rules
            .filter { it.isActive }
            .mapTo(mutableSetOf()) { it.componentName.lowercase() to it.activityType }
        val modelTemplateOptions = snapshot.bike?.modelId?.let { modelId ->
            snapshot.componentTemplates
                .filter { it.modelId == modelId }
                .map { template ->
                    ApplicationRuleTemplate(
                        componentKey = template.componentKey,
                        rule = MaintenanceRuleEntity(
                            motorcycleId = motorcycleId,
                            componentName = template.componentName,
                            activityType = template.activityType,
                            intervalType = template.intervalType,
                            intervalKm = template.intervalKm,
                            intervalDays = template.intervalDays,
                            source = template.source,
                            sourceReference = template.sourceReference
                        )
                    )
                }
        }.orEmpty()
        val genericTemplateOptions = MaintenanceTemplateCatalog
            .buildApplicationTemplates(motorcycleId)
            .map { rule ->
                ApplicationRuleTemplate(componentKey = null, rule = rule)
            }
        val modelTemplateKeys = modelTemplateOptions.mapTo(mutableSetOf()) {
            it.rule.componentName.lowercase() to it.rule.activityType
        }
        val templateOptions = modelTemplateOptions + genericTemplateOptions.filterNot { template ->
            (template.rule.componentName.lowercase() to template.rule.activityType) in
                modelTemplateKeys
        }
        val availableTemplateOptions = templateOptions.filterNot { template ->
            (template.rule.componentName.lowercase() to template.rule.activityType) in
                activeTemplateKeys
        }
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
            schedules = ComponentOrdering.order(
                evaluated.map { item ->
                    ComponentOrderEntry(
                        ruleId = item.rule.id,
                        componentName = item.rule.componentName,
                        sortOrder = snapshot.componentSortOrders[item.rule.id]
                    )
                }
            ).mapNotNull { ruleId -> evaluated.firstOrNull { it.rule.id == ruleId } },
            componentSortOrders = snapshot.componentSortOrders,
            applicationRuleTemplates = availableTemplateOptions,
            motorcycleModel = model,
            motorcyclePreferences = snapshot.motorcyclePreferences,
            records = recordsWithExpenses,
            oilProducts = oilProducts,
            oilCompatibility = oilCompatibility,
            motorcycleTires = snapshot.tireSnapshot.tires,
            tireCatalogProducts = snapshot.tireCatalogProducts,
            tirePressureSpecifications = snapshot.tireSnapshot.pressureSpecifications
                .filter { it.modelId == bike?.modelId },
            expenses = snapshot.expenses,
            totalExpensesIdr = snapshot.expenses.sumOf { it.amountIdr },
            odometerHistory = snapshot.odometerHistory,
            odometerDialog = bundle.odometerDialog,
            maintenanceDialog = bundle.maintenanceDialog,
            tireChangeDialog = bundle.tireChangeDialog,
            tirePressureDialog = bundle.tirePressureDialog,
            expenseDialog = bundle.expenseDialog,
            ruleDialog = bundle.ruleDialog,
            ruleTierDialog = bundle.ruleTierDialog,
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

    fun moveComponent(
        orderedRuleIds: List<Long>,
        ruleId: Long,
        direction: Int
    ) {
        require(direction == -1 || direction == 1) {
            "Component order direction must be -1 or 1"
        }
        val sourceIndex = orderedRuleIds.indexOf(ruleId)
        val targetIndex = sourceIndex + direction
        if (sourceIndex < 0 || targetIndex !in orderedRuleIds.indices) return

        val reorderedIds = orderedRuleIds.toMutableList().apply {
            add(targetIndex, removeAt(sourceIndex))
        }
        val preferencesDao = requireNotNull(personalPreferencesDao) {
            "PersonalPreferencesDao is required to save component order"
        }
        viewModelScope.launch {
            val existing = preferencesDao.getAllRulePreferences().associateBy { it.ruleId }
            preferencesDao.saveAllRulePreferences(
                reorderedIds.mapIndexed { index, id ->
                    existing[id]?.copy(sortOrder = index)
                        ?: RulePreferencesEntity(ruleId = id, sortOrder = index)
                }
            )
        }
    }

    fun resetComponentOrder(ruleIds: List<Long>) {
        if (ruleIds.isEmpty()) return
        val preferencesDao = requireNotNull(personalPreferencesDao) {
            "PersonalPreferencesDao is required to reset component order"
        }

        viewModelScope.launch {
            val existing = preferencesDao.getAllRulePreferences().associateBy { it.ruleId }
            val resetPreferences = ruleIds.mapNotNull { id ->
                existing[id]?.copy(sortOrder = null)
            }
            if (resetPreferences.isNotEmpty()) {
                preferencesDao.saveAllRulePreferences(resetPreferences)
            }
        }
    }

    fun addApplicationRuleTemplate(template: ApplicationRuleTemplate) {
        viewModelScope.launch {
            when (val outcome = maintenanceRepository.addRule(
                template.rule.copy(motorcycleId = motorcycleId)
            )) {
                is AddRuleOutcome.Added -> dialogBundle.update {
                    it.copy(ruleDialog = it.ruleDialog.copy(templateAddFailed = false))
                }
                is AddRuleOutcome.Rejected -> dialogBundle.update {
                    it.copy(
                        ruleDialog = it.ruleDialog.copy(
                            errors = outcome.validationErrors,
                            templateAddFailed = true
                        )
                    )
                }
            }
        }
    }

    fun updateRegistrationExpiry(isoDate: String) {
        viewModelScope.launch {
            garageRepository.updateRegistrationExpiry(motorcycleId, isoDate)
        }
    }

    fun updatePlateExpiry(isoDate: String?) {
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
        val componentName = rule?.componentName ?: ENGINE_OIL_COMPONENT_NAME
        dialogBundle.update {
            it.copy(
                maintenanceDialog = MaintenanceDialogState(
                    isOpen = true,
                    activityType = ActivityType.REPLACEMENT,
                    linkedRuleId = rule?.id,
                    componentNameInput = rule?.componentName.orEmpty(),
                    odometerKmInput = currentKm,
                    performedAtEpochMillis = clockMillis(),
                    oilProductId = selectedOilProductForComponent(componentName)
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
            val componentName = matchingRule?.componentName ?: record.componentName
            it.copy(
                maintenanceDialog = MaintenanceDialogState(
                    isOpen = true,
                    activityType = ActivityType.REPLACEMENT,
                    linkedRuleId = matchingRule?.id,
                    componentNameInput = componentName,
                    odometerKmInput = currentKm,
                    performedAtEpochMillis = clockMillis(),
                    oilProductId = selectedOilProductForComponent(componentName)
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
                    performedAtEpochMillis = clockMillis(),
                    inspectionOutcome = InspectionOutcome.GOOD
                )
            )
        }
    }

    fun openEditMaintenanceRecord(record: MaintenanceRecordEntity) {
        dialogBundle.update {
            it.copy(
                maintenanceDialog = MaintenanceDialogState(
                    isOpen = true,
                    editingRecordId = record.id,
                    activityType = record.activityType,
                    linkedRuleId = record.ruleId,
                    componentNameInput = record.componentName,
                    odometerKmInput = record.odometerKm.toString(),
                    performedAtEpochMillis = record.performedAtEpochMillis,
                    inspectionOutcome = record.inspectionOutcome ?: InspectionOutcome.GOOD,
                    notesInput = record.notes.orEmpty(),
                    oilProductId = record.oilProductId
                )
            )
        }
    }

    fun deleteMaintenanceRecord(recordId: Long) {
        viewModelScope.launch {
            maintenanceRepository.deleteMaintenanceRecord(recordId)
        }
    }

    fun deleteCustomRule(ruleId: Long) {
        viewModelScope.launch {
            maintenanceRepository.deleteRule(ruleId)
        }
    }

    fun openTireChangeDialog() {
        val bike = uiState.value.motorcycle ?: return
        dialogBundle.update {
            it.copy(
                tireChangeDialog = TireChangeDialogState(
                    isOpen = true,
                    odometerKm = bike.currentOdometerKm
                )
            )
        }
    }

    fun correctInstalledTireFromCatalog(
        position: TirePosition,
        productId: String,
        onComplete: (Boolean) -> Unit
    ) {
        val bike = uiState.value.motorcycle ?: return
        val product = uiState.value.tireCatalogProducts
            .singleOrNull { it.id == productId }
            ?: error("Tire product $productId is not available for model ${bike.modelId}")
        val fitment = product.fitments.singleOrNull { it.position == position }
            ?: error("Tire product $productId has no fitment for $position")
        correctInstalledTire(
            position = position,
            brand = product.brand,
            model = product.model,
            tireSize = fitment.sizeWithRating,
            tireProductId = product.id,
            onComplete = onComplete
        )
    }

    fun correctInstalledTireManually(
        position: TirePosition,
        brand: String,
        model: String,
        tireSize: String?,
        onComplete: (Boolean) -> Unit
    ) {
        correctInstalledTire(
            position = position,
            brand = brand,
            model = model,
            tireSize = tireSize,
            onComplete = onComplete
        )
    }

    private fun correctInstalledTire(
        position: TirePosition,
        brand: String,
        model: String,
        tireSize: String?,
        tireProductId: String? = null,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val repository = requireNotNull(tireRepository) {
                "TireRepository is required to correct installed tire details"
            }
            onComplete(
                repository.correctInstalledTire(
                    motorcycleId = motorcycleId,
                    position = position,
                    brand = brand,
                    model = model,
                    tireSize = tireSize,
                    updatedAtEpochMillis = clockMillis(),
                    tireProductId = tireProductId
                )
            )
        }
    }

    fun selectFinalDriveOil(oilProductId: String?) {
        val bike = uiState.value.motorcycle ?: return
        val preferences = uiState.value.motorcyclePreferences
        val validOilIds = if (bike.modelId == null) {
            uiState.value.oilProducts.filter { it.category == OilCategory.FINAL_DRIVE }
                .mapTo(mutableSetOf()) { it.id }
        } else {
            uiState.value.oilCompatibility.filter {
                it.modelId == bike.modelId && it.category == OilCategory.FINAL_DRIVE
            }.mapTo(mutableSetOf()) { it.oilProductId }
        }
        require(oilProductId == null || oilProductId in validOilIds) {
            "Selected final-drive oil is not compatible with this motorcycle model"
        }
        viewModelScope.launch {
            check(
                garageRepository.updateMotorcycleProfile(
                    EditMotorcycleInput(
                        id = bike.id,
                        name = bike.name,
                        brand = bike.brand,
                        model = bike.model,
                        year = bike.year,
                        variant = bike.variant,
                        isVariantConfirmed = bike.isVariantConfirmed,
                        hasUnknownServiceHistory = bike.hasUnknownServiceHistory,
                        notes = bike.notes,
                        registrationNumber = bike.registrationNumber,
                        registrationExpiryDate = bike.registrationExpiryDate,
                        plateExpiryDate = bike.plateExpiryDate,
                        annualTaxIdr = bike.annualTaxIdr,
                        selectedOilProductId = preferences?.preferredOilProductId,
                        selectedFinalDriveOilProductId = oilProductId,
                        personalOilTargetKm = preferences?.personalOilTargetKm,
                        modelId = bike.modelId
                    ),
                    updatedAtEpochMillis = clockMillis()
                )
            ) {
                "Motorcycle ${bike.id} could not be updated with final-drive oil selection"
            }
        }
    }

    fun dismissTireChangeDialog() {
        dialogBundle.update { it.copy(tireChangeDialog = TireChangeDialogState()) }
    }

    fun onTirePositionSelectionChange(value: TireChangePositionSelection) {
        dialogBundle.update {
            it.copy(tireChangeDialog = it.tireChangeDialog.copy(positionSelection = value))
        }
    }

    fun onTireCatalogSelectionChange(value: String?) {
        dialogBundle.update {
            it.copy(tireChangeDialog = it.tireChangeDialog.copy(catalogProductId = value))
        }
    }

    fun onTireManualInputChange(position: TirePosition, field: TireManualField, value: String) {
        dialogBundle.update {
            val current = it.tireChangeDialog
            val updated = when (position) {
                TirePosition.FRONT -> when (field) {
                    TireManualField.BRAND -> current.copy(frontBrandInput = value, frontBrandError = false)
                    TireManualField.MODEL -> current.copy(frontModelInput = value, frontModelError = false)
                    TireManualField.SIZE -> current.copy(frontSizeInput = value)
                }
                TirePosition.REAR -> when (field) {
                    TireManualField.BRAND -> current.copy(rearBrandInput = value, rearBrandError = false)
                    TireManualField.MODEL -> current.copy(rearModelInput = value, rearModelError = false)
                    TireManualField.SIZE -> current.copy(rearSizeInput = value)
                }
            }
            it.copy(tireChangeDialog = updated.copy(submissionError = false))
        }
    }

    fun onTireDotInputChange(position: TirePosition, value: String) {
        dialogBundle.update {
            val current = it.tireChangeDialog
            it.copy(
                tireChangeDialog = when (position) {
                    TirePosition.FRONT -> current.copy(frontDotInput = value, frontDotError = false)
                    TirePosition.REAR -> current.copy(rearDotInput = value, rearDotError = false)
                }.copy(submissionError = false)
            )
        }
    }

    fun submitTireChangeDialog() {
        val state = dialogBundle.value.tireChangeDialog
        val bike = uiState.value.motorcycle ?: return
        val product = uiState.value.tireCatalogProducts
            .firstOrNull { it.id == state.catalogProductId }
        val installations = mutableListOf<TireInstallationInput>()
        var frontBrandError = false
        var frontModelError = false
        var frontDotError = false
        var rearBrandError = false
        var rearModelError = false
        var rearDotError = false

        state.positionSelection.positions.forEach { position ->
            val isFront = position == TirePosition.FRONT
            val brand = product?.brand ?: if (isFront) state.frontBrandInput else state.rearBrandInput
            val model = product?.model ?: if (isFront) state.frontModelInput else state.rearModelInput
            val size = product?.fitmentSizeFor(position) ?: if (product == null) {
                (if (isFront) state.frontSizeInput else state.rearSizeInput).trim().ifEmpty { null }
            } else null
            val dotInput = if (isFront) state.frontDotInput else state.rearDotInput
            val dotCode = TireDotCodeParser.parse(dotInput)
            if (isFront) {
                frontBrandError = brand.isBlank()
                frontModelError = model.isBlank()
                frontDotError = dotCode == null
            } else {
                rearBrandError = brand.isBlank()
                rearModelError = model.isBlank()
                rearDotError = dotCode == null
            }
            if (!brand.isBlank() && !model.isBlank() && dotCode != null) {
                installations += TireInstallationInput(
                    position = position,
                    brand = brand,
                    model = model,
                    tireSize = size,
                    dotCode = dotCode,
                    tireProductId = product?.id
                )
            }
        }
        if (frontBrandError || frontModelError || frontDotError ||
            rearBrandError || rearModelError || rearDotError
        ) {
            dialogBundle.update {
                it.copy(
                    tireChangeDialog = state.copy(
                        frontBrandError = frontBrandError,
                        frontModelError = frontModelError,
                        frontDotError = frontDotError,
                        rearBrandError = rearBrandError,
                        rearModelError = rearModelError,
                        rearDotError = rearDotError
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            when (
                requireNotNull(tireRepository) { "TireRepository is required to log a tire change" }
                    .recordTireChange(
                        motorcycleId = motorcycleId,
                        installations = installations,
                        odometerKm = bike.currentOdometerKm,
                        performedAtEpochMillis = clockMillis()
                    )
            ) {
                is TireRecordOutcome.Recorded -> dismissTireChangeDialog()
                TireRecordOutcome.MotorcycleNotFound ->
                    dialogBundle.update {
                        it.copy(tireChangeDialog = it.tireChangeDialog.copy(submissionError = true))
                    }
            }
        }
    }

    fun openTirePressureDialog() {
        val currentKm = uiState.value.motorcycle?.currentOdometerKm ?: return
        dialogBundle.update {
            it.copy(
                tirePressureDialog = TirePressureDialogState(
                    isOpen = true,
                    odometerKm = currentKm
                )
            )
        }
    }

    fun dismissTirePressureDialog() {
        dialogBundle.update { it.copy(tirePressureDialog = TirePressureDialogState()) }
    }

    fun onTirePressureChange(front: Boolean, value: String) {
        dialogBundle.update {
            val current = it.tirePressureDialog
            it.copy(
                tirePressureDialog = if (front) {
                    current.copy(frontPressureInput = value, frontPressureError = false)
                } else {
                    current.copy(rearPressureInput = value, rearPressureError = false)
                }.copy(submissionError = false)
            )
        }
    }

    fun submitTirePressureDialog() {
        val state = dialogBundle.value.tirePressureDialog
        val bike = uiState.value.motorcycle ?: return
        val front = state.frontPressureInput.trim().toDoubleOrNull()
        val rear = state.rearPressureInput.trim().toDoubleOrNull()
        val frontError = front == null || front !in 11.0..80.0
        val rearError = rear == null || rear !in 11.0..80.0
        if (frontError || rearError) {
            dialogBundle.update {
                it.copy(
                    tirePressureDialog = state.copy(
                        frontPressureError = frontError,
                        rearPressureError = rearError
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            when (
                requireNotNull(tireRepository) { "TireRepository is required to log tire pressure" }
                    .recordTirePressure(
                        motorcycleId = motorcycleId,
                        frontPressurePsi = requireNotNull(front),
                        rearPressurePsi = requireNotNull(rear),
                        odometerKm = bike.currentOdometerKm,
                        performedAtEpochMillis = clockMillis()
                    )
            ) {
                is TireRecordOutcome.Recorded -> dismissTirePressureDialog()
                TireRecordOutcome.MotorcycleNotFound ->
                    dialogBundle.update {
                        it.copy(tirePressureDialog = it.tirePressureDialog.copy(submissionError = true))
                    }
            }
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
                        oilProductId = selectedOilProductForComponent(value)
                    )
                )
            }
        }
    }

    private fun selectedOilProductForComponent(componentName: String): String? {
        val motorcycle = uiState.value.motorcycle ?: return null
        val preferences = uiState.value.motorcyclePreferences
        return when {
            componentName.trim().equals(ENGINE_OIL_COMPONENT_NAME, ignoreCase = true) ->
                preferences?.preferredOilProductId
            componentName.trim().equals(FINAL_DRIVE_OIL_COMPONENT_NAME, ignoreCase = true) ->
                preferences?.preferredFinalDriveOilProductId
            else -> null
        }
    }

    fun onMaintenanceOdometerChange(value: String) {
        dialogBundle.update {
            it.copy(maintenanceDialog = it.maintenanceDialog.copy(odometerKmInput = value, odometerError = false))
        }
    }

    fun onMaintenancePerformedAtChange(value: Long) {
        dialogBundle.update {
            it.copy(maintenanceDialog = it.maintenanceDialog.copy(performedAtEpochMillis = value))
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
            if (dlg.editingRecordId != null) {
                maintenanceRepository.updateMaintenanceRecord(
                    MaintenanceRecordEntity(
                        id = dlg.editingRecordId,
                        motorcycleId = motorcycleId,
                        ruleId = dlg.linkedRuleId,
                        componentName = dlg.componentNameInput.trim(),
                        activityType = dlg.activityType,
                        performedAtEpochMillis = dlg.performedAtEpochMillis,
                        odometerKm = parsedKm,
                        inspectionOutcome = if (dlg.activityType == ActivityType.INSPECTION) {
                            dlg.inspectionOutcome
                        } else {
                            null
                        },
                        notes = dlg.notesInput.trim().ifEmpty { null },
                        oilProductId = if (dlg.activityType == ActivityType.REPLACEMENT) dlg.oilProductId else null
                    )
                )
                dismissMaintenanceDialog()
            } else {
                val outcome = if (dlg.activityType == ActivityType.REPLACEMENT) {
                    maintenanceRepository.recordReplacement(
                        motorcycleId = motorcycleId,
                        ruleId = dlg.linkedRuleId,
                        componentName = dlg.componentNameInput,
                        odometerKm = parsedKm,
                        performedAtEpochMillis = dlg.performedAtEpochMillis,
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
                        performedAtEpochMillis = dlg.performedAtEpochMillis,
                        outcome = dlg.inspectionOutcome,
                        notes = dlg.notesInput,
                        expenseAmountIdr = parsedExpense
                    )
                }
                if (outcome is RecordMaintenanceOutcome.Recorded) dismissMaintenanceDialog()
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

    fun openRuleTierDialog(rule: MaintenanceRuleEntity) {
        dialogBundle.update {
            it.copy(ruleTierDialog = RuleTierDialogState(
                isOpen = true,
                ruleId = rule.id,
                componentName = rule.componentName,
                intervalKm = rule.intervalKm,
                intervalDays = rule.intervalDays,
                personalTargetKmInput = rule.personalTargetKm?.toString().orEmpty(),
                personalTargetDaysInput = rule.personalTargetDays?.toString().orEmpty(),
                limitKmInput = rule.limitKm?.toString().orEmpty(),
                limitDaysInput = rule.limitDays?.toString().orEmpty()
            ))
        }
    }

    fun dismissRuleTierDialog() {
        dialogBundle.update { it.copy(ruleTierDialog = RuleTierDialogState()) }
    }

    fun onRuleTierPersonalTargetKmChange(value: String) {
        dialogBundle.update {
            it.copy(ruleTierDialog = it.ruleTierDialog.copy(
                personalTargetKmInput = value,
                errors = it.ruleTierDialog.errors -
                    RuleValidationError.INVALID_PERSONAL_TARGET -
                    RuleValidationError.INVALID_TIER_LIMIT_RELATION
            ))
        }
    }

    fun onRuleTierPersonalTargetDaysChange(value: String) {
        dialogBundle.update {
            it.copy(ruleTierDialog = it.ruleTierDialog.copy(
                personalTargetDaysInput = value,
                errors = it.ruleTierDialog.errors -
                    RuleValidationError.INVALID_PERSONAL_TARGET -
                    RuleValidationError.INVALID_TIER_LIMIT_RELATION
            ))
        }
    }

    fun onRuleTierLimitKmChange(value: String) {
        dialogBundle.update {
            it.copy(ruleTierDialog = it.ruleTierDialog.copy(
                limitKmInput = value,
                errors = it.ruleTierDialog.errors -
                    RuleValidationError.INVALID_TIER_LIMIT -
                    RuleValidationError.INVALID_TIER_LIMIT_RELATION
            ))
        }
    }

    fun onRuleTierLimitDaysChange(value: String) {
        dialogBundle.update {
            it.copy(ruleTierDialog = it.ruleTierDialog.copy(
                limitDaysInput = value,
                errors = it.ruleTierDialog.errors -
                    RuleValidationError.INVALID_TIER_LIMIT -
                    RuleValidationError.INVALID_TIER_LIMIT_RELATION
            ))
        }
    }

    fun submitRuleTierDialog() {
        val dlg = dialogBundle.value.ruleTierDialog
        val ruleId = dlg.ruleId ?: return
        val personalTargetKm = dlg.personalTargetKmInput.trim().toIntOrNull()?.takeIf { it > 0 }
        val personalTargetDays = dlg.personalTargetDaysInput.trim().toIntOrNull()?.takeIf { it > 0 }
        val limitKm = dlg.limitKmInput.trim().toIntOrNull()?.takeIf { it > 0 }
        val limitDays = dlg.limitDaysInput.trim().toIntOrNull()?.takeIf { it > 0 }

        viewModelScope.launch {
            when (val outcome = maintenanceRepository.updateRuleTier(
                ruleId = ruleId,
                personalTargetKm = personalTargetKm,
                personalTargetDays = personalTargetDays,
                limitKm = limitKm,
                limitDays = limitDays
            )) {
                is UpdateTierOutcome.Updated -> dismissRuleTierDialog()
                is UpdateTierOutcome.Rejected -> dialogBundle.update {
                    it.copy(ruleTierDialog = dlg.copy(errors = outcome.validationErrors))
                }
            }
        }
    }

    fun clearRuleTierPreferences() {
        val ruleId = dialogBundle.value.ruleTierDialog.ruleId ?: return
        viewModelScope.launch {
            when (
                val outcome = maintenanceRepository.updateRuleTier(
                    ruleId = ruleId,
                    personalTargetKm = null,
                    personalTargetDays = null,
                    limitKm = null,
                    limitDays = null
                )
            ) {
                is UpdateTierOutcome.Updated -> dismissRuleTierDialog()
                is UpdateTierOutcome.Rejected -> dialogBundle.update {
                    it.copy(
                        ruleTierDialog = it.ruleTierDialog.copy(
                            errors = outcome.validationErrors
                        )
                    )
                }
            }
        }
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

    fun onRulePersonalTargetKmChange(value: String) {
        dialogBundle.update {
            it.copy(ruleDialog = it.ruleDialog.copy(
                personalTargetKmInput = value,
                errors = it.ruleDialog.errors -
                    RuleValidationError.INVALID_PERSONAL_TARGET -
                    RuleValidationError.INVALID_TIER_LIMIT_RELATION
            ))
        }
    }

    fun onRulePersonalTargetDaysChange(value: String) {
        dialogBundle.update {
            it.copy(ruleDialog = it.ruleDialog.copy(
                personalTargetDaysInput = value,
                errors = it.ruleDialog.errors -
                    RuleValidationError.INVALID_PERSONAL_TARGET -
                    RuleValidationError.INVALID_TIER_LIMIT_RELATION
            ))
        }
    }

    fun onRuleLimitKmChange(value: String) {
        dialogBundle.update {
            it.copy(ruleDialog = it.ruleDialog.copy(
                limitKmInput = value,
                errors = it.ruleDialog.errors -
                    RuleValidationError.INVALID_TIER_LIMIT -
                    RuleValidationError.INVALID_TIER_LIMIT_RELATION
            ))
        }
    }

    fun onRuleLimitDaysChange(value: String) {
        dialogBundle.update {
            it.copy(ruleDialog = it.ruleDialog.copy(
                limitDaysInput = value,
                errors = it.ruleDialog.errors -
                    RuleValidationError.INVALID_TIER_LIMIT -
                    RuleValidationError.INVALID_TIER_LIMIT_RELATION
            ))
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
        val personalTargetKm = dlg.personalTargetKmInput.trim().toIntOrNull()?.takeIf { it > 0 }
        val personalTargetDays = dlg.personalTargetDaysInput.trim().toIntOrNull()?.takeIf { it > 0 }
        val limitKm = dlg.limitKmInput.trim().toIntOrNull()?.takeIf { it > 0 }
        val limitDays = dlg.limitDaysInput.trim().toIntOrNull()?.takeIf { it > 0 }

        val rule = MaintenanceRuleEntity(
            motorcycleId = motorcycleId,
            componentName = dlg.componentNameInput,
            activityType = dlg.activityType,
            intervalType = dlg.intervalType,
            intervalKm = intervalKm,
            intervalDays = intervalDays,
            personalTargetKm = personalTargetKm,
            personalTargetDays = personalTargetDays,
            limitKm = limitKm,
            limitDays = limitDays,
            limitSource = if (limitKm != null || limitDays != null) ScheduleSource.CUSTOM else null,
            limitReference = null,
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
