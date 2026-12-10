package com.motorcycletracker.ui.garage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.motorcycletracker.R
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.ENGINE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.domain.schedule.RuleValidationError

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
    oilCompatibility: List<MotorcycleModelOilCompatibilityEntity>,
    onComponentChange: (String) -> Unit,
    onOdometerChange: (String) -> Unit,
    onOutcomeChange: (InspectionOutcome) -> Unit,
    onOilProductChange: (String?) -> Unit,
    onExpenseChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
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
    var oilMenuExpanded by remember(state.isOpen) { mutableStateOf(false) }

    AlertDialog(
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
                        if (!oil.wetClutchCompatible) {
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
                                color = MaterialTheme.colorScheme.error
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
}

private fun oilCategoryForComponent(componentName: String): OilCategory? = when {
    componentName.trim().equals(ENGINE_OIL_COMPONENT_NAME, ignoreCase = true) ->
        OilCategory.ENGINE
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddRuleDialog(
    state: RuleDialogState,
    onComponentChange: (String) -> Unit,
    onActivityTypeChange: (ActivityType) -> Unit,
    onIntervalTypeChange: (IntervalType) -> Unit,
    onIntervalKmChange: (String) -> Unit,
    onIntervalDaysChange: (String) -> Unit,
    onSourceChange: (ScheduleSource) -> Unit,
    onSourceReferenceChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val needsKm = state.intervalType == IntervalType.DISTANCE || state.intervalType == IntervalType.HYBRID
    val needsDays = state.intervalType == IntervalType.TIME || state.intervalType == IntervalType.HYBRID

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_add_rule_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
