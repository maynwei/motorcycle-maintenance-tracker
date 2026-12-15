package com.motorcycletracker.ui.common

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import com.motorcycletracker.R
import com.motorcycletracker.domain.notification.PlateExpiryDateFormatter

@Composable
fun PlateExpiryDialog(
    currentExpiryDate: String?,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit
) {
    var dateInput by remember(currentExpiryDate) { mutableStateOf(currentExpiryDate.orEmpty()) }
    var hasInvalidDate by remember { mutableStateOf(false) }

    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_update_plate_title)) },
        text = {
            IsoDatePickerField(
                value = dateInput.takeIf(String::isNotBlank),
                onValueChange = {
                    dateInput = it
                    hasInvalidDate = false
                },
                label = stringResource(R.string.field_plate_expiry),
                placeholder = stringResource(R.string.hint_plate_expiry),
                isError = hasInvalidDate,
                supportingText = if (hasInvalidDate) {
                    stringResource(R.string.error_invalid_plate_date)
                } else {
                    null
                },
                testTag = "plate_expiry_input",
                displayValue = PlateExpiryDateFormatter.toMonthYear(dateInput).orEmpty(),
                onClear = {
                    dateInput = ""
                    hasInvalidDate = false
                }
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
                        val monthYear = PlateExpiryDateFormatter.toMonthYear(dateInput)
                        val isoDate = monthYear?.let(PlateExpiryDateFormatter::toIsoDate)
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
