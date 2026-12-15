package com.motorcycletracker

import com.motorcycletracker.data.backup.AppBackupSnapshot
import com.motorcycletracker.data.backup.BackupMaintenanceRule
import com.motorcycletracker.data.backup.BackupMaintenanceRecord
import com.motorcycletracker.data.backup.BackupLicense
import com.motorcycletracker.data.backup.BackupMotorcycle
import com.motorcycletracker.data.backup.BackupMotorcycleTire
import com.motorcycletracker.data.backup.BackupMotorcyclePreferences
import com.motorcycletracker.data.backup.BackupPersonalData
import com.motorcycletracker.data.backup.BackupPersonalPreferences
import com.motorcycletracker.data.backup.BackupRulePreferences
import com.motorcycletracker.data.backup.BackupReminderSettings
import com.motorcycletracker.data.backup.BackupValidationError
import com.motorcycletracker.data.backup.BackupValidationResult
import com.motorcycletracker.data.backup.BackupValidator
import com.motorcycletracker.data.backup.LICENSES_SINCE_SCHEMA_VERSION
import com.motorcycletracker.data.backup.LocalBackupRepository
import com.motorcycletracker.data.backup.RestoreOutcome
import com.motorcycletracker.data.backup.RestoreMode
import com.motorcycletracker.data.backup.toTireEntities
import com.motorcycletracker.data.backup.withRestoreMode
import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.LicenseDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.MotorcycleTireDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.dao.OilProductDao
import com.motorcycletracker.data.local.dao.PersonalPreferencesDao
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.LicenseEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.RulePreferencesEntity
import com.motorcycletracker.data.local.entity.MotorcycleModelOilCompatibilityEntity
import com.motorcycletracker.data.model.OilCategory
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.seed.MotorcycleModelCatalog
import com.motorcycletracker.data.seed.MotorcycleModelIds
import com.motorcycletracker.data.preferences.ReminderSettings
import com.motorcycletracker.data.preferences.ReminderSettingsSource
import com.motorcycletracker.data.repository.TransactionRunner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSerializerAndValidatorTest {

    @Test
    fun restoreModesUpdateOnlyModelRulesAndPreserveIdsBaselinesAndCustomRules() {
        val genioId = MotorcycleModelIds.HONDA_GENIO_110
        val backup = AppBackupSnapshot(
            schemaVersion = 4,
            exportedAtEpochMillis = 90_000L,
            motorcycles = listOf(
                BackupMotorcycle(
                    id = 7L,
                    name = "Genio",
                    brand = "Honda",
                    model = "Genio",
                    currentOdometerKm = 0,
                    modelId = genioId,
                    createdAtEpochMillis = 1L,
                    updatedAtEpochMillis = 2L,
                    tires = listOf(
                        BackupMotorcycleTire(
                            id = 71L,
                            position = TirePosition.FRONT,
                            dotWeek = 7,
                            dotYear = 2021
                        ),
                        BackupMotorcycleTire(
                            id = 72L,
                            position = TirePosition.REAR,
                            dotWeek = 8,
                            dotYear = 2021
                        )
                    )
                )
            ),
            odometerEntries = emptyList(),
            maintenanceRules = listOf(
                BackupMaintenanceRule(
                    id = 81L,
                    motorcycleId = 7L,
                    componentName = "Tires",
                    activityType = ActivityType.REPLACEMENT,
                    intervalType = IntervalType.HYBRID,
                    intervalKm = 10_000,
                    intervalDays = 1_825,
                    source = ScheduleSource.CUSTOM,
                    sourceReference =
                        "Distance 10,000 km since installation: Custom; tire age 5 years from DOT week/year: Generic",
                    baselineOdometerKm = 321,
                    baselineDateEpochMillis = 654L,
                    personalTargetKm = 8_000,
                    limitKm = 20_000,
                    limitSource = ScheduleSource.CUSTOM,
                    limitReference = "Synthetic user-entered tire limit"
                ),
                BackupMaintenanceRule(
                    id = 82L,
                    motorcycleId = 7L,
                    componentName = "Roller Weight",
                    activityType = ActivityType.INSPECTION,
                    intervalType = IntervalType.DISTANCE,
                    intervalKm = null,
                    intervalDays = null,
                    source = ScheduleSource.GENERIC,
                    sourceReference = "Manual interval not found",
                    baselineOdometerKm = 456,
                    baselineDateEpochMillis = 789L
                ),
                BackupMaintenanceRule(
                    id = 83L,
                    motorcycleId = 7L,
                    componentName = "Synthetic Custom",
                    activityType = ActivityType.INSPECTION,
                    intervalType = IntervalType.TIME,
                    intervalKm = null,
                    intervalDays = 90,
                    source = ScheduleSource.CUSTOM,
                    sourceReference = "Synthetic schedule",
                    baselineDateEpochMillis = 987L,
                    isActive = false
                )
            ),
            maintenanceRecords = listOf(
                BackupMaintenanceRecord(
                    id = 91L,
                    motorcycleId = 7L,
                    ruleId = 82L,
                    componentName = "Roller Weight",
                    activityType = ActivityType.INSPECTION,
                    performedAtEpochMillis = 800L,
                    odometerKm = 1_000
                )
            ),
            expenses = emptyList(),
            reminderSettings = BackupReminderSettings(true, true, 14)
        )
        val templates = MotorcycleModelCatalog.templates.filter { it.modelId == genioId }
        val dataMode = backup.withRestoreMode(
            RestoreMode.MY_DATA,
            mapOf(genioId to templates)
        )
        val tires = dataMode.maintenanceRules.single { it.id == 81L }
        val roller = dataMode.maintenanceRules.single { it.id == 82L }

        assertEquals(10_000, tires.intervalKm)
        assertEquals(1_825, tires.intervalDays)
        assertEquals(ScheduleSource.CUSTOM, tires.source)
        assertEquals(321, tires.baselineOdometerKm)
        assertEquals(654L, tires.baselineDateEpochMillis)
        assertEquals(8_000, tires.personalTargetKm)
        assertEquals(20_000, tires.limitKm)
        assertEquals(ScheduleSource.CUSTOM, tires.limitSource)
        assertEquals("Synthetic user-entered tire limit", tires.limitReference)
        assertNull(roller.intervalKm)
        assertNull(roller.intervalDays)
        assertEquals(IntervalType.DISTANCE, roller.intervalType)
        assertEquals(ScheduleSource.GENERIC, roller.source)
        assertEquals(456, roller.baselineOdometerKm)
        assertEquals(789L, roller.baselineDateEpochMillis)
        assertEquals(83L, dataMode.maintenanceRules.last().id)
        assertEquals("Synthetic schedule", dataMode.maintenanceRules.last().sourceReference)
        assertTrue(!dataMode.maintenanceRules.last().isActive)
        assertEquals(82L, dataMode.maintenanceRecords.single().ruleId)
        assertEquals(listOf(81L, 82L, 83L), dataMode.maintenanceRules.map { it.id })
        assertEquals(backup.personalPreferences, dataMode.personalPreferences)
        assertEquals(
            backup,
            backup.withRestoreMode(RestoreMode.COMPLETE, mapOf(genioId to templates))
        )
    }

    @Test
    fun exportAndRestoreRoundTrip_replacesExistingDataWithoutMerging() = runTest {
        val sourceStore = InMemoryBackupStore()
        sourceStore.reminderSettingsSource.setMaintenanceRemindersEnabled(false)
        sourceStore.reminderSettingsSource.setOdometerRemindersEnabled(true)
        sourceStore.reminderSettingsSource.setOdometerReminderIntervalDays(7)

        sourceStore.motorcycleDao.insertAll(
            listOf(
                MotorcycleEntity(
                    id = 1L,
                    name = "Synthetic Bike",
                    brand = "Yamaha",
                    model = "Vixion 150",
                    year = 2021,
                    variant = "3C1",
                    isVariantConfirmed = true,
                    currentOdometerKm = 12_500,
                    hasUnknownServiceHistory = false,
                    notes = "Synthetic fixture",
                    registrationExpiryDate = "2032-05-12",
                    plateExpiryDate = "2032-04-12",
                    modelId = "yamaha_vixion_3c1",
                    createdAtEpochMillis = 1_000L,
                    updatedAtEpochMillis = 2_000L
                )
            )
        )
        sourceStore.personalPreferencesDao.saveMotorcyclePreferences(
            MotorcyclePreferencesEntity(
                motorcycleId = 1L,
                preferredFinalDriveOilProductId = "synthetic-product-not-in-catalog"
            )
        )
        sourceStore.motorcycleTireDao.insertAll(
            listOf(
                MotorcycleTireEntity(
                    id = 1L,
                    motorcycleId = 1L,
                    position = TirePosition.FRONT,
                    brand = "Synthetic Tire",
                    model = "Front Model",
                    tireSize = "110/70-17",
                    dotWeek = 7,
                    dotYear = 2021,
                    installedAtOdometerKm = 12_000,
                    installedAtEpochMillis = 900L
                )
            )
        )
        sourceStore.odometerDao.insertAll(
            listOf(
                OdometerEntryEntity(
                    id = 10L,
                    motorcycleId = 1L,
                    readingKm = 12_500,
                    recordedAtEpochMillis = 2_000L,
                    isCorrection = true,
                    previousReadingKm = 12_600,
                    correctionReason = "Synthetic correction fixture"
                )
            )
        )
        sourceStore.maintenanceDao.insertRules(
            listOf(
                MaintenanceRuleEntity(
                    id = 20L,
                    motorcycleId = 1L,
                    componentName = "Engine Oil",
                    activityType = ActivityType.REPLACEMENT,
                    intervalType = IntervalType.HYBRID,
                    intervalKm = 2_500,
                    intervalDays = 75,
                    source = ScheduleSource.CUSTOM,
                    sourceReference = "Synthetic schedule fixture",
                    baselineOdometerKm = 12_000,
                    baselineDateEpochMillis = 1_500L,
                    isActive = true
                )
            )
        )
        sourceStore.personalPreferencesDao.saveRulePreferences(
            RulePreferencesEntity(ruleId = 20L, sortOrder = 2)
        )
        sourceStore.maintenanceDao.insertRecords(
            listOf(
                MaintenanceRecordEntity(
                    id = 30L,
                    motorcycleId = 1L,
                    ruleId = 20L,
                    componentName = "Engine Oil",
                    activityType = ActivityType.REPLACEMENT,
                    performedAtEpochMillis = 1_500L,
                    odometerKm = 12_000,
                    inspectionOutcome = InspectionOutcome.GOOD,
                    notes = "Synthetic maintenance fixture",
                    oilProductId = "oil-test-product"
                )
            )
        )
        sourceStore.maintenanceDao.insertExpenses(
            listOf(
                ExpenseEntity(
                    id = 40L,
                    motorcycleId = 1L,
                    maintenanceRecordId = 30L,
                    title = "Synthetic service cost",
                    amountIdr = 25_000L,
                    incurredAtEpochMillis = 1_500L,
                    category = "Maintenance",
                    notes = "Synthetic workshop fixture"
                )
            )
        )
        sourceStore.licenseDao.insert(
            LicenseEntity(
                id = 50L,
                holderName = "Test Holder",
                licenseType = "C",
                expiryDate = "2030-05-10",
                notes = "Keep this note",
                createdAt = 800L,
                updatedAt = 900L
            )
        )

        sourceStore.reminderSettingsSource.setMaintenanceRemindersPreference(false)
        sourceStore.reminderSettingsSource.setOdometerRemindersPreference(true)
        sourceStore.reminderSettingsSource.setOdometerReminderIntervalPreference(7)
        sourceStore.reminderSettingsSource.setDueSoonKmThreshold(750)
        sourceStore.reminderSettingsSource.setDueSoonDaysThreshold(21)
        sourceStore.reminderSettingsSource.setLanguage("id")
        val json = sourceStore.repository.exportBackupJson(nowEpochMillis = 99_999L)
        assertTrue("\"personalData\"" in json)
        assertTrue("\"personalPreferences\"" in json)
        assertTrue("\"appCatalogVersion\"" in json)
        assertTrue(json, "\"selectedOilProductId\"" !in json)
        assertTrue("\"personalTargetKm\"" !in json.substringAfter("\"personalData\"")
            .substringBefore("\"personalPreferences\""))
        val validation = sourceStore.repository.validateBackupJson(json)
        assertTrue(validation.toString(), validation is BackupValidationResult.Valid)
        val valid = validation as BackupValidationResult.Valid
        assertEquals(99_999L, valid.summary.exportedAtEpochMillis)
        assertEquals(AppBackupSnapshot.CURRENT_SCHEMA_VERSION, valid.snapshot.schemaVersion)
        assertEquals(1, valid.summary.motorcycleCount)
        assertEquals(1, valid.summary.odometerEntryCount)
        assertEquals(1, valid.summary.ruleCount)
        assertEquals(1, valid.summary.recordCount)
        assertEquals(1, valid.summary.expenseCount)
        assertEquals(
            "oil-test-product",
            valid.snapshot.maintenanceRecords.single().oilProductId
        )
        assertEquals("yamaha_vixion_3c1", valid.snapshot.motorcycles.single().modelId)
        assertEquals("2032-04-12", valid.snapshot.motorcycles.single().plateExpiryDate)
        assertEquals(
            "synthetic-product-not-in-catalog",
            valid.snapshot.personalPreferences.motorcycles.single()
                .preferredFinalDriveOilProductId
        )
        assertEquals(
            2,
            valid.snapshot.personalPreferences.maintenanceRules.single().sortOrder
        )
        assertEquals(
            BackupReminderSettings(
                maintenanceRemindersEnabled = false,
                odometerRemindersEnabled = true,
                odometerReminderIntervalDays = 7,
                language = "id",
                dueSoonKmThreshold = 750,
                dueSoonDaysThreshold = 21
            ),
            valid.snapshot.reminderSettings
        )
        assertEquals("Test Holder", valid.snapshot.licenses.single().holderName)
        assertEquals(7, valid.snapshot.motorcycles.single().tires.single().dotWeek)
        assertEquals(12_000, valid.snapshot.motorcycles.single().tires.single().installedAtOdometerKm)

        // Pre-populate destination store with unrelated data that MUST NOT merge on restore.
        val targetStore = InMemoryBackupStore()
        targetStore.motorcycleDao.insertAll(
            listOf(
                MotorcycleEntity(
                    id = 99L,
                    name = "Temp Bike To Wipe",
                    brand = "Honda",
                    model = "Genio",
                    year = 2022,
                    variant = null,
                    isVariantConfirmed = false,
                    currentOdometerKm = 1_200,
                    hasUnknownServiceHistory = true,
                    notes = null,
                    createdAtEpochMillis = 5_000L,
                    updatedAtEpochMillis = 5_000L
                )
            )
            )
            targetStore.licenseDao.insert(
                LicenseEntity(
                    id = 99L,
                    holderName = "Old Holder",
                    licenseType = "A",
                    expiryDate = "2028-01-01",
                    createdAt = 5_000L,
                    updatedAt = 5_000L
                )
            )
        targetStore.reminderSettingsSource.setOdometerReminderIntervalDays(30)
        val outcome = targetStore.repository.restoreFromSnapshot(valid.snapshot)
        assertTrue(outcome is RestoreOutcome.Restored)

        val restoredBikes = targetStore.motorcycleDao.getAll()
        assertEquals(1, restoredBikes.size)
        assertEquals(1L, restoredBikes.single().id)
        assertEquals("Synthetic Bike", restoredBikes.single().name)
        assertEquals("yamaha_vixion_3c1", restoredBikes.single().modelId)
        assertEquals("2032-04-12", restoredBikes.single().plateExpiryDate)
        assertEquals(
            "synthetic-product-not-in-catalog",
            targetStore.personalPreferencesDao.getMotorcyclePreferences(1L)
                ?.preferredFinalDriveOilProductId
        )
        assertEquals(
            2,
            targetStore.personalPreferencesDao.getRulePreferences(20L)?.sortOrder
        )
        assertEquals(
            listOf(
                LicenseEntity(
                    id = 50L,
                    holderName = "Test Holder",
                    licenseType = "C",
                    expiryDate = "2030-05-10",
                    notes = "Keep this note",
                    createdAt = 800L,
                    updatedAt = 900L
                )
            ),
            targetStore.licenseDao.getAll()
        )
        assertEquals(
            sourceStore.motorcycleTireDao.getAll(),
            targetStore.motorcycleTireDao.getAll()
        )
        assertEquals(1, targetStore.odometerDao.getAllEntries().size)
        assertEquals(1, targetStore.maintenanceDao.getAllRules().size)
        assertEquals(1, targetStore.maintenanceDao.getAllRecords().size)
        assertEquals(
            "oil-test-product",
            targetStore.maintenanceDao.getAllRecords().single().oilProductId
        )
        assertEquals(1, targetStore.maintenanceDao.getAllExpenses().size)
        assertEquals(
            ReminderSettings(
                maintenanceRemindersEnabled = false,
                odometerRemindersEnabled = true,
                odometerReminderIntervalDays = 7,
                dueSoonKmThreshold = 750,
                dueSoonDaysThreshold = 21,
                maintenanceRemindersPreference = false,
                odometerRemindersPreference = true,
                odometerReminderIntervalPreference = 7,
                dueSoonKmPreference = 750,
                dueSoonDaysPreference = 21,
                languagePreferenceTag = "id"
            ),
            targetStore.restoredSettingsCallbackValue
        )

        val clearedReminderSettingsSnapshot = valid.snapshot.copy(
            personalPreferences = valid.snapshot.personalPreferences.copy(
                reminderSettings = BackupReminderSettings()
            )
        )
        targetStore.repository.restoreFromSnapshot(clearedReminderSettingsSnapshot)
        assertEquals(
            ReminderSettings(),
            targetStore.reminderSettingsSource.currentSettings()
        )
    }

    @Test
    fun parseAndValidate_rejectsMalformedAndUnknownFieldsJson() {
        val malformed = BackupValidator.parseAndValidate("{not valid json")
        assertTrue(malformed is BackupValidationResult.Invalid)
        assertEquals(
            setOf(BackupValidationError.INVALID_JSON),
            (malformed as BackupValidationResult.Invalid).errors
        )

        val validJson = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMillis": 1000,
              "motorcycles": [],
              "odometerEntries": [],
              "maintenanceRules": [],
              "maintenanceRecords": [],
              "expenses": [],
              "reminderSettings": {
                "maintenanceRemindersEnabled": true,
                "odometerRemindersEnabled": true,
                "odometerReminderIntervalDays": 14
              },
              "unexpectedField": true
            }
        """.trimIndent()
        val withUnknownField = BackupValidator.parseAndValidate(validJson)
        assertTrue(withUnknownField is BackupValidationResult.Invalid)
        assertEquals(
            setOf(BackupValidationError.INVALID_JSON),
            (withUnknownField as BackupValidationResult.Invalid).errors
        )
    }

    @Test
    fun m7SchemaV1_backupRemainsRestorableWithM8Defaults() {
        val m7Backup = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMillis": 1234,
              "motorcycles": [{
                "id": 7,
                "name": "Synthetic Vixion",
                "brand": "Yamaha",
                "model": "Vixion",
                "year": 2021,
                "currentOdometerKm": 12345,
                "createdAtEpochMillis": 100,
                "updatedAtEpochMillis": 100
              }],
              "odometerEntries": [],
              "maintenanceRules": [],
              "maintenanceRecords": [],
              "expenses": [],
              "reminderSettings": {
                "maintenanceRemindersEnabled": true,
                "odometerRemindersEnabled": true,
                "odometerReminderIntervalDays": 14
              }
            }
        """.trimIndent()

        val result = BackupValidator.parseAndValidate(m7Backup)
        assertTrue(result.toString(), result is BackupValidationResult.Valid)
        val restored = (result as BackupValidationResult.Valid).snapshot.motorcycles.single()
        assertEquals(null, restored.registrationNumber)
        assertEquals(null, restored.selectedOilProductId)
        assertEquals(
            null,
            (result as BackupValidationResult.Valid).snapshot
                .personalPreferences.motorcycles.single().personalOilTargetKm
        )
    }

    @Test
    fun m25SchemaV6_backupMapsLegacyPreferencesAndHistoryIntoSeparateV7Blocks() {
        val legacyBackup = """
            {
              "schemaVersion": 6,
              "exportedAtEpochMillis": 1200,
              "motorcycles": [{
                "id": 7,
                "name": "Synthetic Bike",
                "brand": "Yamaha",
                "model": "Vixion",
                "currentOdometerKm": 12000,
                "modelId": "yamaha_vixion_3c1",
                "selectedOilProductId": "synthetic-oil-id",
                "selectedFinalDriveOilProductId": "synthetic-final-drive-id",
                "personalOilTargetKm": 2300,
                "tires": [{
                  "position": "FRONT",
                  "tireSize": "110/70-17",
                  "dotWeek": 7,
                  "dotYear": 2021,
                  "installedAtOdometerKm": 11000
                }],
                "createdAtEpochMillis": 100,
                "updatedAtEpochMillis": 200
              }],
              "odometerEntries": [{
                "id": 8,
                "motorcycleId": 7,
                "readingKm": 12000,
                "recordedAtEpochMillis": 1200,
                "isCorrection": true,
                "previousReadingKm": 11900,
                "correctionReason": "Synthetic correction"
              }],
              "maintenanceRules": [{
                "id": 9,
                "motorcycleId": 7,
                "componentName": "Engine Oil",
                "activityType": "REPLACEMENT",
                "intervalType": "DISTANCE",
                "intervalKm": 3000,
                "source": "MANUFACTURER",
                "sourceReference": "Synthetic manual interval",
                "baselineOdometerKm": 9000,
                "baselineDateEpochMillis": 900,
                "personalTargetKm": 2200,
                "limitKm": 3500,
                "limitSource": "CUSTOM",
                "limitReference": "Synthetic limit",
                "isActive": false
              }],
              "maintenanceRecords": [{
                "id": 10,
                "motorcycleId": 7,
                "ruleId": 9,
                "componentName": "Engine Oil",
                "activityType": "REPLACEMENT",
                "performedAtEpochMillis": 900,
                "odometerKm": 9000,
                "oilProductId": "historical-oil-id"
              }],
              "expenses": [],
              "reminderSettings": {
                "maintenanceRemindersEnabled": false,
                "odometerRemindersEnabled": true,
                "odometerReminderIntervalDays": 10
              },
              "licenses": []
            }
        """.trimIndent()

        val result = BackupValidator.parseAndValidate(legacyBackup)
        assertTrue(result.toString(), result is BackupValidationResult.Valid)
        val snapshot = (result as BackupValidationResult.Valid).snapshot
        assertEquals(6, snapshot.schemaVersion)
        assertEquals(7, snapshot.motorcycles.single().tires.single().dotWeek)
        assertEquals(11900, snapshot.odometerEntries.single().previousReadingKm)
        assertEquals("historical-oil-id", snapshot.maintenanceRecords.single().oilProductId)
        assertFalse(snapshot.maintenanceRules.single().isActive)
        assertEquals(
            "synthetic-oil-id",
            snapshot.personalPreferences.motorcycles.single().preferredOilProductId
        )
        assertEquals(
            2300,
            snapshot.personalPreferences.motorcycles.single().personalOilTargetKm
        )
        assertEquals(
            2200,
            snapshot.personalPreferences.maintenanceRules.single().personalTargetKm
        )
        assertEquals(
            "Synthetic limit",
            snapshot.personalPreferences.maintenanceRules.single().personalLimitReference
        )
    }

    @Test
    fun v7BackupRoundTripsNullablePersonalPreferencesWithoutCatalogData() {
        val snapshot = AppBackupSnapshot(
            schemaVersion = AppBackupSnapshot.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMillis = 1_234L,
            personalData = BackupPersonalData(
                motorcycles = listOf(
                    BackupMotorcycle(
                        id = 1L,
                        name = "Synthetic motorcycle",
                        brand = "Example",
                        model = "Commuter",
                        currentOdometerKm = 0,
                        createdAtEpochMillis = 10L,
                        updatedAtEpochMillis = 10L
                    )
                ),
                maintenanceRules = listOf(
                    BackupMaintenanceRule(
                        id = 2L,
                        motorcycleId = 1L,
                        componentName = "Drive Chain",
                        activityType = ActivityType.REPLACEMENT,
                        intervalType = IntervalType.DISTANCE,
                        intervalKm = 5_000,
                        source = ScheduleSource.CUSTOM
                    )
                )
            ),
            personalPreferences = BackupPersonalPreferences(
                motorcycles = listOf(BackupMotorcyclePreferences(motorcycleId = 1L)),
                maintenanceRules = listOf(BackupRulePreferences(ruleId = 2L))
            )
        )

        val json = BackupValidator.encode(snapshot)
        val result = BackupValidator.parseAndValidate(json)
        assertTrue(result.toString(), result is BackupValidationResult.Valid)
        val restored = (result as BackupValidationResult.Valid).snapshot
        val motorcyclePreferences = restored.personalPreferences.motorcycles.single()
        val rulePreferences = restored.personalPreferences.maintenanceRules.single()
        assertNull(motorcyclePreferences.preferredOilProductId)
        assertNull(motorcyclePreferences.preferredFinalDriveOilProductId)
        assertNull(motorcyclePreferences.personalOilTargetKm)
        assertNull(rulePreferences.personalTargetKm)
        assertNull(rulePreferences.personalTargetDays)
        assertNull(rulePreferences.personalLimitKm)
        assertNull(rulePreferences.personalLimitDays)
        assertNull(rulePreferences.personalLimitSource)
        assertNull(rulePreferences.personalLimitReference)
        assertFalse("tire_products" in json)
        assertFalse("motorcycle_model_tire_compatibility" in json)
    }

    @Test
    fun legacyNonPositiveOilTargetBecomesAnEmptyPreference() {
        val legacyBackup = """
            {
              "schemaVersion": 6,
              "exportedAtEpochMillis": 1200,
              "motorcycles": [{
                "id": 1,
                "name": "Synthetic motorcycle",
                "brand": "Example",
                "model": "Commuter",
                "currentOdometerKm": 0,
                "personalOilTargetKm": 0,
                "createdAtEpochMillis": 10,
                "updatedAtEpochMillis": 10
              }],
              "odometerEntries": [],
              "maintenanceRules": [],
              "maintenanceRecords": [],
              "expenses": [],
              "reminderSettings": {}
            }
        """.trimIndent()

        val result = BackupValidator.parseAndValidate(legacyBackup)
        assertTrue(result.toString(), result is BackupValidationResult.Valid)
        assertNull(
            (result as BackupValidationResult.Valid).snapshot
                .personalPreferences.motorcycles.single().personalOilTargetKm
        )
    }

    @Test
    fun m8SchemaV2_backupRemainsRestorableWithoutOilProductId() {
        val m8Backup = """
            {
              "schemaVersion": 2,
              "exportedAtEpochMillis": 1234,
              "motorcycles": [{
                "id": 1,
                "name": "Vixion",
                "brand": "Yamaha",
                "model": "Vixion",
                "currentOdometerKm": 12345,
                "createdAtEpochMillis": 100,
                "updatedAtEpochMillis": 100
              }],
              "odometerEntries": [],
              "maintenanceRules": [],
              "maintenanceRecords": [{
                "id": 10,
                "motorcycleId": 1,
                "componentName": "Engine Oil",
                "activityType": "REPLACEMENT",
                "performedAtEpochMillis": 200,
                "odometerKm": 99000
              }],
              "expenses": [],
              "reminderSettings": {
                "maintenanceRemindersEnabled": true,
                "odometerRemindersEnabled": true,
                "odometerReminderIntervalDays": 14
              }
            }
        """.trimIndent()

        val result = BackupValidator.parseAndValidate(m8Backup)

        assertTrue(result is BackupValidationResult.Valid)
        assertNull((result as BackupValidationResult.Valid).snapshot.maintenanceRecords.single().oilProductId)
    }

    @Test
    fun m10SchemaV3_backupRemainsRestorableAndMapsLegacyTires() {
        val m10Backup = """
            {
              "schemaVersion": 3,
              "exportedAtEpochMillis": 1234,
              "motorcycles": [{
                "id": 9,
                "name": "Genio",
                "brand": "Honda",
                "model": "Genio",
                "currentOdometerKm": 15000,
                "frontTireBrand": "Federal",
                "frontTireSize": "100/90-12",
                "frontTireProductionYear": 2022,
                "rearTireBrand": "Federal",
                "rearTireSize": "110/90-12",
                "rearTireProductionYear": 2022,
                "createdAtEpochMillis": 100,
                "updatedAtEpochMillis": 100
              }],
              "odometerEntries": [],
              "maintenanceRules": [],
              "maintenanceRecords": [{
                "id": 10,
                "motorcycleId": 9,
                "componentName": "Engine Oil",
                "activityType": "REPLACEMENT",
                "performedAtEpochMillis": 200,
                "odometerKm": 14000,
                "oilProductId": "retired-product-id"
              }],
              "expenses": [],
              "reminderSettings": {
                "maintenanceRemindersEnabled": true,
                "odometerRemindersEnabled": true,
                "odometerReminderIntervalDays": 14
              }
            }
        """.trimIndent()

        val result = BackupValidator.parseAndValidate(m10Backup)

        assertTrue(result is BackupValidationResult.Valid)
        val snapshot = (result as BackupValidationResult.Valid).snapshot
        val motorcycle = snapshot.motorcycles.single()
        assertEquals(3, snapshot.schemaVersion)
        assertNull(motorcycle.modelId)
        assertNull(motorcycle.plateExpiryDate)
        assertEquals(2, motorcycle.tires.size)
        val tires = motorcycle.toTireEntities()
        assertEquals(2, tires.size)
        assertNull(tires.first { it.position == TirePosition.FRONT }.dotWeek)
        assertEquals(2022, tires.first { it.position == TirePosition.FRONT }.dotYear)
        assertEquals("retired-product-id", snapshot.maintenanceRecords.single().oilProductId)
    }

    @Test
    fun m18SchemaV4_backupWithoutV5FieldsRemainsRestorable() {
        val v4Backup = """
            {
              "schemaVersion": 4,
              "exportedAtEpochMillis": 1234,
              "motorcycles": [{
                "id": 8,
                "name": "Genio",
                "brand": "Honda",
                "model": "Genio",
                "currentOdometerKm": 1000,
                "selectedOilProductId": "engine-product",
                "createdAtEpochMillis": 100,
                "updatedAtEpochMillis": 100
              }],
              "odometerEntries": [],
              "maintenanceRules": [],
              "maintenanceRecords": [],
              "expenses": [],
              "reminderSettings": {
                "maintenanceRemindersEnabled": true,
                "odometerRemindersEnabled": true,
                "odometerReminderIntervalDays": 14
              }
            }
        """.trimIndent()

        val result = BackupValidator.parseAndValidate(v4Backup)

        assertTrue(result is BackupValidationResult.Valid)
        val snapshot = (result as BackupValidationResult.Valid).snapshot
        assertEquals(4, snapshot.schemaVersion)
        assertTrue(snapshot.licenses.isEmpty())
        assertNull(snapshot.motorcycles.single().selectedFinalDriveOilProductId)
    }

    @Test
    fun backupValidator_rejectsInvalidPlateDateAndTireDot() {
        val invalid = BackupValidator.validateSnapshot(
            AppBackupSnapshot(
                schemaVersion = 4,
                exportedAtEpochMillis = 1_000L,
                motorcycles = listOf(
                    BackupMotorcycle(
                        id = 1L,
                        name = "Genio",
                        brand = "Honda",
                        model = "Genio",
                        currentOdometerKm = 1_000,
                        plateExpiryDate = "2027-02-29",
                        tires = listOf(
                            BackupMotorcycleTire(
                                position = TirePosition.FRONT,
                                dotWeek = 54,
                                dotYear = 2022
                            )
                        ),
                        createdAtEpochMillis = 100L,
                        updatedAtEpochMillis = 100L
                    )
                ),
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
        )

        assertTrue(invalid is BackupValidationResult.Invalid)
        val errors = (invalid as BackupValidationResult.Invalid).errors
        assertTrue(BackupValidationError.INVALID_PLATE_DATE in errors)
        assertTrue(BackupValidationError.INVALID_TIRE_DATA in errors)
    }

    @Test
    fun backupValidator_rejectsBlankOilProductIdButDoesNotRequireCatalogMembership() {
        val base = AppBackupSnapshot(
            schemaVersion = AppBackupSnapshot.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMillis = 1_000L,
            motorcycles = listOf(
                BackupMotorcycle(
                    id = 1L,
                    name = "Vixion",
                    brand = "Yamaha",
                    model = "Vixion",
                    currentOdometerKm = 10_000,
                    createdAtEpochMillis = 100L,
                    updatedAtEpochMillis = 100L
                )
            ),
            odometerEntries = emptyList(),
            maintenanceRules = emptyList(),
            maintenanceRecords = listOf(
                BackupMaintenanceRecord(
                    id = 2L,
                    motorcycleId = 1L,
                    componentName = "Engine Oil",
                    activityType = ActivityType.REPLACEMENT,
                    performedAtEpochMillis = 200L,
                    odometerKm = 9_000,
                    oilProductId = "missing-from-catalog"
                )
            ),
            expenses = emptyList(),
            reminderSettings = BackupReminderSettings(
                maintenanceRemindersEnabled = true,
                odometerRemindersEnabled = true,
                odometerReminderIntervalDays = 14
            )
        )
        assertTrue(BackupValidator.validateSnapshot(base) is BackupValidationResult.Valid)

        val invalid = BackupValidator.validateSnapshot(
            base.copy(
                personalData = base.personalData.copy(
                    maintenanceRecords = listOf(
                    base.maintenanceRecords.single().copy(oilProductId = "   ")
                    )
                )
            )
        )
        assertTrue(invalid is BackupValidationResult.Invalid)
        assertTrue(
            BackupValidationError.BLANK_REQUIRED_FIELD in
                (invalid as BackupValidationResult.Invalid).errors
        )
    }

    @Test
    fun m25SchemaV5_backupRemainsRestorableWithTierFieldsDefaultNull() {
        val v5Backup = """
            {
              "schemaVersion": 5,
              "exportedAtEpochMillis": 1234,
              "motorcycles": [{
                "id": 1,
                "name": "Vixion",
                "brand": "Yamaha",
                "model": "Vixion",
                "currentOdometerKm": 12345,
                "createdAtEpochMillis": 100,
                "updatedAtEpochMillis": 100
              }],
              "odometerEntries": [],
              "maintenanceRules": [{
                "id": 2,
                "motorcycleId": 1,
                "componentName": "Drive Chain",
                "activityType": "INSPECTION",
                "intervalType": "DISTANCE",
                "intervalKm": 500,
                "source": "CUSTOM",
                "baselineOdometerKm": 99000,
                "isActive": true
              }],
              "maintenanceRecords": [],
              "expenses": [],
              "reminderSettings": {
                "maintenanceRemindersEnabled": true,
                "odometerRemindersEnabled": true,
                "odometerReminderIntervalDays": 14
              },
              "licenses": []
            }
        """.trimIndent()

        val result = BackupValidator.parseAndValidate(v5Backup)
        assertTrue(result is BackupValidationResult.Valid)
        val snapshot = (result as BackupValidationResult.Valid).snapshot
        assertEquals(5, snapshot.schemaVersion)
        val rule = snapshot.maintenanceRules.single()
        assertNull(rule.personalTargetKm)
        assertNull(rule.personalTargetDays)
        assertNull(rule.limitKm)
        assertNull(rule.limitDays)
        assertNull(rule.limitSource)
        assertNull(rule.limitReference)
    }

    @Test
    fun m25RestoreLicensesFromV5AndV6ButPreservesThemForV4() = runTest {
        suspend fun restoreAndAssert(schemaVersion: Int, expectedHolder: String) {
            val targetStore = InMemoryBackupStore()
            targetStore.licenseDao.insert(
                LicenseEntity(
                    id = 99L,
                    holderName = "Existing Holder",
                    licenseType = "C",
                    expiryDate = "2030-01-01",
                    createdAt = 100L,
                    updatedAt = 100L
                )
            )
            val snapshot = AppBackupSnapshot(
                schemaVersion = schemaVersion,
                exportedAtEpochMillis = 1_000L,
                motorcycles = emptyList(),
                odometerEntries = emptyList(),
                maintenanceRules = emptyList(),
                maintenanceRecords = emptyList(),
                expenses = emptyList(),
                reminderSettings = BackupReminderSettings(true, true, 14),
                licenses = if (schemaVersion >= LICENSES_SINCE_SCHEMA_VERSION) {
                    listOf(
                        BackupLicense(
                            id = 5L,
                            holderName = "Backup Holder v$schemaVersion",
                            licenseType = "A",
                            expiryDate = "2031-02-03",
                            createdAt = 200L,
                            updatedAt = 300L
                        )
                    )
                } else {
                    emptyList()
                }
            )

            val outcome = targetStore.repository.restoreFromSnapshot(snapshot)

            assertTrue(outcome is RestoreOutcome.Restored)
            assertEquals(expectedHolder, targetStore.licenseDao.getAll().single().holderName)
        }

        restoreAndAssert(schemaVersion = 4, expectedHolder = "Existing Holder")
        restoreAndAssert(schemaVersion = 5, expectedHolder = "Backup Holder v5")
        restoreAndAssert(schemaVersion = 6, expectedHolder = "Backup Holder v6")
    }

    @Test
    fun m25BackupV7_roundTripsTieredStatusFieldsInPreferences() {
        val rule = BackupMaintenanceRule(
            id = 1L,
            motorcycleId = 2L,
            componentName = "Drive Chain",
            activityType = ActivityType.INSPECTION,
            intervalType = IntervalType.DISTANCE,
            intervalKm = 500,
            source = ScheduleSource.CUSTOM,
            personalTargetKm = 300,
            personalTargetDays = null,
            limitKm = 1_000,
            limitDays = null,
            limitSource = ScheduleSource.CUSTOM,
            limitReference = "Synthetic user-entered limit"
        )
        val snapshot = AppBackupSnapshot(
            schemaVersion = AppBackupSnapshot.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMillis = 1_000L,
            motorcycles = listOf(
                BackupMotorcycle(
                    id = 2L,
                    name = "Vixion",
                    brand = "Yamaha",
                    model = "Vixion",
                    currentOdometerKm = 10_000,
                    createdAtEpochMillis = 100L,
                    updatedAtEpochMillis = 100L
                )
            ),
            odometerEntries = emptyList(),
            maintenanceRules = listOf(rule),
            maintenanceRecords = emptyList(),
            expenses = emptyList(),
            reminderSettings = BackupReminderSettings(true, true, 14)
        )

        val json = BackupValidator.encode(snapshot)
        val result = BackupValidator.parseAndValidate(json)
        assertTrue(result is BackupValidationResult.Valid)
        val restoredPreferences = (result as BackupValidationResult.Valid).snapshot
            .personalPreferences.maintenanceRules.single()
        assertEquals(300, restoredPreferences.personalTargetKm)
        assertNull(restoredPreferences.personalTargetDays)
        assertEquals(1_000, restoredPreferences.personalLimitKm)
        assertEquals(ScheduleSource.CUSTOM, restoredPreferences.personalLimitSource)
        assertEquals("Synthetic user-entered limit", restoredPreferences.personalLimitReference)
    }

    @Test
    fun m25BackupValidator_rejectsNonPositiveTierValues() {
        val base = AppBackupSnapshot(
            schemaVersion = 6,
            exportedAtEpochMillis = 1_000L,
            motorcycles = listOf(
                BackupMotorcycle(
                    id = 1L,
                    name = "Vixion",
                    brand = "Yamaha",
                    model = "Vixion",
                    currentOdometerKm = 10_000,
                    createdAtEpochMillis = 100L,
                    updatedAtEpochMillis = 100L
                )
            ),
            odometerEntries = emptyList(),
            maintenanceRules = listOf(
                BackupMaintenanceRule(
                    id = 2L,
                    motorcycleId = 1L,
                    componentName = "Drive Chain",
                    activityType = ActivityType.INSPECTION,
                    intervalType = IntervalType.DISTANCE,
                    intervalKm = 500,
                    source = ScheduleSource.CUSTOM,
                    personalTargetKm = 0,
                    limitDays = -1
                )
            ),
            maintenanceRecords = emptyList(),
            expenses = emptyList(),
            reminderSettings = BackupReminderSettings(true, true, 14)
        )

        val invalid = BackupValidator.validateSnapshot(base)
        assertTrue(invalid is BackupValidationResult.Invalid)
        assertTrue(
            BackupValidationError.NEGATIVE_VALUE in
                (invalid as BackupValidationResult.Invalid).errors
        )
    }

    @Test
    fun schemaV7SortOrderRoundTripsAndOldJsonWithoutTheFieldStillRestores() {
        val snapshot = AppBackupSnapshot(
            schemaVersion = 7,
            exportedAtEpochMillis = 1_000L,
            motorcycles = listOf(
                BackupMotorcycle(
                    id = 1L,
                    name = "Synthetic motorcycle",
                    brand = "Example",
                    model = "Commuter",
                    currentOdometerKm = 0,
                    createdAtEpochMillis = 100L,
                    updatedAtEpochMillis = 100L
                )
            ),
            odometerEntries = emptyList(),
            maintenanceRules = listOf(
                BackupMaintenanceRule(
                    id = 2L,
                    motorcycleId = 1L,
                    componentName = "Air Filter",
                    activityType = ActivityType.REPLACEMENT,
                    intervalType = IntervalType.DISTANCE,
                    intervalKm = 10_000,
                    source = ScheduleSource.CUSTOM
                )
            ),
            maintenanceRecords = emptyList(),
            expenses = emptyList(),
            reminderSettings = BackupReminderSettings(true, true, 14)
        )
        val populated = snapshot.copy(
            personalPreferences = snapshot.personalPreferences.copy(
                maintenanceRules = listOf(
                    snapshot.personalPreferences.maintenanceRules.single().copy(sortOrder = 4)
                )
            )
        )
        val populatedJson = BackupValidator.encode(populated)
        val populatedResult = BackupValidator.parseAndValidate(populatedJson)
        assertTrue(populatedResult is BackupValidationResult.Valid)
        assertEquals(
            4,
            (populatedResult as BackupValidationResult.Valid).snapshot
                .personalPreferences.maintenanceRules.single().sortOrder
        )

        val oldJson = populatedJson.replace(
            Regex(""",\s*"sortOrder"\s*:\s*4|"sortOrder"\s*:\s*4\s*,"""),
            ""
        )
        val oldResult = BackupValidator.parseAndValidate(oldJson)
        assertTrue(oldResult.toString(), oldResult is BackupValidationResult.Valid)
        assertNull(
            (oldResult as BackupValidationResult.Valid).snapshot.personalPreferences
                .maintenanceRules.single().sortOrder
        )
    }

    @Test
    fun backupValidator_checksLicenseFieldsAndFinalDriveSelection() {
        val base = AppBackupSnapshot(
            schemaVersion = AppBackupSnapshot.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMillis = 1_000L,
            motorcycles = listOf(
                BackupMotorcycle(
                    id = 1L,
                    name = "Genio",
                    brand = "Honda",
                    model = "Genio",
                    currentOdometerKm = 1_000,
                    selectedFinalDriveOilProductId = "unknown-but-nonblank-product",
                    createdAtEpochMillis = 100L,
                    updatedAtEpochMillis = 100L
                )
            ),
            odometerEntries = emptyList(),
            maintenanceRules = emptyList(),
            maintenanceRecords = emptyList(),
            expenses = emptyList(),
            reminderSettings = BackupReminderSettings(true, true, 14),
            licenses = listOf(
                BackupLicense(
                    id = 2L,
                    holderName = "Test Holder",
                    licenseType = "A",
                    expiryDate = "2030-02-28",
                    createdAt = 100L,
                    updatedAt = 100L
                )
            )
        )
        assertTrue(BackupValidator.validateSnapshot(base) is BackupValidationResult.Valid)

        val invalidLicense = base.copy(
            personalData = base.personalData.copy(
                licenses = listOf(
                base.licenses.single().copy(holderName = " ", licenseType = "", expiryDate = "2030-02-30")
                )
            )
        )
        val invalidLicenseResult =
            BackupValidator.validateSnapshot(invalidLicense) as BackupValidationResult.Invalid
        assertTrue(BackupValidationError.BLANK_REQUIRED_FIELD in invalidLicenseResult.errors)
        assertTrue(BackupValidationError.INVALID_LICENSE_DATE in invalidLicenseResult.errors)

        val blankSelection = base.copy(
            personalPreferences = base.personalPreferences.copy(
                motorcycles = listOf(
                    base.personalPreferences.motorcycles.single().copy(
                        preferredFinalDriveOilProductId = "   "
                    )
                )
            )
        )
        val blankSelectionResult =
            BackupValidator.validateSnapshot(blankSelection) as BackupValidationResult.Invalid
        assertTrue(BackupValidationError.BLANK_REQUIRED_FIELD in blankSelectionResult.errors)
    }

    @Test
    fun validateSnapshot_rejectsBrokenReferencesInvalidRulesAndMissingCorrectionReason() = runTest {
        val store = InMemoryBackupStore()
        store.motorcycleDao.insertAll(
            listOf(
                MotorcycleEntity(
                    id = 5L,
                    name = "Kept Bike",
                    brand = "Yamaha",
                    model = "Vixion",
                    year = 2021,
                    variant = null,
                    isVariantConfirmed = false,
                    currentOdometerKm = 10_000,
                    hasUnknownServiceHistory = true,
                    notes = null,
                    createdAtEpochMillis = 1_000L,
                    updatedAtEpochMillis = 1_000L
                )
            )
        )

        val invalidSnapshot = BackupValidator.parseAndValidate(
            """
            {
              "schemaVersion": 99,
              "exportedAtEpochMillis": -5,
              "motorcycles": [
                {
                  "id": 1,
                  "name": "Bike 1",
                  "brand": "Yamaha",
                  "model": "Vixion",
                  "currentOdometerKm": 1000,
                  "createdAtEpochMillis": 100,
                  "updatedAtEpochMillis": 100
                },
                {
                  "id": 1,
                  "name": "Bike Duplicate",
                  "brand": "Honda",
                  "model": "Genio",
                  "currentOdometerKm": 500,
                  "createdAtEpochMillis": 100,
                  "updatedAtEpochMillis": 100
                }
              ],
              "odometerEntries": [
                {
                  "id": 0,
                  "motorcycleId": 999,
                  "readingKm": 1000,
                  "recordedAtEpochMillis": 100,
                  "isCorrection": true,
                  "previousReadingKm": 1200,
                  "correctionReason": " "
                }
              ],
              "maintenanceRules": [
                {
                  "id": 10,
                  "motorcycleId": 1,
                  "componentName": "Engine Oil",
                  "activityType": "REPLACEMENT",
                  "intervalType": "DISTANCE",
                  "intervalKm": 2000,
                  "source": "MANUFACTURER",
                  "sourceReference": ""
                }
              ],
              "maintenanceRecords": [
                {
                  "id": 20,
                  "motorcycleId": 1,
                  "ruleId": 999,
                  "componentName": "Engine Oil",
                  "activityType": "REPLACEMENT",
                  "performedAtEpochMillis": 200,
                  "odometerKm": 1000
                }
              ],
              "expenses": [
                {
                  "id": 30,
                  "motorcycleId": 1,
                  "maintenanceRecordId": 888,
                  "title": "Oil",
                  "amountIdr": -100,
                  "incurredAtEpochMillis": 200,
                  "category": "Maintenance"
                }
              ],
              "reminderSettings": {
                "maintenanceRemindersEnabled": true,
                "odometerRemindersEnabled": true,
                "odometerReminderIntervalDays": 0
              }
            }
            """.trimIndent()
        )

        assertTrue(invalidSnapshot is BackupValidationResult.Invalid)
        val errors = (invalidSnapshot as BackupValidationResult.Invalid).errors
        assertTrue(BackupValidationError.UNSUPPORTED_SCHEMA_VERSION in errors)
        assertTrue(BackupValidationError.NEGATIVE_TIMESTAMP in errors)
        assertTrue(BackupValidationError.DUPLICATE_ID in errors)
        assertTrue(BackupValidationError.NON_POSITIVE_ID in errors)
        assertTrue(BackupValidationError.BROKEN_MOTORCYCLE_REFERENCE in errors)
        assertTrue(BackupValidationError.MISSING_CORRECTION_REASON in errors)
        assertTrue(BackupValidationError.INVALID_RULE_DEFINITION in errors)
        assertTrue(BackupValidationError.BROKEN_RULE_REFERENCE in errors)
        assertTrue(BackupValidationError.BROKEN_RECORD_REFERENCE in errors)
        assertTrue(BackupValidationError.NEGATIVE_VALUE in errors)
        assertTrue(BackupValidationError.INVALID_REMINDER_INTERVAL in errors)

        val badModel = AppBackupSnapshot(
            schemaVersion = 99,
            exportedAtEpochMillis = 1_000L,
            motorcycles = emptyList(),
            odometerEntries = emptyList(),
            maintenanceRules = emptyList(),
            maintenanceRecords = emptyList(),
            expenses = emptyList(),
            reminderSettings = com.motorcycletracker.data.backup.BackupReminderSettings(
                maintenanceRemindersEnabled = true,
                odometerRemindersEnabled = true,
                odometerReminderIntervalDays = 14
            )
        )
        val restoreResult = store.repository.restoreFromSnapshot(badModel)
        assertTrue(restoreResult is RestoreOutcome.Rejected)
        assertEquals(listOf(5L), store.motorcycleDao.getAll().map { it.id })
    }
}

private class InMemoryBackupStore {
    var restoredSettingsCallbackValue: ReminderSettings? = null

    val motorcycleDao = object : MotorcycleDao {
        private val state = MutableStateFlow<List<MotorcycleEntity>>(emptyList())
        override fun observeAll(): Flow<List<MotorcycleEntity>> = state
        override suspend fun getAll(): List<MotorcycleEntity> = state.value
        override fun observeById(id: Long): Flow<MotorcycleEntity?> =
            state.map { list -> list.firstOrNull { it.id == id } }
        override suspend fun getById(id: Long): MotorcycleEntity? =
            state.value.firstOrNull { it.id == id }
        override suspend fun insert(motorcycle: MotorcycleEntity): Long {
            state.value = state.value + motorcycle
            return motorcycle.id
        }
        override suspend fun insertAll(motorcycles: List<MotorcycleEntity>) {
            state.value = state.value + motorcycles
        }
        override suspend fun update(motorcycle: MotorcycleEntity) {
            state.value = state.value.map { if (it.id == motorcycle.id) motorcycle else it }
        }
        override suspend fun updateCurrentOdometer(id: Long, newOdometerKm: Int, updatedAtEpochMillis: Long) {}
        override suspend fun deleteById(id: Long) {
            state.value = state.value.filterNot { it.id == id }
        }
        override suspend fun deleteAll() {
            state.value = emptyList()
        }
    }

    val motorcycleTireDao = object : MotorcycleTireDao {
        private val state = MutableStateFlow<List<MotorcycleTireEntity>>(emptyList())

        override fun observeForMotorcycle(motorcycleId: Long): Flow<List<MotorcycleTireEntity>> =
            state.map { tires -> tires.filter { it.motorcycleId == motorcycleId } }

        override fun observeAll(): Flow<List<MotorcycleTireEntity>> = state

        override suspend fun getForMotorcycle(motorcycleId: Long): List<MotorcycleTireEntity> =
            state.value.filter { it.motorcycleId == motorcycleId }

        override suspend fun getAll(): List<MotorcycleTireEntity> = state.value

        override suspend fun insertAll(tires: List<MotorcycleTireEntity>) {
            tires.forEach { tire ->
                state.value = state.value
                    .filterNot {
                        it.motorcycleId == tire.motorcycleId && it.position == tire.position
                    } + tire
            }
        }

        override suspend fun deleteAll() {
            state.value = emptyList()
        }
    }

    val odometerDao = object : OdometerDao {
        private val state = MutableStateFlow<List<OdometerEntryEntity>>(emptyList())
        override fun observeForMotorcycle(motorcycleId: Long): Flow<List<OdometerEntryEntity>> = state
        override suspend fun getForMotorcycle(motorcycleId: Long): List<OdometerEntryEntity> =
            state.value.filter { it.motorcycleId == motorcycleId }
        override suspend fun getAllEntries(): List<OdometerEntryEntity> = state.value
        override suspend fun insert(entry: OdometerEntryEntity): Long {
            state.value = state.value + entry
            return entry.id
        }
        override suspend fun insertAll(entries: List<OdometerEntryEntity>) {
            state.value = state.value + entries
        }
        override suspend fun deleteAll() {
            state.value = emptyList()
        }
        override suspend fun deleteForMotorcycle(motorcycleId: Long) {}
    }

    val maintenanceDao = object : MaintenanceDao {
        private val rules = MutableStateFlow<List<MaintenanceRuleEntity>>(emptyList())
        private val records = MutableStateFlow<List<MaintenanceRecordEntity>>(emptyList())
        private val expenses = MutableStateFlow<List<ExpenseEntity>>(emptyList())

        override fun observeRulesForMotorcycle(motorcycleId: Long): Flow<List<MaintenanceRuleEntity>> = rules
        override suspend fun getRulesForMotorcycle(motorcycleId: Long): List<MaintenanceRuleEntity> =
            rules.value.filter { it.motorcycleId == motorcycleId }
        override suspend fun getRuleById(ruleId: Long): MaintenanceRuleEntity? =
            rules.value.firstOrNull { it.id == ruleId }
        override fun observeAllActiveRules(): Flow<List<MaintenanceRuleEntity>> = rules
        override suspend fun getAllActiveRules(): List<MaintenanceRuleEntity> = rules.value.filter { it.isActive }
        override suspend fun getAllRules(): List<MaintenanceRuleEntity> = rules.value
        override suspend fun insertRule(rule: MaintenanceRuleEntity): Long = rule.id
        override suspend fun insertRules(rules: List<MaintenanceRuleEntity>) {
            this.rules.value = this.rules.value + rules
        }
        override suspend fun updateRule(rule: MaintenanceRuleEntity) {}
        override suspend fun updateRuleBaseline(ruleId: Long, baselineOdometerKm: Int, baselineDateEpochMillis: Long) {}
        override suspend fun updateRuleBaselineNullable(
            ruleId: Long,
            baselineOdometerKm: Int?,
            baselineDateEpochMillis: Long?
        ) {}
        override suspend fun deleteRuleById(ruleId: Long) {}
        override suspend fun deleteAllRules() {
            rules.value = emptyList()
        }
        override suspend fun deleteRulesForMotorcycle(motorcycleId: Long) {}
        override fun observeRecordsForMotorcycle(motorcycleId: Long): Flow<List<MaintenanceRecordEntity>> = records
        override suspend fun getRecordsForMotorcycle(motorcycleId: Long): List<MaintenanceRecordEntity> =
            records.value.filter { it.motorcycleId == motorcycleId }
        override suspend fun getAllRecords(): List<MaintenanceRecordEntity> = records.value
        override suspend fun insertRecord(record: MaintenanceRecordEntity): Long = record.id
        override suspend fun insertRecords(records: List<MaintenanceRecordEntity>) {
            this.records.value = this.records.value + records
        }
        override suspend fun deleteAllRecords() {
            records.value = emptyList()
        }
        override suspend fun updateRecord(record: MaintenanceRecordEntity) {
            records.value = records.value.map { if (it.id == record.id) record else it }
        }
        override suspend fun deleteRecordById(recordId: Long) {
            records.value = records.value.filterNot { it.id == recordId }
        }
        override suspend fun deleteRecordsForMotorcycle(motorcycleId: Long) {}
        override fun observeExpensesForMotorcycle(motorcycleId: Long): Flow<List<ExpenseEntity>> = expenses
        override suspend fun getExpensesForMotorcycle(motorcycleId: Long): List<ExpenseEntity> =
            expenses.value.filter { it.motorcycleId == motorcycleId }
        override suspend fun getAllExpenses(): List<ExpenseEntity> = expenses.value
        override fun observeAllExpenses(): Flow<List<ExpenseEntity>> = expenses
        override fun observeTotalExpensesIdr(motorcycleId: Long): Flow<Long> = MutableStateFlow(0L)
        override suspend fun insertExpense(expense: ExpenseEntity): Long = expense.id
        override suspend fun insertExpenses(expenses: List<ExpenseEntity>) {
            this.expenses.value = this.expenses.value + expenses
        }
        override suspend fun deleteExpenseById(expenseId: Long) {}
        override suspend fun deleteAllExpenses() {
            expenses.value = emptyList()
        }
        override suspend fun deleteExpensesForMotorcycle(motorcycleId: Long) {}
    }

    val reminderSettingsSource = object : ReminderSettingsSource {
        private val flow = MutableStateFlow(ReminderSettings())
        override val settingsFlow: StateFlow<ReminderSettings> = flow.asStateFlow()
        override fun currentSettings(): ReminderSettings = flow.value
        override fun setMaintenanceRemindersEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(maintenanceRemindersEnabled = enabled)
        }
        override fun setOdometerRemindersEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(odometerRemindersEnabled = enabled)
        }
        override fun setOdometerReminderIntervalDays(days: Int) {
            flow.value = flow.value.copy(odometerReminderIntervalDays = days)
        }
        override fun setMaintenanceRemindersPreference(enabled: Boolean?) {
            flow.value = flow.value.copy(
                maintenanceRemindersEnabled = enabled ?: true,
                maintenanceRemindersPreference = enabled
            )
        }
        override fun setOdometerRemindersPreference(enabled: Boolean?) {
            flow.value = flow.value.copy(
                odometerRemindersEnabled = enabled ?: true,
                odometerRemindersPreference = enabled
            )
        }
        override fun setOdometerReminderIntervalPreference(days: Int?) {
            flow.value = flow.value.copy(
                odometerReminderIntervalDays =
                    days ?: ReminderSettings.DEFAULT_ODOMETER_INTERVAL_DAYS,
                odometerReminderIntervalPreference = days
            )
        }
        override fun setDueSoonKmThreshold(km: Int?) {
            flow.value = flow.value.copy(
                dueSoonKmThreshold = km ?: ReminderSettings().dueSoonKmThreshold,
                dueSoonKmPreference = km
            )
        }
        override fun setDueSoonDaysThreshold(days: Int?) {
            flow.value = flow.value.copy(
                dueSoonDaysThreshold = days ?: ReminderSettings().dueSoonDaysThreshold,
                dueSoonDaysPreference = days
            )
        }
        override fun setLanguage(languageTag: String?) {
            flow.value = flow.value.copy(languagePreferenceTag = languageTag)
        }
    }

    val oilProductDao = object : OilProductDao {
        private val state = MutableStateFlow<List<OilProductEntity>>(emptyList())
        override fun observeAll(): Flow<List<OilProductEntity>> = state
        override suspend fun getAll(): List<OilProductEntity> = state.value
        override fun observeCompatible(
            modelId: String,
            category: OilCategory
        ): Flow<List<OilProductEntity>> = flowOf(emptyList())
        override suspend fun getCompatible(
            modelId: String,
            category: OilCategory
        ): List<OilProductEntity> = emptyList()
        override suspend fun insertAll(products: List<OilProductEntity>) {
            state.value = (state.value + products).distinctBy { it.id }
        }
        override suspend fun insertCatalogProducts(products: List<OilProductEntity>) {
            state.value = (state.value + products).distinctBy { it.id }
        }
        override suspend fun updateImageResourceName(productId: String, imageResourceName: String) {
            state.value = state.value.map {
                if (it.id == productId) it.copy(imageResourceName = imageResourceName) else it
            }
        }
        override suspend fun insertCompatibility(
            compatibility: List<MotorcycleModelOilCompatibilityEntity>
        ) {}
    }

    val licenseDao = object : LicenseDao {
        private val state = MutableStateFlow<List<LicenseEntity>>(emptyList())
        override fun observeAll(): Flow<List<LicenseEntity>> = state
        override suspend fun getAll(): List<LicenseEntity> = state.value
        override suspend fun getById(id: Long): LicenseEntity? =
            state.value.firstOrNull { it.id == id }
        override suspend fun insert(license: LicenseEntity): Long {
            state.value = state.value.filterNot { it.id == license.id } + license
            return license.id
        }
        override suspend fun insertAll(licenses: List<LicenseEntity>) {
            licenses.forEach { license ->
                state.value = state.value.filterNot { it.id == license.id } + license
            }
        }
        override suspend fun update(license: LicenseEntity) {
            state.value = state.value.map { if (it.id == license.id) license else it }
        }
        override suspend fun deleteById(id: Long) {
            state.value = state.value.filterNot { it.id == id }
        }
        override suspend fun deleteAll() {
            state.value = emptyList()
        }
    }

    val personalPreferencesDao = object : PersonalPreferencesDao {
        private val motorcycles = MutableStateFlow<List<MotorcyclePreferencesEntity>>(emptyList())
        private val rules = MutableStateFlow<List<RulePreferencesEntity>>(emptyList())

        override fun observeMotorcyclePreferences(): Flow<List<MotorcyclePreferencesEntity>> =
            motorcycles
        override fun observeMotorcyclePreferences(
            motorcycleId: Long
        ): Flow<MotorcyclePreferencesEntity?> =
            motorcycles.map { list -> list.firstOrNull { it.motorcycleId == motorcycleId } }
        override suspend fun getAllMotorcyclePreferences(): List<MotorcyclePreferencesEntity> =
            motorcycles.value
        override suspend fun getMotorcyclePreferences(motorcycleId: Long) =
            motorcycles.value.firstOrNull { it.motorcycleId == motorcycleId }
        override suspend fun saveMotorcyclePreferences(preferences: MotorcyclePreferencesEntity) {
            motorcycles.value = motorcycles.value.filterNot {
                it.motorcycleId == preferences.motorcycleId
            } + preferences
        }
        override suspend fun saveAllMotorcyclePreferences(
            preferences: List<MotorcyclePreferencesEntity>
        ) {
            preferences.forEach { saveMotorcyclePreferences(it) }
        }
        override suspend fun clearMotorcyclePreferences(motorcycleId: Long) {
            motorcycles.value = motorcycles.value.filterNot { it.motorcycleId == motorcycleId }
        }
        override fun observeRulePreferences(): Flow<List<RulePreferencesEntity>> = rules
        override suspend fun getAllRulePreferences(): List<RulePreferencesEntity> = rules.value
        override suspend fun getRulePreferences(ruleId: Long) =
            rules.value.firstOrNull { it.ruleId == ruleId }
        override suspend fun saveRulePreferences(preferences: RulePreferencesEntity) {
            rules.value = rules.value.filterNot { it.ruleId == preferences.ruleId } + preferences
        }
        override suspend fun saveAllRulePreferences(preferences: List<RulePreferencesEntity>) {
            preferences.forEach { saveRulePreferences(it) }
        }
        override suspend fun clearRulePreferences(ruleId: Long) {
            rules.value = rules.value.filterNot { it.ruleId == ruleId }
        }
        override suspend fun clearAllMotorcyclePreferences() {
            motorcycles.value = emptyList()
        }
        override suspend fun clearAllRulePreferences() {
            rules.value = emptyList()
        }
    }

    val repository = LocalBackupRepository(
        motorcycleDao = motorcycleDao,
        motorcycleTireDao = motorcycleTireDao,
        odometerDao = odometerDao,
        maintenanceDao = maintenanceDao,
        oilProductDao = oilProductDao,
        licenseDao = licenseDao,
        personalPreferencesDao = personalPreferencesDao,
        transactionRunner = object : TransactionRunner {
            override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
        },
        reminderSettingsSource = reminderSettingsSource,
        onReminderSettingsRestored = { restoredSettingsCallbackValue = it }
    )
}
