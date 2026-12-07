package com.motorcycletracker

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.motorcycletracker.data.local.AppDatabase
import com.motorcycletracker.data.local.entity.ExpenseEntity
import com.motorcycletracker.data.local.entity.MaintenanceRecordEntity
import com.motorcycletracker.data.local.entity.MaintenanceRuleEntity
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.model.ActivityType
import com.motorcycletracker.data.model.InspectionOutcome
import com.motorcycletracker.data.model.IntervalType
import com.motorcycletracker.data.model.ScheduleSource
import com.motorcycletracker.data.repository.LocalGarageRepository
import com.motorcycletracker.data.repository.NewMotorcycleInput
import com.motorcycletracker.data.repository.OdometerRejectionReason
import com.motorcycletracker.data.repository.OdometerUpdateOutcome
import com.motorcycletracker.data.repository.RoomTransactionRunner
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumentation tests verifying Room schema, enum converters, cascading deletes,
 * and transactional odometer auditing on SQLite.
 */
@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: LocalGarageRepository

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LocalGarageRepository(
            motorcycleDao = database.motorcycleDao(),
            odometerDao = database.odometerDao(),
            transactionRunner = RoomTransactionRunner(database)
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndCascadeDelete_handlesRulesRecordsAndExpenses() = runTest {
        val motorcycleDao = database.motorcycleDao()
        val maintenanceDao = database.maintenanceDao()

        val bikeId = motorcycleDao.insert(
            MotorcycleEntity(
                name = "Vixion 2011",
                brand = "Yamaha",
                model = "Vixion",
                year = 2011,
                variant = null,
                isVariantConfirmed = false,
                currentOdometerKm = 40_000,
                hasUnknownServiceHistory = true,
                createdAtEpochMillis = 1_000L,
                updatedAtEpochMillis = 1_000L
            )
        )

        val ruleId = maintenanceDao.insertRule(
            MaintenanceRuleEntity(
                motorcycleId = bikeId,
                componentName = "Engine Oil",
                activityType = ActivityType.REPLACEMENT,
                intervalType = IntervalType.HYBRID,
                intervalKm = 2_000,
                intervalDays = 60,
                source = ScheduleSource.GENERIC,
                sourceReference = "Generic 4-stroke commuter interval",
                baselineOdometerKm = null,
                baselineDateEpochMillis = null
            )
        )

        val recordId = maintenanceDao.insertRecord(
            MaintenanceRecordEntity(
                motorcycleId = bikeId,
                ruleId = ruleId,
                componentName = "Brake Pad Check",
                activityType = ActivityType.INSPECTION,
                performedAtEpochMillis = 2_000L,
                odometerKm = 40_000,
                inspectionOutcome = InspectionOutcome.REPLACE_REQUIRED,
                notes = "Pad worn thin"
            )
        )

        maintenanceDao.insertExpense(
            ExpenseEntity(
                motorcycleId = bikeId,
                maintenanceRecordId = recordId,
                title = "Inspection fee",
                amountIdr = 25_000L,
                incurredAtEpochMillis = 2_000L,
                category = "Inspection"
            )
        )

        val rules = maintenanceDao.getRulesForMotorcycle(bikeId)
        val records = maintenanceDao.getRecordsForMotorcycle(bikeId)
        val expenses = maintenanceDao.getExpensesForMotorcycle(bikeId)

        assertEquals(1, rules.size)
        assertEquals(ScheduleSource.GENERIC, rules.first().source)
        assertNull(rules.first().baselineOdometerKm)
        assertEquals(InspectionOutcome.REPLACE_REQUIRED, records.first().inspectionOutcome)
        assertEquals(25_000L, expenses.first().amountIdr)

        motorcycleDao.deleteById(bikeId)

        assertTrue(maintenanceDao.getRulesForMotorcycle(bikeId).isEmpty())
        assertTrue(maintenanceDao.getRecordsForMotorcycle(bikeId).isEmpty())
        assertTrue(maintenanceDao.getExpensesForMotorcycle(bikeId).isEmpty())
    }

    @Test
    fun garageRepository_persistsAndAuditsOdometerInRoomTransaction() = runTest {
        val bikeId = repository.addMotorcycle(
            input = NewMotorcycleInput(
                name = "Genio Harian",
                brand = "Honda",
                model = "Genio",
                year = 2022,
                isVariantConfirmed = false,
                initialOdometerKm = 15_000,
                hasUnknownServiceHistory = true
            ),
            recordedAtEpochMillis = 1_000L
        )

        val rejected = repository.recordOdometerReading(bikeId, 14_800, 2_000L)
        assertEquals(
            OdometerUpdateOutcome.Rejected(OdometerRejectionReason.DECREASE_NOT_ALLOWED),
            rejected
        )

        val updated = repository.recordOdometerReading(bikeId, 15_450, 3_000L)
        assertTrue(updated is OdometerUpdateOutcome.Updated)

        val corrected = repository.correctOdometerReading(
            motorcycleId = bikeId,
            correctedKm = 15_150,
            reason = "Salah baca angka ratusan",
            recordedAtEpochMillis = 4_000L
        )
        assertTrue(corrected is OdometerUpdateOutcome.Updated)

        val savedBike = database.motorcycleDao().getById(bikeId)!!
        val history = repository.observeOdometerHistory(bikeId).first()

        assertEquals(15_150, savedBike.currentOdometerKm)
        assertEquals(3, history.size)
        assertTrue(history.first().isCorrection)
        assertEquals(15_450, history.first().previousReadingKm)
        assertEquals("Salah baca angka ratusan", history.first().correctionReason)
    }
}
