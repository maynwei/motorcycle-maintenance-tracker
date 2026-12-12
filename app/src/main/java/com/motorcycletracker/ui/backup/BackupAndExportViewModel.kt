package com.motorcycletracker.ui.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.motorcycletracker.data.backup.AppBackupSnapshot
import com.motorcycletracker.data.backup.BackupRepository
import com.motorcycletracker.data.backup.BackupSummary
import com.motorcycletracker.data.backup.BackupValidationError
import com.motorcycletracker.data.backup.BackupValidationResult
import com.motorcycletracker.data.backup.RestoreMode
import com.motorcycletracker.data.backup.RestoreOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PendingRestorePreview(
    val snapshot: AppBackupSnapshot,
    val summary: BackupSummary,
    val currentDataBackedUp: Boolean = false,
    val restoreMode: RestoreMode = RestoreMode.MY_DATA
)

sealed interface BackupAndExportStatus {
    data object BackupExported : BackupAndExportStatus
    data object CsvExported : BackupAndExportStatus
    data class RestoreSucceeded(
        val summary: BackupSummary,
        val mode: RestoreMode
    ) : BackupAndExportStatus
    data class ValidationFailed(val errors: Set<BackupValidationError>) : BackupAndExportStatus
    data object IoFailed : BackupAndExportStatus
}

data class BackupAndExportUiState(
    val isBusy: Boolean = false,
    val pendingRestore: PendingRestorePreview? = null,
    val status: BackupAndExportStatus? = null
)

/**
 * Coordinates JSON full backup export, strictly validated non-merging restore,
 * and RFC-4180 CSV report export without performing storage I/O on the main thread.
 */
class BackupAndExportViewModel(
    private val backupRepository: BackupRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupAndExportUiState())
    val uiState: StateFlow<BackupAndExportUiState> = _uiState.asStateFlow()

    fun exportBackup(
        writeContent: suspend (String) -> Unit,
        markRestoreBackupDone: Boolean = false
    ) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, status = null) }
        viewModelScope.launch {
            try {
                withContext(ioDispatcher) {
                    val json = backupRepository.exportBackupJson()
                    writeContent(json)
                }
                _uiState.update { current ->
                    current.copy(
                        isBusy = false,
                        pendingRestore = if (markRestoreBackupDone) {
                            current.pendingRestore?.copy(currentDataBackedUp = true)
                        } else {
                            current.pendingRestore
                        },
                        status = BackupAndExportStatus.BackupExported
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                _uiState.update { it.copy(isBusy = false, status = BackupAndExportStatus.IoFailed) }
            }
        }
    }

    fun exportCsv(writeContent: suspend (String) -> Unit) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, status = null) }
        viewModelScope.launch {
            try {
                withContext(ioDispatcher) {
                    val csv = backupRepository.exportCsvReport()
                    writeContent(csv)
                }
                _uiState.update { it.copy(isBusy = false, status = BackupAndExportStatus.CsvExported) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                _uiState.update { it.copy(isBusy = false, status = BackupAndExportStatus.IoFailed) }
            }
        }
    }

    fun inspectRestoreFile(readContent: suspend () -> String) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, status = null) }
        viewModelScope.launch {
            try {
                val result = withContext(ioDispatcher) {
                    val rawJson = readContent()
                    backupRepository.validateBackupJson(rawJson)
                }
                when (result) {
                    is BackupValidationResult.Valid -> {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                pendingRestore = PendingRestorePreview(
                                    snapshot = result.snapshot,
                                    summary = result.summary,
                                    currentDataBackedUp = false
                                ),
                                status = null
                            )
                        }
                    }

                    is BackupValidationResult.Invalid -> {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                pendingRestore = null,
                                status = BackupAndExportStatus.ValidationFailed(result.errors)
                            )
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        pendingRestore = null,
                        status = BackupAndExportStatus.IoFailed
                    )
                }
            }
        }
    }

    fun confirmPendingRestore() {
        val preview = _uiState.value.pendingRestore ?: return
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, status = null) }
        viewModelScope.launch {
            try {
                val outcome = withContext(ioDispatcher) {
                    backupRepository.restoreFromSnapshot(preview.snapshot, preview.restoreMode)
                }
                when (outcome) {
                    is RestoreOutcome.Restored -> {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                pendingRestore = null,
                                status = BackupAndExportStatus.RestoreSucceeded(
                                    outcome.summary,
                                    outcome.mode
                                )
                            )
                        }
                    }

                    is RestoreOutcome.Rejected -> {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                pendingRestore = null,
                                status = BackupAndExportStatus.ValidationFailed(outcome.errors)
                            )
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                _uiState.update { it.copy(isBusy = false, status = BackupAndExportStatus.IoFailed) }
            }
        }
    }

    fun dismissPendingRestore() {
        _uiState.update { it.copy(pendingRestore = null) }
    }

    fun selectRestoreMode(mode: RestoreMode) {
        _uiState.update { state ->
            state.copy(pendingRestore = state.pendingRestore?.copy(restoreMode = mode))
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(status = null) }
    }
}
