package com.motorcycletracker.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.repository.EditMotorcycleInput
import com.motorcycletracker.data.repository.GarageRepository
import com.motorcycletracker.data.repository.NewMotorcycleInput
import com.motorcycletracker.data.repository.TireRepository
import com.motorcycletracker.data.seed.TireCatalog
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.domain.notification.PlateExpiryDateFormatter
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluator
import com.motorcycletracker.domain.tire.TireDotCodeParser
import com.motorcycletracker.domain.template.MotorcycleTemplatePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AddEditFieldError {
    REQUIRED,
    INVALID_YEAR,
    INVALID_ODOMETER,
    INVALID_METADATA
}

data class AddEditMotorcycleUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val name: String = "",
    val brand: String = "",
    val model: String = "",
    val yearText: String = "",
    val variant: String = "",
    val isVariantConfirmed: Boolean = false,
    val initialOdometerText: String = "",
    val hasUnknownServiceHistory: Boolean = true,
    val notes: String = "",
    val registrationNumber: String = "",
    val registrationExpiryDate: String = "",
    val plateExpiryText: String = "",
    val annualTaxText: String = "",
    val frontTireBrand: String = "",
    val frontTireModel: String = "",
    val frontTireSize: String = "",
    val frontTireProductionYear: String = "",
    val frontTireDotText: String = "",
    val rearTireBrand: String = "",
    val rearTireModel: String = "",
    val rearTireSize: String = "",
    val rearTireProductionYear: String = "",
    val rearTireDotText: String = "",
    val selectedOilProductId: String? = null,
    val selectedFinalDriveOilProductId: String? = null,
    val oilProducts: List<OilProductEntity> = emptyList(),
    val oilCompatibility: List<MotorcycleModelOilCompatibilityEntity> = emptyList(),
    val personalOilTargetText: String = "",
    val selectedModelId: String? = null,
    val motorcycleModels: List<MotorcycleModelEntity> = emptyList(),
    val selectedPreset: MotorcycleTemplatePreset = MotorcycleTemplatePreset.GENERIC_COMMUTER,
    val nameError: AddEditFieldError? = null,
    val brandError: AddEditFieldError? = null,
    val modelError: AddEditFieldError? = null,
    val yearError: AddEditFieldError? = null,
    val odometerError: AddEditFieldError? = null,
    val metadataError: AddEditFieldError? = null,
    val plateExpiryError: Boolean = false,
    val frontTireDotError: Boolean = false,
    val rearTireDotError: Boolean = false,
    val isSaving: Boolean = false,
    val saveError: Boolean = false
)

class AddEditMotorcycleViewModel(
    private val motorcycleId: Long?,
    private val garageRepository: GarageRepository,
    private val motorcycleModelsFlow: Flow<List<MotorcycleModelEntity>> = flowOf(emptyList()),
    private val oilProductsFlow: Flow<List<OilProductEntity>> = flowOf(emptyList()),
    private val oilCompatibilityFlow: Flow<List<MotorcycleModelOilCompatibilityEntity>> =
        flowOf(emptyList()),
    private val tireRepository: TireRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AddEditMotorcycleUiState(
            isEditMode = motorcycleId != null,
            isLoading = motorcycleId != null
        )
    )
    val uiState: StateFlow<AddEditMotorcycleUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            motorcycleModelsFlow.collect { models ->
                _uiState.update { it.copy(motorcycleModels = models) }
            }
        }
        viewModelScope.launch {
            oilProductsFlow.collect { products ->
                _uiState.update { it.copy(oilProducts = products) }
            }
        }
        viewModelScope.launch {
            oilCompatibilityFlow.collect { compatibility ->
                _uiState.update { it.copy(oilCompatibility = compatibility) }
            }
        }
        if (motorcycleId != null) {
            viewModelScope.launch {
                val existing = garageRepository.getMotorcycle(motorcycleId)
                if (existing != null) {
                    val preferences =
                        garageRepository.getMotorcyclePreferences(existing.id)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            name = existing.name,
                            brand = existing.brand,
                            model = existing.model,
                            yearText = existing.year?.toString().orEmpty(),
                            variant = existing.variant.orEmpty(),
                            isVariantConfirmed = existing.isVariantConfirmed,
                            hasUnknownServiceHistory = existing.hasUnknownServiceHistory,
                            notes = existing.notes.orEmpty(),
                            registrationNumber = existing.registrationNumber.orEmpty(),
                            registrationExpiryDate = existing.registrationExpiryDate.orEmpty(),
                            plateExpiryText = PlateExpiryDateFormatter
                                .toMonthYear(existing.plateExpiryDate).orEmpty(),
                            annualTaxText = existing.annualTaxIdr?.toString().orEmpty(),
                            frontTireBrand = existing.frontTireBrand.orEmpty(),
                            frontTireSize = existing.frontTireSize.orEmpty(),
                            frontTireProductionYear = existing.frontTireProductionYear?.toString().orEmpty(),
                            rearTireBrand = existing.rearTireBrand.orEmpty(),
                            rearTireSize = existing.rearTireSize.orEmpty(),
                            rearTireProductionYear = existing.rearTireProductionYear?.toString().orEmpty(),
                            selectedOilProductId = if (preferences != null) {
                                preferences.preferredOilProductId
                            } else {
                                null
                            },
                            selectedFinalDriveOilProductId = if (preferences != null) {
                                preferences.preferredFinalDriveOilProductId
                            } else {
                                null
                            },
                            selectedModelId = existing.modelId,
                            personalOilTargetText = if (preferences != null) {
                                preferences.personalOilTargetKm?.toString().orEmpty()
                            } else {
                                ""
                            }
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
            tireRepository?.let { repository ->
                viewModelScope.launch {
                    repository.observeTires(motorcycleId).collect { tires ->
                        val front = tires.singleOrNull { it.position == TirePosition.FRONT }
                        val rear = tires.singleOrNull { it.position == TirePosition.REAR }
                        _uiState.update {
                            it.copy(
                                frontTireBrand = front?.brand.orEmpty(),
                                frontTireModel = front?.model.orEmpty(),
                                frontTireSize = front?.tireSize.orEmpty(),
                                frontTireProductionYear = front?.dotYear?.toString().orEmpty(),
                                frontTireDotText = TireDotCodeParser.format(
                                    front?.dotWeek,
                                    front?.dotYear
                                ),
                                rearTireBrand = rear?.brand.orEmpty(),
                                rearTireModel = rear?.model.orEmpty(),
                                rearTireSize = rear?.tireSize.orEmpty(),
                                rearTireProductionYear = rear?.dotYear?.toString().orEmpty(),
                                rearTireDotText = TireDotCodeParser.format(
                                    rear?.dotWeek,
                                    rear?.dotYear
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = null) }
    fun onBrandChange(value: String) = _uiState.update {
        it.copy(
            brand = value,
            brandError = null,
            selectedModelId = if (it.isEditMode) it.selectedModelId else null
        )
    }
    fun onModelChange(value: String) = _uiState.update {
        it.copy(
            model = value,
            modelError = null,
            selectedModelId = if (it.isEditMode) it.selectedModelId else null
        )
    }
    fun onYearChange(value: String) = _uiState.update { it.copy(yearText = value, yearError = null) }
    fun onVariantChange(value: String) = _uiState.update { it.copy(variant = value) }
    fun onVariantConfirmedChange(value: Boolean) = _uiState.update { it.copy(isVariantConfirmed = value) }
    fun onInitialOdometerChange(value: String) =
        _uiState.update { it.copy(initialOdometerText = value, odometerError = null) }
    fun onUnknownHistoryChange(value: Boolean) =
        _uiState.update { it.copy(hasUnknownServiceHistory = value) }
    fun onNotesChange(value: String) = _uiState.update { it.copy(notes = value) }
    fun onRegistrationNumberChange(value: String) = _uiState.update { it.copy(registrationNumber = value) }
    fun onRegistrationExpiryChange(value: String) = _uiState.update { it.copy(registrationExpiryDate = value) }
    fun onPlateExpiryChange(value: String) =
        _uiState.update { it.copy(plateExpiryText = value, plateExpiryError = false) }
    fun onAnnualTaxChange(value: String) = _uiState.update { it.copy(annualTaxText = value) }
    fun onFrontTireBrandChange(value: String) = _uiState.update { it.copy(frontTireBrand = value) }
    fun onFrontTireModelChange(value: String) = _uiState.update { it.copy(frontTireModel = value) }
    fun onFrontTireSizeChange(value: String) = _uiState.update { it.copy(frontTireSize = value) }
    fun onFrontTireYearChange(value: String) = _uiState.update { it.copy(frontTireProductionYear = value) }
    fun onFrontTireDotChange(value: String) =
        _uiState.update { it.copy(frontTireDotText = value, frontTireDotError = false) }
    fun onRearTireBrandChange(value: String) = _uiState.update { it.copy(rearTireBrand = value) }
    fun onRearTireModelChange(value: String) = _uiState.update { it.copy(rearTireModel = value) }
    fun onRearTireSizeChange(value: String) = _uiState.update { it.copy(rearTireSize = value) }
    fun onRearTireYearChange(value: String) = _uiState.update { it.copy(rearTireProductionYear = value) }
    fun onRearTireDotChange(value: String) =
        _uiState.update { it.copy(rearTireDotText = value, rearTireDotError = false) }
    fun onPersonalOilTargetChange(value: String) = _uiState.update { it.copy(personalOilTargetText = value) }
    fun onSelectedOilProductChange(value: String?) =
        _uiState.update { it.copy(selectedOilProductId = value) }
    fun onPresetSelected(preset: MotorcycleTemplatePreset) =
        _uiState.update { it.copy(selectedPreset = preset) }
    fun onModelSelected(modelId: String?) = _uiState.update { current ->
        val selected = current.motorcycleModels.firstOrNull { it.id == modelId }
        if (selected == null) {
            if (current.selectedModelId == null) {
                current.copy(selectedModelId = null)
            } else {
                current.copy(
                    selectedModelId = null,
                    brand = "",
                    model = "",
                    variant = "",
                    isVariantConfirmed = false,
                    frontTireBrand = "",
                    frontTireModel = "",
                    frontTireSize = "",
                    frontTireProductionYear = "",
                    frontTireDotText = "",
                    rearTireBrand = "",
                    rearTireModel = "",
                    rearTireSize = "",
                    rearTireProductionYear = "",
                    rearTireDotText = "",
                    selectedOilProductId = null,
                    personalOilTargetText = ""
                )
            }
        } else {
            val tireProduct = TireCatalog.forModel(selected.id).firstOrNull()
            current.copy(
                selectedModelId = selected.id,
                brand = selected.manufacturer,
                model = selected.modelName,
                variant = selected.modelCode.orEmpty(),
                isVariantConfirmed = selected.modelCode != null,
                frontTireBrand = tireProduct?.brand.orEmpty(),
                frontTireModel = tireProduct?.model.orEmpty(),
                frontTireSize = selected.frontTireSize.orEmpty(),
                frontTireProductionYear = "",
                frontTireDotText = "",
                rearTireBrand = tireProduct?.brand.orEmpty(),
                rearTireModel = tireProduct?.model.orEmpty(),
                rearTireSize = selected.rearTireSize.orEmpty(),
                rearTireProductionYear = "",
                rearTireDotText = "",
                selectedOilProductId = null,
                personalOilTargetText = current.personalOilTargetText
            )
        }
    }

    fun save(onSaved: (Long) -> Unit) {
        val current = _uiState.value
        if (current.isSaving) return

        val nameErr = if (current.name.isBlank()) AddEditFieldError.REQUIRED else null
        val brandErr = if (current.brand.isBlank()) AddEditFieldError.REQUIRED else null
        val modelErr = if (current.model.isBlank()) AddEditFieldError.REQUIRED else null

        val trimmedYear = current.yearText.trim()
        val parsedYear = if (trimmedYear.isEmpty()) {
            null
        } else {
            trimmedYear.toIntOrNull()?.takeIf { it in 1950..2100 }
        }
        val yearErr = if (trimmedYear.isNotEmpty() && parsedYear == null) {
            AddEditFieldError.INVALID_YEAR
        } else {
            null
        }

        val parsedOdometer = if (current.isEditMode) {
            0
        } else {
            current.initialOdometerText.trim().toIntOrNull()?.takeIf { it >= 0 }
        }
        val odoErr = if (!current.isEditMode && parsedOdometer == null) {
            AddEditFieldError.INVALID_ODOMETER
        } else {
            null
        }
        val annualTax = current.annualTaxText.trim().takeIf { it.isNotEmpty() }?.toLongOrNull()
        val frontYear = current.frontTireProductionYear.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        val rearYear = current.rearTireProductionYear.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        val frontDotCode = current.frontTireDotText.trim().takeIf { it.isNotEmpty() }
            ?.let(TireDotCodeParser::parse)
        val rearDotCode = current.rearTireDotText.trim().takeIf { it.isNotEmpty() }
            ?.let(TireDotCodeParser::parse)
        val frontDotError = current.frontTireDotText.isNotBlank() && frontDotCode == null
        val rearDotError = current.rearTireDotText.isNotBlank() && rearDotCode == null
        val personalOilTargetText = current.personalOilTargetText.trim()
        val personalOilTarget = personalOilTargetText.takeIf(String::isNotEmpty)
            ?.toIntOrNull()
        val registrationDateError = current.registrationExpiryDate.isNotBlank() &&
            !RegistrationExpiryEvaluator.isValidIsoDate(current.registrationExpiryDate.trim())
        val plateExpiryDate = current.plateExpiryText.trim()
            .takeIf(String::isNotEmpty)
            ?.let(PlateExpiryDateFormatter::toIsoDate)
        val plateDateError = current.plateExpiryText.isNotBlank() && plateExpiryDate == null
        val metadataErr = if (
            (current.annualTaxText.isNotBlank() && (annualTax == null || annualTax < 0L)) ||
            (current.frontTireProductionYear.isNotBlank() && frontYear?.let { it !in 1900..2100 } != false) ||
            (current.rearTireProductionYear.isNotBlank() && rearYear?.let { it !in 1900..2100 } != false) ||
            (personalOilTargetText.isNotEmpty() &&
                (personalOilTarget == null || personalOilTarget < 1)) ||
                registrationDateError
        ) AddEditFieldError.INVALID_METADATA else null

        if (nameErr != null || brandErr != null || modelErr != null || yearErr != null ||
            odoErr != null || metadataErr != null || plateDateError ||
            frontDotError || rearDotError
        ) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    brandError = brandErr,
                    modelError = modelErr,
                    yearError = yearErr,
                    odometerError = odoErr,
                    metadataError = metadataErr,
                    plateExpiryError = plateDateError,
                    frontTireDotError = frontDotError,
                    rearTireDotError = rearDotError
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isSaving = true,
                saveError = false,
                plateExpiryError = false,
                frontTireDotError = false,
                rearTireDotError = false
            )
        }
        viewModelScope.launch {
            if (motorcycleId == null) {
                val createdId = garageRepository.addMotorcycleWithPreset(
                    input = NewMotorcycleInput(
                        name = current.name,
                        brand = current.brand,
                        model = current.model,
                        year = parsedYear,
                        variant = current.variant,
                        isVariantConfirmed = current.isVariantConfirmed,
                        initialOdometerKm = parsedOdometer!!,
                        hasUnknownServiceHistory = current.hasUnknownServiceHistory,
                        notes = current.notes,
                        registrationNumber = current.registrationNumber,
                        registrationExpiryDate = current.registrationExpiryDate,
                        plateExpiryDate = plateExpiryDate,
                        annualTaxIdr = annualTax,
                        frontTireBrand = current.frontTireBrand,
                        frontTireModel = current.frontTireModel,
                        frontTireSize = current.frontTireSize,
                        frontTireProductionYear = frontDotCode?.year ?: frontYear,
                        frontTireDotCode = frontDotCode,
                        rearTireBrand = current.rearTireBrand,
                        rearTireModel = current.rearTireModel,
                        rearTireSize = current.rearTireSize,
                        rearTireProductionYear = rearDotCode?.year ?: rearYear,
                        rearTireDotCode = rearDotCode,
                        selectedOilProductId = current.selectedOilProductId,
                        selectedFinalDriveOilProductId = current.selectedFinalDriveOilProductId,
                        modelId = current.selectedModelId,
                        personalOilTargetKm = personalOilTarget
                    ),
                    preset = current.selectedPreset
                )
                _uiState.update { it.copy(isSaving = false) }
                onSaved(createdId)
            } else {
                val saved = garageRepository.updateMotorcycleProfile(
                    input = EditMotorcycleInput(
                        id = motorcycleId,
                        name = current.name,
                        brand = current.brand,
                        model = current.model,
                        year = parsedYear,
                        variant = current.variant,
                        isVariantConfirmed = current.isVariantConfirmed,
                        hasUnknownServiceHistory = current.hasUnknownServiceHistory,
                        notes = current.notes,
                        registrationNumber = current.registrationNumber,
                        registrationExpiryDate = current.registrationExpiryDate,
                        plateExpiryDate = plateExpiryDate,
                        annualTaxIdr = annualTax,
                        frontTireBrand = current.frontTireBrand,
                        frontTireModel = current.frontTireModel,
                        frontTireSize = current.frontTireSize,
                        frontTireProductionYear = frontDotCode?.year ?: frontYear,
                        frontTireDotCode = frontDotCode,
                        rearTireBrand = current.rearTireBrand,
                        rearTireModel = current.rearTireModel,
                        rearTireSize = current.rearTireSize,
                        rearTireProductionYear = rearDotCode?.year ?: rearYear,
                        rearTireDotCode = rearDotCode,
                        syncMotorcycleTires = tireRepository != null,
                        selectedOilProductId = current.selectedOilProductId,
                        selectedFinalDriveOilProductId = current.selectedFinalDriveOilProductId,
                        personalOilTargetKm = personalOilTarget
                    )
                )
                _uiState.update {
                    it.copy(isSaving = false, saveError = !saved)
                }
                if (saved) {
                    onSaved(motorcycleId)
                }
            }

        }
    }

}
