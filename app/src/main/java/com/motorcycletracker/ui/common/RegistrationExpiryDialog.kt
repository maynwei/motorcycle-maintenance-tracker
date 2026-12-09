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
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluator
import java.time.LocalDate

@Composable
fun RegistrationExpiryDialog(
    currentExpiryDate: String?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var dateInput by remember(currentExpiryDate) {
        mutableStateOf(defaultRegistrationExpiry(currentExpiryDate))
    }
    var hasInvalidDate by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_update_registration_title)) },
        text = {
            OutlinedTextField(
                value = dateInput,
                onValueChange = {
                    dateInput = it
                    hasInvalidDate = false
                },
                label = { Text(stringResource(R.string.field_registration_expiry)) },
                placeholder = { Text(stringResource(R.string.hint_iso_date)) },
                singleLine = true,
                isError = hasInvalidDate,
                supportingText = if (hasInvalidDate) {
                    { Text(stringResource(R.string.error_invalid_registration_date)) }
                } else {
                    null
                },
                modifier = Modifier.testTag("registration_expiry_input")
            )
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
                modifier = Modifier.testTag("btn_save_registration_expiry")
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
