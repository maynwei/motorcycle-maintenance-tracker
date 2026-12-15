package com.motorcycletracker

import com.motorcycletracker.data.backup.AppBackupSnapshot
import com.motorcycletracker.data.backup.BackupReminderSettings
import com.motorcycletracker.data.backup.BackupRepository
import com.motorcycletracker.data.backup.BackupSummary
import com.motorcycletracker.data.backup.BackupValidationError
import com.motorcycletracker.data.backup.BackupValidationResult
import com.motorcycletracker.data.backup.RestoreOutcome
import com.motorcycletracker.data.backup.RestoreMode
import com.motorcycletracker.ui.backup.BackupAndExportStatus
import com.motorcycletracker.ui.backup.BackupAndExportViewModel
import java.io.IOException
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BackupAndExportViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun exportBackupAndCsv_writeGeneratedPayloadsAndSetSuccessStatus() = runTest {
        val repo = FakeBackupRepository()
        val viewModel = BackupAndExportViewModel(repo, testDispatcher)
        var writtenJson = ""
        var writtenCsv = ""

        viewModel.exportBackup(writeContent = { writtenJson = it })
        advanceUntilIdle()
        assertEquals("{\"schemaVersion\":1}", writtenJson)
        assertEquals(BackupAndExportStatus.BackupExported, viewModel.uiState.value.status)

        viewModel.exportCsv(writeContent = { writtenCsv = it })
        advanceUntilIdle()
        assertEquals("RecordType,MotorcycleName", writtenCsv)
        assertEquals(BackupAndExportStatus.CsvExported, viewModel.uiState.value.status)
    }

    @Test
    fun restoreFlow_previewBackupFirstThenConfirmAndDismissPaths() = runTest {
        val repo = FakeBackupRepository()
        val viewModel = BackupAndExportViewModel(repo, testDispatcher)

        // Invalid backup rejects immediately without opening confirmation preview.
        viewModel.inspectRestoreFile { "bad-json" }
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.pendingRestore)
        assertEquals(
            BackupAndExportStatus.ValidationFailed(setOf(BackupValidationError.INVALID_JSON)),
            viewModel.uiState.value.status
        )

        // Valid backup opens confirmation dialog preview.
        viewModel.inspectRestoreFile { "VALID" }
        advanceUntilIdle()
        val preview = viewModel.uiState.value.pendingRestore!!
        assertEquals(2, preview.summary.motorcycleCount)
        assertFalse(preview.currentDataBackedUp)
        assertEquals(RestoreMode.MY_DATA, preview.restoreMode)

        // User chooses "Backup Current Data First" while keeping confirmation dialog open.
        var backedUpJson = ""
        viewModel.exportBackup(
            writeContent = { backedUpJson = it },
            markRestoreBackupDone = true
        )
        advanceUntilIdle()
        assertEquals("{\"schemaVersion\":1}", backedUpJson)
        assertTrue(viewModel.uiState.value.pendingRestore!!.currentDataBackedUp)

        // User confirms replacement restore.
        viewModel.selectRestoreMode(RestoreMode.COMPLETE)
        viewModel.confirmPendingRestore()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.pendingRestore)
        assertEquals(1, repo.restoreCalls)
        assertEquals(RestoreMode.COMPLETE, repo.lastRestoreMode)
        assertEquals(
            BackupAndExportStatus.RestoreSucceeded(repo.validSummary, RestoreMode.COMPLETE),
            viewModel.uiState.value.status
        )
    }

    @Test
    fun dismissAndIoError_handleEdgeCasesGracefully() = runTest {
        val repo = FakeBackupRepository()
        val viewModel = BackupAndExportViewModel(repo, testDispatcher)

        viewModel.inspectRestoreFile { "VALID" }
        advanceUntilIdle()
        viewModel.dismissPendingRestore()
        assertNull(viewModel.uiState.value.pendingRestore)
        assertEquals(0, repo.restoreCalls)

        viewModel.exportCsv { throw IOException("Disk full") }
        advanceUntilIdle()
        assertEquals(BackupAndExportStatus.IoFailed, viewModel.uiState.value.status)
    }
}

private class FakeBackupRepository : BackupRepository {
    var restoreCalls = 0
    var lastRestoreMode: RestoreMode? = null
    val sampleSnapshot = AppBackupSnapshot(
        schemaVersion = 1,
        exportedAtEpochMillis = 50_000L,
        motorcycles = emptyList(),
        odometerEntries = emptyList(),
        maintenanceRules = emptyList(),
        maintenanceRecords = emptyList(),
        expenses = emptyList(),
        reminderSettings = BackupReminderSettings(
            maintenanceRemindersEnabled = true,
            odometerRemindersEnabled = true,
            odometerReminderIntervalDays = 14
        )
    )
    val validSummary = BackupSummary(
        exportedAtEpochMillis = 50_000L,
        motorcycleCount = 2,
        odometerEntryCount = 3,
        ruleCount = 4,
        recordCount = 5,
        expenseCount = 6
    )

    override suspend fun exportBackupJson(nowEpochMillis: Long): String = "{\"schemaVersion\":1}"

    override suspend fun exportBackupZip(nowEpochMillis: Long): ByteArray =
        byteArrayOf()

    override fun validateBackupJson(rawJson: String): BackupValidationResult =
        if (rawJson == "VALID") {
            BackupValidationResult.Valid(sampleSnapshot, validSummary)
        } else {
            BackupValidationResult.Invalid(setOf(BackupValidationError.INVALID_JSON))
        }

    override suspend fun restoreFromSnapshot(
        snapshot: AppBackupSnapshot,
        mode: RestoreMode
    ): RestoreOutcome {
        restoreCalls++
        lastRestoreMode = mode
        return RestoreOutcome.Restored(validSummary, mode)
    }

    override suspend fun exportCsvReport(zoneId: ZoneId): String = "RecordType,MotorcycleName"
}
