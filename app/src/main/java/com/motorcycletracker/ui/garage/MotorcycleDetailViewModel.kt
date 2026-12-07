package com.motorcycletracker.ui.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.repository.EvaluatedScheduleItem
import com.motorcycletracker.data.repository.GarageRepository
import com.motorcycletracker.data.repository.MaintenanceRepository
import com.motorcycletracker.data.repository.OdometerRejectionReason
import com.motorcycletracker.data.repository.OdometerUpdateOutcome
import com.motorcycletracker.domain.schedule.ScheduleCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OdometerDialogMode {
    NONE,
    NORMAL_UPDATE,
    CORRECTION
}

enum class OdometerDialogError {
    INVALID_NUMBER,
    DECREASE_BLOCKED,
    REASON_REQUIRED
}

data class OdometerDialogState(
    val mode: OdometerDialogMode = OdometerDialogMode.NONE,
    val kmInput: String = "",
    val reasonInput: String = "",
    val error: OdometerDialogError? = null
)

data class MotorcycleDetailUiState(
    val isLoading: Boolean = true,
    val motorcycle: MotorcycleEntity? = null,
    val schedules: List<EvaluatedScheduleItem> = emptyList(),
    val odometerHistory: List<OdometerEntryEntity> = emptyList(),
    val odometerDialog: OdometerDialogState = OdometerDialogState(),
    val showDeleteConfirmation: Boolean = false
)

class MotorcycleDetailViewModel(
    private val motorcycleId: Long,
    private val garageRepository: GarageRepository,
    maintenanceRepository: MaintenanceRepository,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val dialogState = MutableStateFlow(OdometerDialogState())
    private val showDeleteDialog = MutableStateFlow(false)

    val uiState: StateFlow<MotorcycleDetailUiState> = combine(
        garageRepository.observeMotorcycle(motorcycleId),
        maintenanceRepository.observeRules(motorcycleId),
        garageRepository.observeOdometerHistory(motorcycleId),
        dialogState,
        showDeleteDialog
    ) { bike, rules, history, dialog, deleteVisible ->
        val now = clockMillis()
        val evaluated = if (bike == null) {
            emptyList()
        } else {
            rules.filter { it.isActive }.map { rule ->
                EvaluatedScheduleItem(
                    rule = rule,
                    evaluation = ScheduleCalculator.evaluate(
                        rule = rule,
                        currentOdometerKm = bike.currentOdometerKm,
                        currentEpochMillis = now
                    )
                )
            }
        }
        MotorcycleDetailUiState(
            isLoading = false,
            motorcycle = bike,
            schedules = evaluated,
            odometerHistory = history,
            odometerDialog = dialog,
            showDeleteConfirmation = deleteVisible
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MotorcycleDetailUiState()
    )

    fun openNormalUpdateDialog() {
        val currentKm = uiState.value.motorcycle?.currentOdometerKm?.toString().orEmpty()
        dialogState.value = OdometerDialogState(
            mode = OdometerDialogMode.NORMAL_UPDATE,
            kmInput = currentKm
        )
    }

    fun openCorrectionDialog(prefillKm: String? = null) {
        val initial = prefillKm ?: uiState.value.motorcycle?.currentOdometerKm?.toString().orEmpty()
        dialogState.value = OdometerDialogState(
            mode = OdometerDialogMode.CORRECTION,
            kmInput = initial
        )
    }

    fun switchDecreaseToCorrection() {
        dialogState.update {
            it.copy(
                mode = OdometerDialogMode.CORRECTION,
                error = null
            )
        }
    }

    fun dismissOdometerDialog() {
        dialogState.value = OdometerDialogState()
    }

    fun onDialogKmChange(value: String) {
        dialogState.update { it.copy(kmInput = value, error = null) }
    }

    fun onDialogReasonChange(value: String) {
        dialogState.update { it.copy(reasonInput = value, error = null) }
    }

    fun submitOdometerDialog() {
        val currentDialog = dialogState.value
        val parsedKm = currentDialog.kmInput.trim().toIntOrNull()?.takeIf { it >= 0 }
        if (parsedKm == null) {
            dialogState.update { it.copy(error = OdometerDialogError.INVALID_NUMBER) }
            return
        }

        viewModelScope.launch {
            val outcome = when (currentDialog.mode) {
                OdometerDialogMode.NORMAL_UPDATE -> garageRepository.recordOdometerReading(
                    motorcycleId = motorcycleId,
                    newKm = parsedKm,
                    recordedAtEpochMillis = clockMillis()
                )

                OdometerDialogMode.CORRECTION -> garageRepository.correctOdometerReading(
                    motorcycleId = motorcycleId,
                    correctedKm = parsedKm,
                    reason = currentDialog.reasonInput,
                    recordedAtEpochMillis = clockMillis()
                )

                OdometerDialogMode.NONE -> return@launch
            }

            when (outcome) {
                is OdometerUpdateOutcome.Updated -> dismissOdometerDialog()
                is OdometerUpdateOutcome.Rejected -> {
                    val mappedError = when (outcome.reason) {
                        OdometerRejectionReason.DECREASE_NOT_ALLOWED -> OdometerDialogError.DECREASE_BLOCKED
                        OdometerRejectionReason.MISSING_CORRECTION_REASON -> OdometerDialogError.REASON_REQUIRED
                        OdometerRejectionReason.NEGATIVE_READING -> OdometerDialogError.INVALID_NUMBER
                        OdometerRejectionReason.MOTORCYCLE_NOT_FOUND -> null
                    }
                    dialogState.update { it.copy(error = mappedError) }
                }
            }
        }
    }

    fun requestDelete() {
        showDeleteDialog.value = true
    }

    fun dismissDelete() {
        showDeleteDialog.value = false
    }

    fun confirmDelete(onDeleted: () -> Unit) {
        showDeleteDialog.value = false
        viewModelScope.launch {
            garageRepository.deleteMotorcycle(motorcycleId)
            onDeleted()
        }
    }
}
