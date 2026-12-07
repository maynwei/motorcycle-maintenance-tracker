package com.motorcycletracker.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.motorcycletracker.data.repository.EditMotorcycleInput
import com.motorcycletracker.data.repository.GarageRepository
import com.motorcycletracker.data.repository.NewMotorcycleInput
import com.motorcycletracker.domain.template.MotorcycleTemplatePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AddEditFieldError {
    REQUIRED,
    INVALID_YEAR,
    INVALID_ODOMETER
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
    val selectedPreset: MotorcycleTemplatePreset = MotorcycleTemplatePreset.GENERIC_COMMUTER,
    val nameError: AddEditFieldError? = null,
    val brandError: AddEditFieldError? = null,
    val modelError: AddEditFieldError? = null,
    val yearError: AddEditFieldError? = null,
    val odometerError: AddEditFieldError? = null,
    val isSaving: Boolean = false
)

class AddEditMotorcycleViewModel(
    private val motorcycleId: Long?,
    private val garageRepository: GarageRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AddEditMotorcycleUiState(
            isEditMode = motorcycleId != null,
            isLoading = motorcycleId != null
        )
    )
    val uiState: StateFlow<AddEditMotorcycleUiState> = _uiState.asStateFlow()

    init {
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
                            notes = existing.notes.orEmpty()
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = null) }
    fun onBrandChange(value: String) = _uiState.update { it.copy(brand = value, brandError = null) }
    fun onModelChange(value: String) = _uiState.update { it.copy(model = value, modelError = null) }
    fun onYearChange(value: String) = _uiState.update { it.copy(yearText = value, yearError = null) }
    fun onVariantChange(value: String) = _uiState.update { it.copy(variant = value) }
    fun onVariantConfirmedChange(value: Boolean) = _uiState.update { it.copy(isVariantConfirmed = value) }
    fun onInitialOdometerChange(value: String) =
        _uiState.update { it.copy(initialOdometerText = value, odometerError = null) }
    fun onUnknownHistoryChange(value: Boolean) =
        _uiState.update { it.copy(hasUnknownServiceHistory = value) }
    fun onNotesChange(value: String) = _uiState.update { it.copy(notes = value) }
    fun onPresetSelected(preset: MotorcycleTemplatePreset) =
        _uiState.update { it.copy(selectedPreset = preset) }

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

        if (nameErr != null || brandErr != null || modelErr != null || yearErr != null || odoErr != null) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    brandError = brandErr,
                    modelError = modelErr,
                    yearError = yearErr,
                    odometerError = odoErr
                )
            }
            return
        }

        _uiState.update { it.copy(isSaving = true) }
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
                        notes = current.notes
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
                        notes = current.notes
                    )
                )
                _uiState.update { it.copy(isSaving = false) }
                onSaved(motorcycleId)
            }
        }
    }
}
