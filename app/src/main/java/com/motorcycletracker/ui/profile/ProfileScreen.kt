package com.motorcycletracker.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motorcycletracker.R
import com.motorcycletracker.ui.common.RegistrationExpiryDialog
import com.motorcycletracker.ui.common.PlateExpiryDialog
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.FINAL_DRIVE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.domain.tire.TireDotCode
import com.motorcycletracker.domain.tire.TireDotCodeParser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit,
    onEditMotorcycle: (Long) -> Unit,
    onAddMotorcycle: () -> Unit,
    onOpenOilCatalog: (String?) -> Unit,
    onLogTireChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val resetBike = state.motorcycles.firstOrNull(viewModel::isSeededModelProfile)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.more_motorcycle_profile)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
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
                .testTag("profile_list"),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(onClick = onAddMotorcycle, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.action_add_motorcycle))
                }
            }
            item {
                Text(
                    text = stringResource(R.string.section_my_motorcycle),
                    style = MaterialTheme.typography.titleLarge
                )
            }
            if (state.message == "profile_reset") {
                item {
                    Text(
                        text = stringResource(R.string.msg_reset_vixion_success),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("msg_reset_vixion_success")
                    )
                }
            }
            if (state.message == "profile_update_failed") {
                item {
                    Text(
                        text = stringResource(R.string.msg_profile_update_failed),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("msg_profile_update_failed")
                    )
                }
            }
            items(state.motorcycles, key = { "profile_bike_${it.id}" }) { bike ->
                MotorcycleProfileCard(
                    motorcycle = bike,
                    oils = state.oilProducts,
                    motorcycleModels = state.motorcycleModels,
                    oilCompatibility = state.oilCompatibility,
                    tires = state.motorcycleTires.filter { it.motorcycleId == bike.id },
                    onOpenOilCatalog = { onOpenOilCatalog(bike.modelId) },
                    onEdit = { onEditMotorcycle(bike.id) },
                    onSelectOil = { viewModel.selectOil(bike, it) },
                    onSelectFinalDriveOil = { viewModel.selectFinalDriveOil(bike, it) },
                    onUpdateRegistrationExpiry = {
                        viewModel.updateRegistrationExpiry(bike.id, it)
                    },
                    onUpdatePlateExpiry = {
                        viewModel.updatePlateExpiry(bike.id, it)
                    },
                    onUpdateTireDotCode = { position, dotCode ->
                        viewModel.updateTireDotCode(bike.id, position, dotCode)
                    },
                    onLogTireChange = { onLogTireChange(bike.id) }
                )
            }
            if (resetBike != null) {
                item {
                    OutlinedButton(
                        onClick = viewModel::requestReset,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_reset_vixion_profile")
                    ) {
                        Text(stringResource(R.string.action_reset_vixion_profile))
                    }
                }
            }
        }
    }

    if (state.showResetConfirmation && resetBike != null) {
        AlertDialog(
            onDismissRequest = viewModel::cancelReset,
            title = { Text(stringResource(R.string.dialog_reset_vixion_title)) },
            text = { Text(stringResource(R.string.dialog_reset_vixion_message)) },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.confirmReset(resetBike.id) },
                    modifier = Modifier.testTag("btn_confirm_reset_vixion")
                ) {
                    Text(stringResource(R.string.action_reset_vixion_profile))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelReset) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun MotorcycleProfileCard(
    motorcycle: MotorcycleEntity,
    oils: List<OilProductEntity>,
    motorcycleModels: List<MotorcycleModelEntity>,
    oilCompatibility: List<MotorcycleModelOilCompatibilityEntity>,
    tires: List<MotorcycleTireEntity>,
    onOpenOilCatalog: () -> Unit,
    onEdit: () -> Unit,
    onSelectOil: (String?) -> Unit,
    onSelectFinalDriveOil: (String?) -> Unit,
    onUpdateRegistrationExpiry: (String) -> Unit,
    onUpdatePlateExpiry: (String) -> Unit,
    onUpdateTireDotCode: (TirePosition, TireDotCode?) -> Unit,
    onLogTireChange: () -> Unit
) {
    val selectedOil = oils.firstOrNull {
        it.id == motorcycle.selectedOilProductId && it.category == OilCategory.ENGINE
    }
    val selectedFinalDriveOil = oils.firstOrNull {
        it.id == motorcycle.selectedFinalDriveOilProductId &&
            it.category == OilCategory.FINAL_DRIVE
    }
    val selectedModel = motorcycleModels.firstOrNull { it.id == motorcycle.modelId }
    val modelOilCompatibility = oilCompatibility.filter {
        it.modelId == motorcycle.modelId && it.category == OilCategory.ENGINE
    }
    val availableEngineOils = if (motorcycle.modelId == null) {
        oils.filter { it.category == OilCategory.ENGINE }
    } else {
        val compatibleIds = modelOilCompatibility.mapTo(mutableSetOf()) { it.oilProductId }
        oils.filter { it.category == OilCategory.ENGINE && it.id in compatibleIds }
    }
    val hasFinalDriveOilComponent = MotorcycleModelCatalog.templates.any {
        it.modelId == motorcycle.modelId &&
            it.componentName.equals(FINAL_DRIVE_OIL_COMPONENT_NAME, ignoreCase = true)
    }
    val finalDriveCompatibility = oilCompatibility.filter {
        it.modelId == motorcycle.modelId && it.category == OilCategory.FINAL_DRIVE
    }
    val availableFinalDriveOils = if (motorcycle.modelId == null) {
        oils.filter { it.category == OilCategory.FINAL_DRIVE }
    } else {
        val compatibleIds = finalDriveCompatibility.mapTo(mutableSetOf()) { it.oilProductId }
        oils.filter { it.category == OilCategory.FINAL_DRIVE && it.id in compatibleIds }
    }
    var oilMenuExpanded by remember { mutableStateOf(false) }
    var finalDriveOilMenuExpanded by remember { mutableStateOf(false) }
    var showRegistrationDialog by remember { mutableStateOf(false) }
    var showPlateDialog by remember { mutableStateOf(false) }
    var editingTirePosition by remember { mutableStateOf<TirePosition?>(null) }
    val frontTire = tires.firstOrNull { it.position == TirePosition.FRONT }
    val rearTire = tires.firstOrNull { it.position == TirePosition.REAR }
    val tireSizes = ProfileCatalogGrouping.tireSizesForMotorcycle(
        motorcycle = motorcycle,
        tires = tires,
        models = motorcycleModels
    )

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(motorcycle.name, style = MaterialTheme.typography.titleMedium)
                    Text("${motorcycle.brand} ${motorcycle.model} • ${motorcycle.year ?: "—"}")
                    Text(
                        text = selectedModel?.let {
                            stringResource(
                                R.string.label_model_specification,
                                "${it.manufacturer} ${it.modelName} ${it.modelCode.orEmpty()}".trim()
                            )
                        } ?: stringResource(R.string.label_model_custom),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = stringResource(R.string.action_edit)
                    )
                }
            }
            motorcycle.registrationNumber?.let {
                Text(stringResource(R.string.label_registration, it))
            }
            motorcycle.registrationExpiryDate?.let {
                Text(stringResource(R.string.label_registration_expires, it))
            }
            motorcycle.plateExpiryDate?.let {
                Text(stringResource(R.string.label_plate_expires, it))
            }
            TextButton(
                onClick = { showRegistrationDialog = true },
                modifier = Modifier.testTag("btn_update_registration_${motorcycle.id}")
            ) {
                Text(stringResource(R.string.action_update_registration))
            }
            TextButton(
                onClick = { showPlateDialog = true },
                modifier = Modifier.testTag("btn_update_plate_${motorcycle.id}")
            ) {
                Text(stringResource(R.string.action_update_plate))
            }
            motorcycle.annualTaxIdr?.let {
                Text(stringResource(R.string.label_annual_tax, formatIdrProfile(it)))
            }
            Text(
                stringResource(
                    R.string.label_front_tire_size,
                    tireSizes.front ?: stringResource(R.string.label_unknown)
                )
            )
            Text(
                stringResource(
                    R.string.label_rear_tire_size,
                    tireSizes.rear ?: stringResource(R.string.label_unknown)
                )
            )
            Text(
                stringResource(
                    R.string.label_front_tire_dot,
                    TireDotCodeParser.format(frontTire?.dotWeek, frontTire?.dotYear)
                        .ifEmpty { stringResource(R.string.label_unknown) }
                ),
                style = MaterialTheme.typography.bodySmall
            )
            TextButton(
                onClick = { editingTirePosition = TirePosition.FRONT },
                modifier = Modifier.testTag("btn_update_tire_dot_front_${motorcycle.id}")
            ) {
                Text(stringResource(R.string.action_update_tire_dot_front))
            }
            Text(
                stringResource(
                    R.string.label_rear_tire_dot,
                    TireDotCodeParser.format(rearTire?.dotWeek, rearTire?.dotYear)
                        .ifEmpty { stringResource(R.string.label_unknown) }
                ),
                style = MaterialTheme.typography.bodySmall
            )
            TextButton(
                onClick = { editingTirePosition = TirePosition.REAR },
                modifier = Modifier.testTag("btn_update_tire_dot_rear_${motorcycle.id}")
            ) {
                Text(stringResource(R.string.action_update_tire_dot_rear))
            }
            Text(stringResource(R.string.label_oil_category_engine), style = MaterialTheme.typography.labelLarge)
            Button(
                onClick = { oilMenuExpanded = true },
                modifier = Modifier.testTag("oil_selector_${motorcycle.id}")
            ) {
                Text(selectedOil?.productName ?: stringResource(R.string.label_select_engine_oil))
            }
            OutlinedButton(
                onClick = onOpenOilCatalog,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_open_oil_catalog_${motorcycle.id}")
            ) {
                Text(stringResource(R.string.section_oil_catalog))
            }
            DropdownMenu(expanded = oilMenuExpanded, onDismissRequest = { oilMenuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.label_no_selected_oil)) },
                    onClick = {
                        onSelectOil(null)
                        oilMenuExpanded = false
                    }
                )
                availableEngineOils.forEach { oil ->
                    val compatibility = modelOilCompatibility.firstOrNull {
                        it.oilProductId == oil.id
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                "${oil.brand} ${oil.productName} (${oil.sae}, ${oil.jaso})" +
                                    if (compatibility?.isVerified == false || motorcycle.modelId == null) {
                                        " • ${stringResource(R.string.label_unverified_short)}"
                                    } else {
                                        ""
                                    }
                            )
                        },
                        onClick = {
                            onSelectOil(oil.id)
                            oilMenuExpanded = false
                        }
                    )
                }
            }
            val selectedCompatibility = modelOilCompatibility.firstOrNull {
                it.oilProductId == selectedOil?.id
            }
            if (selectedOil != null &&
                (selectedCompatibility?.isVerified != true || motorcycle.modelId == null)
            ) {
                Text(
                    stringResource(R.string.label_oil_compatibility_unverified),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (motorcycle.modelId != null && availableEngineOils.isEmpty()) {
                Text(
                    stringResource(R.string.label_no_compatible_oils),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (hasFinalDriveOilComponent) {
                Text(
                    stringResource(R.string.label_oil_category_final_drive),
                    style = MaterialTheme.typography.labelLarge
                )
                Button(
                    onClick = { finalDriveOilMenuExpanded = true },
                    modifier = Modifier.testTag("final_drive_oil_selector_${motorcycle.id}")
                ) {
                    Text(
                        selectedFinalDriveOil?.productName
                            ?: stringResource(R.string.label_select_oil_product)
                    )
                }
                DropdownMenu(
                    expanded = finalDriveOilMenuExpanded,
                    onDismissRequest = { finalDriveOilMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.label_no_selected_oil)) },
                        onClick = {
                            onSelectFinalDriveOil(null)
                            finalDriveOilMenuExpanded = false
                        }
                    )
                    availableFinalDriveOils.forEach { oil ->
                        val compatibility = finalDriveCompatibility.firstOrNull {
                            it.oilProductId == oil.id
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "${oil.brand} ${oil.productName}" +
                                        if (compatibility?.isVerified == false) {
                                            " • ${stringResource(R.string.label_unverified_short)}"
                                        } else {
                                            ""
                                        }
                                )
                            },
                            onClick = {
                                onSelectFinalDriveOil(oil.id)
                                finalDriveOilMenuExpanded = false
                            }
                        )
                    }
                }
            }
            TextButton(
                onClick = onLogTireChange,
                modifier = Modifier.testTag("btn_log_tire_change_profile_${motorcycle.id}")
            ) {
                Text(stringResource(R.string.action_log_tire_change))
            }

            if (showRegistrationDialog) {
                RegistrationExpiryDialog(
                    currentExpiryDate = motorcycle.registrationExpiryDate,
                    onDismiss = { showRegistrationDialog = false },
                    onSave = { date ->
                        onUpdateRegistrationExpiry(date)
                        showRegistrationDialog = false
                    }
                )
            }
            if (showPlateDialog) {
                PlateExpiryDialog(
                    currentExpiryDate = motorcycle.plateExpiryDate,
                    onDismiss = { showPlateDialog = false },
                    onSave = { date ->
                        onUpdatePlateExpiry(date)
                        showPlateDialog = false
                    }
                )
            }
            editingTirePosition?.let { position ->
                val tire = if (position == TirePosition.FRONT) frontTire else rearTire
                val legacyYear = if (position == TirePosition.FRONT) {
                    motorcycle.frontTireProductionYear
                } else {
                    motorcycle.rearTireProductionYear
                }
                TireDotEditDialog(
                    position = position,
                    currentDotCode = TireDotCodeParser.format(tire?.dotWeek, tire?.dotYear),
                    legacyYear = legacyYear,
                    onDismiss = { editingTirePosition = null },
                    onSave = { dotCode ->
                        onUpdateTireDotCode(position, dotCode)
                        editingTirePosition = null
                    }
                )
            }
        }
    }
}

@Composable
private fun TireDotEditDialog(
    position: TirePosition,
    currentDotCode: String,
    legacyYear: Int?,
    onDismiss: () -> Unit,
    onSave: (TireDotCode?) -> Unit
) {
    var input by remember(position, currentDotCode) { mutableStateOf(currentDotCode) }
    var hasError by remember { mutableStateOf(false) }
    val positionLabel = stringResource(
        if (position == TirePosition.FRONT) R.string.section_front_tire else R.string.section_rear_tire
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_update_tire_dot_title, positionLabel)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                legacyYear?.takeIf { currentDotCode.isBlank() }?.let {
                    Text(stringResource(R.string.label_tire_legacy_year, it))
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        hasError = false
                    },
                    label = { Text(stringResource(R.string.field_tire_dot_code)) },
                    placeholder = { Text("3525") },
                    supportingText = if (hasError) {
                        { Text(stringResource(R.string.error_invalid_tire_dot)) }
                    } else {
                        { Text(stringResource(R.string.hint_tire_dot)) }
                    },
                    isError = hasError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_tire_dot_profile_${position.name.lowercase()}")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val dotCode = if (input.isBlank()) null else TireDotCodeParser.parse(input)
                    if (input.isNotBlank() && dotCode == null) {
                        hasError = true
                    } else {
                        onSave(dotCode)
                    }
                },
                modifier = Modifier.testTag("btn_save_tire_dot_${position.name.lowercase()}")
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

private fun formatIdrProfile(amount: Long): String =
    java.text.NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("id-ID"))
        .format(amount)
