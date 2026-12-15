package com.motorcycletracker.ui.garage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motorcycletracker.R
import com.motorcycletracker.ui.common.RegistrationExpiryDialog
import com.motorcycletracker.ui.common.PlateExpiryDialog
import com.motorcycletracker.ui.common.DocumentExpiryStrip
import com.motorcycletracker.ui.theme.StatusDueContent
import com.motorcycletracker.ui.theme.StatusDueContainer
import com.motorcycletracker.ui.theme.StatusAttentionContent
import com.motorcycletracker.ui.theme.StatusOkContent
import com.motorcycletracker.ui.theme.StatusOverdueContent
import com.motorcycletracker.ui.theme.StatusOverdueContainer
import com.motorcycletracker.ui.theme.StatusUnknownContent
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceComponentTemplateEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelTirePressureEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.FINAL_DRIVE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.model.TIRES_COMPONENT_NAME
import com.motorcycletracker.data.model.TIRE_PRESSURE_COMPONENT_NAME
import com.motorcycletracker.data.repository.EvaluatedScheduleItem
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.seed.TireCatalog
import com.motorcycletracker.data.seed.TireCatalogProduct
import com.motorcycletracker.domain.schedule.DueTrigger
import com.motorcycletracker.domain.schedule.OtherComponentStatusSummary
import com.motorcycletracker.domain.schedule.ScheduleStatus
import com.motorcycletracker.domain.oil.OilChangeEvaluator
import com.motorcycletracker.domain.oil.toScheduleStatus
import com.motorcycletracker.domain.oil.OilChangeStatus
import com.motorcycletracker.domain.oil.OilFilterStatusEvaluator
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluation
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluator
import com.motorcycletracker.domain.notification.RegistrationExpiryStatus
import com.motorcycletracker.domain.tire.TireFitmentRatingMatcher
import com.motorcycletracker.domain.tire.TirePressureConverter
import com.motorcycletracker.ui.common.FinalDriveOilSelector
import com.motorcycletracker.ui.common.finalDriveOilOptions
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MotorcycleDetailScreen(
    viewModel: MotorcycleDetailViewModel,
    onNavigateBack: () -> Unit,
    onEditMotorcycle: (Long) -> Unit,
    onOpenEducationArticle: (String) -> Unit,
    openTireChangeOnLoad: Boolean = false,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val bike = uiState.motorcycle
    LaunchedEffect(openTireChangeOnLoad, bike?.id) {
        if (openTireChangeOnLoad && bike != null) {
            viewModel.openTireChangeDialog()
        }
    }
    var expandedComponentId by remember { mutableStateOf<Long?>(null) }
    var moreMenuExpanded by remember { mutableStateOf(false) }
    var showRegistrationDialog by remember { mutableStateOf(false) }
    var showPlateDialog by remember { mutableStateOf(false) }
    var tirePickerPosition by remember { mutableStateOf<TirePosition?>(null) }
    var manualTireCorrectionPosition by remember { mutableStateOf<TirePosition?>(null) }
    var tireCorrectionFailed by remember { mutableStateOf(false) }
    var expenseDeleteTargetId by remember { mutableStateOf<Long?>(null) }
    var customRuleDeleteTargetId by remember { mutableStateOf<Long?>(null) }
    val registrationExpiry = bike?.let {
        RegistrationExpiryEvaluator.evaluate(
            it.registrationExpiryDate,
            LocalDate.now(ZoneId.of("Asia/Jakarta"))
        )
    }
    val plateExpiry = bike?.let {
        RegistrationExpiryEvaluator.evaluate(
            it.plateExpiryDate,
            LocalDate.now(ZoneId.of("Asia/Jakarta"))
        )
    }
    val engineOilItem = uiState.schedules.firstOrNull { isEngineOil(it.rule) }
    val secondaryComponentTemplate = bike?.modelId
        ?.let(MotorcycleModelCatalog::garageSecondaryComponentTemplate)
    val templateSecondaryItem = secondaryComponentTemplate?.let { template ->
        uiState.schedules.firstOrNull {
            it.rule.componentName.equals(template.componentName, ignoreCase = true) &&
                it.rule.activityType == template.activityType
        }
    }
    val legacySecondaryItem = if (bike?.modelId == null) {
        uiState.schedules.firstOrNull {
            it.rule.componentName.equals("Oil Filter", ignoreCase = true) &&
                it.rule.activityType == ActivityType.REPLACEMENT
        }
    } else {
        null
    }
    val secondaryComponentItem = templateSecondaryItem ?: legacySecondaryItem
    val secondaryComponentKey = secondaryComponentTemplate?.componentKey
        ?: if (legacySecondaryItem != null) "oil_filter" else null
    val secondaryComponentName = when {
        secondaryComponentTemplate != null ->
            localizedComponentName(secondaryComponentTemplate.componentKey, secondaryComponentTemplate.componentName)
        legacySecondaryItem != null ->
            localizedComponentName("oil_filter", legacySecondaryItem.rule.componentName)
        else -> null
    }
    val secondaryComponentStatus = secondaryComponentItem?.let { item ->
        if (secondaryComponentKey == "oil_filter_element" || secondaryComponentKey == "oil_filter") {
            OilFilterStatusEvaluator.evaluate(
                bike?.currentOdometerKm ?: 0,
                item.rule.baselineOdometerKm,
                item.rule.intervalKm
            )
        } else {
            item.evaluation.status
        }
    }
    val tirePressureItem = uiState.schedules.firstOrNull {
        it.rule.componentName.equals(TIRE_PRESSURE_COMPONENT_NAME, ignoreCase = true) &&
            it.rule.activityType == ActivityType.INSPECTION
    }
    val tireEvaluation = uiState.schedules.firstOrNull {
        it.rule.componentName.equals(TIRES_COMPONENT_NAME, ignoreCase = true) &&
            it.rule.activityType == ActivityType.REPLACEMENT
    }
    val otherComponents = uiState.schedules.filterNot {
        isEngineOil(it.rule) || it.rule.id == secondaryComponentItem?.rule?.id
    }
    val otherComponentStatusSummary = OtherComponentStatusSummary.from(
        otherComponents.map { it.evaluation.status }
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    bike?.let { motorcycle ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("detail_bike_header")
                        ) {
                            when (motorcycle.modelId) {
                                MotorcycleModelIds.YAMAHA_VIXION_3C1 -> Image(
                                    painter = painterResource(R.drawable.bike_vixion_illustration),
                                    contentDescription = stringResource(R.string.desc_vixion_photo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                MotorcycleModelIds.HONDA_GENIO_110 -> Image(
                                    painter = painterResource(R.drawable.bike_genio_model),
                                    contentDescription = stringResource(R.string.desc_genio_photo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                else -> Icon(
                                    imageVector = Icons.Default.TwoWheeler,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = motorcycle.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(
                                        R.string.label_odometer_km,
                                        motorcycle.currentOdometerKm
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } ?: Text(stringResource(R.string.title_motorcycle_detail))
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    if (bike != null) {
                        IconButton(
                            onClick = { moreMenuExpanded = true },
                            modifier = Modifier.testTag("btn_motorcycle_more")
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.title_more))
                        }
                        DropdownMenu(
                            expanded = moreMenuExpanded,
                            onDismissRequest = { moreMenuExpanded = false }
                        ) {
                            listOf(
                                DetailTab.VEHICLE_DETAILS to R.string.section_vehicle_details,
                                DetailTab.HISTORY to R.string.section_history,
                                DetailTab.EXPENSES to R.string.section_expenses,
                                DetailTab.ODOMETER to R.string.section_odometer_history
                            ).forEach { (tab, label) ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(label)) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        viewModel.selectTab(tab)
                                    },
                                    modifier = Modifier.testTag("detail_nav_${tab.name}")
                                )
                            }
                            HorizontalDivider()
                            val actions: List<Pair<Int, () -> Unit>> = listOf(
                                R.string.action_correct_odometer to { viewModel.openCorrectionDialog() },
                                R.string.action_log_replacement to { viewModel.openReplacementDialog() },
                                R.string.action_log_inspection to { viewModel.openInspectionDialog() },
                                R.string.action_add_expense to viewModel::openAddExpenseDialog,
                                R.string.action_add_rule to viewModel::openAddRuleDialog
                            )
                            actions.forEachIndexed { index, (label, action) ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(label)) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        action()
                                    },
                                    modifier = Modifier.testTag("detail_action_$index")
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_edit)) },
                                onClick = {
                                    moreMenuExpanded = false
                                    onEditMotorcycle(bike.id)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_delete)) },
                                onClick = {
                                    moreMenuExpanded = false
                                    viewModel.requestDelete()
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (bike == null) {
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("motorcycle_detail_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.selectedTab != DetailTab.SCHEDULES) {
                item {
                    TextButton(
                        onClick = { viewModel.selectTab(DetailTab.SCHEDULES) },
                        modifier = Modifier.testTag("btn_back_to_bike_dashboard")
                    ) {
                        Text(stringResource(R.string.action_back_to_dashboard))
                    }
                }
            }

            when (uiState.selectedTab) {
                DetailTab.SCHEDULES -> {
                    val oilStatus = engineOilItem?.let {
                        evaluateEngineOil(
                            bike = bike,
                            item = it,
                            oilProducts = uiState.oilProducts,
                            preferences = uiState.motorcyclePreferences,
                            manufacturerIntervalKm = manufacturerOilIntervalKm(
                                uiState.motorcycleModel?.manufacturerEngineOilIntervalKm,
                                it
                            ),
                            manufacturerIntervalDays = manufacturerOilIntervalDays(
                                uiState.motorcycleModel?.manufacturerEngineOilIntervalDays,
                                it
                            )
                        ).status
                    } ?: OilChangeStatus.UNKNOWN_BASELINE
                    val secondaryStatus = secondaryComponentStatus
                    val overallStatusDetails = uiState.schedules.map { scheduleItem ->
                        val status = when {
                            engineOilItem?.rule?.id == scheduleItem.rule.id ->
                                oilStatus.toScheduleStatus(scheduleItem.evaluation.status)
                            secondaryComponentItem?.rule?.id == scheduleItem.rule.id ->
                                secondaryStatus ?: scheduleItem.evaluation.status
                            else -> scheduleItem.evaluation.status
                        }
                        scheduleItem to status
                    }
                    val genericOverallStatus = evaluateNonCatalogOverallStatus(
                        modelId = bike.modelId,
                        activeRuleStatuses = overallStatusDetails.map { it.second }
                    )
                    val genericOverallComponent = if (genericOverallStatus != null) {
                        overallStatusDetails.firstOrNull {
                            it.second == genericOverallStatus
                        }?.first
                    } else {
                        null
                    }
                    val genericOverallComponentKey = genericOverallComponent?.rule?.let { rule ->
                        componentTemplate(rule, bike.modelId)?.componentKey ?: rule.componentName
                    }
                    val genericOverallComponentFallback =
                        genericOverallComponent?.rule?.componentName
                    val expandedMainItem = when (expandedComponentId) {
                        engineOilItem?.rule?.id -> engineOilItem?.let { it to true }
                        secondaryComponentItem?.rule?.id ->
                            secondaryComponentItem?.let { it to false }
                        else -> null
                    }
                    item {
                        BikeStatusCard(
                            bike = bike,
                            oilStatus = oilStatus,
                            secondaryStatus = secondaryStatus,
                            oilComponentName = engineOilItem?.rule?.componentName,
                            secondaryComponentName = secondaryComponentName,
                            otherComponentStatusSummary = otherComponentStatusSummary,
                            overallStatusOverride = genericOverallStatus,
                            overallStatusComponentKey = genericOverallComponentKey,
                            overallStatusComponentFallback = genericOverallComponentFallback,
                            onNormalUpdate = viewModel::openNormalUpdateDialog,
                            onOpenComponents = { viewModel.selectTab(DetailTab.COMPONENTS) }
                        )
                    }
                    registrationExpiry
                        ?.takeIf { it.status != RegistrationExpiryStatus.HIDDEN }
                        ?.let { evaluation ->
                            item {
                                DocumentExpiryStrip(
                                    evaluation = evaluation,
                                    soonMessage = R.string.registration_expiry_soon,
                                    overdueMessage = R.string.registration_expiry_overdue,
                                    updateAction = R.string.action_update_registration,
                                    buttonTag = "btn_update_registration",
                                    onUpdate = { showRegistrationDialog = true }
                                )
                            }
                        }
                    plateExpiry
                        ?.takeIf { it.status != RegistrationExpiryStatus.HIDDEN }
                        ?.let { evaluation ->
                            item {
                                DocumentExpiryStrip(
                                    evaluation = evaluation,
                                    soonMessage = R.string.plate_expiry_soon,
                                    overdueMessage = R.string.plate_expiry_overdue,
                                    updateAction = R.string.action_update_plate,
                                    buttonTag = "btn_update_plate_detail",
                                    onUpdate = { showPlateDialog = true }
                                )
                            }
                        }
                    tireEvaluation
                        ?.takeIf {
                            it.evaluation.status == ScheduleStatus.DUE_SOON ||
                                it.evaluation.status == ScheduleStatus.OVERDUE
                        }
                        ?.let { evaluation ->
                            item {
                                TireScheduleWarning(
                                    status = evaluation.evaluation.status,
                                    onLogTireChange = viewModel::openTireChangeDialog
                                )
                            }
                        }
                    item {
                        val hasBothMainItems =
                            engineOilItem != null && secondaryComponentItem != null
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            engineOilItem?.let { item ->
                                MainMaintenanceCard(
                                    item = item,
                                    bike = bike,
                                    preferences = uiState.motorcyclePreferences,
                                    isEngineOil = true,
                                    oilProducts = uiState.oilProducts,
                                    oilCompatibility = uiState.oilCompatibility,
                                    onSelectFinalDriveOil = viewModel::selectFinalDriveOil,
                                    manufacturerIntervalKm = manufacturerOilIntervalKm(
                                        uiState.motorcycleModel?.manufacturerEngineOilIntervalKm,
                                        item
                                    ),
                                    manufacturerIntervalDays = manufacturerOilIntervalDays(
                                        uiState.motorcycleModel?.manufacturerEngineOilIntervalDays,
                                        item
                                    ),
                                    expanded = expandedComponentId == item.rule.id,
                                    modifier = if (hasBothMainItems) {
                                        Modifier.weight(1f).fillMaxHeight()
                                    } else {
                                        Modifier.fillMaxWidth()
                                    },
                                    onToggle = {
                                        expandedComponentId =
                                            if (expandedComponentId == item.rule.id) null else item.rule.id
                                    },
                                    onLogRule = { viewModel.openReplacementDialog(item.rule) },
                                    onEditTier = { rule -> viewModel.openRuleTierDialog(rule) }
                                )
                            }
                            secondaryComponentItem?.let { item ->
                                MainMaintenanceCard(
                                    item = item,
                                    bike = bike,
                                    preferences = uiState.motorcyclePreferences,
                                    isEngineOil = false,
                                    componentKey = secondaryComponentKey,
                                    oilProducts = uiState.oilProducts,
                                    oilCompatibility = uiState.oilCompatibility,
                                    onSelectFinalDriveOil = viewModel::selectFinalDriveOil,
                                    manufacturerIntervalKm = manufacturerOilIntervalKm(
                                        uiState.motorcycleModel?.manufacturerEngineOilIntervalKm,
                                        item
                                    ),
                                    expanded = expandedComponentId == item.rule.id,
                                    modifier = if (hasBothMainItems) {
                                        Modifier.weight(1f).fillMaxHeight()
                                    } else {
                                        Modifier.fillMaxWidth()
                                    },
                                    onToggle = {
                                        expandedComponentId =
                                            if (expandedComponentId == item.rule.id) null else item.rule.id
                                    },
                                    onLogRule = { viewModel.openReplacementDialog(item.rule) },
                                    onEditTier = { rule -> viewModel.openRuleTierDialog(rule) }
                                )
                            }
                        }
                    }
                    expandedMainItem?.let { (scheduleItem, isEngineOil) ->
                        item(key = "main_component_details_${scheduleItem.rule.id}") {
                            MainMaintenanceDetailsPanel(
                                item = scheduleItem,
                                bike = bike,
                                preferences = uiState.motorcyclePreferences,
                                isEngineOil = isEngineOil,
                                installedTires = uiState.motorcycleTires,
                                tireCatalogProducts = uiState.tireCatalogProducts,
                                oilProducts = uiState.oilProducts,
                                oilCompatibility = uiState.oilCompatibility,
                                manufacturerIntervalKm = manufacturerOilIntervalKm(
                                    uiState.motorcycleModel?.manufacturerEngineOilIntervalKm,
                                    scheduleItem
                                ),
                                manufacturerIntervalDays = manufacturerOilIntervalDays(
                                    uiState.motorcycleModel?.manufacturerEngineOilIntervalDays,
                                    scheduleItem
                                ),
                                onLogRule = viewModel::openReplacementDialog,
                                onEditTier = viewModel::openRuleTierDialog,
                                onSelectTire = { position ->
                                    tirePickerPosition = position
                                },
                                onSelectFinalDriveOil = viewModel::selectFinalDriveOil
                            )
                        }
                    }
                    item {
                        TirePressureDashboardCard(
                            item = tirePressureItem,
                            specifications = uiState.tirePressureSpecifications,
                            onLogPressure = viewModel::openTirePressureDialog
                        )
                    }
                    item {
                        Card(
                            onClick = { viewModel.selectTab(DetailTab.COMPONENTS) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_open_components"),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(R.string.section_components),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text("›", style = MaterialTheme.typography.headlineSmall)
                            }
                        }
                    }
                }

                DetailTab.COMPONENTS -> {
                    item {
                        Text(
                            text = stringResource(R.string.section_components),
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.testTag("text_components_title")
                        )
                    }
                    if (otherComponents.isEmpty()) {
                        item {
                            EmptySectionHint(stringResource(R.string.empty_schedules))
                        }
                    } else {
                        items(
                            items = otherComponents.chunked(2),
                            key = { row -> "component_row_${row.first().rule.id}" }
                        ) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { component ->
                                    ComponentSummaryCard(
                                        item = component,
                                        bike = bike,
                                        preferences = uiState.motorcyclePreferences,
                                        installedTires = uiState.motorcycleTires,
                                        tireCatalogProducts = uiState.tireCatalogProducts,
                                        oilProducts = uiState.oilProducts,
                                        oilCompatibility = uiState.oilCompatibility,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        expanded = expandedComponentId == component.rule.id,
                                        onSelectTire = { position ->
                                            tirePickerPosition = position
                                        },
                                        onSelectFinalDriveOil = viewModel::selectFinalDriveOil,
                                        onClick = {
                                            expandedComponentId =
                                                if (expandedComponentId == component.rule.id) null
                                                else component.rule.id
                                        }
                                    )
                                }
                                if (row.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                            row.firstOrNull { it.rule.id == expandedComponentId }?.let { item ->
                                ScheduleRuleCard(
                                    item = item,
                                    specification = componentTemplate(item.rule, bike.modelId),
                                    bike = bike,
                                    preferences = uiState.motorcyclePreferences,
                                    installedTires = uiState.motorcycleTires,
                                    tireCatalogProducts = uiState.tireCatalogProducts,
                                    oilProducts = uiState.oilProducts,
                                    oilCompatibility = uiState.oilCompatibility,
                                    onSelectTire = { position ->
                                        tirePickerPosition = position
                                    },
                                    onSelectFinalDriveOil = viewModel::selectFinalDriveOil,
                                    onLogRule = { rule ->
                                        when {
                                            rule.componentName.equals(TIRES_COMPONENT_NAME, ignoreCase = true) ->
                                                viewModel.openTireChangeDialog()
                                            rule.componentName.equals(TIRE_PRESSURE_COMPONENT_NAME, ignoreCase = true) ->
                                                viewModel.openTirePressureDialog()
                                            rule.activityType == ActivityType.REPLACEMENT ->
                                                viewModel.openReplacementDialog(rule)
                                            else -> viewModel.openInspectionDialog(rule)
                                        }
                                    },
                                    onEditTier = { rule -> viewModel.openRuleTierDialog(rule) },
                                    onDeleteCustomRule = { rule ->
                                        if (rule.source == ScheduleSource.CUSTOM) {
                                            customRuleDeleteTargetId = rule.id
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                DetailTab.VEHICLE_DETAILS -> {
                    item {
                        MotorcycleProfileCard(bike = bike)
                    }
                }

                DetailTab.HISTORY -> {
                    if (uiState.records.isEmpty()) {
                        item {
                            EmptySectionHint(stringResource(R.string.empty_history))
                        }
                    } else {
                        items(
                            items = uiState.records,
                            key = { "rec_${it.record.id}" }
                        ) { item ->
                            MaintenanceHistoryCard(
                                item = item,
                                oilProductName = item.oilProduct?.let { "${it.brand} ${it.productName}" },
                                onLogReplacementFromInspection = {
                                    viewModel.openReplacementFromInspection(item.record)
                                },
                                onEdit = { viewModel.openEditMaintenanceRecord(item.record) },
                                onDelete = { viewModel.deleteMaintenanceRecord(item.record.id) }
                            )
                        }
                    }
                }

                DetailTab.EXPENSES -> {
                    item {
                        ExpenseSummaryCard(totalExpensesIdr = uiState.totalExpensesIdr)
                    }
                    if (uiState.expenses.isEmpty()) {
                        item {
                            EmptySectionHint(stringResource(R.string.empty_expenses))
                        }
                    } else {
                        items(
                            items = uiState.expenses,
                            key = { "exp_${it.id}" }
                        ) { expense ->
                            ExpenseCard(
                                expense = expense,
                                onDelete = { expenseDeleteTargetId = expense.id }
                            )
                        }
                    }
                }

                DetailTab.ODOMETER -> {
                    if (uiState.odometerHistory.isEmpty()) {
                        item {
                            EmptySectionHint(stringResource(R.string.empty_odometer_history))
                        }
                    } else {
                        items(
                            items = uiState.odometerHistory,
                            key = { "odo_${it.id}" }
                        ) { entry ->
                            OdometerHistoryCard(entry = entry)
                        }
                    }
                }
            }
        }
    }

    if (showRegistrationDialog && bike != null) {
        RegistrationExpiryDialog(
            currentExpiryDate = bike.registrationExpiryDate,
            onDismiss = { showRegistrationDialog = false },
            onSave = { isoDate ->
                viewModel.updateRegistrationExpiry(isoDate)
                showRegistrationDialog = false
            }
        )
    }

    if (showPlateDialog && bike != null) {
        PlateExpiryDialog(
            currentExpiryDate = bike.plateExpiryDate,
            onDismiss = { showPlateDialog = false },
            onSave = { isoDate ->
                viewModel.updatePlateExpiry(isoDate)
                showPlateDialog = false
            }
        )
    }

    if (uiState.odometerDialog.mode != OdometerDialogMode.NONE && bike != null) {
        OdometerUpdateDialog(
            state = uiState.odometerDialog,
            currentOdometerKm = bike.currentOdometerKm,
            onKmChange = viewModel::onDialogKmChange,
            onReasonChange = viewModel::onDialogReasonChange,
            onSwitchToCorrection = viewModel::switchDecreaseToCorrection,
            onDismiss = viewModel::dismissOdometerDialog,
            onConfirm = viewModel::submitOdometerDialog
        )
    }

    if (uiState.maintenanceDialog.isOpen) {
        LogMaintenanceDialog(
            state = uiState.maintenanceDialog,
            oilProducts = uiState.oilProducts,
            modelId = bike?.modelId,
            motorcycleModel = uiState.motorcycleModel,
            oilCompatibility = uiState.oilCompatibility,
            onComponentChange = viewModel::onMaintenanceComponentChange,
            onOdometerChange = viewModel::onMaintenanceOdometerChange,
            onPerformedAtChange = viewModel::onMaintenancePerformedAtChange,
            onOutcomeChange = viewModel::onInspectionOutcomeChange,
            onOilProductChange = viewModel::onMaintenanceOilProductChange,
            onExpenseChange = viewModel::onMaintenanceExpenseChange,
            onNotesChange = viewModel::onMaintenanceNotesChange,
            onOpenEducationArticle = onOpenEducationArticle,
            onDismiss = viewModel::dismissMaintenanceDialog,
            onConfirm = viewModel::submitMaintenanceDialog
        )
    }

    if (uiState.tireChangeDialog.isOpen && bike != null) {
        LogTireChangeDialog(
            state = uiState.tireChangeDialog,
            catalog = uiState.tireCatalogProducts,
            onPositionChange = viewModel::onTirePositionSelectionChange,
            onCatalogSelectionChange = viewModel::onTireCatalogSelectionChange,
            onManualInputChange = viewModel::onTireManualInputChange,
            onDotInputChange = viewModel::onTireDotInputChange,
            onDismiss = viewModel::dismissTireChangeDialog,
            onConfirm = viewModel::submitTireChangeDialog
        )
    }

    if (bike != null) {
        tirePickerPosition?.let { position ->
            TireProductPickerDialog(
                initialPosition = position,
                catalog = uiState.tireCatalogProducts,
                onSelectProduct = { selectedPosition, productId ->
                    viewModel.correctInstalledTireFromCatalog(selectedPosition, productId) { saved ->
                        if (saved) {
                            tirePickerPosition = null
                            tireCorrectionFailed = false
                        } else {
                            tireCorrectionFailed = true
                        }
                    }
                },
                onManualEntry = { selectedPosition ->
                    tirePickerPosition = null
                    manualTireCorrectionPosition = selectedPosition
                },
                onDismiss = { tirePickerPosition = null }
            )
        }

        manualTireCorrectionPosition?.let { position ->
            val tire = uiState.motorcycleTires.singleOrNull { it.position == position }
            ManualTireCorrectionDialog(
                position = position,
                initialBrand = tire?.brand.orEmpty(),
                initialModel = tire?.model.orEmpty(),
                initialSize = tire?.tireSize.orEmpty(),
                onSave = { brand, model, size ->
                    viewModel.correctInstalledTireManually(position, brand, model, size) { saved ->
                        if (saved) {
                            manualTireCorrectionPosition = null
                            tireCorrectionFailed = false
                        } else {
                            tireCorrectionFailed = true
                        }
                    }
                },
                onDismiss = { manualTireCorrectionPosition = null }
            )
        }
    }

    if (tireCorrectionFailed) {
        AlertDialog(
            onDismissRequest = { tireCorrectionFailed = false },
            text = { Text(stringResource(R.string.error_tire_correction_failed)) },
            confirmButton = {
                TextButton(onClick = { tireCorrectionFailed = false }) {
                    Text(stringResource(R.string.action_confirm))
                }
            }
        )
    }

    if (uiState.tirePressureDialog.isOpen && bike != null) {
        LogTirePressureDialog(
            state = uiState.tirePressureDialog,
            specifications = uiState.tirePressureSpecifications,
            onPressureChange = viewModel::onTirePressureChange,
            onDismiss = viewModel::dismissTirePressureDialog,
            onConfirm = viewModel::submitTirePressureDialog
        )
    }

    if (uiState.expenseDialog.isOpen) {
        AddExpenseDialog(
            state = uiState.expenseDialog,
            onTitleChange = viewModel::onExpenseTitleChange,
            onAmountChange = viewModel::onExpenseAmountChange,
            onCategoryChange = viewModel::onExpenseCategoryChange,
            onNotesChange = viewModel::onExpenseNotesChange,
            onDismiss = viewModel::dismissExpenseDialog,
            onConfirm = viewModel::submitExpenseDialog
        )
    }

    if (uiState.ruleDialog.isOpen) {
        AddRuleDialog(
            state = uiState.ruleDialog,
            onComponentChange = viewModel::onRuleComponentChange,
            onActivityTypeChange = viewModel::onRuleActivityTypeChange,
            onIntervalTypeChange = viewModel::onRuleIntervalTypeChange,
            onIntervalKmChange = viewModel::onRuleIntervalKmChange,
            onIntervalDaysChange = viewModel::onRuleIntervalDaysChange,
            onPersonalTargetKmChange = viewModel::onRulePersonalTargetKmChange,
            onPersonalTargetDaysChange = viewModel::onRulePersonalTargetDaysChange,
            onLimitKmChange = viewModel::onRuleLimitKmChange,
            onLimitDaysChange = viewModel::onRuleLimitDaysChange,
            onSourceChange = viewModel::onRuleSourceChange,
            onSourceReferenceChange = viewModel::onRuleSourceReferenceChange,
            onDismiss = viewModel::dismissRuleDialog,
            onConfirm = viewModel::submitRuleDialog
        )
    }

    if (uiState.ruleTierDialog.isOpen) {
        RuleTierDialog(
            state = uiState.ruleTierDialog,
            onPersonalTargetKmChange = viewModel::onRuleTierPersonalTargetKmChange,
            onPersonalTargetDaysChange = viewModel::onRuleTierPersonalTargetDaysChange,
            onLimitKmChange = viewModel::onRuleTierLimitKmChange,
            onLimitDaysChange = viewModel::onRuleTierLimitDaysChange,
            onDismiss = viewModel::dismissRuleTierDialog,
            onClear = viewModel::clearRuleTierPreferences,
            onConfirm = viewModel::submitRuleTierDialog
        )
    }

    if (uiState.showDeleteConfirmation && bike != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            title = { Text(stringResource(R.string.dialog_delete_title)) },
            text = { Text(stringResource(R.string.dialog_delete_message, bike.name)) },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmDelete(onNavigateBack) }) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDelete) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
    customRuleDeleteTargetId?.let { ruleId ->
        AlertDialog(
            onDismissRequest = { customRuleDeleteTargetId = null },
            title = { Text(stringResource(R.string.dialog_delete_custom_rule_title)) },
            text = { Text(stringResource(R.string.dialog_delete_custom_rule_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCustomRule(ruleId)
                    customRuleDeleteTargetId = null
                }) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { customRuleDeleteTargetId = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
    expenseDeleteTargetId?.let { expenseId ->
        AlertDialog(
            onDismissRequest = { expenseDeleteTargetId = null },
            title = { Text(stringResource(R.string.dialog_delete_expense_title)) },
            text = { Text(stringResource(R.string.dialog_delete_expense_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteExpense(expenseId)
                    expenseDeleteTargetId = null
                }) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { expenseDeleteTargetId = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun BikeStatusCard(
    bike: MotorcycleEntity,
    oilStatus: OilChangeStatus,
    secondaryStatus: ScheduleStatus?,
    oilComponentName: String?,
    secondaryComponentName: String?,
    otherComponentStatusSummary: OtherComponentStatusSummary,
    overallStatusOverride: ScheduleStatus?,
    overallStatusComponentKey: String?,
    overallStatusComponentFallback: String?,
    onNormalUpdate: () -> Unit,
    onOpenComponents: () -> Unit
) {
    val overallStatusComponentName = if (
        overallStatusOverride != null && overallStatusComponentKey != null
    ) {
        localizedComponentName(
            overallStatusComponentKey,
            overallStatusComponentFallback.orEmpty()
        )
    } else {
        null
    }
    val legacyOverallStatus = when {
        oilStatus == OilChangeStatus.OVERDUE || secondaryStatus == ScheduleStatus.OVERDUE ->
            ScheduleStatus.OVERDUE
        oilStatus == OilChangeStatus.NEED_ATTENTION ->
            ScheduleStatus.DUE_SOON
        oilStatus == OilChangeStatus.NEED_CHANGE || secondaryStatus == ScheduleStatus.DUE_SOON ->
            ScheduleStatus.DUE_SOON
        oilStatus == OilChangeStatus.GOOD && secondaryStatus == ScheduleStatus.OK ->
            ScheduleStatus.OK
        else -> ScheduleStatus.UNKNOWN_BASELINE
    }
    val overallStatus = overallStatusOverride ?: legacyOverallStatus
    val statusMessage = if (overallStatusOverride != null) {
        when (overallStatus) {
            ScheduleStatus.OVERDUE -> stringResource(
                R.string.dashboard_service_overdue,
                overallStatusComponentName.orEmpty()
            )
            ScheduleStatus.NEED_ATTENTION -> stringResource(
                R.string.dashboard_service_attention,
                overallStatusComponentName.orEmpty()
            )
            ScheduleStatus.DUE_SOON -> stringResource(
                R.string.dashboard_service_due,
                overallStatusComponentName.orEmpty()
            )
            ScheduleStatus.OK -> stringResource(R.string.dashboard_service_all_good)
            ScheduleStatus.UNKNOWN_BASELINE -> stringResource(R.string.dashboard_service_unknown)
        }
    } else when {
        oilStatus == OilChangeStatus.OVERDUE -> stringResource(
            R.string.dashboard_service_overdue,
            oilComponentName.orEmpty()
        )
        secondaryStatus == ScheduleStatus.OVERDUE -> stringResource(
            R.string.dashboard_service_overdue,
            secondaryComponentName.orEmpty()
        )
        oilStatus == OilChangeStatus.NEED_ATTENTION -> stringResource(
            R.string.dashboard_service_attention,
            oilComponentName.orEmpty()
        )
        oilStatus == OilChangeStatus.NEED_CHANGE -> stringResource(
            R.string.dashboard_service_due,
            oilComponentName.orEmpty()
        )
        secondaryStatus == ScheduleStatus.DUE_SOON -> stringResource(
            R.string.dashboard_service_due,
            secondaryComponentName.orEmpty()
        )
        overallStatus == ScheduleStatus.OK -> stringResource(R.string.dashboard_service_all_good)
        else -> stringResource(R.string.dashboard_service_unknown)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.section_maintenance_status),
                    style = MaterialTheme.typography.titleMedium
                )
                if (overallStatusOverride == null &&
                    oilStatus == OilChangeStatus.NEED_ATTENTION &&
                    secondaryStatus != ScheduleStatus.OVERDUE
                ) {
                    OilChangeStatusBadge(OilChangeStatus.NEED_ATTENTION)
                } else {
                    ScheduleStatusBadge(
                        status = overallStatus,
                        modifier = Modifier.testTag("detail_overall_status")
                    )
                }
            }
            Text(
                text = stringResource(R.string.label_odometer_km, bike.currentOdometerKm),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.testTag("detail_current_odometer")
            )
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val componentAlerts = buildList {
                if (otherComponentStatusSummary.overdueCount > 0) {
                    add(
                        pluralStringResource(
                            R.plurals.dashboard_other_components_overdue,
                            otherComponentStatusSummary.overdueCount,
                            otherComponentStatusSummary.overdueCount,
                            stringResource(R.string.status_overdue)
                        )
                    )
                }
                if (otherComponentStatusSummary.needAttentionCount > 0) {
                    add(
                        pluralStringResource(
                            R.plurals.dashboard_other_components_need_attention,
                            otherComponentStatusSummary.needAttentionCount,
                            otherComponentStatusSummary.needAttentionCount,
                            stringResource(R.string.oil_status_need_attention)
                        )
                    )
                }
            }
            if (componentAlerts.isNotEmpty()) {
                TextButton(
                    onClick = onOpenComponents,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_other_components_summary")
                ) {
                    Text(componentAlerts.joinToString(separator = " · "))
                }
            }
            Button(
                onClick = onNormalUpdate,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_update_odometer")
            ) {
                Text(stringResource(R.string.action_update_odometer))
            }
        }
    }
}

@Composable
private fun MainMaintenanceCard(
    item: EvaluatedScheduleItem,
    bike: MotorcycleEntity,
    preferences: MotorcyclePreferencesEntity?,
    isEngineOil: Boolean,
    componentKey: String? = null,
    oilProducts: List<OilProductEntity>,
    oilCompatibility: List<com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity>,
    onSelectFinalDriveOil: (String?) -> Unit,
    manufacturerIntervalKm: Int?,
    manufacturerIntervalDays: Int? = null,
    expanded: Boolean,
    modifier: Modifier,
    onToggle: () -> Unit,
    onLogRule: () -> Unit,
    onEditTier: (MaintenanceRuleEntity) -> Unit
) {
    val selectedOil = if (isEngineOil) {
        oilProducts.firstOrNull { it.id == preferences?.preferredOilProductId }
    } else {
        null
    }
    val selectedFinalDriveOil = if (componentKey == "final_drive_oil") {
        oilProducts.firstOrNull {
            it.id == preferences?.preferredFinalDriveOilProductId &&
                it.category == OilCategory.FINAL_DRIVE
        }
    } else {
        null
    }
    val oilEvaluation = if (isEngineOil) {
        evaluateEngineOil(
            bike,
            item,
            oilProducts,
            preferences,
            manufacturerIntervalKm,
            manufacturerIntervalDays
        )
    } else {
        null
    }
    val componentTagSuffix = componentTestTagSuffix(componentKey)
    val status = if (oilEvaluation != null) {
        oilEvaluation.status.toScheduleStatus(item.evaluation.status)
    } else if (componentKey == "oil_filter_element" || componentKey == "oil_filter") {
        OilFilterStatusEvaluator.evaluate(
            bike.currentOdometerKm,
            item.rule.baselineOdometerKm,
            item.rule.intervalKm
        )
    } else {
        item.evaluation.status
    }
    val distanceSinceChange = if (isEngineOil) {
        oilEvaluation?.kilometersSinceChange
    } else {
        item.rule.baselineOdometerKm?.let {
            (bike.currentOdometerKm - it).coerceAtLeast(0)
        }
    }
    val maximumInterval = if (isEngineOil) {
        oilEvaluation?.effectiveMaximumKm
    } else {
        item.rule.intervalKm
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag(
                    if (isEngineOil) "main_component_card_engine_oil"
                    else "main_component_card_$componentTagSuffix"
                ),
            border = BorderStroke(
                if (expanded) 2.dp else 1.dp,
                if (expanded) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.outlineVariant
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (expanded) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    if (isEngineOil) item.rule.componentName
                    else localizedComponentName(componentKey.orEmpty(), item.rule.componentName),
                    style = MaterialTheme.typography.titleSmall,
                    minLines = 1,
                    maxLines = 2
                )
                if (!isEngineOil && isOilFilterComponent(componentKey)) {
                    ComponentArtworkImage(componentKey, "main_card")
                }
                if (oilEvaluation != null) {
                    OilChangeStatusBadge(oilEvaluation.status)
                } else {
                    ScheduleStatusBadge(
                        status = status,
                        modifier = Modifier.testTag("component_status_$componentTagSuffix")
                    )
                }
                if (isEngineOil) {
                    if (selectedOil == null) {
                        Text(
                            stringResource(R.string.dashboard_oil_product_not_selected),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "${selectedOil.brand} ${selectedOil.productName} · ${selectedOil.sae}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                } else {
                    if (componentKey == "final_drive_oil") {
                        FinalDriveOilCardContent(
                            selectedOil = selectedFinalDriveOil,
                            options = finalDriveOilOptions(
                                modelId = bike.modelId,
                                oils = oilProducts,
                                compatibility = oilCompatibility
                            ),
                            selectorTag = "main_card_final_drive_oil_selector",
                            onSelect = onSelectFinalDriveOil
                        )
                    }
                    ScheduleSourceBadge(source = item.rule.source)
                    item.rule.intervalKm?.let { interval ->
                        Text(
                            stringResource(R.string.rule_interval_km, interval),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    item.rule.intervalDays?.let { interval ->
                        Text(
                            stringResource(R.string.rule_interval_days, interval),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    item.rule.personalTargetKm?.let { target ->
                        Text(
                            stringResource(R.string.tier_personal_km, target),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("tier_personal_km_$componentTagSuffix")
                        )
                    }
                    item.rule.personalTargetDays?.let { target ->
                        Text(
                            stringResource(R.string.tier_personal_days, target),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("tier_personal_days_$componentTagSuffix")
                        )
                    }
                    item.rule.limitKm?.let { limit ->
                        Text(
                            stringResource(
                                R.string.tier_limit_km,
                                limit,
                                limitSourceLabel(item.rule.limitSource)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("tier_limit_km_$componentTagSuffix")
                        )
                    }
                    item.rule.limitDays?.let { limit ->
                        Text(
                            stringResource(
                                R.string.tier_limit_days,
                                limit,
                                limitSourceLabel(item.rule.limitSource)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("tier_limit_days_$componentTagSuffix")
                        )
                    }
                }
                val progress = distanceSinceChange?.let { distance ->
                    maximumInterval?.takeIf { it > 0 }?.let { distance.toFloat() / it }
                }
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = oilEvaluation?.let { oilChangeStatusColor(it.status) } ?: statusColor(status),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
                if (distanceSinceChange != null && maximumInterval != null) {
                    Text(
                        stringResource(R.string.dashboard_distance_since_change, distanceSinceChange),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = onLogRule,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(
                            if (isEngineOil) "btn_primary_replace_engine_oil"
                            else "btn_primary_replace_$componentTagSuffix"
                        ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Text(
                        stringResource(
                            when {
                                isEngineOil -> R.string.action_log_engine_oil
                                componentKey == "oil_filter_element" || componentKey == "oil_filter" ->
                                    R.string.action_log_oil_filter
                                else -> R.string.action_log_replacement
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                TextButton(
                    onClick = onToggle,
                    modifier = Modifier.testTag(
                        if (isEngineOil) "main_component_more_engine_oil"
                        else "main_component_more_$componentTagSuffix"
                    )
                ) {
                    Text(
                        stringResource(
                            if (expanded) R.string.action_collapse else R.string.title_more
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun MainMaintenanceDetailsPanel(
    item: EvaluatedScheduleItem,
    bike: MotorcycleEntity,
    preferences: MotorcyclePreferencesEntity?,
    isEngineOil: Boolean,
    installedTires: List<MotorcycleTireEntity>,
    tireCatalogProducts: List<com.motorcycletracker.data.seed.TireCatalogProduct>,
    oilProducts: List<OilProductEntity>,
    oilCompatibility: List<com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity>,
    manufacturerIntervalKm: Int?,
    manufacturerIntervalDays: Int?,
    onLogRule: (MaintenanceRuleEntity) -> Unit,
    onEditTier: (MaintenanceRuleEntity) -> Unit,
    onSelectTire: (TirePosition) -> Unit,
    onSelectFinalDriveOil: (String?) -> Unit
) {
    val componentKey = componentTemplate(item.rule, bike.modelId)?.componentKey
        ?: if (
            bike.modelId == null &&
            item.rule.componentName.equals("Oil Filter", ignoreCase = true)
        ) {
            "oil_filter"
        } else {
            null
        }
    val selectedOil = if (isEngineOil) {
        oilProducts.firstOrNull { it.id == preferences?.preferredOilProductId }
    } else {
        null
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(
                if (isEngineOil) "main_component_details_engine_oil"
                else "main_component_details_${componentTestTagSuffix(componentKey)}"
            ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isEngineOil) {
                preferences?.personalOilTargetKm?.let { targetKm ->
                    Text(
                        stringResource(R.string.dashboard_oil_personal_target, targetKm),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                selectedOil?.let {
                    OilProductDetails(it)
                    OilChangeRecommendations(
                        bike = bike,
                        item = item,
                        oil = it,
                        personalOilTargetKm = preferences?.personalOilTargetKm,
                        manufacturerIntervalKm = manufacturerIntervalKm,
                        manufacturerIntervalDays = manufacturerIntervalDays
                    )
                } ?: Text(
                    stringResource(R.string.dashboard_oil_product_not_selected),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (componentKey == "oil_filter_element" || componentKey == "oil_filter") {
                ComponentArtworkImage(componentKey, "main_panel")
            }

            ScheduleRuleCard(
                item = item,
                specification = componentTemplate(item.rule, bike.modelId),
                bike = bike,
                preferences = preferences,
                installedTires = installedTires,
                tireCatalogProducts = tireCatalogProducts,
                oilProducts = oilProducts,
                oilCompatibility = oilCompatibility,
                onSelectTire = onSelectTire,
                onSelectFinalDriveOil = onSelectFinalDriveOil,
                onLogRule = onLogRule,
                onEditTier = onEditTier
            )
        }
    }
}

@Composable
private fun OilProductDetails(oil: OilProductEntity) {
    val context = LocalContext.current
    val drawableId = remember(oil.imageResourceName) {
        context.resources.getIdentifier(oil.imageResourceName, "drawable", context.packageName)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (drawableId != 0) {
                Image(
                    painter = painterResource(drawableId),
                    contentDescription = "${oil.brand} ${oil.productName}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "${oil.brand} ${oil.productName}",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    stringResource(R.string.label_oil_spec, oil.sae, oil.api, oil.jaso),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    stringResource(R.string.label_oil_base, oil.baseOil, oil.packaging),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun OilChangeRecommendations(
    bike: MotorcycleEntity,
    item: EvaluatedScheduleItem,
    oil: OilProductEntity,
    personalOilTargetKm: Int?,
    manufacturerIntervalKm: Int?,
    manufacturerIntervalDays: Int?
) {
    val genericLimit = OilChangeEvaluator.genericLimitFor(oil.baseOil)
    manufacturerIntervalKm?.let { manufacturerKm ->
        val limitSource = stringResource(
            when {
                oil.oilMaxKm != null -> R.string.source_brand
                genericLimit != null -> R.string.source_generic
                else -> R.string.source_manufacturer
            }
        )
        val limitKm = oil.oilMaxKm ?: genericLimit?.maximumKm ?: manufacturerKm
        val personalTargetKm = personalOilTargetKm
        Text(
            if (personalTargetKm == null) {
                stringResource(
                    R.string.dashboard_oil_recommendations_without_personal,
                    stringResource(R.string.source_manufacturer),
                    manufacturerKm,
                    limitSource,
                    limitKm
                )
            } else {
                stringResource(
                    R.string.dashboard_oil_recommendations,
                    stringResource(R.string.source_manufacturer),
                    manufacturerKm,
                    stringResource(R.string.source_personal),
                    personalTargetKm,
                    limitSource,
                    limitKm
                )
            },
            style = MaterialTheme.typography.bodySmall
        )
    }
    val effectiveMaximumDays = listOfNotNull(
        genericLimit?.maximumDays,
        manufacturerIntervalDays
    ).minOrNull()
    effectiveMaximumDays?.let { maximumDays ->
        val timeLimitSource = if (
            manufacturerIntervalDays != null &&
            (genericLimit == null || manufacturerIntervalDays <= genericLimit.maximumDays)
        ) {
            R.string.source_manufacturer
        } else {
            R.string.source_generic
        }
        Text(
            stringResource(
                R.string.dashboard_oil_time_limit,
                stringResource(timeLimitSource),
                maximumDays
            ),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun TireScheduleWarning(
    status: ScheduleStatus,
    onLogTireChange: () -> Unit
) {
    val isOverdue = status == ScheduleStatus.OVERDUE
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (isOverdue) StatusOverdueContainer else StatusDueContainer,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
            .testTag("dashboard_tires_warning"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(
                if (isOverdue) R.string.dashboard_tires_overdue
                else R.string.dashboard_tires_due_soon
            ),
            color = if (isOverdue) StatusOverdueContent else StatusDueContent,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = onLogTireChange,
            modifier = Modifier.testTag("btn_log_tire_change_warning")
        ) {
            Text(stringResource(R.string.action_log_tire_change))
        }
    }
}

@Composable
private fun TirePressureDashboardCard(
    item: EvaluatedScheduleItem?,
    specifications: List<MotorcycleModelTirePressureEntity>,
    onLogPressure: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_tire_pressure_card"),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.section_tire_pressure), style = MaterialTheme.typography.titleMedium)
                ScheduleStatusBadge(status = item?.evaluation?.status ?: ScheduleStatus.UNKNOWN_BASELINE)
            }
            val scheduleItem = item
            val rule = scheduleItem?.rule
            if (scheduleItem == null || rule == null) {
                Text(
                    stringResource(R.string.dashboard_tire_pressure_last_check_unknown),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("dashboard_tire_pressure_last_check_unknown")
                )
                Text(
                    stringResource(R.string.dashboard_tire_pressure_remaining_unknown),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("dashboard_tire_pressure_remaining_unknown")
                )
            } else {
                ScheduleSourceBadge(source = rule.source)
                rule.intervalKm?.let {
                    Text(stringResource(R.string.dashboard_tire_pressure_interval, it))
                }
                rule.baselineOdometerKm?.let {
                    Text(stringResource(R.string.dashboard_tire_pressure_last_check, it))
                } ?: Text(
                    stringResource(R.string.dashboard_tire_pressure_last_check_unknown),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("dashboard_tire_pressure_last_check_unknown")
                )
                scheduleItem.evaluation.remainingKm?.let {
                    Text(stringResource(R.string.dashboard_tire_pressure_remaining, it))
                } ?: Text(
                    stringResource(R.string.dashboard_tire_pressure_remaining_unknown),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("dashboard_tire_pressure_remaining_unknown")
                )
            }
            TextButton(
                onClick = onLogPressure,
                modifier = Modifier.testTag("btn_log_tire_pressure")
            ) {
                Text(stringResource(R.string.action_log_tire_pressure))
            }
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.testTag("btn_tire_pressure_more")
            ) {
                Text(stringResource(if (expanded) R.string.action_collapse else R.string.title_more))
            }
            if (expanded) {
                Text(
                    stringResource(R.string.dashboard_tire_pressure_specification_title),
                    style = MaterialTheme.typography.titleSmall
                )
                if (specifications.isEmpty()) {
                    Text(
                        stringResource(R.string.dashboard_tire_pressure_no_specs),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                specifications.sortedBy { it.loadMinKg ?: Int.MIN_VALUE }.forEach { specification ->
                    val loadDescription = when {
                        specification.sameForSoloAndPassenger ->
                            stringResource(R.string.dashboard_tire_pressure_solo_and_passenger)
                        specification.loadMinKg == null || specification.loadMaxKg == null ->
                            stringResource(R.string.dashboard_tire_pressure_all_loads)
                        else -> stringResource(
                            R.string.dashboard_tire_pressure_load_range,
                            specification.loadMinKg,
                            specification.loadMaxKg
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.testTag("tire_pressure_spec_${specification.id}")
                    ) {
                        Text(loadDescription, style = MaterialTheme.typography.labelMedium)
                        Text(
                            stringResource(
                                R.string.dashboard_tire_pressure_values,
                                stringResource(
                                    R.string.label_tire_pressure_kpa_psi,
                                    specification.frontPressureKpa,
                                    TirePressureConverter.psiFromKpa(
                                        specification.frontPressureKpa
                                    )
                                ),
                                stringResource(
                                    R.string.label_tire_pressure_kpa_psi,
                                    specification.rearPressureKpa,
                                    TirePressureConverter.psiFromKpa(
                                        specification.rearPressureKpa
                                    )
                                )
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        ScheduleSourceBadge(source = specification.source)
                        Text(specification.sourceReference, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun isEngineOil(rule: MaintenanceRuleEntity): Boolean =
    rule.componentName.equals("Engine Oil", ignoreCase = true) &&
        rule.activityType == ActivityType.REPLACEMENT

private fun componentTestTagSuffix(componentKey: String?): String =
    when (componentKey) {
        "oil_filter_element", "oil_filter" -> "oil_filter"
        null -> "component"
        else -> componentKey
    }

private fun isOilFilterComponent(componentKey: String?): Boolean =
    componentKey == "oil_filter_element" || componentKey == "oil_filter"

private fun evaluateEngineOil(
    bike: MotorcycleEntity,
    item: EvaluatedScheduleItem,
    oilProducts: List<OilProductEntity>,
    preferences: MotorcyclePreferencesEntity?,
    manufacturerIntervalKm: Int?,
    manufacturerIntervalDays: Int?
) = oilProducts.firstOrNull { it.id == preferences?.preferredOilProductId }.let { oil ->
    OilChangeEvaluator.evaluate(
        currentOdometerKm = bike.currentOdometerKm,
        lastChangeOdometerKm = item.rule.baselineOdometerKm,
        personalTargetKm = preferences?.personalOilTargetKm,
        manufacturerIntervalKm = manufacturerIntervalKm,
        manufacturerIntervalDays = manufacturerIntervalDays,
        productMaximumKm = oil?.oilMaxKm,
        baseOil = oil?.baseOil,
        baselineDateEpochMillis = item.rule.baselineDateEpochMillis
    )
}

private fun manufacturerOilIntervalKm(
    modelIntervalKm: Int?,
    item: EvaluatedScheduleItem
): Int? = modelIntervalKm
    ?: item.rule.intervalKm?.takeIf {
        item.rule.source == com.motorcycletracker.data.model.ScheduleSource.MANUFACTURER
    }

private fun manufacturerOilIntervalDays(
    modelIntervalDays: Int?,
    item: EvaluatedScheduleItem
): Int? = modelIntervalDays
    ?: item.rule.intervalDays?.takeIf {
        item.rule.source == com.motorcycletracker.data.model.ScheduleSource.MANUFACTURER
    }

private fun oilChangeStatusColor(status: OilChangeStatus): Color = when (status) {
    OilChangeStatus.GOOD -> StatusOkContent
    OilChangeStatus.NEED_CHANGE -> StatusDueContent
    OilChangeStatus.NEED_ATTENTION -> StatusAttentionContent
    OilChangeStatus.OVERDUE -> StatusOverdueContent
    OilChangeStatus.UNKNOWN_BASELINE -> StatusUnknownContent
}

@Composable
private fun statusColor(status: ScheduleStatus): Color = when (status) {
    ScheduleStatus.OK -> StatusOkContent
    ScheduleStatus.NEED_ATTENTION -> StatusAttentionContent
    ScheduleStatus.DUE_SOON -> StatusDueContent
    ScheduleStatus.OVERDUE -> StatusOverdueContent
    ScheduleStatus.UNKNOWN_BASELINE -> StatusUnknownContent
}

private fun statusLabel(status: ScheduleStatus): Int = when (status) {
    ScheduleStatus.OK -> R.string.status_ok
    ScheduleStatus.NEED_ATTENTION -> R.string.oil_status_need_attention
    ScheduleStatus.DUE_SOON -> R.string.status_due_soon
    ScheduleStatus.OVERDUE -> R.string.status_overdue
    ScheduleStatus.UNKNOWN_BASELINE -> R.string.status_unknown_baseline
}

@Composable
private fun limitSourceLabel(source: ScheduleSource?): String = when (source) {
    ScheduleSource.MANUFACTURER -> stringResource(R.string.source_manufacturer)
    ScheduleSource.GENERIC -> stringResource(R.string.source_generic)
    ScheduleSource.CUSTOM -> stringResource(R.string.source_custom)
    null -> stringResource(R.string.source_custom)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MotorcycleProfileCard(
    bike: MotorcycleEntity
) {
    val details = buildList {
        add(bike.brand)
        add(bike.model)
        bike.year?.let { add(it.toString()) }
        bike.variant?.let { add(it) }
    }.joinToString(" • ")

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusBadge(
                    text = stringResource(
                        if (bike.isVariantConfirmed) R.string.badge_variant_confirmed else R.string.badge_variant_unconfirmed
                    ),
                    containerColor = if (bike.isVariantConfirmed) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    contentColor = if (bike.isVariantConfirmed) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    }
                )
                if (bike.hasUnknownServiceHistory) {
                    StatusBadge(
                        text = stringResource(R.string.badge_unknown_history),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            bike.notes?.let { noteText ->
                Text(
                    text = noteText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InstalledTirePositionSummary(
    bike: MotorcycleEntity,
    installedTires: List<MotorcycleTireEntity>,
    catalogProducts: List<com.motorcycletracker.data.seed.TireCatalogProduct>,
    position: TirePosition,
    tagPrefix: String
) {
    val recordedTire = installedTires.singleOrNull {
        it.motorcycleId == bike.id && it.position == position
    }
    val product = TireFitmentRatingMatcher.matchProduct(
        bike,
        position,
        installedTires,
        catalogProducts
    )
    val recordedName = if (recordedTire != null) {
        listOfNotNull(recordedTire.brand, recordedTire.model)
            .filter(String::isNotBlank)
            .joinToString(" ")
    } else ""
    val productName = product?.let { "${it.brand} ${it.model}" }
        ?: recordedName.ifBlank { stringResource(R.string.label_unknown) }
    val positionLabel = stringResource(
        if (position == TirePosition.FRONT) R.string.position_front else R.string.position_rear
    )
    val content = @Composable {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (product != null) {
                CatalogArtworkImage(
                    resourceName = product.imageResourceName,
                    contentDescription = productName,
                    testTag = "${tagPrefix}_tire_image_${position.name.lowercase()}",
                    size = 44.dp
                )
            } else {
                Spacer(modifier = Modifier.size(44.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(positionLabel, style = MaterialTheme.typography.labelSmall)
                Text(
                    productName,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
    content()
}

@Composable
private fun CatalogArtworkImage(
    resourceName: String,
    contentDescription: String,
    testTag: String,
    size: androidx.compose.ui.unit.Dp
) {
    val context = LocalContext.current
    val drawableId = remember(resourceName) {
        context.resources.getIdentifier(resourceName, "drawable", context.packageName)
    }
    if (drawableId != 0) {
        Image(
            painter = painterResource(drawableId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp))
                .testTag(testTag)
        )
    } else {
        Icon(
            imageVector = Icons.Default.Build,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(size).testTag(testTag)
        )
    }
}

@Composable
private fun ComponentArtworkImage(componentKey: String?, tagPrefix: String) {
    val resourceName = componentArtworkResourceName(componentKey) ?: return
    val context = LocalContext.current
    val drawableId = remember(resourceName) {
        context.resources.getIdentifier(resourceName, "drawable", context.packageName)
    }
    val suffix = componentTestTagSuffix(componentKey)
    val contentDescription = localizedComponentName(componentKey.orEmpty(), componentKey.orEmpty())
    when (val artwork = resolveComponentArtwork(drawableId)) {
        is ComponentArtwork.Drawable -> Image(
            painter = painterResource(artwork.resourceId),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .testTag("component_image_${tagPrefix}_$suffix")
        )
        ComponentArtwork.NeutralIcon -> Icon(
            imageVector = Icons.Default.Build,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(48.dp)
                .testTag("component_image_fallback_${tagPrefix}_$suffix")
        )
    }
}

@Composable
private fun FinalDriveOilCardContent(
    selectedOil: OilProductEntity?,
    options: List<com.motorcycletracker.ui.common.FinalDriveOilOption>,
    selectorTag: String,
    onSelect: (String?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (selectedOil == null) {
            Text(
                stringResource(R.string.dashboard_oil_product_not_selected),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CatalogArtworkImage(
                    resourceName = selectedOil.imageResourceName,
                    contentDescription = "${selectedOil.brand} ${selectedOil.productName}",
                    testTag = "${selectorTag}_image",
                    size = 44.dp
                )
                Text(
                    "${selectedOil.brand} ${selectedOil.productName}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        FinalDriveOilSelector(
            selectedOil = selectedOil,
            options = options,
            testTag = selectorTag,
            onSelect = onSelect,
            actionLabelResource = R.string.action_choose_oil
        )
    }
}

@Composable
private fun ComponentSummaryCard(
    item: EvaluatedScheduleItem,
    bike: MotorcycleEntity,
    preferences: MotorcyclePreferencesEntity?,
    installedTires: List<MotorcycleTireEntity>,
    tireCatalogProducts: List<com.motorcycletracker.data.seed.TireCatalogProduct>,
    oilProducts: List<OilProductEntity>,
    oilCompatibility: List<com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity>,
    modifier: Modifier = Modifier,
    expanded: Boolean,
    onSelectTire: (TirePosition) -> Unit,
    onSelectFinalDriveOil: (String?) -> Unit,
    onClick: () -> Unit
) {
    val componentKey = componentTemplate(item.rule, bike.modelId)?.componentKey
    val isTires = item.rule.componentName.equals(TIRES_COMPONENT_NAME, ignoreCase = true)
    val isFinalDriveOil =
        item.rule.componentName.equals(FINAL_DRIVE_OIL_COMPONENT_NAME, ignoreCase = true)
    val selectedFinalDriveOil = oilProducts.firstOrNull {
        it.id == preferences?.preferredFinalDriveOilProductId &&
            it.category == OilCategory.FINAL_DRIVE
    }
    val finalDriveOptions = finalDriveOilOptions(
        modelId = bike.modelId,
        oils = oilProducts,
        compatibility = oilCompatibility
    )
    Card(
        onClick = onClick,
        modifier = modifier.testTag("component_${item.rule.id}"),
        border = BorderStroke(
            if (expanded) 2.dp else 1.dp,
            if (expanded) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (expanded) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isTires) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.rule.componentName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    ScheduleStatusBadge(
                        status = item.evaluation.status,
                        modifier = Modifier.testTag("component_status_${item.rule.id}")
                    )
                }
            } else {
                Text(
                    text = item.rule.componentName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when {
                isTires -> Unit
                isFinalDriveOil -> FinalDriveOilCardContent(
                    selectedOil = selectedFinalDriveOil,
                    options = finalDriveOptions,
                    selectorTag = "component_card_final_drive_oil_selector",
                    onSelect = onSelectFinalDriveOil
                )
                isOilFilterComponent(componentKey) -> ComponentArtworkImage(componentKey, "component_card")
            }
            if (!isTires) {
                ScheduleStatusBadge(
                    status = item.evaluation.status,
                    modifier = Modifier.testTag("component_status_${item.rule.id}")
                )
            }
            Text(
                stringResource(
                    if (expanded) R.string.action_collapse else R.string.title_more
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("component_more_${item.rule.id}")
            )
        }
    }
}

@Composable
private fun EmptySectionHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleRuleCard(
    item: EvaluatedScheduleItem,
    specification: MaintenanceComponentTemplateEntity?,
    bike: MotorcycleEntity,
    preferences: MotorcyclePreferencesEntity?,
    installedTires: List<MotorcycleTireEntity>,
    tireCatalogProducts: List<com.motorcycletracker.data.seed.TireCatalogProduct>,
    oilProducts: List<OilProductEntity>,
    oilCompatibility: List<com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity>,
    onSelectTire: (TirePosition) -> Unit,
    onSelectFinalDriveOil: (String?) -> Unit,
    onLogRule: (MaintenanceRuleEntity) -> Unit,
    onEditTier: (MaintenanceRuleEntity) -> Unit,
    onDeleteCustomRule: (MaintenanceRuleEntity) -> Unit = {}
) {
    val rule = item.rule
    val eval = item.evaluation
    val componentKey = specification?.componentKey
    val isTires = rule.componentName.equals(TIRES_COMPONENT_NAME, ignoreCase = true)
    val isFinalDriveOil = rule.componentName.equals(
        FINAL_DRIVE_OIL_COMPONENT_NAME,
        ignoreCase = true
    )
    val selectedFinalDriveOil = oilProducts.firstOrNull {
        it.id == preferences?.preferredFinalDriveOilProductId &&
            it.category == OilCategory.FINAL_DRIVE
    }
    val finalDriveOptions = finalDriveOilOptions(
        modelId = bike.modelId,
        oils = oilProducts,
        compatibility = oilCompatibility
    )

    val intervalText = when (rule.intervalType) {
        IntervalType.DISTANCE -> stringResource(R.string.rule_interval_km, rule.intervalKm ?: 0)
        IntervalType.TIME -> stringResource(R.string.rule_interval_days, rule.intervalDays ?: 0)
        IntervalType.HYBRID -> stringResource(
            R.string.rule_interval_hybrid,
            rule.intervalKm ?: 0,
            rule.intervalDays ?: 0
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rule.componentName,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                ScheduleStatusBadge(
                    status = eval.status,
                    modifier = Modifier.testTag("component_status_${rule.id}")
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isTires) ScheduleSourceBadge(source = rule.source)
                StatusBadge(
                    text = stringResource(
                        if (rule.activityType == ActivityType.REPLACEMENT) {
                            R.string.activity_replacement
                        } else {
                            R.string.activity_inspection
                        }
                    ),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (rule.intervalType == IntervalType.HYBRID && eval.status != ScheduleStatus.UNKNOWN_BASELINE) {
                    val triggerRes = when (eval.dueTrigger) {
                        DueTrigger.DISTANCE -> R.string.due_trigger_distance
                        DueTrigger.TIME -> R.string.due_trigger_time
                        DueTrigger.BOTH -> R.string.due_trigger_both
                        DueTrigger.NONE -> null
                    }
                    triggerRes?.let { res ->
                        StatusBadge(
                            text = stringResource(res),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when {
                isTires -> {
                    InstalledTirePositionSummary(
                        bike = bike,
                        installedTires = installedTires,
                        catalogProducts = tireCatalogProducts,
                        position = TirePosition.FRONT,
                        tagPrefix = "component_panel"
                    )
                    InstalledTirePositionSummary(
                        bike = bike,
                        installedTires = installedTires,
                        catalogProducts = tireCatalogProducts,
                        position = TirePosition.REAR,
                        tagPrefix = "component_panel"
                    )
                    Button(
                        onClick = { onSelectTire(TirePosition.FRONT) },
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("component_panel_btn_select_tire")
                    ) {
                        Text(stringResource(R.string.action_choose_tire))
                    }
                }
                isFinalDriveOil -> FinalDriveOilCardContent(
                    selectedOil = selectedFinalDriveOil,
                    options = finalDriveOptions,
                    selectorTag = "component_panel_final_drive_oil_selector",
                    onSelect = onSelectFinalDriveOil
                )
                isOilFilterComponent(componentKey) -> ComponentArtworkImage(componentKey, "component_panel")
            }

            specification?.specificationText?.takeIf { it.isNotBlank() }?.let { text ->
                Column(
                    modifier = Modifier.testTag("component_specification"),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        stringResource(R.string.label_component_specification),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(text, style = MaterialTheme.typography.bodySmall)
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = intervalText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    rule.personalTargetKm?.let { target ->
                        Text(
                            text = stringResource(R.string.tier_personal_km, target),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("tier_personal_km_${rule.id}")
                        )
                    }
                    rule.personalTargetDays?.let { target ->
                        Text(
                            text = stringResource(R.string.tier_personal_days, target),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("tier_personal_days_${rule.id}")
                        )
                    }
                    rule.limitKm?.let { limit ->
                        Text(
                            text = stringResource(
                                R.string.tier_limit_km,
                                limit,
                                limitSourceLabel(rule.limitSource)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("tier_limit_km_${rule.id}")
                        )
                    }
                    rule.limitDays?.let { limit ->
                        Text(
                            text = stringResource(
                                R.string.tier_limit_days,
                                limit,
                                limitSourceLabel(rule.limitSource)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("tier_limit_days_${rule.id}")
                        )
                    }

                    if (eval.status == ScheduleStatus.UNKNOWN_BASELINE &&
                        eval.nextDueKm == null &&
                        eval.nextDueDate == null
                    ) {
                        Text(
                            text = stringResource(R.string.rule_unknown_baseline_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        eval.nextDueKm?.let { dueKm ->
                            Text(
                                text = stringResource(R.string.rule_next_due_km, dueKm),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        eval.nextDueDate?.let { dueDate ->
                            Text(
                                text = stringResource(R.string.rule_next_due_date, dueDate.toString()),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isEngineOil(rule)) {
                        TextButton(
                            onClick = { onEditTier(rule) },
                            modifier = Modifier.testTag("btn_edit_tier_${rule.id}")
                        ) {
                            Text(stringResource(R.string.action_edit_tier))
                        }
                    }
                    TextButton(
                        onClick = { onLogRule(rule) },
                        modifier = Modifier.testTag("btn_log_rule_${rule.id}")
                    ) {
                        Text(stringResource(R.string.action_log_now))
                    }
                    if (rule.source == ScheduleSource.CUSTOM) {
                        TextButton(
                            onClick = { onDeleteCustomRule(rule) },
                            modifier = Modifier.testTag("btn_delete_custom_rule_${rule.id}")
                        ) {
                            Text(stringResource(R.string.action_delete))
                        }
                    }
                }
            }

            (specification?.sourceReference ?: rule.sourceReference)
                ?.takeIf(String::isNotBlank)
                ?.let { ref ->
                Text(
                    text = stringResource(R.string.label_source, ref),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("component_specification_source")
                )
            }
        }
    }
}

internal fun componentTemplate(
    rule: MaintenanceRuleEntity,
    modelId: String?
): MaintenanceComponentTemplateEntity? =
    MotorcycleModelCatalog.templates.firstOrNull { template ->
        template.modelId == modelId &&
            template.componentName == rule.componentName &&
            template.activityType == rule.activityType
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MaintenanceHistoryCard(
    item: MaintenanceRecordWithExpense,
    oilProductName: String?,
    onLogReplacementFromInspection: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val record = item.record
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.componentName,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.label_odometer_km, record.odometerKm),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusBadge(
                    text = stringResource(
                        if (record.activityType == ActivityType.REPLACEMENT) {
                            R.string.activity_replacement
                        } else {
                            R.string.activity_inspection
                        }
                    ),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                record.inspectionOutcome?.let { outcome ->
                    InspectionOutcomeBadge(outcome = outcome)
                }
                item.linkedExpenseIdr?.let { amount ->
                    StatusBadge(
                        text = formatIdr(amount),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            Text(
                text = formatEpochDateTime(record.performedAtEpochMillis),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            oilProductName?.let { name ->
                Text(
                    text = stringResource(R.string.history_oil_product, name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            record.notes?.let { notes ->
                Text(text = notes, style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("btn_edit_record_${record.id}")
                ) {
                    Text(stringResource(R.string.action_edit))
                }
                TextButton(
                    onClick = { showDeleteConfirmation = true },
                    modifier = Modifier.testTag("btn_delete_record_${record.id}")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            }

            if (showDeleteConfirmation) {
                AlertDialog(
                    onDismissRequest = { showDeleteConfirmation = false },
                    title = { Text(stringResource(R.string.dialog_delete_record_title)) },
                    text = { Text(stringResource(R.string.dialog_delete_record_message)) },
                    confirmButton = {
                        TextButton(onClick = {
                            showDeleteConfirmation = false
                            onDelete()
                        }) {
                            Text(stringResource(R.string.action_delete))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteConfirmation = false }) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    }
                )
            }

            if (record.activityType == ActivityType.INSPECTION &&
                record.inspectionOutcome == InspectionOutcome.REPLACE_REQUIRED
            ) {
                TextButton(
                    onClick = onLogReplacementFromInspection,
                    modifier = Modifier.testTag("btn_replace_from_inspection_${record.id}")
                ) {
                    Text(stringResource(R.string.action_log_replacement_separately))
                }
            }
        }
    }
}

@Composable
private fun ExpenseSummaryCard(totalExpensesIdr: Long) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_total_spent),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Text(
                text = formatIdr(totalExpensesIdr),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.testTag("text_total_expenses_idr")
            )
        }
    }
}

@Composable
private fun ExpenseCard(
    expense: ExpenseEntity,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(text = expense.title, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(
                        text = expense.category,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (expense.maintenanceRecordId != null) {
                        StatusBadge(
                            text = stringResource(R.string.label_expense_linked_maintenance),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Text(
                    text = formatEpochDateTime(expense.incurredAtEpochMillis),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                expense.notes?.let { notes ->
                    Text(text = notes, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatIdr(expense.amountIdr),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.action_delete)
                    )
                }
            }
        }
    }
}

@Composable
private fun OdometerHistoryCard(entry: OdometerEntryEntity) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (entry.isCorrection && entry.previousReadingKm != null) {
                        stringResource(
                            R.string.audit_previous_to_new,
                            entry.previousReadingKm,
                            entry.readingKm
                        )
                    } else {
                        stringResource(R.string.label_odometer_km, entry.readingKm)
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                if (entry.isCorrection) {
                    StatusBadge(
                        text = stringResource(R.string.audit_correction_badge),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Text(
                text = formatEpochDateTime(entry.recordedAtEpochMillis),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            entry.correctionReason?.let { reason ->
                Text(
                    text = stringResource(R.string.audit_reason_prefix, reason),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
