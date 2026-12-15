package com.motorcycletracker.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.motorcycletracker.R
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IsoDatePickerField(
    value: String?,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    displayValue: String = value.orEmpty(),
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    onClear: (() -> Unit)? = null
) {
    var pickerOpen by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = displayValue,
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        supportingText = supportingText?.let { { Text(it) } },
        isError = isError,
        singleLine = true,
        trailingIcon = {
            Row {
                if (onClear != null && displayValue.isNotBlank()) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("${testTag}_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.action_clear)
                        )
                    }
                }
                IconButton(
                    onClick = { pickerOpen = true },
                    modifier = Modifier.testTag("${testTag}_open")
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = stringResource(R.string.action_select_date)
                    )
                }
            }
        },
        modifier = modifier
            .clickable { pickerOpen = true }
            .testTag(testTag)
    )

    if (pickerOpen) {
        key(value) {
            val initialMillis = value
                ?.takeIf(RegistrationExpiryEvaluator::isValidIsoDate)
                ?.let(::isoDateToUtcMillis)
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = initialMillis
            )
            DatePickerDialog(
                onDismissRequest = { pickerOpen = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { selectedMillis ->
                                onValueChange(isoDateFromUtcMillis(selectedMillis))
                                pickerOpen = false
                            }
                        },
                        enabled = datePickerState.selectedDateMillis != null,
                        modifier = Modifier.testTag("${testTag}_confirm")
                    ) {
                        Text(stringResource(R.string.action_select_date))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { pickerOpen = false },
                        modifier = Modifier.testTag("${testTag}_cancel")
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            ) {
                DatePicker(
                    state = datePickerState,
                    showModeToggle = false,
                    modifier = Modifier.testTag("${testTag}_calendar")
                )
            }
        }
    }
}

private fun isoDateToUtcMillis(isoDate: String): Long =
    LocalDate.parse(isoDate)
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()

private fun isoDateFromUtcMillis(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneOffset.UTC)
        .toLocalDate()
        .toString()
