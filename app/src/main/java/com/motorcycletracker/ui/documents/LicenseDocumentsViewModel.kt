package com.motorcycletracker.ui.documents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.motorcycletracker.data.local.dao.LicenseDao
import com.motorcycletracker.data.local.entity.LicenseEntity
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LicenseDocumentsUiState(
    val licenses: List<LicenseEntity> = emptyList(),
    val isLoading: Boolean = true
)

class LicenseDocumentsViewModel(
    private val licenseDao: LicenseDao
) : ViewModel() {

    val uiState: StateFlow<LicenseDocumentsUiState> = licenseDao.observeAll()
        .map { licenses -> LicenseDocumentsUiState(licenses = licenses, isLoading = false) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LicenseDocumentsUiState()
        )

    fun saveLicense(
        id: Long?,
        holderName: String,
        licenseType: String,
        expiryDate: String,
        notes: String
    ) {
        val normalizedHolder = holderName.trim()
        val normalizedType = licenseType.trim()
        require(normalizedHolder.isNotEmpty()) { "License holder name is required" }
        require(normalizedType.isNotEmpty()) { "License type is required" }
        require(RegistrationExpiryEvaluator.isValidIsoDate(expiryDate)) {
            "License expiry date must be a valid ISO date"
        }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (id == null) {
                licenseDao.insert(
                    LicenseEntity(
                        holderName = normalizedHolder,
                        licenseType = normalizedType,
                        expiryDate = expiryDate,
                        notes = notes.trim().takeIf { it.isNotEmpty() },
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } else {
                val existing = requireNotNull(licenseDao.getById(id)) {
                    "License $id no longer exists"
                }
                licenseDao.update(
                    existing.copy(
                        holderName = normalizedHolder,
                        licenseType = normalizedType,
                        expiryDate = expiryDate,
                        notes = notes.trim().takeIf { it.isNotEmpty() },
                        updatedAt = now
                    )
                )
            }
        }
    }

    fun renewLicense(id: Long, newExpiryDate: String) {
        require(RegistrationExpiryEvaluator.isValidIsoDate(newExpiryDate)) {
            "License expiry date must be a valid ISO date"
        }
        viewModelScope.launch {
            val existing = requireNotNull(licenseDao.getById(id)) {
                "License $id no longer exists"
            }
            licenseDao.update(
                existing.copy(
                    expiryDate = newExpiryDate,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteLicense(id: Long) {
        viewModelScope.launch {
            licenseDao.deleteById(id)
        }
    }
}
