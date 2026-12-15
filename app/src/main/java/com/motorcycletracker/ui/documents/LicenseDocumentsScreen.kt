package com.motorcycletracker.ui.documents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motorcycletracker.R
import com.motorcycletracker.data.local.entity.LicenseEntity
import com.motorcycletracker.domain.notification.LicenseExpiryEvaluator
import com.motorcycletracker.domain.notification.LicenseExpiryStatus
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluator
import com.motorcycletracker.ui.common.RegistrationExpiryDialog
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicenseDocumentsScreen(
    viewModel: LicenseDocumentsViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editorOpen by remember { mutableStateOf(false) }
    var editingLicense by remember { mutableStateOf<LicenseEntity?>(null) }
    var deletingLicense by remember { mutableStateOf<LicenseEntity?>(null) }
    var renewingLicense by remember { mutableStateOf<LicenseEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_license_documents)) },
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
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .testTag("license_documents_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    onClick = {
                        editingLicense = null
                        editorOpen = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_add_license")
                ) {
                    Text(stringResource(R.string.action_add_license))
                }
            }
            if (state.isLoading) {
                item { Text(stringResource(R.string.label_loading)) }
            } else if (state.licenses.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.empty_license_documents),
                        modifier = Modifier.testTag("empty_license_documents")
                    )
                }
            } else {
                items(
                    items = state.licenses.groupBy { it.holderName }.toList(),
                    key = { (holderName, _) -> "license_holder_$holderName" }
                ) { (holderName, licenses) ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = holderName,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.testTag("license_holder_group_$holderName")
                        )
                        licenses.forEach { license ->
                            LicenseCard(
                                license = license,
                                onEdit = {
                                    editingLicense = license
                                    editorOpen = true
                                },
                                onRenew = { renewingLicense = license },
                                onDelete = { deletingLicense = license }
                            )
                        }
                    }
                }
            }
        }
    }

    if (editorOpen) {
        LicenseEditorDialog(
            license = editingLicense,
            onDismiss = { editorOpen = false },
            onSave = { holderName, licenseType, expiryDate, notes ->
                viewModel.saveLicense(
                    id = editingLicense?.id,
                    holderName = holderName,
                    licenseType = licenseType,
                    expiryDate = expiryDate,
                    notes = notes
                )
                editorOpen = false
            }
        )
    }

    deletingLicense?.let { license ->
        AlertDialog(
            modifier = Modifier.imePadding(),
            onDismissRequest = { deletingLicense = null },
            title = { Text(stringResource(R.string.dialog_delete_license_title)) },
            text = {
                Text(stringResource(R.string.dialog_delete_license_message, license.holderName))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteLicense(license.id)
                        deletingLicense = null
                    },
                    modifier = Modifier.testTag("btn_confirm_delete_license")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingLicense = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    renewingLicense?.let { license ->
        RegistrationExpiryDialog(
            currentExpiryDate = license.expiryDate,
            onDismiss = { renewingLicense = null },
            onSave = { newExpiryDate ->
                viewModel.renewLicense(license.id, newExpiryDate)
                renewingLicense = null
            },
            titleResource = R.string.dialog_renew_license_title,
            fieldLabelResource = R.string.label_license_expiry,
            invalidDateErrorResource = R.string.error_invalid_license_date,
            inputTestTag = "license_renewal_expiry_date_input",
            saveButtonTestTag = "btn_confirm_renew_license",
            messageResource = R.string.dialog_renew_license_message
        )
    }
}

@Composable
private fun LicenseCard(
    license: LicenseEntity,
    onEdit: () -> Unit,
    onRenew: () -> Unit,
    onDelete: () -> Unit
) {
    val evaluation = LicenseExpiryEvaluator.evaluate(license.expiryDate, LocalDate.now())
    val statusText = when (evaluation.status) {
        LicenseExpiryStatus.GOOD -> stringResource(R.string.license_status_good)
        LicenseExpiryStatus.DUE_SOON -> stringResource(R.string.license_status_due_soon)
        LicenseExpiryStatus.EXPIRED -> stringResource(R.string.license_status_expired)
        LicenseExpiryStatus.UNKNOWN -> stringResource(R.string.license_status_unknown)
    }

    Card(modifier = Modifier.fillMaxWidth().testTag("license_card_${license.id}")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.label_license_type_value, license.licenseType),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = license.expiryDate,
                modifier = Modifier.testTag("license_expiry_${license.id}")
            )
            Text(
                text = statusText,
                modifier = Modifier.testTag("license_status_${license.id}")
            )
            license.notes?.takeIf(String::isNotBlank)?.let { notes ->
                Text(stringResource(R.string.label_license_notes_value, notes))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onEdit, modifier = Modifier.testTag("btn_edit_license_${license.id}")) {
                    Text(stringResource(R.string.action_edit))
                }
                if (evaluation.status != LicenseExpiryStatus.UNKNOWN) {
                    TextButton(
                        onClick = onRenew,
                        modifier = Modifier.testTag("btn_renew_license_${license.id}")
                    ) {
                        Text(stringResource(R.string.action_renew_license))
                    }
                }
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("btn_delete_license_${license.id}")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            }
        }
    }
}

@Composable
private fun LicenseEditorDialog(
    license: LicenseEntity?,
    onDismiss: () -> Unit,
    onSave: (holderName: String, licenseType: String, expiryDate: String, notes: String) -> Unit
) {
    var holderName by remember(license?.id) { mutableStateOf(license?.holderName.orEmpty()) }
    var presetType by remember(license?.id) {
        mutableStateOf(
            when {
                license == null -> "A"
                license.licenseType == "A" -> "A"
                license.licenseType == "C" -> "C"
                else -> "OTHER"
            }
        )
    }
    var customType by remember(license?.id) {
        mutableStateOf(license?.licenseType?.takeUnless { it == "A" || it == "C" }.orEmpty())
    }
    var expiryDate by remember(license?.id) {
        mutableStateOf(
            license?.expiryDate
                ?: LocalDate.now().plusYears(5).toString()
        )
    }
    var notes by remember(license?.id) { mutableStateOf(license?.notes.orEmpty()) }
    var showDateDialog by remember { mutableStateOf(false) }
    var hasInvalidHolder by remember { mutableStateOf(false) }
    var hasInvalidType by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (license == null) R.string.dialog_add_license_title
                    else R.string.dialog_edit_license_title
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = holderName,
                    onValueChange = {
                        holderName = it
                        hasInvalidHolder = false
                    },
                    label = { Text(stringResource(R.string.label_license_holder)) },
                    singleLine = true,
                    isError = hasInvalidHolder,
                    supportingText = if (hasInvalidHolder) {
                        { Text(stringResource(R.string.error_license_holder_required)) }
                    } else {
                        null
                    },
                    modifier = Modifier.testTag("license_holder_input")
                )
                Text(stringResource(R.string.label_license_type))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("A", "C", "OTHER").forEach { type ->
                        FilterChip(
                            selected = presetType == type,
                            onClick = {
                                presetType = type
                                hasInvalidType = false
                            },
                            label = {
                                Text(
                                    if (type == "OTHER") stringResource(R.string.label_license_type_other)
                                    else type
                                )
                            },
                            modifier = Modifier.testTag("license_type_chip_$type")
                        )
                    }
                }
                if (presetType == "OTHER") {
                    OutlinedTextField(
                        value = customType,
                        onValueChange = {
                            customType = it
                            hasInvalidType = false
                        },
                        label = { Text(stringResource(R.string.label_license_type_custom)) },
                        singleLine = true,
                        isError = hasInvalidType,
                        supportingText = if (hasInvalidType) {
                            { Text(stringResource(R.string.error_license_type_required)) }
                        } else {
                            null
                        },
                        modifier = Modifier.testTag("license_custom_type_input")
                    )
                }
                OutlinedButton(
                    onClick = { showDateDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_license_select_expiry")
                ) {
                    Text(stringResource(R.string.label_license_expiry_value, expiryDate))
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.label_license_notes)) },
                    modifier = Modifier.testTag("license_notes_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val type = if (presetType == "OTHER") customType.trim() else presetType
                    hasInvalidHolder = holderName.isBlank()
                    hasInvalidType = type.isBlank()
                    if (!hasInvalidHolder && !hasInvalidType &&
                        RegistrationExpiryEvaluator.isValidIsoDate(expiryDate)
                    ) {
                        onSave(holderName, type, expiryDate, notes)
                    }
                },
                modifier = Modifier.testTag("btn_license_save")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        modifier = Modifier
            .imePadding()
            .testTag("dialog_license_editor")
    )

    if (showDateDialog) {
        RegistrationExpiryDialog(
            currentExpiryDate = license?.expiryDate,
            onDismiss = { showDateDialog = false },
            onSave = { selectedDate ->
                expiryDate = selectedDate
                showDateDialog = false
            },
            initialDate = expiryDate,
            titleResource = R.string.dialog_license_date_title,
            fieldLabelResource = R.string.label_license_expiry,
            invalidDateErrorResource = R.string.error_invalid_license_date,
            inputTestTag = "license_expiry_date_input",
            saveButtonTestTag = "btn_save_license_expiry"
        )
    }
}
