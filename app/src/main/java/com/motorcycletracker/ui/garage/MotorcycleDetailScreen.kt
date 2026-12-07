package com.motorcycletracker.ui.garage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motorcycletracker.R
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.repository.EvaluatedScheduleItem
import com.motorcycletracker.domain.schedule.DueTrigger
import com.motorcycletracker.domain.schedule.ScheduleStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MotorcycleDetailScreen(
    viewModel: MotorcycleDetailViewModel,
    onNavigateBack: () -> Unit,
    onEditMotorcycle: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val bike = uiState.motorcycle

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(text = bike?.name ?: stringResource(R.string.title_motorcycle_detail))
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
                        IconButton(onClick = { onEditMotorcycle(bike.id) }) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.action_edit)
                            )
                        }
                        IconButton(onClick = viewModel::requestDelete) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.action_delete)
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
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MotorcycleProfileCard(bike = bike)
            }

            item {
                OdometerCard(
                    currentKm = bike.currentOdometerKm,
                    onNormalUpdate = viewModel::openNormalUpdateDialog,
                    onCorrection = { viewModel.openCorrectionDialog() }
                )
            }

            item {
                Text(
                    text = stringResource(R.string.section_schedules),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (uiState.schedules.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.empty_schedules),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(
                    items = uiState.schedules,
                    key = { "rule_${it.rule.id}" }
                ) { item ->
                    ScheduleRuleCard(item = item)
                }
            }

            item {
                Text(
                    text = stringResource(R.string.section_odometer_history),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (uiState.odometerHistory.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.empty_odometer_history),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MotorcycleProfileCard(bike: MotorcycleEntity) {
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
            Text(text = details, style = MaterialTheme.typography.titleMedium)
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
private fun OdometerCard(
    currentKm: Int,
    onNormalUpdate: () -> Unit,
    onCorrection: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.section_current_odometer),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.label_odometer_km, currentKm),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.testTag("detail_current_odometer")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onNormalUpdate,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_update_odometer")
                ) {
                    Text(stringResource(R.string.action_update_odometer))
                }
                OutlinedButton(
                    onClick = onCorrection,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_correct_odometer")
                ) {
                    Text(stringResource(R.string.action_correct_odometer))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleRuleCard(item: EvaluatedScheduleItem) {
    val rule = item.rule
    val eval = item.evaluation

    val intervalText = when (rule.intervalType) {
        IntervalType.DISTANCE -> stringResource(R.string.rule_interval_km, rule.intervalKm ?: 0)
        IntervalType.TIME -> stringResource(R.string.rule_interval_days, rule.intervalDays ?: 0)
        IntervalType.HYBRID -> stringResource(
            R.string.rule_interval_hybrid,
            rule.intervalKm ?: 0,
            rule.intervalDays ?: 0
        )
    }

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
                    text = rule.componentName,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                ScheduleStatusBadge(status = eval.status)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ScheduleSourceBadge(source = rule.source)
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

            Text(
                text = intervalText,
                style = MaterialTheme.typography.bodyMedium
            )

            if (eval.status == ScheduleStatus.UNKNOWN_BASELINE && eval.nextDueKm == null && eval.nextDueDate == null) {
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

            rule.sourceReference?.let { ref ->
                Text(
                    text = ref,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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

@Composable
private fun OdometerUpdateDialog(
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
