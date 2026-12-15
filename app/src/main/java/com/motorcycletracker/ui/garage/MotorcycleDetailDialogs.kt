package com.motorcycletracker.ui.garage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.motorcycletracker.R
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.ENGINE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.FINAL_DRIVE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelTirePressureEntity
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.seed.TireCatalogProduct
import com.motorcycletracker.data.seed.fitmentSizeFor
import com.motorcycletracker.domain.oil.OilCompatibilityEvaluator
import com.motorcycletracker.domain.schedule.RuleValidationError
import com.motorcycletracker.domain.tire.TirePressureConverter
import com.motorcycletracker.ui.education.EducationArticleIds
import com.motorcycletracker.ui.education.EducationArticleLink
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

private val SERVICE_DATE_ZONE = ZoneId.of("Asia/Jakarta")

private fun serviceDatePickerMillis(epochMillis: Long): Long =
    Instant.ofEpochMilli(epochMillis)
        .atZone(SERVICE_DATE_ZONE)
        .toLocalDate()
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()

private fun serviceDateEpochMillis(datePickerMillis: Long): Long =
    Instant.ofEpochMilli(datePickerMillis)
        .atZone(ZoneOffset.UTC)
        .toLocalDate()
        .atStartOfDay(SERVICE_DATE_ZONE)
        .toInstant()
        .toEpochMilli()

@Composable
fun OdometerUpdateDialog(
    state: OdometerDialogState,
    currentOdometerKm: Int,
    onKmChange: (String) -> Unit,
    onReasonChange: (String) -> Unit,
    onSwitchToCorrection: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val isCorrection = state.mode == OdometerDialogMode.CORRECTION

    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (isCorrection) R.string.dialog_correct_odometer_title else R.string.dialog_update_odometer_title
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.kmInput,
                    onValueChange = onKmChange,
                    label = { Text(stringResource(R.string.field_new_odometer)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = state.error == OdometerDialogError.INVALID_NUMBER ||
                        state.error == OdometerDialogError.DECREASE_BLOCKED,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_dialog_odometer")
                )

                if (isCorrection) {
                    OutlinedTextField(
                        value = state.reasonInput,
                        onValueChange = onReasonChange,
                        label = { Text(stringResource(R.string.field_correction_reason)) },
                        isError = state.error == OdometerDialogError.REASON_REQUIRED,
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_dialog_reason")
                    )
                }

                when (state.error) {
                    OdometerDialogError.INVALID_NUMBER -> Text(
                        text = stringResource(R.string.error_invalid_odometer),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    OdometerDialogError.DECREASE_BLOCKED -> {
                        Text(
                            text = stringResource(R.string.error_odometer_decrease, currentOdometerKm),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        TextButton(
                            onClick = onSwitchToCorrection,
                            modifier = Modifier.testTag("btn_switch_to_correction")
                        ) {
                            Text(stringResource(R.string.action_switch_to_correction))
                        }
                    }

                    OdometerDialogError.REASON_REQUIRED -> Text(
                        text = stringResource(R.string.error_correction_reason_required),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    null -> Unit
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("btn_confirm_odometer")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogMaintenanceDialog(
    state: MaintenanceDialogState,
    oilProducts: List<OilProductEntity>,
    modelId: String?,
    motorcycleModel: MotorcycleModelEntity?,
    oilCompatibility: List<MotorcycleModelOilCompatibilityEntity>,
    onComponentChange: (String) -> Unit,
    onOdometerChange: (String) -> Unit,
    onPerformedAtChange: (Long) -> Unit,
    onOutcomeChange: (InspectionOutcome) -> Unit,
    onOilProductChange: (String?) -> Unit,
    onExpenseChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onOpenEducationArticle: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val isInspection = state.activityType == ActivityType.INSPECTION
    val oilCategory = oilCategoryForComponent(state.componentNameInput)
    val isOilReplacement = !isInspection && oilCategory != null
    val categoryCompatibility = oilCompatibility.filter {
        it.modelId == modelId && it.category == oilCategory
    }
    val compatibleIds = categoryCompatibility.mapTo(mutableSetOf()) { it.oilProductId }
    val categoryOils = oilProducts.filter {
        it.category == oilCategory && (modelId == null || it.id in compatibleIds)
    }
    val selectedOil = categoryOils.firstOrNull { it.id == state.oilProductId }
    val selectedCompatibility = categoryCompatibility.firstOrNull {
        it.oilProductId == selectedOil?.id
    }
    val educationLink = if (isInspection) {
        null
    } else {
        when (oilCategory) {
            OilCategory.ENGINE ->
                EducationArticleIds.ENGINE_OIL to R.string.education_link_engine_oil
            OilCategory.FINAL_DRIVE ->
                EducationArticleIds.FINAL_DRIVE_OIL to R.string.education_link_final_drive_oil
            null -> null
        }
    }
    var oilMenuExpanded by remember(state.isOpen) { mutableStateOf(false) }
    var showDatePicker by remember(state.isOpen) { mutableStateOf(false) }
    val datePickerState = key(state.performedAtEpochMillis) {
        rememberDatePickerState(
            initialSelectedDateMillis = serviceDatePickerMillis(state.performedAtEpochMillis)
        )
    }

    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (isInspection) R.string.dialog_log_inspection_title else R.string.dialog_log_replacement_title
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.linkedRuleId != null) {
                    Text(
                        text = stringResource(R.string.field_component_name),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = state.componentNameInput,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.testTag("text_maint_component_read_only")
                    )
                } else {
                    OutlinedTextField(
                        value = state.componentNameInput,
                        onValueChange = onComponentChange,
                        label = { Text(stringResource(R.string.field_component_name)) },
                        isError = state.componentError,
                        supportingText = if (state.componentError) {
                            { Text(stringResource(R.string.error_required_field)) }
                        } else {
                            null
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_maint_component")
                    )
                }

                OutlinedTextField(
                    value = state.odometerKmInput,
                    onValueChange = onOdometerChange,
                    label = { Text(stringResource(R.string.field_service_odometer)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = state.odometerError,
                    supportingText = if (state.odometerError) {
                        { Text(stringResource(R.string.error_invalid_odometer)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_maint_odometer")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_select_service_date")
                ) {
                    Text(
                        stringResource(
                            R.string.field_service_date,
                            formatEpochDateTime(state.performedAtEpochMillis).substringBefore(",")
                        )
                    )
                }

                if (isOilReplacement) {
                    Text(
                        text = stringResource(
                            if (oilCategory == OilCategory.FINAL_DRIVE) {
                                R.string.field_final_drive_product
                            } else {
                                R.string.field_oil_product
                            }
                        ),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Box {
                        OutlinedButton(
                            onClick = { oilMenuExpanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_select_oil_product")
                        ) {
                            Text(
                                selectedOil?.let { "${it.brand} ${it.productName}" }
                                    ?: stringResource(R.string.label_select_oil_product)
                            )
                        }
                        DropdownMenu(
                            expanded = oilMenuExpanded,
                            onDismissRequest = { oilMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.option_oil_unspecified)) },
                                onClick = {
                                    onOilProductChange(null)
                                    oilMenuExpanded = false
                                }
                            )
                            categoryOils.forEach { oil ->
                                val compatibility = categoryCompatibility.firstOrNull {
                                    it.oilProductId == oil.id
                                }
                                DropdownMenuItem(
                                    modifier = Modifier.testTag("maintenance_oil_option_${oil.id}"),
                                    text = {
                                        Text(
                                            "${oil.brand} ${oil.productName}" +
                                                if (compatibility?.isVerified == false || modelId == null) {
                                                    " • ${stringResource(R.string.label_unverified_short)}"
                                                } else {
                                                    ""
                                                }
                                        )
                                    },
                                    onClick = {
                                        onOilProductChange(oil.id)
                                        oilMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    selectedOil?.let { oil ->
                        Text(
                            text = stringResource(
                                R.string.label_oil_product_spec,
                                oil.sae,
                                oil.jaso
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (OilCompatibilityEvaluator.isWetClutchMismatch(motorcycleModel, oil)) {
                            Text(
                                text = stringResource(R.string.warning_oil_wet_clutch_incompatible),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        if (selectedCompatibility?.isVerified != true || modelId == null) {
                            Text(
                                text = stringResource(R.string.label_oil_compatibility_unverified),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (isInspection) {
                    Text(
                        text = stringResource(R.string.label_inspection_outcome),
                        style = MaterialTheme.typography.labelMedium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val outcomes = listOf(
                            InspectionOutcome.GOOD to R.string.outcome_good,
                            InspectionOutcome.NEEDS_ATTENTION to R.string.outcome_needs_attention,
                            InspectionOutcome.REPLACE_REQUIRED to R.string.outcome_replace_required
                        )
                        outcomes.forEach { (outcome, labelRes) ->
                            FilterChip(
                                selected = state.inspectionOutcome == outcome,
                                onClick = { onOutcomeChange(outcome) },
                                label = { Text(stringResource(labelRes)) },
                                modifier = Modifier.testTag("chip_outcome_${outcome.name}")
                            )
                        }

                    }
                    Text(
                        text = stringResource(R.string.label_inspection_non_reset_note),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                educationLink?.let { (articleId, labelResource) ->
                    EducationArticleLink(
                        labelResource = labelResource,
                        testTag = "maintenance_log_learn_$articleId",
                        onClick = { onOpenEducationArticle(articleId) }
                    )
                }

                OutlinedTextField(
                    value = state.expenseIdrInput,
                    onValueChange = onExpenseChange,
                    label = { Text(stringResource(R.string.field_optional_expense_idr)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = state.expenseError,
                    supportingText = if (state.expenseError) {
                        { Text(stringResource(R.string.error_invalid_expense)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_maint_expense")
                )

                OutlinedTextField(
                    value = state.notesInput,
                    onValueChange = onNotesChange,
                    label = { Text(stringResource(R.string.field_notes)) },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_maint_notes")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("btn_confirm_maintenance")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    enabled = datePickerState.selectedDateMillis != null,
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            onPerformedAtChange(serviceDateEpochMillis(it))
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("btn_confirm_service_date")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                showModeToggle = false,
                modifier = Modifier.testTag("picker_service_date")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TireProductPickerDialog(
    initialPosition: TirePosition,
    catalog: List<TireCatalogProduct>,
    onSelectProduct: (TirePosition, String) -> Unit,
    onManualEntry: (TirePosition) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var position by remember { mutableStateOf(initialPosition) }
    val positionLabel = stringResource(
        if (position == TirePosition.FRONT) R.string.position_front else R.string.position_rear
    )
    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_select_installed_tire, positionLabel)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = position == TirePosition.FRONT,
                        onClick = { position = TirePosition.FRONT },
                        label = { Text(stringResource(R.string.position_front)) },
                        modifier = Modifier.testTag("option_tire_position_front")
                    )
                    FilterChip(
                        selected = position == TirePosition.REAR,
                        onClick = { position = TirePosition.REAR },
                        label = { Text(stringResource(R.string.position_rear)) },
                        modifier = Modifier.testTag("option_tire_position_rear")
                    )
                }
                catalog.forEach { product ->
                    val fitment = product.fitments.singleOrNull { it.position == position }
                    val drawableId = remember(product.imageResourceName) {
                        context.resources.getIdentifier(
                            product.imageResourceName,
                            "drawable",
                            context.packageName
                        )
                    }
                    TextButton(
                        onClick = { onSelectProduct(position, product.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("option_tire_correction_${product.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (drawableId != 0) {
                                Image(
                                    painter = painterResource(drawableId),
                                    contentDescription = "${product.brand} ${product.model}",
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                            Column {
                                Text("${product.brand} ${product.model}")
                                fitment?.let {
                                    Text(
                                        it.sizeWithRating,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
                TextButton(
                    onClick = { onManualEntry(position) },
                    modifier = Modifier.testTag("option_tire_correction_manual")
                ) {
                    Text(stringResource(R.string.action_other_tire_manual))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun ManualTireCorrectionDialog(
    position: TirePosition,
    initialBrand: String,
    initialModel: String,
    initialSize: String,
    onSave: (brand: String, model: String, size: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var brand by remember(position, initialBrand) { mutableStateOf(initialBrand) }
    var model by remember(position, initialModel) { mutableStateOf(initialModel) }
    var size by remember(position, initialSize) { mutableStateOf(initialSize) }
    val canSave = brand.isNotBlank() && model.isNotBlank()
    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_manual_tire_correction)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text(stringResource(R.string.field_tire_brand_manual)) },
                    singleLine = true,
                    modifier = Modifier.testTag("input_tire_correction_brand")
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text(stringResource(R.string.field_tire_model)) },
                    singleLine = true,
                    modifier = Modifier.testTag("input_tire_correction_model")
                )
                OutlinedTextField(
                    value = size,
                    onValueChange = { size = it },
                    label = { Text(stringResource(R.string.field_tire_size_optional)) },
                    singleLine = true,
                    modifier = Modifier.testTag("input_tire_correction_size")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(brand.trim(), model.trim(), size.trim().ifEmpty { null }) },
                enabled = canSave,
                modifier = Modifier.testTag("btn_save_tire_correction")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogTireChangeDialog(
    state: TireChangeDialogState,
    catalog: List<TireCatalogProduct>,
    onPositionChange: (TireChangePositionSelection) -> Unit,
    onCatalogSelectionChange: (String?) -> Unit,
    onManualInputChange: (TirePosition, TireManualField, String) -> Unit,
    onDotInputChange: (TirePosition, String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val selectedProduct = catalog.firstOrNull { it.id == state.catalogProductId }
    var menuExpanded by remember(state.isOpen) { mutableStateOf(false) }

    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_log_tire_change)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.field_tire_positions))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TireChangePositionSelection.entries.forEach { selection ->
                        val label = when (selection) {
                            TireChangePositionSelection.FRONT -> R.string.position_front
                            TireChangePositionSelection.REAR -> R.string.position_rear
                            TireChangePositionSelection.BOTH -> R.string.position_both
                        }
                        FilterChip(
                            selected = state.positionSelection == selection,
                            onClick = { onPositionChange(selection) },
                            label = { Text(stringResource(label)) },
                            modifier = Modifier.testTag("chip_tire_position_${selection.name}")
                        )
                    }
                }

                Box {
                    OutlinedButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_select_tire_catalog")
                    ) {
                        Text(
                            selectedProduct?.let { "${it.brand} ${it.model}" }
                                ?: stringResource(R.string.label_manual_tire_entry)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.label_manual_tire_entry)) },
                            onClick = {
                                onCatalogSelectionChange(null)
                                menuExpanded = false
                            },
                            modifier = Modifier.testTag("option_tire_catalog_manual")
                        )
                        catalog.forEach { product ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${product.brand} ${product.model}" +
                                            if (product.confidence ==
                                                com.motorcycletracker.data.seed.TireCatalogConfidence.SUSPECTED_UNCONFIRMED
                                            ) {
                                                " • ${stringResource(R.string.label_tire_suspected)}"
                                            } else {
                                                ""
                                            }
                                    )
                                },
                                onClick = {
                                    onCatalogSelectionChange(product.id)
                                    menuExpanded = false
                                },
                                modifier = Modifier.testTag("option_tire_catalog_${product.id}")
                            )
                        }
                    }
                }

                selectedProduct?.let { product ->
                    val context = LocalContext.current
                    val drawableId = remember(product.imageResourceName) {
                        context.resources.getIdentifier(
                            product.imageResourceName,
                            "drawable",
                            context.packageName
                        )
                    }
                    if (drawableId != 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(drawableId),
                                contentDescription = "${product.brand} ${product.model}",
                                modifier = Modifier.size(72.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    stringResource(tireCatalogStringId(product.descriptionResourceName)),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    stringResource(tireCatalogStringId(product.fitmentNoteResourceName)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(
                            R.string.label_source,
                            stringResource(
                                when (product.confidence) {
                                    com.motorcycletracker.data.seed.TireCatalogConfidence.OWNER_RECORDED ->
                                        R.string.source_catalog_unverified
                                    com.motorcycletracker.data.seed.TireCatalogConfidence.OEM_CONFIRMED ->
                                        R.string.source_owner_manual_genio
                                    com.motorcycletracker.data.seed.TireCatalogConfidence.SUSPECTED_UNCONFIRMED ->
                                        R.string.label_tire_suspected
                                }
                            )
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                state.positionSelection.positions.forEach { position ->
                    val isFront = position == TirePosition.FRONT
                    Text(
                        stringResource(if (isFront) R.string.position_front else R.string.position_rear),
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (selectedProduct == null) {
                        OutlinedTextField(
                            value = if (isFront) state.frontBrandInput else state.rearBrandInput,
                            onValueChange = { onManualInputChange(position, TireManualField.BRAND, it) },
                            label = { Text(stringResource(R.string.field_tire_brand_manual)) },
                            isError = if (isFront) state.frontBrandError else state.rearBrandError,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_tire_brand_${position.name.lowercase()}")
                        )
                        OutlinedTextField(
                            value = if (isFront) state.frontModelInput else state.rearModelInput,
                            onValueChange = { onManualInputChange(position, TireManualField.MODEL, it) },
                            label = { Text(stringResource(R.string.field_tire_model)) },
                            isError = if (isFront) state.frontModelError else state.rearModelError,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_tire_model_${position.name.lowercase()}")
                        )
                        OutlinedTextField(
                            value = if (isFront) state.frontSizeInput else state.rearSizeInput,
                            onValueChange = { onManualInputChange(position, TireManualField.SIZE, it) },
                            label = { Text(stringResource(R.string.field_tire_size_optional)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_tire_size_${position.name.lowercase()}")
                        )
                    } else {
                        val size = selectedProduct.fitmentSizeFor(position)
                        Text(
                            stringResource(
                                R.string.label_tire_size_for_position,
                                size ?: stringResource(R.string.label_unknown)
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    OutlinedTextField(
                        value = if (isFront) state.frontDotInput else state.rearDotInput,
                        onValueChange = { onDotInputChange(position, it) },
                        label = { Text(stringResource(R.string.field_tire_dot_code)) },
                        placeholder = { Text("3525") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = if (isFront) state.frontDotError else state.rearDotError,
                        supportingText = {
                            Text(
                                stringResource(
                                    if (if (isFront) state.frontDotError else state.rearDotError) {
                                        R.string.error_invalid_tire_dot
                                    } else {
                                        R.string.hint_tire_dot_format
                                    }
                                )
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_tire_dot_${position.name.lowercase()}")
                    )
                }

                Text(
                    stringResource(R.string.label_current_odometer, state.odometerKm),
                    modifier = Modifier.testTag("text_tire_change_odometer")
                )
                if (state.submissionError) {
                    Text(
                        stringResource(R.string.error_tire_record_save),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("btn_confirm_tire_change")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun LogTirePressureDialog(
    state: TirePressureDialogState,
    specifications: List<MotorcycleModelTirePressureEntity> = emptyList(),
    onPressureChange: (Boolean, String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_log_tire_pressure)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (specifications.isNotEmpty()) {
                    Text(
                        stringResource(R.string.dialog_tire_pressure_reference),
                        style = MaterialTheme.typography.labelLarge
                    )
                    specifications.sortedBy { it.loadMinKg ?: Int.MIN_VALUE }
                        .forEach { specification ->
                            val loadDescription = when {
                                specification.sameForSoloAndPassenger ->
                                    stringResource(
                                        R.string.dashboard_tire_pressure_solo_and_passenger
                                    )
                                specification.loadMinKg == null ||
                                    specification.loadMaxKg == null ->
                                    stringResource(R.string.dashboard_tire_pressure_all_loads)
                                else -> stringResource(
                                    R.string.dashboard_tire_pressure_load_range,
                                    specification.loadMinKg,
                                    specification.loadMaxKg
                                )
                            }
                            Text(
                                "$loadDescription · " +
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
                                modifier = Modifier.testTag(
                                    "dialog_tire_pressure_spec_${specification.id}"
                                )
                            )
                        }
                }
                OutlinedTextField(
                    value = state.frontPressureInput,
                    onValueChange = { onPressureChange(true, it) },
                    label = { Text(stringResource(R.string.field_front_pressure_psi)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = state.frontPressureError,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_tire_pressure_front")
                )
                OutlinedTextField(
                    value = state.rearPressureInput,
                    onValueChange = { onPressureChange(false, it) },
                    label = { Text(stringResource(R.string.field_rear_pressure_psi)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = state.rearPressureError,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_tire_pressure_rear")
                )
                Text(
                    stringResource(R.string.label_current_odometer, state.odometerKm),
                    modifier = Modifier.testTag("text_tire_pressure_odometer")
                )
                if (state.frontPressureError || state.rearPressureError) {
                    Text(
                        stringResource(R.string.error_invalid_tire_pressure),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (state.submissionError) {
                    Text(
                        stringResource(R.string.error_tire_record_save),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("btn_confirm_tire_pressure")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun tireCatalogStringId(resourceName: String): Int = when (resourceName) {
    "tire_catalog_pirelli_description" -> R.string.tire_catalog_pirelli_description
    "tire_catalog_pirelli_fitment" -> R.string.tire_catalog_pirelli_fitment
    "tire_catalog_federal_description" -> R.string.tire_catalog_federal_description
    "tire_catalog_federal_fitment" -> R.string.tire_catalog_federal_fitment
    else -> R.string.label_unknown
}

private fun oilCategoryForComponent(componentName: String): OilCategory? = when {
    componentName.trim().equals(ENGINE_OIL_COMPONENT_NAME, ignoreCase = true) ->
        OilCategory.ENGINE
    componentName.trim().equals(FINAL_DRIVE_OIL_COMPONENT_NAME, ignoreCase = true) ->
        OilCategory.FINAL_DRIVE
    componentName.contains("final drive", ignoreCase = true) ||
        componentName.contains("gear oil", ignoreCase = true) ||
        componentName.contains("transmission oil", ignoreCase = true) ||
        componentName.contains("gardan", ignoreCase = true) -> OilCategory.FINAL_DRIVE
    else -> null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseDialog(
    state: ExpenseDialogState,
    onTitleChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onCategoryChange: (ExpenseCategoryOption) -> Unit,
    onNotesChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_add_expense_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.titleInput,
                    onValueChange = onTitleChange,
                    label = { Text(stringResource(R.string.field_expense_title)) },
                    isError = state.titleError,
                    supportingText = if (state.titleError) {
                        { Text(stringResource(R.string.error_required_field)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_expense_title")
                )

                OutlinedTextField(
                    value = state.amountIdrInput,
                    onValueChange = onAmountChange,
                    label = { Text(stringResource(R.string.field_expense_amount_idr)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = state.amountError,
                    supportingText = if (state.amountError) {
                        { Text(stringResource(R.string.error_invalid_expense)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_expense_amount")
                )

                Text(
                    text = stringResource(R.string.label_expense_category),
                    style = MaterialTheme.typography.labelMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val categories = listOf(
                        ExpenseCategoryOption.PARTS to R.string.category_parts,
                        ExpenseCategoryOption.SERVICE_FEE to R.string.category_service_fee,
                        ExpenseCategoryOption.CONSUMABLES to R.string.category_consumables,
                        ExpenseCategoryOption.OTHER to R.string.category_other
                    )
                    categories.forEach { (option, labelRes) ->
                        FilterChip(
                            selected = state.category == option,
                            onClick = { onCategoryChange(option) },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = state.notesInput,
                    onValueChange = onNotesChange,
                    label = { Text(stringResource(R.string.field_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("btn_confirm_expense")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun RuleTierDialog(
    state: RuleTierDialogState,
    onPersonalTargetKmChange: (String) -> Unit,
    onPersonalTargetDaysChange: (String) -> Unit,
    onLimitKmChange: (String) -> Unit,
    onLimitDaysChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_rule_tier_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = state.componentName,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.testTag("dialog_rule_tier_component")
                )
                if (state.intervalKm != null) {
                    OutlinedTextField(
                        value = state.personalTargetKmInput,
                        onValueChange = onPersonalTargetKmChange,
                        label = { Text(stringResource(R.string.field_personal_target_km)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.testTag("dialog_rule_tier_personal_km")
                    )
                    OutlinedTextField(
                        value = state.limitKmInput,
                        onValueChange = onLimitKmChange,
                        label = { Text(stringResource(R.string.field_tier_limit_km)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.testTag("dialog_rule_tier_limit_km")
                    )
                }
                if (state.intervalDays != null) {
                    OutlinedTextField(
                        value = state.personalTargetDaysInput,
                        onValueChange = onPersonalTargetDaysChange,
                        label = { Text(stringResource(R.string.field_personal_target_days)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.testTag("dialog_rule_tier_personal_days")
                    )
                    OutlinedTextField(
                        value = state.limitDaysInput,
                        onValueChange = onLimitDaysChange,
                        label = { Text(stringResource(R.string.field_tier_limit_days)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.testTag("dialog_rule_tier_limit_days")
                    )
                }
                if (RuleValidationError.INVALID_TIER_LIMIT_RELATION in state.errors ||
                    RuleValidationError.INVALID_PERSONAL_TARGET in state.errors ||
                    RuleValidationError.INVALID_TIER_LIMIT in state.errors
                ) {
                    Text(
                        text = stringResource(R.string.error_invalid_tier_limit_relation),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("dialog_rule_tier_error")
                    )
                }
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("dialog_rule_tier_clear")
                ) {
                    Text(stringResource(R.string.action_clear_personal_preferences))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("dialog_rule_tier_save")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddRuleDialog(
    state: RuleDialogState,
    applicationTemplates: List<ApplicationRuleTemplate>,
    onAddTemplate: (ApplicationRuleTemplate) -> Unit,
    onComponentChange: (String) -> Unit,
    onActivityTypeChange: (ActivityType) -> Unit,
    onIntervalTypeChange: (IntervalType) -> Unit,
    onIntervalKmChange: (String) -> Unit,
    onIntervalDaysChange: (String) -> Unit,
    onPersonalTargetKmChange: (String) -> Unit,
    onPersonalTargetDaysChange: (String) -> Unit,
    onLimitKmChange: (String) -> Unit,
    onLimitDaysChange: (String) -> Unit,
    onSourceChange: (ScheduleSource) -> Unit,
    onSourceReferenceChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val needsKm = state.intervalType == IntervalType.DISTANCE || state.intervalType == IntervalType.HYBRID
    val needsDays = state.intervalType == IntervalType.TIME || state.intervalType == IntervalType.HYBRID

    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_add_rule_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (applicationTemplates.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.label_application_rule_templates),
                        style = MaterialTheme.typography.titleSmall
                    )
                    applicationTemplates.forEach { template ->
                        val componentName = template.componentKey?.let {
                            localizedComponentName(it, template.rule.componentName)
                        } ?: template.rule.componentName
                        TextButton(
                            onClick = { onAddTemplate(template) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(
                                    "btn_add_rule_template_${
                                        (template.componentKey ?: template.rule.componentName)
                                            .replace(' ', '_')
                                            .lowercase()
                                    }"
                                )
                        ) {
                            Text(componentName)
                        }
                    }
                }
                if (state.templateAddFailed) {
                    Text(
                        text = stringResource(R.string.error_add_application_rule_template),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                OutlinedTextField(
                    value = state.componentNameInput,
                    onValueChange = onComponentChange,
                    label = { Text(stringResource(R.string.field_component_name)) },
                    isError = RuleValidationError.BLANK_COMPONENT_NAME in state.errors,
                    supportingText = if (RuleValidationError.BLANK_COMPONENT_NAME in state.errors) {
                        { Text(stringResource(R.string.error_required_field)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_rule_component")
                )

                Text(text = stringResource(R.string.label_activity_type), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = state.activityType == ActivityType.REPLACEMENT,
                        onClick = { onActivityTypeChange(ActivityType.REPLACEMENT) },
                        label = { Text(stringResource(R.string.activity_replacement)) }
                    )
                    FilterChip(
                        selected = state.activityType == ActivityType.INSPECTION,
                        onClick = { onActivityTypeChange(ActivityType.INSPECTION) },
                        label = { Text(stringResource(R.string.activity_inspection)) }
                    )
                }

                Text(text = stringResource(R.string.label_interval_type), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        IntervalType.DISTANCE to R.string.interval_distance,
                        IntervalType.TIME to R.string.interval_time,
                        IntervalType.HYBRID to R.string.interval_hybrid
                    ).forEach { (type, labelRes) ->
                        FilterChip(
                            selected = state.intervalType == type,
                            onClick = { onIntervalTypeChange(type) },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }

                if (needsKm) {
                    OutlinedTextField(
                        value = state.intervalKmInput,
                        onValueChange = onIntervalKmChange,
                        label = { Text(stringResource(R.string.field_interval_km)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = RuleValidationError.INVALID_DISTANCE_INTERVAL in state.errors,
                        supportingText = if (RuleValidationError.INVALID_DISTANCE_INTERVAL in state.errors) {
                            { Text(stringResource(R.string.error_invalid_interval)) }
                        } else {
                            null
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rule_km")
                    )
                }

                if (needsDays) {
                    OutlinedTextField(
                        value = state.intervalDaysInput,
                        onValueChange = onIntervalDaysChange,
                        label = { Text(stringResource(R.string.field_interval_days)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = RuleValidationError.INVALID_TIME_INTERVAL in state.errors,
                        supportingText = if (RuleValidationError.INVALID_TIME_INTERVAL in state.errors) {
                            { Text(stringResource(R.string.error_invalid_interval)) }
                        } else {
                            null
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rule_days")
                    )
                }

                if (needsKm) {
                    OutlinedTextField(
                        value = state.personalTargetKmInput,
                        onValueChange = onPersonalTargetKmChange,
                        label = { Text(stringResource(R.string.field_personal_target_km)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = RuleValidationError.INVALID_PERSONAL_TARGET in state.errors ||
                            RuleValidationError.INVALID_TIER_LIMIT_RELATION in state.errors,
                        supportingText = if (RuleValidationError.INVALID_TIER_LIMIT_RELATION in state.errors) {
                            { Text(stringResource(R.string.error_invalid_tier_limit_relation)) }
                        } else {
                            null
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rule_personal_target_km")
                    )
                    OutlinedTextField(
                        value = state.limitKmInput,
                        onValueChange = onLimitKmChange,
                        label = { Text(stringResource(R.string.field_tier_limit_km)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = RuleValidationError.INVALID_TIER_LIMIT in state.errors ||
                            RuleValidationError.INVALID_TIER_LIMIT_RELATION in state.errors,
                        supportingText = if (RuleValidationError.INVALID_TIER_LIMIT_RELATION in state.errors) {
                            { Text(stringResource(R.string.error_invalid_tier_limit_relation)) }
                        } else {
                            null
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rule_limit_km")
                    )
                }

                if (needsDays) {
                    OutlinedTextField(
                        value = state.personalTargetDaysInput,
                        onValueChange = onPersonalTargetDaysChange,
                        label = { Text(stringResource(R.string.field_personal_target_days)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = RuleValidationError.INVALID_PERSONAL_TARGET in state.errors ||
                            RuleValidationError.INVALID_TIER_LIMIT_RELATION in state.errors,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rule_personal_target_days")
                    )
                    OutlinedTextField(
                        value = state.limitDaysInput,
                        onValueChange = onLimitDaysChange,
                        label = { Text(stringResource(R.string.field_tier_limit_days)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = RuleValidationError.INVALID_TIER_LIMIT in state.errors ||
                            RuleValidationError.INVALID_TIER_LIMIT_RELATION in state.errors,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rule_limit_days")
                    )
                }

                Text(text = stringResource(R.string.label_rule_source), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ScheduleSource.CUSTOM to R.string.source_custom,
                        ScheduleSource.GENERIC to R.string.source_generic,
                        ScheduleSource.MANUFACTURER to R.string.source_manufacturer
                    ).forEach { (src, labelRes) ->
                        FilterChip(
                            selected = state.source == src,
                            onClick = { onSourceChange(src) },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = state.sourceReferenceInput,
                    onValueChange = onSourceReferenceChange,
                    label = { Text(stringResource(R.string.field_source_reference)) },
                    isError = RuleValidationError.MISSING_MANUFACTURER_REFERENCE in state.errors,
                    supportingText = if (RuleValidationError.MISSING_MANUFACTURER_REFERENCE in state.errors) {
                        { Text(stringResource(R.string.error_manufacturer_reference_required)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_rule_reference")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("btn_confirm_rule")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
