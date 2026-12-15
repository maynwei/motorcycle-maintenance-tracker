package com.motorcycletracker.ui.common

import androidx.compose.material3.AlertDialog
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
import com.motorcycletracker.R
import com.motorcycletracker.domain.notification.PlateExpiryDateFormatter

@Composable
fun PlateExpiryDialog(
    currentExpiryDate: String?,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit
) {
    var monthYearInput by remember(currentExpiryDate) {
        mutableStateOf(PlateExpiryDateFormatter.suggestedRenewalInput(currentExpiryDate))
    }
    var hasInvalidDate by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_update_plate_title)) },
        text = {
            OutlinedTextField(
                value = monthYearInput,
                onValueChange = {
                    monthYearInput = it
                    hasInvalidDate = false
                },
                label = { Text(stringResource(R.string.field_plate_expiry)) },
                placeholder = { Text(stringResource(R.string.hint_plate_expiry)) },
                singleLine = true,
                isError = hasInvalidDate,
                supportingText = if (hasInvalidDate) {
                    { Text(stringResource(R.string.error_invalid_plate_date)) }
                } else {
                    null
                },
                modifier = Modifier.testTag("plate_expiry_input")
            )
        },
        confirmButton = {
            androidx.compose.foundation.layout.Row {
                if (currentExpiryDate != null) {
                    TextButton(
                        onClick = { onSave(null) },
                        modifier = Modifier.testTag("btn_clear_plate_expiry")
                    ) {
                        Text(stringResource(R.string.action_clear))
                    }
                }
                TextButton(
                    onClick = {
                        val isoDate = PlateExpiryDateFormatter.toIsoDate(monthYearInput)
                        if (isoDate != null) {
                            onSave(isoDate)
                        } else {
                            hasInvalidDate = true
                        }
                    },
                    modifier = Modifier.testTag("btn_save_plate_expiry")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
