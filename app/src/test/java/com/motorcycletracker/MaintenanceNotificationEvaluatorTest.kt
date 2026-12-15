package com.motorcycletracker

import com.motorcycletracker.data.local.dao.MaintenanceDao
import com.motorcycletracker.data.local.dao.LicenseDao
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.dao.MotorcycleTireDao
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.LicenseEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.MotorcyclePreferencesEntity
import com.motorcycletracker.data.local.entity.RulePreferencesEntity
import com.motorcycletracker.data.local.entity.OilProductEntity
import com.motorcycletracker.data.local.entity.MotorcycleTireEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.model.TirePosition
import com.motorcycletracker.data.preferences.ReminderSettings
import com.motorcycletracker.data.preferences.ReminderSettingsSource
import com.motorcycletracker.domain.notification.MaintenanceNotificationEvaluator
import com.motorcycletracker.domain.notification.ExpiryDocumentType
import com.motorcycletracker.domain.notification.RegistrationExpiryEvaluator
import com.motorcycletracker.domain.notification.RegistrationExpiryStatus
import com.motorcycletracker.domain.notification.ReminderEvaluationReport
import com.motorcycletracker.domain.oil.OilChangeStatus
import com.motorcycletracker.domain.schedule.DueTrigger
import com.motorcycletracker.domain.schedule.ScheduleStatus
import com.motorcycletracker.notifications.NotificationPoster
import com.motorcycletracker.notifications.ReminderCheckRunner
import com.motorcycletracker.ui.settings.ReminderSettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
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
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceNotificationEvaluatorTest {
    @Test
    fun expiryReminderScheduleOnlyPostsThirtySevenAndZeroThenWeekly() {
        assertTrue(MaintenanceNotificationEvaluator.isExpiryReminderDue(30))
        assertTrue(MaintenanceNotificationEvaluator.isExpiryReminderDue(7))
        assertTrue(MaintenanceNotificationEvaluator.isExpiryReminderDue(0))
        assertTrue(MaintenanceNotificationEvaluator.isExpiryReminderDue(-7))
        assertTrue(MaintenanceNotificationEvaluator.isExpiryReminderDue(-14))
        assertFalse(MaintenanceNotificationEvaluator.isExpiryReminderDue(29))
        assertFalse(MaintenanceNotificationEvaluator.isExpiryReminderDue(-1))
        assertFalse(MaintenanceNotificationEvaluator.isExpiryReminderDue(-8))
    }

    private val jakartaZone: ZoneId = ZoneId.of("Asia/Jakarta")
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @Test
    fun tireReminder_usesDotAgeAndInstallationOdometerInsteadOfLegacyRuleBaseline() {
        val bike = MotorcycleEntity(
            id = 1L,
            name = "Genio",
            brand = "Honda",
            model = "Genio",
            currentOdometerKm = 15_547,
            createdAtEpochMillis = epochAt(2022, 1, 1),
            updatedAtEpochMillis = epochAt(2026, 1, 1)
        )
        val tiresRule = MaintenanceRuleEntity(
            id = 99L,
            motorcycleId = bike.id,
            componentName = "Tires",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.HYBRID,
            intervalKm = 20_000,
            intervalDays = 1_825,
            source = ScheduleSource.CUSTOM,
            baselineOdometerKm = 20_000,
            baselineDateEpochMillis = epochAt(2022, 1, 1)
        )
        val tire = MotorcycleTireEntity(
            motorcycleId = bike.id,
            position = TirePosition.FRONT,
            brand = "Federal",
            model = "FT 293",
            tireSize = "100/90-12 59J",
            dotWeek = 17,
            dotYear = 2022,
            installedAtOdometerKm = 0,
            installedAtEpochMillis = null
        )

        val report = MaintenanceNotificationEvaluator.evaluate(
            motorcycles = listOf(bike),
            activeRules = listOf(tiresRule),
            odometerEntries = emptyList(),
            settings = ReminderSettings(),
            nowEpochMillis = epochAt(2026, 12, 12),
            motorcycleTires = listOf(tire),
            zoneId = jakartaZone
        )

        val alert = report.maintenanceAlerts.single()
        assertEquals(ScheduleStatus.DUE_SOON, alert.status)
        assertEquals(DueTrigger.TIME, alert.dueTrigger)
        assertEquals(4_453, alert.remainingKm)
        assertEquals(133L, alert.remainingDays)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun epochAt(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(jakartaZone).toInstant().toEpochMilli()

    private fun testOilProduct(id: String, baseOil: String) = OilProductEntity(
        id = id,
        brand = "Test Brand",
        productName = "Test Oil",
        sae = "10W-40",
        baseOil = baseOil,
        api = "API SL",
        jaso = "MA",
        packaging = "1 L",
        imageResourceName = "",
        wetClutchCompatible = true,
        oilMaxKm = null
    )

    private companion object {
        const val MILLIS_PER_DAY = 86_400_000L
    }

    @Test
    fun evaluator_detectsOverdueDueSoonAndStaleOdometer_andSkipsUnknownOrOk() {
        val bike = MotorcycleEntity(
            id = 1L,
            name = "Synthetic Vixion",
            brand = "Yamaha",
            model = "3C1 V-IXION 150",
            year = 2021,
            currentOdometerKm = 12_100,
            createdAtEpochMillis = epochAt(2026, 1, 1),
            updatedAtEpochMillis = epochAt(2026, 11, 1)
        )

        val rules = listOf(
            MaintenanceRuleEntity(
                id = 10L,
                motorcycleId = 1L,
                componentName = "Engine Oil",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.HYBRID,
                intervalKm = 2_000,
                intervalDays = 60,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 10_000,
                baselineDateEpochMillis = epochAt(2026, 11, 1)
            ),
            MaintenanceRuleEntity(
                id = 11L,
                motorcycleId = 1L,
                componentName = "Oil Filter",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 6_000,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 6_400
            ),
            MaintenanceRuleEntity(
                id = 12L,
                motorcycleId = 1L,
                componentName = "Spark Plug",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 8_000,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = null
            ),
            MaintenanceRuleEntity(
                id = 13L,
                motorcycleId = 1L,
                componentName = "Air Filter",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.DISTANCE,
                intervalKm = 12_000,
                source = ScheduleSource.GENERIC,
                baselineOdometerKm = 10_000
            )
        )

        val entries = listOf(
            OdometerEntryEntity(
                id = 1L,
                motorcycleId = 1L,
                readingKm = 12_100,
                recordedAtEpochMillis = epochAt(2026, 11, 10)
            )
        )

        val report = MaintenanceNotificationEvaluator.evaluate(
            motorcycles = listOf(bike),
            activeRules = rules,
            odometerEntries = entries,
            settings = ReminderSettings(
                maintenanceRemindersEnabled = true,
                odometerRemindersEnabled = true,
                odometerReminderIntervalDays = 14
            ),
            nowEpochMillis = epochAt(2026, 12, 1),
            zoneId = jakartaZone
        )

        assertEquals(2, report.maintenanceAlerts.size)
        assertEquals("Engine Oil", report.maintenanceAlerts[0].componentName)
        assertEquals(ScheduleStatus.OVERDUE, report.maintenanceAlerts[0].status)
        assertEquals(DueTrigger.DISTANCE, report.maintenanceAlerts[0].dueTrigger)
        assertEquals("Oil Filter", report.maintenanceAlerts[1].componentName)
        assertEquals(ScheduleStatus.DUE_SOON, report.maintenanceAlerts[1].status)

        assertEquals(1, report.odometerAlerts.size)
        assertEquals(21L, report.odometerAlerts.first().daysSinceLastEntry)
    }

    @Test
    fun evaluator_respectsDisabledSettingsAndRecentOdometer() {
        val bike = MotorcycleEntity(
            id = 1L,
            name = "Synthetic Vixion",
            brand = "Yamaha",
            model = "Vixion",
            currentOdometerKm = 12_500,
            createdAtEpochMillis = epochAt(2026, 1, 1),
            updatedAtEpochMillis = epochAt(2026, 12, 1)
        )
        val rule = MaintenanceRuleEntity(
            id = 1L,
            motorcycleId = 1L,
            componentName = "Engine Oil",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.DISTANCE,
            intervalKm = 2_000,
            source = ScheduleSource.GENERIC,
            baselineOdometerKm = 10_000
        )
        val recentEntry = OdometerEntryEntity(
            id = 1L,
            motorcycleId = 1L,
            readingKm = 12_500,
            recordedAtEpochMillis = epochAt(2026, 12, 1)
        )

        val disabledReport = MaintenanceNotificationEvaluator.evaluate(
            motorcycles = listOf(bike),
            activeRules = listOf(rule),
            odometerEntries = listOf(recentEntry),
            settings = ReminderSettings(
                maintenanceRemindersEnabled = false,
                odometerRemindersEnabled = true,
                odometerReminderIntervalDays = 14
            ),
            nowEpochMillis = epochAt(2026, 12, 7),
            zoneId = jakartaZone
        )

        assertFalse(disabledReport.hasAnyAlert)
        assertTrue(disabledReport.maintenanceAlerts.isEmpty())
        assertTrue(disabledReport.odometerAlerts.isEmpty())
    }

    @Test
    fun evaluatorAddsRegistrationExpiryAlertThirtyDaysBeforeAndAfterExpiry() {
        val expiresSoon = MotorcycleEntity(
            id = 1L,
            name = "Synthetic Vixion",
            brand = "Yamaha",
            model = "3C1 V-IXION 150",
            currentOdometerKm = 12_000,
            registrationExpiryDate = "2026-12-20",
            createdAtEpochMillis = epochAt(2026, 1, 1),
            updatedAtEpochMillis = epochAt(2026, 12, 1)
        )
        val report = MaintenanceNotificationEvaluator.evaluate(
            motorcycles = listOf(expiresSoon),
            activeRules = emptyList(),
            odometerEntries = emptyList(),
            settings = ReminderSettings(
                maintenanceRemindersEnabled = false,
                odometerRemindersEnabled = false,
                odometerReminderIntervalDays = 14
            ),
            nowEpochMillis = epochAt(2026, 12, 1),
            zoneId = jakartaZone
        )

        assertTrue(report.hasAnyAlert)
        assertEquals(1, report.registrationAlerts.size)
        assertEquals(19L, report.registrationAlerts.single().daysUntilExpiry)
    }

    @Test
    fun plateExpiryUsesASeparateThirtyDayAlertFromStnk() {
        val bike = MotorcycleEntity(
            id = 1L,
            name = "Genio",
            brand = "Honda",
            model = "Genio 110",
            currentOdometerKm = 12_000,
            registrationExpiryDate = "2027-02-01",
            plateExpiryDate = "2026-12-31",
            createdAtEpochMillis = epochAt(2026, 1, 1),
            updatedAtEpochMillis = epochAt(2026, 12, 1)
        )
        val report = MaintenanceNotificationEvaluator.evaluate(
            motorcycles = listOf(bike),
            activeRules = emptyList(),
            odometerEntries = emptyList(),
            settings = ReminderSettings(
                maintenanceRemindersEnabled = false,
                odometerRemindersEnabled = false,
                odometerReminderIntervalDays = 14
            ),
            nowEpochMillis = epochAt(2026, 12, 1),
            zoneId = jakartaZone
        )

        assertTrue(report.registrationAlerts.isEmpty())
        assertEquals(1, report.plateAlerts.size)
        assertEquals(ExpiryDocumentType.PLATE, report.plateAlerts.single().documentType)
        assertEquals(30L, report.plateAlerts.single().daysUntilExpiry)
    }

    @Test
    fun licenseExpiryCreatesThirtyDayReminderWithoutDashboardMotorAssociation() {
        val license = LicenseEntity(
            id = 7L,
            holderName = "Test Holder",
            licenseType = "C",
            expiryDate = "2026-12-31",
            createdAt = epochAt(2026, 1, 1),
            updatedAt = epochAt(2026, 1, 1)
        )
        val expiredLicense = license.copy(
            id = 8L,
            holderName = "Expired Test Holder",
            expiryDate = "2026-11-30"
        )
        val report = MaintenanceNotificationEvaluator.evaluate(
            motorcycles = emptyList(),
            activeRules = emptyList(),
            odometerEntries = emptyList(),
            settings = ReminderSettings(
                maintenanceRemindersEnabled = false,
                odometerRemindersEnabled = false
            ),
            nowEpochMillis = epochAt(2026, 12, 1),
            licenses = listOf(license, expiredLicense),
            zoneId = jakartaZone
        )

        assertTrue(report.hasAnyAlert)
        assertEquals(2, report.licenseAlerts.size)
        assertEquals(30L, report.licenseAlerts.single { it.licenseId == 7L }.daysUntilExpiry)
        assertEquals(-1L, report.licenseAlerts.single { it.licenseId == 8L }.daysUntilExpiry)
    }

    @Test
    fun engineOilNotificationsUseTheSameFourTierDistanceAndTimeLimits() {
        val bike = MotorcycleEntity(
            id = 1L,
            name = "Test Motorcycle",
            brand = "Test Brand",
            model = "Test Model",
            currentOdometerKm = 13_001,
            personalOilTargetKm = 2_000,
            selectedOilProductId = "test_semi_synthetic",
            createdAtEpochMillis = 0L,
            updatedAtEpochMillis = 0L
        )
        val rule = MaintenanceRuleEntity(
            id = 1L,
            motorcycleId = bike.id,
            componentName = "Engine Oil",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.HYBRID,
            intervalKm = 3_000,
            source = ScheduleSource.MANUFACTURER,
            baselineOdometerKm = 10_000,
            baselineDateEpochMillis = 0L
        )
        val semiSynthetic = testOilProduct("test_semi_synthetic", "Semi-Synthetic")
        val fullSynthetic = testOilProduct("test_full_synthetic", "Full Synthetic")

        fun evaluate(
            currentOdometerKm: Int = 10_000,
            nowEpochMillis: Long = 0L,
            oil: OilProductEntity = semiSynthetic
        ) = MaintenanceNotificationEvaluator.evaluate(
            motorcycles = listOf(
                bike.copy(
                    currentOdometerKm = currentOdometerKm,
                    selectedOilProductId = oil.id
                )
            ),
            activeRules = listOf(rule),
            odometerEntries = emptyList(),
            settings = ReminderSettings(),
            nowEpochMillis = nowEpochMillis,
            oilProducts = listOf(oil),
            motorcyclePreferences = listOf(
                MotorcyclePreferencesEntity(
                    motorcycleId = bike.id,
                    preferredOilProductId = oil.id,
                    personalOilTargetKm = 2_000
                )
            ),
            zoneId = jakartaZone
        ).maintenanceAlerts.single()

        val attentionAtManufacturerBoundary = evaluate(currentOdometerKm = 13_001)
        assertEquals(OilChangeStatus.NEED_ATTENTION, attentionAtManufacturerBoundary.oilStatus)
        assertEquals(ScheduleStatus.DUE_SOON, attentionAtManufacturerBoundary.status)
        assertEquals(DueTrigger.DISTANCE, attentionAtManufacturerBoundary.dueTrigger)

        val overdueAtSemiSyntheticLimit = evaluate(currentOdometerKm = 15_001)
        assertEquals(OilChangeStatus.OVERDUE, overdueAtSemiSyntheticLimit.oilStatus)
        assertEquals(ScheduleStatus.OVERDUE, overdueAtSemiSyntheticLimit.status)

        val semiSyntheticAt120Days = evaluate(
            nowEpochMillis = 120L * MILLIS_PER_DAY
        )
        assertEquals(OilChangeStatus.NEED_ATTENTION, semiSyntheticAt120Days.oilStatus)
        assertEquals(DueTrigger.TIME, semiSyntheticAt120Days.dueTrigger)
        assertEquals(
            OilChangeStatus.OVERDUE,
            evaluate(nowEpochMillis = 121L * MILLIS_PER_DAY).oilStatus
        )
        assertEquals(
            OilChangeStatus.NEED_ATTENTION,
            evaluate(
                nowEpochMillis = 180L * MILLIS_PER_DAY,
                oil = fullSynthetic
            ).oilStatus
        )
        assertEquals(
            OilChangeStatus.OVERDUE,
            evaluate(
                nowEpochMillis = 181L * MILLIS_PER_DAY,
                oil = fullSynthetic
            ).oilStatus
        )
    }

    @Test
    fun notificationRulesUseNullableRulePreferencesInsteadOfLegacyRuleColumns() {
        val bike = MotorcycleEntity(
            id = 5L,
            name = "Synthetic Motorcycle",
            brand = "Example",
            model = "Commuter",
            currentOdometerKm = 1_100,
            createdAtEpochMillis = 0L,
            updatedAtEpochMillis = 0L
        )
        val rule = MaintenanceRuleEntity(
            id = 6L,
            motorcycleId = bike.id,
            componentName = "Drive Chain",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.DISTANCE,
            intervalKm = 5_000,
            source = ScheduleSource.CUSTOM,
            baselineOdometerKm = 0,
            personalTargetKm = 1_000
        )
        val settings = ReminderSettings()
        val withoutPreference = MaintenanceNotificationEvaluator.evaluate(
            motorcycles = listOf(bike),
            activeRules = listOf(rule),
            odometerEntries = emptyList(),
            settings = settings,
            nowEpochMillis = 0L,
            zoneId = jakartaZone
        )
        val withPreference = MaintenanceNotificationEvaluator.evaluate(
            motorcycles = listOf(bike),
            activeRules = listOf(rule.copy(personalTargetKm = null)),
            odometerEntries = emptyList(),
            settings = settings,
            nowEpochMillis = 0L,
            rulePreferences = listOf(
                RulePreferencesEntity(ruleId = rule.id, personalTargetKm = 1_000)
            ),
            zoneId = jakartaZone
        )

        assertTrue(withoutPreference.maintenanceAlerts.isEmpty())
        assertEquals(
            ScheduleStatus.DUE_SOON,
            withPreference.maintenanceAlerts.single().status
        )
    }

    @Test
    fun registrationExpiryStatusIsHiddenUpcomingOrExpiredAtBoundaries() {
        val today = LocalDate.of(2026, 12, 9)

        assertEquals(
            RegistrationExpiryStatus.HIDDEN,
            RegistrationExpiryEvaluator.evaluate("2027-01-09", today).status
        )
        val dueSoon = RegistrationExpiryEvaluator.evaluate("2027-01-08", today)
        assertEquals(RegistrationExpiryStatus.UPCOMING, dueSoon.status)
        assertEquals(30L, dueSoon.daysUntilExpiry)

        val expired = RegistrationExpiryEvaluator.evaluate("2026-12-08", today)
        assertEquals(RegistrationExpiryStatus.EXPIRED, expired.status)
        assertEquals(-1L, expired.daysUntilExpiry)
        assertEquals(
            RegistrationExpiryStatus.HIDDEN,
            RegistrationExpiryEvaluator.evaluate(null, today).status
        )
        assertEquals(
            RegistrationExpiryStatus.HIDDEN,
            RegistrationExpiryEvaluator.evaluate("2026-02-31", today).status
        )
    }

    @Test
    fun reminderCheckRunnerAndViewModel_postNotificationsAndSyncSchedule() = runTest {
        val bike = MotorcycleEntity(
            id = 1L,
            name = "Synthetic Vixion",
            brand = "Yamaha",
            model = "3C1 V-IXION 150",
            currentOdometerKm = 13_000,
            createdAtEpochMillis = epochAt(2026, 1, 1),
            updatedAtEpochMillis = epochAt(2026, 10, 1)
        )
        val rule = MaintenanceRuleEntity(
            id = 1L,
            motorcycleId = 1L,
            componentName = "Engine Oil",
            activityType = ActivityType.REPLACEMENT,
            intervalType = IntervalType.DISTANCE,
            intervalKm = 2_000,
            source = ScheduleSource.GENERIC,
            baselineOdometerKm = 10_000
        )

        val settingsSource = FakeReminderSettingsSource()
        val postedReports = mutableListOf<ReminderEvaluationReport>()
        val poster = object : NotificationPoster {
            override fun postReport(report: ReminderEvaluationReport): Int {
                postedReports += report
                return 1
            }
        }
        val runner = ReminderCheckRunner(
            motorcycleDao = FakeReadMotorcycleDao(listOf(bike)),
            maintenanceDao = FakeReadMaintenanceDao(listOf(rule)),
            odometerDao = FakeReadOdometerDao(emptyList()),
            motorcycleTireDao = FakeReadMotorcycleTireDao(),
            licenseDao = FakeReadLicenseDao(
                listOf(
                    LicenseEntity(
                        id = 3L,
                        holderName = "Test Holder",
                        licenseType = "A",
                        expiryDate = LocalDate.now(jakartaZone).plusDays(20).toString(),
                        createdAt = epochAt(2026, 1, 1),
                        updatedAt = epochAt(2026, 1, 1)
                    )
                )
            ),
            settingsSource = settingsSource,
            notificationPoster = poster
        )

        val syncedSettings = mutableListOf<ReminderSettings>()
        val vm = ReminderSettingsViewModel(
            settingsSource = settingsSource,
            checkRunner = runner,
            syncSchedule = { syncedSettings += it }
        )
        val job = backgroundScope.launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.onOdometerIntervalSelected(7)
        vm.checkRemindersNow()
        advanceUntilIdle()

        assertEquals(7, syncedSettings.last().odometerReminderIntervalDays)
        assertEquals(1, postedReports.size)
        val checkResult = vm.uiState.value.lastCheckResult!!
        assertEquals(1, checkResult.report.maintenanceAlerts.size)
        assertEquals(1, checkResult.report.odometerAlerts.size)
        assertEquals(1, checkResult.report.licenseAlerts.size)
        assertEquals(1, checkResult.notificationsPosted)

        job.cancel()
    }
}

private class FakeReadLicenseDao(
    private val licenses: List<LicenseEntity>
) : LicenseDao {
    override fun observeAll(): Flow<List<LicenseEntity>> = MutableStateFlow(licenses)
    override suspend fun getAll(): List<LicenseEntity> = licenses
    override suspend fun getById(id: Long): LicenseEntity? = licenses.firstOrNull { it.id == id }
    override suspend fun insert(license: LicenseEntity): Long = 0L
    override suspend fun insertAll(licenses: List<LicenseEntity>) {}
    override suspend fun update(license: LicenseEntity) {}
    override suspend fun deleteById(id: Long) {}
    override suspend fun deleteAll() {}
}

private class FakeReadMotorcycleTireDao : MotorcycleTireDao {
    override fun observeForMotorcycle(motorcycleId: Long): Flow<List<MotorcycleTireEntity>> =
        MutableStateFlow(emptyList())
    override fun observeAll(): Flow<List<MotorcycleTireEntity>> = MutableStateFlow(emptyList())
    override suspend fun getForMotorcycle(motorcycleId: Long): List<MotorcycleTireEntity> = emptyList()
    override suspend fun getAll(): List<MotorcycleTireEntity> = emptyList()
    override suspend fun insertAll(tires: List<MotorcycleTireEntity>) {}
    override suspend fun deleteAll() {}
}

private class FakeReminderSettingsSource : ReminderSettingsSource {
    private val _flow = MutableStateFlow(ReminderSettings())
    override val settingsFlow: StateFlow<ReminderSettings> = _flow
    override fun currentSettings(): ReminderSettings = _flow.value
    override fun setMaintenanceRemindersEnabled(enabled: Boolean) {
        _flow.value = _flow.value.copy(maintenanceRemindersEnabled = enabled)
    }
    override fun setOdometerRemindersEnabled(enabled: Boolean) {
        _flow.value = _flow.value.copy(odometerRemindersEnabled = enabled)
    }
    override fun setOdometerReminderIntervalDays(days: Int) {
        _flow.value = _flow.value.copy(odometerReminderIntervalDays = days)
    }
    override fun setMaintenanceRemindersPreference(enabled: Boolean?) {
        _flow.value = _flow.value.copy(
            maintenanceRemindersEnabled = enabled ?: true,
            maintenanceRemindersPreference = enabled
        )
    }
    override fun setOdometerRemindersPreference(enabled: Boolean?) {
        _flow.value = _flow.value.copy(
            odometerRemindersEnabled = enabled ?: true,
            odometerRemindersPreference = enabled
        )
    }
    override fun setOdometerReminderIntervalPreference(days: Int?) {
        _flow.value = _flow.value.copy(
            odometerReminderIntervalDays = days ?: ReminderSettings.DEFAULT_ODOMETER_INTERVAL_DAYS,
            odometerReminderIntervalPreference = days
        )
    }
    override fun setDueSoonKmThreshold(km: Int?) {
        _flow.value = _flow.value.copy(
            dueSoonKmThreshold = km ?: ReminderSettings().dueSoonKmThreshold,
            dueSoonKmPreference = km
        )
    }
    override fun setDueSoonDaysThreshold(days: Int?) {
        _flow.value = _flow.value.copy(
            dueSoonDaysThreshold = days ?: ReminderSettings().dueSoonDaysThreshold,
            dueSoonDaysPreference = days
        )
    }
    override fun setLanguage(languageTag: String?) {
        _flow.value = _flow.value.copy(languagePreferenceTag = languageTag)
    }
}

private class FakeReadMotorcycleDao(private val bikes: List<MotorcycleEntity>) : MotorcycleDao {
    private val flow = MutableStateFlow(bikes)
    override fun observeAll(): Flow<List<MotorcycleEntity>> = flow
    override suspend fun getAll(): List<MotorcycleEntity> = bikes
    override fun observeById(id: Long): Flow<MotorcycleEntity?> = flow.map { it.firstOrNull { b -> b.id == id } }
    override suspend fun getById(id: Long): MotorcycleEntity? = bikes.firstOrNull { it.id == id }
    override suspend fun insert(motorcycle: MotorcycleEntity): Long = 0L
    override suspend fun update(motorcycle: MotorcycleEntity) {}
    override suspend fun updateCurrentOdometer(id: Long, newOdometerKm: Int, updatedAtEpochMillis: Long) {}
    override suspend fun deleteById(id: Long) {}
    override suspend fun insertAll(motorcycles: List<MotorcycleEntity>) {}
    override suspend fun deleteAll() {}
}

private class FakeReadOdometerDao(private val entries: List<OdometerEntryEntity>) : OdometerDao {
    private val flow = MutableStateFlow(entries)
    override fun observeForMotorcycle(motorcycleId: Long): Flow<List<OdometerEntryEntity>> = flow
    override suspend fun getForMotorcycle(motorcycleId: Long): List<OdometerEntryEntity> =
        entries.filter { it.motorcycleId == motorcycleId }
    override suspend fun getAllEntries(): List<OdometerEntryEntity> = entries
    override suspend fun insert(entry: OdometerEntryEntity): Long = 0L
    override suspend fun insertAll(entries: List<OdometerEntryEntity>) {}
    override suspend fun deleteAll() {}
    override suspend fun deleteForMotorcycle(motorcycleId: Long) {}
}

private class FakeReadMaintenanceDao(private val rules: List<MaintenanceRuleEntity>) : MaintenanceDao {
    private val ruleFlow = MutableStateFlow(rules)
    private val recordFlow = MutableStateFlow<List<MaintenanceRecordEntity>>(emptyList())
    private val expenseFlow = MutableStateFlow<List<ExpenseEntity>>(emptyList())
    override fun observeRulesForMotorcycle(motorcycleId: Long): Flow<List<MaintenanceRuleEntity>> = ruleFlow
    override suspend fun getRulesForMotorcycle(motorcycleId: Long): List<MaintenanceRuleEntity> =
        rules.filter { it.motorcycleId == motorcycleId }
    override suspend fun getRuleById(ruleId: Long): MaintenanceRuleEntity? = rules.firstOrNull { it.id == ruleId }
    override fun observeAllActiveRules(): Flow<List<MaintenanceRuleEntity>> = ruleFlow
    override suspend fun getAllActiveRules(): List<MaintenanceRuleEntity> = rules.filter { it.isActive }
    override suspend fun getAllRules(): List<MaintenanceRuleEntity> = rules
    override suspend fun insertRule(rule: MaintenanceRuleEntity): Long = 0L
    override suspend fun insertRules(rules: List<MaintenanceRuleEntity>) {}
    override suspend fun updateRule(rule: MaintenanceRuleEntity) {}
    override suspend fun updateRuleBaseline(ruleId: Long, baselineOdometerKm: Int, baselineDateEpochMillis: Long) {}
    override suspend fun updateRuleBaselineNullable(
        ruleId: Long,
        baselineOdometerKm: Int?,
        baselineDateEpochMillis: Long?
    ) {}
    override suspend fun deleteRuleById(ruleId: Long) {}
    override suspend fun deleteAllRules() {}
    override suspend fun deleteRulesForMotorcycle(motorcycleId: Long) {}
    override fun observeRecordsForMotorcycle(motorcycleId: Long): Flow<List<MaintenanceRecordEntity>> = recordFlow
    override suspend fun getRecordsForMotorcycle(motorcycleId: Long): List<MaintenanceRecordEntity> = emptyList()
    override suspend fun getAllRecords(): List<MaintenanceRecordEntity> = emptyList()
    override suspend fun insertRecord(record: MaintenanceRecordEntity): Long = 0L
    override suspend fun insertRecords(records: List<MaintenanceRecordEntity>) {}
    override suspend fun deleteAllRecords() {}
    override suspend fun updateRecord(record: MaintenanceRecordEntity) {}
    override suspend fun deleteRecordById(recordId: Long) {}
    override suspend fun deleteRecordsForMotorcycle(motorcycleId: Long) {}
    override fun observeExpensesForMotorcycle(motorcycleId: Long): Flow<List<ExpenseEntity>> = expenseFlow
    override suspend fun getExpensesForMotorcycle(motorcycleId: Long): List<ExpenseEntity> = emptyList()
    override suspend fun getAllExpenses(): List<ExpenseEntity> = emptyList()
    override fun observeAllExpenses(): Flow<List<ExpenseEntity>> = expenseFlow
    override fun observeTotalExpensesIdr(motorcycleId: Long): Flow<Long> = MutableStateFlow(0L)
    override suspend fun insertExpense(expense: ExpenseEntity): Long = 0L
    override suspend fun insertExpenses(expenses: List<ExpenseEntity>) {}
    override suspend fun deleteExpenseById(expenseId: Long) {}
    override suspend fun deleteAllExpenses() {}
    override suspend fun deleteExpensesForMotorcycle(motorcycleId: Long) {}
}
