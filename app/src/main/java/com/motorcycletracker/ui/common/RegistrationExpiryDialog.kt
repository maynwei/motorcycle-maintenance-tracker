package com.motorcycletracker.ui.common

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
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
import java.time.LocalDate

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
    messageResource: Int? = null,
    suggestDefaultDate: Boolean = true
) {
    var dateInput by remember(currentExpiryDate, initialDate, suggestDefaultDate) {
        mutableStateOf(
            initialDate?.takeIf(RegistrationExpiryEvaluator::isValidIsoDate)
                ?: if (suggestDefaultDate) defaultRegistrationExpiry(currentExpiryDate) else ""
        )
    }
    var hasInvalidDate by remember { mutableStateOf(false) }

    AlertDialog(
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
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = {
                        dateInput = it
                        hasInvalidDate = false
                    },
                    label = { Text(stringResource(fieldLabelResource)) },
                    placeholder = { Text(stringResource(R.string.hint_iso_date)) },
                    singleLine = true,
                    isError = hasInvalidDate,
                    supportingText = if (hasInvalidDate) {
                        { Text(stringResource(invalidDateErrorResource)) }
                    } else {
                        null
                    },
                    modifier = Modifier.testTag(inputTestTag)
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

private fun defaultRegistrationExpiry(currentExpiryDate: String?): String {
    val baseDate = currentExpiryDate
        ?.takeIf(RegistrationExpiryEvaluator::isValidIsoDate)
        ?.let(LocalDate::parse)
        ?: LocalDate.now()
    return baseDate.plusYears(5).toString()
}
