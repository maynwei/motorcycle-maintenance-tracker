package com.motorcycletracker.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.motorcycletracker.data.local.dao.OilProductDao
import com.motorcycletracker.data.local.dao.MotorcycleModelDao
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelTirePressureEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.repository.EditMotorcycleInput
import com.motorcycletracker.data.repository.GarageRepository
import com.motorcycletracker.data.repository.TireRepository
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.domain.tire.TireDotCode
import com.motorcycletracker.data.seed.MotorcycleModelIds
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val motorcycles: List<MotorcycleEntity> = emptyList(),
    val oilProducts: List<OilProductEntity> = emptyList(),
    val motorcycleModels: List<MotorcycleModelEntity> = emptyList(),
    val oilCompatibility: List<MotorcycleModelOilCompatibilityEntity> = emptyList(),
    val motorcycleTires: List<MotorcycleTireEntity> = emptyList(),
    val tirePressureSpecifications: List<MotorcycleModelTirePressureEntity> = emptyList(),
    val isLoading: Boolean = true,
    val showResetConfirmation: Boolean = false,
    val message: String? = null
)

class ProfileViewModel(
    private val garageRepository: GarageRepository,
    private val oilProductDao: OilProductDao,
    private val motorcycleModelDao: MotorcycleModelDao,
    private val tireRepository: TireRepository,
    private val resetProfile: suspend (Long) -> Unit
) : ViewModel() {
    private val actions = MutableStateFlow(ProfileUiState())

    private val profileData = combine(
        garageRepository.observeMotorcycles(),
        oilProductDao.observeAll(),
        motorcycleModelDao.observeAll(),
        motorcycleModelDao.observeAllOilCompatibility(),
        tireRepository.observeAllTires()
    ) { motorcycles, oils, models, compatibility, tires ->
        ProfileDataSnapshot(motorcycles, oils, models, compatibility, tires)
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        profileData,
        motorcycleModelDao.observeAllTirePressures(),
        actions
    ) { data, tirePressureSpecifications, current ->
        current.copy(
            motorcycles = data.motorcycles,
            oilProducts = data.oils,
            motorcycleModels = data.models,
            oilCompatibility = data.oilCompatibility,
            motorcycleTires = data.tires,
            tirePressureSpecifications = tirePressureSpecifications,
            isLoading = false
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ProfileUiState()
    )

    private data class ProfileDataSnapshot(
        val motorcycles: List<MotorcycleEntity>,
        val oils: List<OilProductEntity>,
        val models: List<MotorcycleModelEntity>,
        val oilCompatibility: List<MotorcycleModelOilCompatibilityEntity>,
        val tires: List<MotorcycleTireEntity>
    )

    fun requestReset() = actions.update { it.copy(showResetConfirmation = true) }
    fun cancelReset() = actions.update { it.copy(showResetConfirmation = false) }

    fun confirmReset(motorcycleId: Long) {
        viewModelScope.launch {
            resetProfile(motorcycleId)
            actions.update {
                it.copy(showResetConfirmation = false, message = "profile_reset")
            }
        }
    }

    fun clearMessage() = actions.update { it.copy(message = null) }

    fun updateRegistrationExpiry(motorcycleId: Long, isoDate: String) {
        viewModelScope.launch {
            garageRepository.updateRegistrationExpiry(motorcycleId, isoDate)
        }
    }

    fun updatePlateExpiry(motorcycleId: Long, isoDate: String) {
        viewModelScope.launch {
            garageRepository.updatePlateExpiry(motorcycleId, isoDate)
        }
    }

    fun updateTireDotCode(motorcycleId: Long, position: TirePosition, dotCode: TireDotCode?) {
        viewModelScope.launch {
            val updated = tireRepository.updateDotCode(
                motorcycleId,
                position,
                dotCode,
                System.currentTimeMillis()
            )
            actions.update { current ->
                when {
                    !updated -> current.copy(message = "profile_update_failed")
                    current.message == "profile_update_failed" -> current.copy(message = null)
                    else -> current
                }
            }
        }
    }

    fun selectOil(motorcycle: MotorcycleEntity, oilProductId: String?) {
        val validOilIds = if (motorcycle.modelId == null) {
            uiState.value.oilProducts
                .filter { it.category == OilCategory.ENGINE }
                .mapTo(mutableSetOf()) { it.id }
        } else {
            uiState.value.oilCompatibility
                .filter {
                    it.modelId == motorcycle.modelId && it.category == OilCategory.ENGINE
                }
                .mapTo(mutableSetOf()) { it.oilProductId }
        }
        require(oilProductId == null || oilProductId in validOilIds) {
            "Selected oil is not compatible with this motorcycle model"
        }
        viewModelScope.launch {
            garageRepository.updateMotorcycleProfile(
                EditMotorcycleInput(
                    id = motorcycle.id,
                    name = motorcycle.name,
                    brand = motorcycle.brand,
                    model = motorcycle.model,
                    year = motorcycle.year,
                    variant = motorcycle.variant,
                    isVariantConfirmed = motorcycle.isVariantConfirmed,
                    hasUnknownServiceHistory = motorcycle.hasUnknownServiceHistory,
                    notes = motorcycle.notes,
                    registrationNumber = motorcycle.registrationNumber,
                    registrationExpiryDate = motorcycle.registrationExpiryDate,
                    plateExpiryDate = motorcycle.plateExpiryDate,
                    annualTaxIdr = motorcycle.annualTaxIdr,
                    frontTireBrand = motorcycle.frontTireBrand,
                    frontTireSize = motorcycle.frontTireSize,
                    frontTireProductionYear = motorcycle.frontTireProductionYear,
                    rearTireBrand = motorcycle.rearTireBrand,
                    rearTireSize = motorcycle.rearTireSize,
                    rearTireProductionYear = motorcycle.rearTireProductionYear,
                    selectedOilProductId = oilProductId,
                    selectedFinalDriveOilProductId = motorcycle.selectedFinalDriveOilProductId,
                    personalOilTargetKm = motorcycle.personalOilTargetKm,
                    modelId = motorcycle.modelId
                )
            )
        }
    }

    fun selectFinalDriveOil(motorcycle: MotorcycleEntity, oilProductId: String?) {
        val validOilIds = if (motorcycle.modelId == null) {
            uiState.value.oilProducts
                .filter { it.category == OilCategory.FINAL_DRIVE }
                .mapTo(mutableSetOf()) { it.id }
        } else {
            uiState.value.oilCompatibility
                .filter {
                    it.modelId == motorcycle.modelId && it.category == OilCategory.FINAL_DRIVE
                }
                .mapTo(mutableSetOf()) { it.oilProductId }
        }
        require(oilProductId == null || oilProductId in validOilIds) {
            "Selected final-drive oil is not compatible with this motorcycle model"
        }
        viewModelScope.launch {
            garageRepository.updateMotorcycleProfile(
                EditMotorcycleInput(
                    id = motorcycle.id,
                    name = motorcycle.name,
                    brand = motorcycle.brand,
                    model = motorcycle.model,
                    year = motorcycle.year,
                    variant = motorcycle.variant,
                    isVariantConfirmed = motorcycle.isVariantConfirmed,
                    hasUnknownServiceHistory = motorcycle.hasUnknownServiceHistory,
                    notes = motorcycle.notes,
                    registrationNumber = motorcycle.registrationNumber,
                    registrationExpiryDate = motorcycle.registrationExpiryDate,
                    plateExpiryDate = motorcycle.plateExpiryDate,
                    annualTaxIdr = motorcycle.annualTaxIdr,
                    frontTireBrand = motorcycle.frontTireBrand,
                    frontTireSize = motorcycle.frontTireSize,
                    frontTireProductionYear = motorcycle.frontTireProductionYear,
                    rearTireBrand = motorcycle.rearTireBrand,
                    rearTireSize = motorcycle.rearTireSize,
                    rearTireProductionYear = motorcycle.rearTireProductionYear,
                    selectedOilProductId = motorcycle.selectedOilProductId,
                    selectedFinalDriveOilProductId = oilProductId,
                    personalOilTargetKm = motorcycle.personalOilTargetKm,
                    modelId = motorcycle.modelId
                )
            )
        }
    }

    fun isSeededModelProfile(motorcycle: MotorcycleEntity): Boolean =
        motorcycle.modelId == MotorcycleModelIds.YAMAHA_VIXION_3C1
}
