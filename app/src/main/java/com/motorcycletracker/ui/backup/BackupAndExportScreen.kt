package com.motorcycletracker.ui.backup

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motorcycletracker.R
import com.motorcycletracker.data.backup.BackupValidationError
import com.motorcycletracker.data.backup.RestoreMode
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupAndExportScreen(
    viewModel: BackupAndExportViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onLaunchCreateJson: ((defaultFileName: String, onResult: ((suspend (String) -> Unit)) -> Unit) -> Unit)? = null,
    onLaunchOpenJson: ((onResult: ((suspend () -> String)) -> Unit) -> Unit)? = null,
    onLaunchCreateCsv: ((defaultFileName: String, onResult: ((suspend (String) -> Unit)) -> Unit) -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingJsonBackupFromDialog by rememberSaveable { mutableStateOf(false) }
    var pendingZipBackupFromDialog by rememberSaveable { mutableStateOf(false) }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val fromDialog = pendingJsonBackupFromDialog
        pendingJsonBackupFromDialog = false
        if (uri != null) {
            viewModel.exportBackup(
                writeContent = { json -> writeTextToUri(context, uri, json) },
                markRestoreBackupDone = fromDialog
            )
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectRestoreFile { readTextFromUri(context, uri) }
        }
    }

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val fromDialog = pendingZipBackupFromDialog
        pendingZipBackupFromDialog = false
        if (uri != null) {
            viewModel.exportBundle(
                writeContent = { bytes ->
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                },
                markRestoreBackupDone = fromDialog
            )
        }
    }

    val openZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectRestoreBundle {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Cannot read bundle")
            }
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsv { csv -> writeTextToUri(context, uri, csv) }
        }
    }

    val startJsonBackup: (Boolean) -> Unit = { fromDialog ->
        val fileName = defaultFileName("motorcycle-tracker-backup", "json")
        if (onLaunchCreateJson != null) {
            onLaunchCreateJson(fileName) { writer ->
                viewModel.exportBackup(
                    writeContent = writer,
                    markRestoreBackupDone = fromDialog
                )
            }
        } else {
            pendingJsonBackupFromDialog = fromDialog
            createJsonLauncher.launch(fileName)
        }
    }

    val startOpenRestoreJson: () -> Unit = {
        if (onLaunchOpenJson != null) {
            onLaunchOpenJson { reader ->
                viewModel.inspectRestoreFile(reader)
            }
        } else {
            openJsonLauncher.launch(
                arrayOf("application/json", "text/plain", "application/octet-stream")
            )
        }
    }

    val startZipBackup: () -> Unit = {
        pendingZipBackupFromDialog = false
        createZipLauncher.launch(
            defaultFileName("motorcycle-tracker-backup-v8", "zip")
        )
    }

    val startOpenRestoreBundle: () -> Unit = {
        openZipLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
    }

    val startCsvExport: () -> Unit = {
        val fileName = defaultFileName("motorcycle-tracker-report", "csv")
        if (onLaunchCreateCsv != null) {
            onLaunchCreateCsv(fileName) { writer ->
                viewModel.exportCsv(writer)
            }
        } else {
            createCsvLauncher.launch(fileName)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_backup_export)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            uiState.status?.let { status ->
                BackupStatusBanner(status = status)
            }

            ActionCard(
                title = stringResource(R.string.section_json_backup),
                description = stringResource(R.string.desc_json_backup),
                buttonLabel = stringResource(R.string.action_export_json),
                enabled = !uiState.isBusy,
                buttonTag = "btn_export_json",
                onClick = { startJsonBackup(false) }
            )

            ActionCard(
                title = stringResource(R.string.section_zip_backup_v8),
                description = stringResource(R.string.desc_zip_backup_v8),
                buttonLabel = stringResource(R.string.action_export_zip_v8),
                enabled = !uiState.isBusy,
                buttonTag = "btn_export_zip_v8",
                onClick = startZipBackup
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.section_json_restore),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.desc_json_restore),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = startOpenRestoreJson,
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_choose_restore_json")
                    ) {
                        Text(stringResource(R.string.action_choose_backup_json))
                    }
                    OutlinedButton(
                        onClick = startOpenRestoreBundle,
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_choose_restore_zip_v8")
                    ) {
                        Text(stringResource(R.string.action_choose_backup_zip_v8))
                    }
                }
            }

            ActionCard(
                title = stringResource(R.string.section_csv_report),
                description = stringResource(R.string.desc_csv_report),
                buttonLabel = stringResource(R.string.action_export_csv),
                enabled = !uiState.isBusy,
                buttonTag = "btn_export_csv",
                onClick = startCsvExport
            )
        }
    }

    uiState.pendingRestore?.let { preview ->
        RestoreConfirmationDialog(
            preview = preview,
            isBusy = uiState.isBusy,
            onSelectMode = viewModel::selectRestoreMode,
            onBackupCurrentFirst = { startJsonBackup(true) },
            onConfirmReplace = { viewModel.confirmPendingRestore() },
            onDismiss = { viewModel.dismissPendingRestore() }
        )
    }
}

@Composable
private fun ActionCard(
    title: String,
    description: String,
    buttonLabel: String,
    enabled: Boolean,
    buttonTag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(buttonTag)
            ) {
                Text(buttonLabel)
            }
        }
    }
}

@Composable
private fun BackupStatusBanner(status: BackupAndExportStatus) {
    val isError = status is BackupAndExportStatus.ValidationFailed ||
        status is BackupAndExportStatus.IoFailed
    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_backup_status"),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (status) {
                BackupAndExportStatus.BackupExported -> {
                    Text(
                        text = stringResource(R.string.msg_backup_export_success),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                BackupAndExportStatus.CsvExported -> {
                    Text(
                        text = stringResource(R.string.msg_csv_export_success),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                is BackupAndExportStatus.RestoreSucceeded -> {
                    Text(
                        text = stringResource(
                            R.string.msg_restore_success,
                            status.summary.motorcycleCount,
                            status.summary.recordCount,
                            status.summary.expenseCount,
                            stringResource(
                                if (status.mode == RestoreMode.MY_DATA) {
                                    R.string.restore_mode_my_data
                                } else {
                                    R.string.restore_mode_complete
                                }
                            )
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                BackupAndExportStatus.IoFailed -> {
                    Text(
                        text = stringResource(R.string.error_file_operation_failed),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                is BackupAndExportStatus.ValidationFailed -> {
                    Text(
                        text = stringResource(R.string.error_backup_validation_header),
                        style = MaterialTheme.typography.titleSmall
                    )
                    status.errors.forEach { error ->
                        Text(
                            text = "• ${stringResource(validationErrorStringRes(error))}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RestoreConfirmationDialog(
    preview: PendingRestorePreview,
    isBusy: Boolean,
    onSelectMode: (RestoreMode) -> Unit,
    onBackupCurrentFirst: () -> Unit,
    onConfirmReplace: () -> Unit,
    onDismiss: () -> Unit
) {
    val exportedAtText = formatDisplayTimestamp(preview.summary.exportedAtEpochMillis)
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        modifier = Modifier.testTag("dialog_confirm_restore"),
        title = { Text(stringResource(R.string.dialog_restore_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_restore_warning),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = stringResource(
                        R.string.dialog_restore_summary,
                        preview.summary.motorcycleCount,
                        preview.summary.odometerEntryCount,
                        preview.summary.ruleCount,
                        preview.summary.recordCount,
                        preview.summary.expenseCount
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("txt_restore_summary")
                )
                Text(
                    text = stringResource(R.string.restore_mode_title),
                    style = MaterialTheme.typography.titleSmall
                )
                RestoreModeOption(
                    label = stringResource(R.string.restore_mode_my_data),
                    selected = preview.restoreMode == RestoreMode.MY_DATA,
                    enabled = !isBusy,
                    testTag = "restore_mode_my_data",
                    onClick = { onSelectMode(RestoreMode.MY_DATA) }
                )
                Text(
                    text = stringResource(R.string.restore_mode_my_data_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RestoreModeOption(
                    label = stringResource(R.string.restore_mode_complete),
                    selected = preview.restoreMode == RestoreMode.COMPLETE,
                    enabled = !isBusy,
                    testTag = "restore_mode_complete",
                    onClick = { onSelectMode(RestoreMode.COMPLETE) }
                )
                Text(
                    text = stringResource(R.string.restore_mode_complete_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.dialog_restore_exported_at, exportedAtText),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (preview.currentDataBackedUp) {
                    Text(
                        text = stringResource(R.string.dialog_restore_backup_first_done),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("txt_restore_backup_first_done")
                    )
                }
                OutlinedButton(
                    onClick = onBackupCurrentFirst,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_backup_current_first")
                ) {
                    Text(stringResource(R.string.action_backup_current_first))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmReplace,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("btn_confirm_replace_all")
            ) {
                Text(stringResource(R.string.action_replace_all_data))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.testTag("btn_cancel_restore")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun RestoreModeOption(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick
            )
            .testTag(testTag),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun validationErrorStringRes(error: BackupValidationError): Int =
    when (error) {
        BackupValidationError.INVALID_JSON -> R.string.backup_err_invalid_json
        BackupValidationError.UNSUPPORTED_SCHEMA_VERSION -> R.string.backup_err_schema_version
        BackupValidationError.NEGATIVE_TIMESTAMP -> R.string.backup_err_negative_timestamp
        BackupValidationError.NON_POSITIVE_ID -> R.string.backup_err_non_positive_id
        BackupValidationError.DUPLICATE_ID -> R.string.backup_err_duplicate_id
        BackupValidationError.BLANK_REQUIRED_FIELD -> R.string.backup_err_blank_required
        BackupValidationError.NEGATIVE_VALUE -> R.string.backup_err_negative_value
        BackupValidationError.MISSING_CORRECTION_REASON -> R.string.backup_err_missing_correction_reason
        BackupValidationError.BROKEN_MOTORCYCLE_REFERENCE -> R.string.backup_err_broken_motorcycle_ref
        BackupValidationError.BROKEN_RULE_REFERENCE -> R.string.backup_err_broken_rule_ref
        BackupValidationError.BROKEN_RECORD_REFERENCE -> R.string.backup_err_broken_record_ref
        BackupValidationError.INVALID_RULE_DEFINITION -> R.string.backup_err_invalid_rule
        BackupValidationError.INVALID_REMINDER_INTERVAL -> R.string.backup_err_invalid_reminder_interval
        BackupValidationError.INVALID_REGISTRATION_DATE -> R.string.backup_err_invalid_registration_date
        BackupValidationError.INVALID_PLATE_DATE -> R.string.backup_err_invalid_plate_date
        BackupValidationError.INVALID_LICENSE_DATE -> R.string.backup_err_invalid_license_date
        BackupValidationError.INVALID_TIRE_DATA -> R.string.backup_err_invalid_tire_data
        BackupValidationError.DUPLICATE_TIRE_POSITION -> R.string.backup_err_duplicate_tire_position
        BackupValidationError.MISSING_PREFERENCE_ENTRY -> R.string.backup_err_missing_preference_entry
    }

private fun writeTextToUri(context: Context, uri: Uri, content: String) {
    val stream = context.contentResolver.openOutputStream(uri)
        ?: throw IOException("Unable to open output stream for $uri")
    stream.bufferedWriter(Charsets.UTF_8).use { writer ->
        writer.write(content)
        writer.flush()
    }
}

private fun readTextFromUri(context: Context, uri: Uri): String {
    val stream = context.contentResolver.openInputStream(uri)
        ?: throw IOException("Unable to open input stream for $uri")
    return stream.bufferedReader(Charsets.UTF_8).use { reader ->
        reader.readText()
    }
}

private val FILE_TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")
private val DISPLAY_TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

private fun defaultFileName(prefix: String, extension: String): String {
    val stamp = Instant.now().atZone(ZoneId.systemDefault()).format(FILE_TIMESTAMP_FORMATTER)
    return "$prefix-$stamp.$extension"
}

private fun formatDisplayTimestamp(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DISPLAY_TIMESTAMP_FORMATTER)
