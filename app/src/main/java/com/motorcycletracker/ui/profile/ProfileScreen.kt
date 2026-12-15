package com.motorcycletracker.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.motorcycletracker.ui.common.FinalDriveOilSelector
import com.motorcycletracker.ui.common.finalDriveOilOptions
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelTirePressureEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.FINAL_DRIVE_OIL_COMPONENT_NAME
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.seed.TireCompound
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.domain.tire.TireDotCode
import com.motorcycletracker.domain.tire.TireDotCodeParser
import com.motorcycletracker.domain.tire.TireFitmentRatingMatch
import com.motorcycletracker.domain.tire.TireFitmentRatingMatcher
import com.motorcycletracker.data.seed.TireCatalogProduct
import com.motorcycletracker.data.seed.compatibleTireCatalogProducts
import com.motorcycletracker.domain.tire.TirePressureConverter
import com.motorcycletracker.domain.tire.TireScheduleEvaluator
import com.motorcycletracker.domain.oil.OilCompatibilityEvaluator
import com.motorcycletracker.ui.education.EducationArticleIds
import com.motorcycletracker.ui.education.EducationArticleLink
import java.time.LocalDate
import java.time.Period

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit,
    onEditMotorcycle: (Long) -> Unit,
    onAddMotorcycle: () -> Unit,
    onOpenOilCatalog: (String?) -> Unit,
    onLogTireChange: (Long) -> Unit,
    onOpenEducationArticle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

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
                .imePadding()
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
                    preferences = state.motorcyclePreferences
                        .firstOrNull { it.motorcycleId == bike.id },
                    oils = state.oilProducts,
                    motorcycleModels = state.motorcycleModels,
                    oilCompatibility = state.oilCompatibility,
                    tireCatalogProducts = compatibleTireCatalogProducts(
                        products = state.tireCatalogProducts,
                        compatibility = state.tireCompatibility,
                        modelId = bike.modelId
                    ),
                    tires = state.motorcycleTires.filter { it.motorcycleId == bike.id },
                    tirePressureSpecifications = state.tirePressureSpecifications
                        .filter { it.modelId == bike.modelId },
                    onOpenOilCatalog = { onOpenOilCatalog(bike.modelId) },
                    onEdit = { onEditMotorcycle(bike.id) },
                    onSelectOil = { viewModel.selectOil(bike, it) },
                    onSelectFinalDriveOil = { viewModel.selectFinalDriveOil(bike, it) },
                    onClearPersonalPreferences = {
                        viewModel.clearPersonalPreferences(bike)
                    },
                    onUpdateRegistrationExpiry = {
                        viewModel.updateRegistrationExpiry(bike.id, it)
                    },
                    onUpdatePlateExpiry = {
                        viewModel.updatePlateExpiry(bike.id, it)
                    },
                    onUpdateTireDotCode = { position, dotCode ->
                        viewModel.updateTireDotCode(bike.id, position, dotCode)
                    },
                    onLogTireChange = { onLogTireChange(bike.id) },
                    onOpenEducationArticle = onOpenEducationArticle
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun MotorcycleProfileCard(
    motorcycle: MotorcycleEntity,
    preferences: MotorcyclePreferencesEntity?,
    oils: List<OilProductEntity>,
    motorcycleModels: List<MotorcycleModelEntity>,
    oilCompatibility: List<MotorcycleModelOilCompatibilityEntity>,
    tireCatalogProducts: List<TireCatalogProduct>,
    tires: List<MotorcycleTireEntity>,
    tirePressureSpecifications: List<MotorcycleModelTirePressureEntity>,
    onOpenOilCatalog: () -> Unit,
    onEdit: () -> Unit,
    onSelectOil: (String?) -> Unit,
    onSelectFinalDriveOil: (String?) -> Unit,
    onClearPersonalPreferences: () -> Unit,
    onUpdateRegistrationExpiry: (String) -> Unit,
    onUpdatePlateExpiry: (String?) -> Unit,
    onUpdateTireDotCode: (TirePosition, TireDotCode?) -> Unit,
    onLogTireChange: () -> Unit,
    onOpenEducationArticle: (String) -> Unit
) {
    val selectedOilId = preferences?.preferredOilProductId
    val selectedFinalDriveOilId = preferences?.preferredFinalDriveOilProductId
    val selectedOil = oils.firstOrNull {
        it.id == selectedOilId && it.category == OilCategory.ENGINE
    }
    val selectedFinalDriveOil = oils.firstOrNull {
        it.id == selectedFinalDriveOilId &&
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
    val availableFinalDriveOils = finalDriveOilOptions(
        modelId = motorcycle.modelId,
        oils = oils,
        compatibility = oilCompatibility
    )
    var oilMenuExpanded by remember { mutableStateOf(false) }
    var showRegistrationDialog by remember { mutableStateOf(false) }
    var showPlateDialog by remember { mutableStateOf(false) }
    var showTireLearnSheet by remember { mutableStateOf(false) }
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
            TireSpecificationsBlock(
                motorcycle = motorcycle,
                tires = tires,
                tireCatalogProducts = tireCatalogProducts,
                tireSizes = tireSizes,
                pressureSpecifications = tirePressureSpecifications,
                onEditDot = { editingTirePosition = it },
                onLearn = { showTireLearnSheet = true }
            )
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
            if (OilCompatibilityEvaluator.shouldShowVixionManualSaeNote(
                    selectedModel,
                    selectedOil?.sae
                )
            ) {
                Text(
                    stringResource(R.string.note_vixion_manual_sae),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("note_vixion_manual_sae_${motorcycle.id}")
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
                FinalDriveOilSelector(
                    selectedOil = selectedFinalDriveOil,
                    options = availableFinalDriveOils,
                    testTag = "final_drive_oil_selector_${motorcycle.id}",
                    onSelect = onSelectFinalDriveOil
                )
            }
            TextButton(
                onClick = onClearPersonalPreferences,
                modifier = Modifier.testTag("btn_clear_motorcycle_preferences_${motorcycle.id}")
            ) {
                Text(stringResource(R.string.action_clear_personal_preferences))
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
                TireDotEditDialog(
                    position = position,
                    currentDotCode = TireDotCodeParser.format(tire?.dotWeek, tire?.dotYear),
                    legacyYear = tire?.dotYear,
                    onDismiss = { editingTirePosition = null },
                    onSave = { dotCode ->
                        onUpdateTireDotCode(position, dotCode)
                        editingTirePosition = null
                    }
                )
            }
        }
    }

    if (showTireLearnSheet) {
        ModalBottomSheet(onDismissRequest = { showTireLearnSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.tire_catalog_learn_title),
                    style = MaterialTheme.typography.titleLarge
                )
                listOf(
                    EducationArticleIds.TIRE_COMPOUND to R.string.education_link_tire_compound,
                    EducationArticleIds.TIRE_DOT to R.string.education_link_tire_dot,
                    EducationArticleIds.TIRE_RATINGS to R.string.education_link_tire_ratings
                ).forEach { (articleId, labelResource) ->
                    EducationArticleLink(
                        labelResource = labelResource,
                        testTag = "profile_tire_learn_${articleId}_${motorcycle.id}",
                        onClick = {
                            showTireLearnSheet = false
                            onOpenEducationArticle(articleId)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TireSpecificationsBlock(
    motorcycle: MotorcycleEntity,
    tires: List<MotorcycleTireEntity>,
    tireCatalogProducts: List<TireCatalogProduct>,
    tireSizes: MotorcycleTireSizes,
    pressureSpecifications: List<MotorcycleModelTirePressureEntity>,
    onEditDot: (TirePosition) -> Unit,
    onLearn: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_tire_specs_${motorcycle.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            stringResource(R.string.profile_tire_specifications_title),
            style = MaterialTheme.typography.titleSmall
        )
        TirePosition.entries.forEach { position ->
            val isFront = position == TirePosition.FRONT
            val tire = tires.firstOrNull { it.position == position }
            val size = if (isFront) tireSizes.front else tireSizes.rear
            val ratingMatch = TireFitmentRatingMatcher.match(
                motorcycle,
                position,
                tires,
                tireCatalogProducts
            )
            val catalogProduct = TireFitmentRatingMatcher.matchProduct(
                motorcycle,
                position,
                tires,
                tireCatalogProducts
            )
            val productName = catalogProduct?.let { "${it.brand} ${it.model}" }
                ?: listOfNotNull(
                    tire?.brand?.takeIf(String::isNotBlank),
                    tire?.model?.takeIf(String::isNotBlank)
                ).joinToString(" ").ifBlank { "-" }
            val dotCode = TireDotCodeParser.format(tire?.dotWeek, tire?.dotYear).ifBlank { "-" }
            val age = tireDotAge(tire?.dotWeek, tire?.dotYear)
            val positionName = stringResource(
                if (isFront) R.string.section_front_tire else R.string.section_rear_tire
            )
            val compound = catalogProduct?.let {
                stringResource(tireCompoundStringId(it.compound))
            } ?: "-"
            val compoundLimit = catalogProduct?.compound?.defaultIntervalKm?.let {
                stringResource(R.string.profile_tire_distance_value, it)
            } ?: "-"

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_tire_${position.name.lowercase()}_${motorcycle.id}"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(positionName, style = MaterialTheme.typography.labelLarge)
                Text(
                    stringResource(
                        if (isFront) R.string.label_front_tire_size
                        else R.string.label_rear_tire_size,
                        size ?: "-"
                    ),
                    modifier = Modifier.testTag(
                        "profile_tire_${position.name.lowercase()}_size_${motorcycle.id}"
                    )
                )
                Text(
                    stringResource(R.string.profile_tire_product, productName),
                    modifier = Modifier.testTag(
                        "profile_tire_${position.name.lowercase()}_product_${motorcycle.id}"
                    )
                )
                Text(
                    stringResource(R.string.profile_tire_dot_age, dotCode, age),
                    modifier = Modifier.testTag(
                        "profile_tire_${position.name.lowercase()}_dot_${motorcycle.id}"
                    )
                )
                Text(
                    stringResource(
                        R.string.profile_tire_installed_odometer,
                        tire?.installedAtOdometerKm?.let {
                            stringResource(R.string.profile_tire_distance_value, it)
                        } ?: "-"
                    ),
                    modifier = Modifier.testTag(
                        "profile_tire_${position.name.lowercase()}_installed_odometer_${motorcycle.id}"
                    )
                )
                Text(
                    stringResource(
                        R.string.label_tire_compound,
                        compound
                    ),
                    modifier = Modifier.testTag(
                        "profile_tire_${position.name.lowercase()}_compound_${motorcycle.id}"
                    )
                )
                Text(
                    stringResource(R.string.profile_tire_compound_limit, compoundLimit),
                    modifier = Modifier.testTag(
                        "profile_tire_${position.name.lowercase()}_compound_limit_${motorcycle.id}"
                    )
                )
                ratingMatch?.let { match ->
                    TireProfileRatingDetails(
                        match = match,
                        modifier = Modifier.testTag(
                            "profile_tire_${position.name.lowercase()}_rating_${motorcycle.id}"
                        )
                    )
                } ?: Text(
                    "-",
                    modifier = Modifier.testTag(
                        "profile_tire_${position.name.lowercase()}_rating_${motorcycle.id}"
                    )
                )
                if (pressureSpecifications.isEmpty()) {
                    Text(
                        stringResource(R.string.profile_tire_pressure, positionName, "-"),
                        modifier = Modifier.testTag(
                            "profile_tire_${position.name.lowercase()}_pressure_${motorcycle.id}"
                        )
                    )
                } else {
                    pressureSpecifications.forEach { pressure ->
                        val kpa = if (isFront) {
                            pressure.frontPressureKpa
                        } else {
                            pressure.rearPressureKpa
                        }
                        Text(
                            stringResource(
                                R.string.profile_tire_pressure,
                                tirePressureLoadLabel(pressure),
                                stringResource(
                                    R.string.label_tire_pressure_kpa_psi,
                                    kpa,
                                    TirePressureConverter.psiFromKpa(kpa)
                                )
                            ),
                            modifier = Modifier.testTag(
                                "profile_tire_${position.name.lowercase()}_pressure_${motorcycle.id}_${pressure.id}"
                            )
                        )
                        Text(
                            stringResource(R.string.label_source, pressure.sourceReference),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag(
                                "profile_tire_${position.name.lowercase()}_pressure_source_${motorcycle.id}_${pressure.id}"
                            )
                        )
                    }
                }
                TextButton(
                    onClick = { onEditDot(position) },
                    modifier = Modifier.testTag(
                        "btn_update_tire_dot_${position.name.lowercase()}_${motorcycle.id}"
                    )
                ) {
                    Text(
                        stringResource(
                            if (isFront) R.string.action_update_tire_dot_front
                            else R.string.action_update_tire_dot_rear
                        )
                    )
                }
            }
            if (position == TirePosition.FRONT) HorizontalDivider()
        }
        TextButton(
            onClick = onLearn,
            modifier = Modifier.testTag("btn_profile_tire_learn_${motorcycle.id}")
        ) {
            Text(stringResource(R.string.tire_catalog_learn_action))
        }
    }
}

@Composable
private fun TireProfileRatingDetails(
    match: TireFitmentRatingMatch,
    modifier: Modifier = Modifier
) {
    val source = stringResource(
        when (match.fitment.ratingSource) {
            com.motorcycletracker.data.seed.TireFitmentRatingSource.OWNER_CONFIRMED ->
                R.string.label_tire_fitment_source_unverified
            com.motorcycletracker.data.seed.TireFitmentRatingSource.UNVERIFIED ->
                R.string.label_tire_fitment_source_unverified
            com.motorcycletracker.data.seed.TireFitmentRatingSource.PRODUCT_LISTING ->
                R.string.label_tire_fitment_source_product_listing
            com.motorcycletracker.data.seed.TireFitmentRatingSource.OWNER_MANUAL ->
                R.string.label_tire_fitment_source_owner_manual
        }
    )
    Text(
        stringResource(
            R.string.label_tire_rating_details,
            match.rating.code,
            match.rating.maxLoadKg,
            match.rating.maxSpeedKmh,
            source
        ),
        modifier = modifier
    )
    match.fitment.noteResourceName?.let { note ->
        Text(
            stringResource(
                if (note == "tire_fitment_check_sidewall") {
                    R.string.tire_fitment_check_sidewall
                } else {
                    R.string.label_unknown
                }
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun tireDotAge(week: Int?, year: Int?): String {
    val dotWeekStart = if (week != null && year != null) {
        TireScheduleEvaluator.dotWeekStartDate(week, year)
    } else {
        null
    }
    val today = LocalDate.now()
    val age = dotWeekStart
        ?.takeIf { !it.isAfter(today) }
        ?.let { Period.between(it, today) }
        ?: return "-"
    return stringResource(R.string.profile_tire_age, age.years, age.months)
}

@Composable
private fun tirePressureLoadLabel(
    pressure: MotorcycleModelTirePressureEntity
): String = when {
    pressure.sameForSoloAndPassenger ||
        (pressure.loadMinKg == null && pressure.loadMaxKg == null) ->
        stringResource(R.string.profile_tire_pressure_all_loads)
    pressure.loadMinKg != null && pressure.loadMaxKg != null ->
        stringResource(
            R.string.profile_tire_pressure_load_range,
            pressure.loadMinKg,
            pressure.loadMaxKg
        )
    pressure.loadMinKg != null ->
        stringResource(R.string.profile_tire_pressure_load_min, pressure.loadMinKg)
    else ->
        stringResource(R.string.profile_tire_pressure_load_max, pressure.loadMaxKg ?: 0)
}

private fun tireCompoundStringId(compound: TireCompound): Int = when (compound) {
    TireCompound.SOFT -> R.string.tire_compound_soft
    TireCompound.MEDIUM -> R.string.tire_compound_medium
    TireCompound.HARD -> R.string.tire_compound_hard
    TireCompound.UNKNOWN -> R.string.tire_compound_unknown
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
        modifier = Modifier.imePadding(),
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
