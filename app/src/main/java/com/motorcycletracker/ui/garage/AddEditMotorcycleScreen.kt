package com.motorcycletracker.ui.garage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motorcycletracker.R
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.domain.template.MotorcycleTemplatePreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditMotorcycleScreen(
    viewModel: AddEditMotorcycleViewModel,
    onNavigateBack: () -> Unit,
    onSaved: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            if (uiState.isEditMode) R.string.title_edit_motorcycle else R.string.title_add_motorcycle
                        )
                    )
                },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.isEditMode) {
                val selectedModel = uiState.motorcycleModels.firstOrNull {
                    it.id == uiState.selectedModelId
                }
                Text(
                    text = selectedModel?.let {
                        stringResource(
                            R.string.label_model_specification,
                            "${it.manufacturer} ${it.modelName} ${it.modelCode.orEmpty()}".trim()
                        )
                    } ?: stringResource(R.string.label_model_custom),
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                ModelSelector(
                    models = uiState.motorcycleModels,
                    selectedModelId = uiState.selectedModelId,
                    onSelect = viewModel::onModelSelected
                )
                if (uiState.selectedModelId != null) {
                    Text(
                        text = stringResource(R.string.label_model_templates_applied),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::onNameChange,
                label = { Text(stringResource(R.string.field_bike_name)) },
                isError = uiState.nameError != null,
                supportingText = fieldErrorText(uiState.nameError),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_bike_name")
            )

            OutlinedTextField(
                value = uiState.brand,
                onValueChange = viewModel::onBrandChange,
                label = { Text(stringResource(R.string.field_brand)) },
                isError = uiState.brandError != null,
                supportingText = fieldErrorText(uiState.brandError),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_bike_brand")
            )

            OutlinedTextField(
                value = uiState.model,
                onValueChange = viewModel::onModelChange,
                label = { Text(stringResource(R.string.field_model)) },
                isError = uiState.modelError != null,
                supportingText = fieldErrorText(uiState.modelError),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_bike_model")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = uiState.yearText,
                    onValueChange = viewModel::onYearChange,
                    label = { Text(stringResource(R.string.field_year)) },
                    isError = uiState.yearError != null,
                    supportingText = fieldErrorText(uiState.yearError),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_bike_year")
                )

                OutlinedTextField(
                    value = uiState.variant,
                    onValueChange = viewModel::onVariantChange,
                    label = { Text(stringResource(R.string.field_variant)) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_bike_variant")
                )
            }

            if (!uiState.isEditMode) {
                OutlinedTextField(
                    value = uiState.initialOdometerText,
                    onValueChange = viewModel::onInitialOdometerChange,
                    label = { Text(stringResource(R.string.field_initial_odometer)) },
                    isError = uiState.odometerError != null,
                    supportingText = fieldErrorText(uiState.odometerError),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_initial_odometer")
                )
            }

            LabeledSwitch(
                label = stringResource(R.string.toggle_variant_confirmed),
                checked = uiState.isVariantConfirmed,
                onCheckedChange = viewModel::onVariantConfirmedChange
            )

            LabeledSwitch(
                label = stringResource(R.string.toggle_unknown_history),
                checked = uiState.hasUnknownServiceHistory,
                onCheckedChange = viewModel::onUnknownHistoryChange
            )

            Text(
                text = stringResource(R.string.section_registration_tires),
                style = MaterialTheme.typography.titleMedium
            )
            OutlinedTextField(
                value = uiState.registrationNumber,
                onValueChange = viewModel::onRegistrationNumberChange,
                label = { Text(stringResource(R.string.field_registration_number)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.registrationExpiryDate,
                onValueChange = viewModel::onRegistrationExpiryChange,
                label = { Text(stringResource(R.string.field_registration_expiry)) },
                supportingText = { Text(stringResource(R.string.hint_iso_date)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.plateExpiryText,
                onValueChange = viewModel::onPlateExpiryChange,
                label = { Text(stringResource(R.string.field_plate_expiry)) },
                isError = uiState.plateExpiryError,
                supportingText = {
                    Text(
                        stringResource(
                            if (uiState.plateExpiryError) R.string.error_invalid_plate_date
                            else R.string.hint_plate_expiry
                        )
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_plate_expiry")
            )
            OutlinedTextField(
                value = uiState.annualTaxText,
                onValueChange = viewModel::onAnnualTaxChange,
                label = { Text(stringResource(R.string.field_annual_tax)) },
                isError = uiState.metadataError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.section_front_tire),
                style = MaterialTheme.typography.titleSmall
            )
            OutlinedTextField(
                value = uiState.frontTireBrand,
                onValueChange = viewModel::onFrontTireBrandChange,
                label = { Text(stringResource(R.string.field_tire_brand)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_front_tire_brand")
            )
            OutlinedTextField(
                value = uiState.frontTireModel,
                onValueChange = viewModel::onFrontTireModelChange,
                label = { Text(stringResource(R.string.field_tire_model)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_front_tire_model")
            )
            OutlinedTextField(
                value = uiState.frontTireSize,
                onValueChange = viewModel::onFrontTireSizeChange,
                label = { Text(stringResource(R.string.field_tire_size)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_front_tire_size")
            )
            TireDotInputField(
                value = uiState.frontTireDotText,
                isError = uiState.frontTireDotError,
                testTag = "input_front_tire_dot",
                onValueChange = viewModel::onFrontTireDotChange
            )
            OutlinedTextField(
                value = uiState.frontTireProductionYear,
                onValueChange = viewModel::onFrontTireYearChange,
                label = { Text(stringResource(R.string.field_tire_production_year)) },
                isError = uiState.metadataError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.section_rear_tire),
                style = MaterialTheme.typography.titleSmall
            )
            OutlinedTextField(
                value = uiState.rearTireBrand,
                onValueChange = viewModel::onRearTireBrandChange,
                label = { Text(stringResource(R.string.field_tire_brand)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_rear_tire_brand")
            )
            OutlinedTextField(
                value = uiState.rearTireModel,
                onValueChange = viewModel::onRearTireModelChange,
                label = { Text(stringResource(R.string.field_tire_model)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
                    .testTag("input_rear_tire_model")
            )
            OutlinedTextField(
                value = uiState.rearTireSize,
                onValueChange = viewModel::onRearTireSizeChange,
                label = { Text(stringResource(R.string.field_tire_size)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_rear_tire_size")
            )
            TireDotInputField(
                value = uiState.rearTireDotText,
                isError = uiState.rearTireDotError,
                testTag = "input_rear_tire_dot",
                onValueChange = viewModel::onRearTireDotChange
            )
            OutlinedTextField(
                value = uiState.rearTireProductionYear,
                onValueChange = viewModel::onRearTireYearChange,
                label = { Text(stringResource(R.string.field_tire_production_year)) },
                isError = uiState.metadataError != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (uiState.selectedModelId != null) {
                val compatibleEngineOils = uiState.oilProducts.filter { product ->
                    product.category == OilCategory.ENGINE &&
                        uiState.oilCompatibility.any {
                            it.modelId == uiState.selectedModelId &&
                                it.oilProductId == product.id &&
                                it.category == OilCategory.ENGINE
                        }
                }
                OilProductSelector(
                    label = stringResource(R.string.field_engine_oil),
                    selectedProductId = uiState.selectedOilProductId,
                    products = compatibleEngineOils,
                    testTag = "input_engine_oil",
                    onSelect = viewModel::onSelectedOilProductChange
                )
                if (uiState.selectedModelId == "honda_genio_110") {
                    Text(
                        text = stringResource(R.string.label_genio_tire_fitment_confirmed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedTextField(
                value = uiState.personalOilTargetText,
                onValueChange = viewModel::onPersonalOilTargetChange,
                label = { Text(stringResource(R.string.field_personal_oil_target)) },
                isError = uiState.metadataError != null,
                supportingText = if (uiState.metadataError != null) {
                    { Text(stringResource(R.string.error_invalid_profile_metadata)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (!uiState.isEditMode && uiState.selectedModelId == null) {
                PresetSelector(
                    selected = uiState.selectedPreset,
                    onSelect = viewModel::onPresetSelected
                )
            }

            OutlinedTextField(
                value = uiState.notes,
                onValueChange = viewModel::onNotesChange,
                label = { Text(stringResource(R.string.field_notes)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (uiState.saveError) {
                Text(
                    text = stringResource(R.string.error_save_motorcycle_profile),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("text_save_motorcycle_error")
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = { viewModel.save(onSaved) },
                enabled = !uiState.isSaving && !uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_save_motorcycle")
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}

@Composable
private fun TireDotInputField(
    value: String,
    isError: Boolean,
    testTag: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.field_tire_dot_code)) },
        placeholder = { Text("3525") },
        supportingText = {
            Text(
                stringResource(
                    if (isError) R.string.error_invalid_tire_dot
                    else R.string.hint_tire_dot_format
                )
            )
        },
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun OilProductSelector(
    label: String,
    selectedProductId: String?,
    products: List<OilProductEntity>,
    testTag: String,
    onSelect: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedProduct = products.firstOrNull { it.id == selectedProductId }
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = products.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            ) {
                Text(
                    selectedProduct?.let {
                        "${it.brand} ${it.productName} (${it.sae})"
                    } ?: stringResource(R.string.label_select_oil_product)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                products.forEach { product ->
                    DropdownMenuItem(
                        text = { Text("${product.brand} ${product.productName} (${product.sae})") },
                        onClick = {
                            onSelect(product.id)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelSelector(
    models: List<MotorcycleModelEntity>,
    selectedModelId: String?,
    onSelect: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = models.firstOrNull { it.id == selectedModelId }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("model_selector")
        ) {
            Text(
                selected?.let {
                    "${it.manufacturer} ${it.modelName} ${it.modelCode.orEmpty()}".trim()
                } ?: stringResource(R.string.label_select_model)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.label_custom_model)) },
                onClick = {
                    onSelect(null)
                    expanded = false
                },
                modifier = Modifier.testTag("model_option_custom")
            )
            models.forEach { model ->
                DropdownMenuItem(
                    text = {
                        Text("${model.manufacturer} ${model.modelName} ${model.modelCode.orEmpty()}".trim())
                    },
                    onClick = {
                        onSelect(model.id)
                        expanded = false
                    },
                    modifier = Modifier.testTag("model_option_${model.id}")
                )
            }
        }
    }
}

@Composable
private fun LabeledSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PresetSelector(
    selected: MotorcycleTemplatePreset,
    onSelect: (MotorcycleTemplatePreset) -> Unit
) {
    val options = listOf(
        MotorcycleTemplatePreset.VIXION_GENERIC_BASELINE to R.string.preset_vixion_generic,
        MotorcycleTemplatePreset.GENERIC_COMMUTER to R.string.preset_generic_commuter,
        MotorcycleTemplatePreset.CUSTOM_EMPTY to R.string.preset_custom_empty
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.label_template_preset),
            style = MaterialTheme.typography.titleMedium
        )
        options.forEach { (preset, labelRes) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selected == preset,
                        onClick = { onSelect(preset) },
                        role = Role.RadioButton
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selected == preset,
                    onClick = null
                )
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Text(
                text = stringResource(R.string.preset_disclaimer),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

@Composable
private fun fieldErrorText(error: AddEditFieldError?): (@Composable () -> Unit)? =
    error?.let {
        {
            val res = when (it) {
                AddEditFieldError.REQUIRED -> R.string.error_required_field
                AddEditFieldError.INVALID_YEAR -> R.string.error_invalid_year
                AddEditFieldError.INVALID_ODOMETER -> R.string.error_invalid_odometer
                AddEditFieldError.INVALID_METADATA -> R.string.error_invalid_profile_metadata
            }
            Text(text = stringResource(res))
        }
    }
