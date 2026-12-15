package com.motorcycletracker.ui.common

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.motorcycletracker.R
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluator

@Composable
fun RegistrationExpiryDialog(
    currentExpiryDate: String?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    initialDate: String? = null,
    titleResource: Int = R.string.dialog_update_registration_title,
    fieldLabelResource: Int = R.string.field_registration_expiry,
    invalidDateErrorResource: Int = R.string.error_invalid_registration_date,
    inputTestTag: String = "registration_expiry_input",
    saveButtonTestTag: String = "btn_save_registration_expiry",
    messageResource: Int? = null
) {
    var dateInput by remember(currentExpiryDate, initialDate) {
        mutableStateOf(
            initialDate?.takeIf(RegistrationExpiryEvaluator::isValidIsoDate)
                ?: currentExpiryDate?.takeIf(RegistrationExpiryEvaluator::isValidIsoDate)
                ?: ""
        )
    }
    var hasInvalidDate by remember { mutableStateOf(false) }

    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleResource)) },
        text = {
            Column {
                messageResource?.let {
                    Text(
                        text = stringResource(it),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                IsoDatePickerField(
                    value = dateInput.takeIf(String::isNotBlank),
                    onValueChange = {
                        dateInput = it
                        hasInvalidDate = false
                    },
                    label = stringResource(fieldLabelResource),
                    placeholder = stringResource(R.string.hint_iso_date),
                    supportingText = if (hasInvalidDate) {
                        stringResource(invalidDateErrorResource)
                    } else {
                        null
                    },
                    isError = hasInvalidDate,
                    testTag = inputTestTag,
                    onClear = {
                        dateInput = ""
                        hasInvalidDate = false
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val date = dateInput.trim()
                    if (RegistrationExpiryEvaluator.isValidIsoDate(date)) {
                        onSave(date)
                    } else {
                        hasInvalidDate = true
                    }
                },
                modifier = Modifier.testTag(saveButtonTestTag)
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
