package com.motorcycletracker.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.repository.EditMotorcycleInput
import com.motorcycletracker.data.repository.GarageRepository
import com.motorcycletracker.data.repository.NewMotorcycleInput
import com.motorcycletracker.domain.notification.PlateExpiryDateFormatter
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluator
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
    val frontTireSize: String = "",
    val frontTireProductionYear: String = "",
    val rearTireBrand: String = "",
    val rearTireSize: String = "",
    val rearTireProductionYear: String = "",
    val selectedOilProductId: String? = null,
    val personalOilTargetText: String = "2000",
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
    val isSaving: Boolean = false
)

class AddEditMotorcycleViewModel(
    private val motorcycleId: Long?,
    private val garageRepository: GarageRepository,
    private val motorcycleModelsFlow: Flow<List<MotorcycleModelEntity>> = flowOf(emptyList())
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
        if (motorcycleId != null) {
            viewModelScope.launch {
                val existing = garageRepository.getMotorcycle(motorcycleId)
                if (existing != null) {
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
                            selectedOilProductId = existing.selectedOilProductId,
                            selectedModelId = existing.modelId,
                            personalOilTargetText = existing.personalOilTargetKm.toString()
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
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
    fun onFrontTireSizeChange(value: String) = _uiState.update { it.copy(frontTireSize = value) }
    fun onFrontTireYearChange(value: String) = _uiState.update { it.copy(frontTireProductionYear = value) }
    fun onRearTireBrandChange(value: String) = _uiState.update { it.copy(rearTireBrand = value) }
    fun onRearTireSizeChange(value: String) = _uiState.update { it.copy(rearTireSize = value) }
    fun onRearTireYearChange(value: String) = _uiState.update { it.copy(rearTireProductionYear = value) }
    fun onPersonalOilTargetChange(value: String) = _uiState.update { it.copy(personalOilTargetText = value) }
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
                    personalOilTargetText = "2000"
                )
            }
        } else {
            current.copy(
                selectedModelId = selected.id,
                brand = selected.manufacturer,
                model = selected.modelName,
                variant = selected.modelCode.orEmpty(),
                isVariantConfirmed = true,
                personalOilTargetText = selected.defaultPersonalOilTargetKm
                    ?.toString()
                    ?: current.personalOilTargetText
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
        val personalOilTarget = current.personalOilTargetText.trim().toIntOrNull()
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
            personalOilTarget == null || personalOilTarget < 1 || registrationDateError
        ) AddEditFieldError.INVALID_METADATA else null

        if (nameErr != null || brandErr != null || modelErr != null || yearErr != null ||
            odoErr != null || metadataErr != null || plateDateError
        ) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    brandError = brandErr,
                    modelError = modelErr,
                    yearError = yearErr,
                    odometerError = odoErr,
                    metadataError = metadataErr,
                    plateExpiryError = plateDateError
                )
            }
            return
        }

        _uiState.update { it.copy(isSaving = true, plateExpiryError = false) }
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
                        frontTireSize = current.frontTireSize,
                        frontTireProductionYear = frontYear,
                        rearTireBrand = current.rearTireBrand,
                        rearTireSize = current.rearTireSize,
                        rearTireProductionYear = rearYear,
                        selectedOilProductId = current.selectedOilProductId,
                        modelId = current.selectedModelId,
                        personalOilTargetKm = personalOilTarget!!
                    ),
                    preset = current.selectedPreset
                )
                _uiState.update { it.copy(isSaving = false) }
                onSaved(createdId)
            } else {
                garageRepository.updateMotorcycleProfile(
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
                        frontTireSize = current.frontTireSize,
                        frontTireProductionYear = frontYear,
                        rearTireBrand = current.rearTireBrand,
                        rearTireSize = current.rearTireSize,
                        rearTireProductionYear = rearYear,
                        selectedOilProductId = current.selectedOilProductId,
                        personalOilTargetKm = personalOilTarget!!
                    )
                )
                _uiState.update { it.copy(isSaving = false) }
                onSaved(motorcycleId)
            }

        }
    }

}
