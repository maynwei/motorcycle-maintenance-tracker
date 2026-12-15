package com.motorcycletracker

import com.motorcycletracker.data.local.dao.LicenseDao
import com.motorcycletracker.data.local.entity.LicenseEntity
import com.motorcycletracker.ui.documents.LicenseDocumentsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LicenseDocumentsViewModelTest {
    @Test
    fun renewalSavesTheExpiryDateProvidedByTheUser() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val dao = FakeLicenseDao(
                LicenseEntity(
                    id = 1L,
                    holderName = "Test License Holder",
                    licenseType = "C",
                    expiryDate = "2026-12-01",
                    createdAt = 1L,
                    updatedAt = 1L
                )
            )
            val viewModel = LicenseDocumentsViewModel(dao)

            viewModel.renewLicense(1L, "2030-07-14")
            advanceUntilIdle()

            assertEquals("2030-07-14", dao.getById(1L)?.expiryDate)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class FakeLicenseDao(initialLicense: LicenseEntity) : LicenseDao {
        private val licenses = MutableStateFlow(listOf(initialLicense))

        override fun observeAll(): Flow<List<LicenseEntity>> = licenses

        override suspend fun getAll(): List<LicenseEntity> = licenses.value

        override suspend fun getById(id: Long): LicenseEntity? =
            licenses.value.firstOrNull { it.id == id }

        override suspend fun insert(license: LicenseEntity): Long {
            licenses.value = licenses.value + license
            return license.id
        }

        override suspend fun insertAll(licenses: List<LicenseEntity>) {
            this.licenses.value = licenses
        }

        override suspend fun update(license: LicenseEntity) {
            licenses.value = licenses.value.map {
                if (it.id == license.id) license else it
            }
        }

        override suspend fun deleteById(id: Long) {
            licenses.value = licenses.value.filterNot { it.id == id }
        }

        override suspend fun deleteAll() {
            licenses.value = emptyList()
        }
    }
}
