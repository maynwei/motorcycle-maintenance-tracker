package com.motorcycletracker

import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import com.motorcycletracker.data.repository.LocalGarageRepository
import com.motorcycletracker.data.repository.NewMotorcycleInput
import com.motorcycletracker.data.repository.OdometerRejectionReason
import com.motorcycletracker.data.repository.OdometerUpdateOutcome
import com.motorcycletracker.data.repository.TransactionRunner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying motorcycle creation and odometer decrease/correction audit rules.
 */
class OdometerAuditPolicyTest {

    private fun createRepository(): LocalGarageRepository {
        val motorcycleDao = FakeMotorcycleDao()
        val odometerDao = FakeOdometerDao()
        val passthroughTransaction = object : TransactionRunner {
            override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
        }
        return LocalGarageRepository(
            motorcycleDao = motorcycleDao,
            odometerDao = odometerDao,
            transactionRunner = passthroughTransaction
        )
    }

    @Test
    fun addMotorcycle_storesUnconfirmedStatusAndInitialOdometerEntry() = runTest {
        val repository = createRepository()

        val bikeId = repository.addMotorcycle(
            input = NewMotorcycleInput(
                name = "Synthetic Vixion",
                brand = "Yamaha",
                model = "Vixion",
                year = 2021,
                variant = null,
                isVariantConfirmed = false,
                initialOdometerKm = 12_500,
                hasUnknownServiceHistory = true
            ),
            recordedAtEpochMillis = 1_000L
        )

        val savedBike = repository.observeMotorcycle(bikeId).first()!!
        val history = repository.observeOdometerHistory(bikeId).first()

        assertFalse(savedBike.isVariantConfirmed)
        assertTrue(savedBike.hasUnknownServiceHistory)
        assertEquals(12_500, savedBike.currentOdometerKm)
        assertEquals(1, history.size)
        assertEquals(12_500, history.first().readingKm)
        assertFalse(history.first().isCorrection)
        assertNull(history.first().previousReadingKm)
    }

    @Test
    fun updateRegistrationExpiryChangesOnlyRegistrationDateAndRejectsInvalidDates() = runTest {
        val repository = createRepository()
        val bikeId = repository.addMotorcycle(
            input = NewMotorcycleInput(
                name = "Synthetic Vixion",
                brand = "Yamaha",
                model = "Vixion",
                initialOdometerKm = 12_500,
                registrationNumber = "TEST-PLATE",
                registrationExpiryDate = "2032-05-12"
            ),
            recordedAtEpochMillis = 1_000L
        )

        assertTrue(
            repository.updateRegistrationExpiry(
                motorcycleId = bikeId,
                isoDate = "2037-05-12",
                updatedAtEpochMillis = 2_000L
            )
        )
        val updated = repository.observeMotorcycle(bikeId).first()!!
        assertEquals("2037-05-12", updated.registrationExpiryDate)
        assertEquals("TEST-PLATE", updated.registrationNumber)
        assertEquals(12_500, updated.currentOdometerKm)
        assertEquals(2_000L, updated.updatedAtEpochMillis)
        assertFalse(repository.updateRegistrationExpiry(999L, "2032-08-02"))
        assertTrue(
            runCatching {
                repository.updateRegistrationExpiry(bikeId, "2032-02-30")
            }.exceptionOrNull() is IllegalArgumentException
        )
    }

    @Test
    fun updatePlateExpiryPreservesStnkDateAndRejectsInvalidDates() = runTest {
        val repository = createRepository()
        val bikeId = repository.addMotorcycle(
            NewMotorcycleInput(
                name = "Plate expiry test",
                brand = "Honda",
                model = "Genio",
                initialOdometerKm = 0
            ),
            recordedAtEpochMillis = 1_000L
        )
        val originalStnkDate = repository.getMotorcycle(bikeId)!!.registrationExpiryDate

        assertTrue(repository.updatePlateExpiry(bikeId, "2032-06-30", updatedAtEpochMillis = 2_000L))
        val updated = repository.getMotorcycle(bikeId)!!
        assertEquals("2032-06-30", updated.plateExpiryDate)
        assertEquals(originalStnkDate, updated.registrationExpiryDate)
        assertFalse(repository.updatePlateExpiry(999L, "2032-06-30"))
        assertTrue(
            runCatching {
                repository.updatePlateExpiry(bikeId, "2027-02-29")
            }.exceptionOrNull() is IllegalArgumentException
        )
    }

    @Test
    fun recordOdometerReading_acceptsSameOrHigherReading() = runTest {
        val repository = createRepository()
        val bikeId = repository.addMotorcycle(
            input = NewMotorcycleInput(
                name = "Genio",
                brand = "Honda",
                model = "Genio",
                year = 2022,
                isVariantConfirmed = false,
                initialOdometerKm = 12_000
            ),
            recordedAtEpochMillis = 1_000L
        )

        val sameOutcome = repository.recordOdometerReading(bikeId, 12_000, 2_000L)
        val higherOutcome = repository.recordOdometerReading(bikeId, 12_350, 3_000L)

        assertTrue(sameOutcome is OdometerUpdateOutcome.Updated)
        assertEquals(12_350, (higherOutcome as OdometerUpdateOutcome.Updated).newOdometerKm)
        assertEquals(12_350, repository.observeMotorcycle(bikeId).first()!!.currentOdometerKm)
        assertEquals(3, repository.observeOdometerHistory(bikeId).first().size)
    }

    @Test
    fun recordOdometerReading_rejectsDecreasingReadingByDefault() = runTest {
        val repository = createRepository()
        val bikeId = repository.addMotorcycle(
            input = NewMotorcycleInput(
                name = "Synthetic Vixion",
                brand = "Yamaha",
                model = "Vixion",
                year = 2021,
                initialOdometerKm = 30_000
            ),
            recordedAtEpochMillis = 1_000L
        )

        val outcome = repository.recordOdometerReading(bikeId, 29_950, 2_000L)

        assertEquals(
            OdometerUpdateOutcome.Rejected(OdometerRejectionReason.DECREASE_NOT_ALLOWED),
            outcome
        )
        assertEquals(30_000, repository.observeMotorcycle(bikeId).first()!!.currentOdometerKm)
        assertEquals(1, repository.observeOdometerHistory(bikeId).first().size)
    }

    @Test
    fun recordOdometerReading_rejectsNegativeReadingAndUnknownMotorcycle() = runTest {
        val repository = createRepository()
        val bikeId = repository.addMotorcycle(
            input = NewMotorcycleInput(
                name = "Genio",
                brand = "Honda",
                model = "Genio",
                initialOdometerKm = 5_000
            ),
            recordedAtEpochMillis = 1_000L
        )

        assertEquals(
            OdometerUpdateOutcome.Rejected(OdometerRejectionReason.NEGATIVE_READING),
            repository.recordOdometerReading(bikeId, -1, 2_000L)
        )
        assertEquals(
            OdometerUpdateOutcome.Rejected(OdometerRejectionReason.MOTORCYCLE_NOT_FOUND),
            repository.recordOdometerReading(999L, 6_000, 2_000L)
        )
    }

    @Test
    fun correctOdometerReading_requiresNonBlankReason() = runTest {
        val repository = createRepository()
        val bikeId = repository.addMotorcycle(
            input = NewMotorcycleInput(
                name = "Synthetic Vixion",
                brand = "Yamaha",
                model = "Vixion",
                initialOdometerKm = 20_000
            ),
            recordedAtEpochMillis = 1_000L
        )

        val outcome = repository.correctOdometerReading(
            motorcycleId = bikeId,
            correctedKm = 18_000,
            reason = "   ",
            recordedAtEpochMillis = 2_000L
        )

        assertEquals(
            OdometerUpdateOutcome.Rejected(OdometerRejectionReason.MISSING_CORRECTION_REASON),
            outcome
        )
        assertEquals(20_000, repository.observeMotorcycle(bikeId).first()!!.currentOdometerKm)
        assertEquals(1, repository.observeOdometerHistory(bikeId).first().size)
    }

    @Test
    fun correctOdometerReading_persistsAuditTrailWithPreviousValueAndReason() = runTest {
        val repository = createRepository()
        val bikeId = repository.addMotorcycle(
            input = NewMotorcycleInput(
                name = "Synthetic Vixion",
                brand = "Yamaha",
                model = "Vixion",
                initialOdometerKm = 20_000
            ),
            recordedAtEpochMillis = 1_000L
        )

        val outcome = repository.correctOdometerReading(
            motorcycleId = bikeId,
            correctedKm = 45_200,
            reason = "  Typo input angka 5 di awal  ",
            recordedAtEpochMillis = 2_000L
        )

        assertTrue(outcome is OdometerUpdateOutcome.Updated)
        assertEquals(45_200, (outcome as OdometerUpdateOutcome.Updated).newOdometerKm)

        val bike = repository.observeMotorcycle(bikeId).first()!!
        val history = repository.observeOdometerHistory(bikeId).first()
        val latest = history.first()

        assertEquals(45_200, bike.currentOdometerKm)
        assertEquals(2, history.size)
        assertTrue(latest.isCorrection)
        assertEquals(20_000, latest.previousReadingKm)
        assertEquals(45_200, latest.readingKm)
        assertEquals("Typo input angka 5 di awal", latest.correctionReason)
    }
}

private class FakeMotorcycleDao : MotorcycleDao {
    private var nextId = 1L
    private val items = MutableStateFlow<List<MotorcycleEntity>>(emptyList())

    override fun observeAll(): Flow<List<MotorcycleEntity>> = items

    override suspend fun getAll(): List<MotorcycleEntity> = items.value

    override fun observeById(id: Long): Flow<MotorcycleEntity?> =
        items.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getById(id: Long): MotorcycleEntity? =
        items.value.firstOrNull { it.id == id }

    override suspend fun insert(motorcycle: MotorcycleEntity): Long {
        val id = nextId++
        items.value = items.value + motorcycle.copy(id = id)
        return id
    }

    override suspend fun update(motorcycle: MotorcycleEntity) {
        items.value = items.value.map { if (it.id == motorcycle.id) motorcycle else it }
    }

    override suspend fun updateCurrentOdometer(
        id: Long,
        newOdometerKm: Int,
        updatedAtEpochMillis: Long
    ) {
        items.value = items.value.map {
            if (it.id == id) {
                it.copy(
                    currentOdometerKm = newOdometerKm,
                    updatedAtEpochMillis = updatedAtEpochMillis
                )
            } else {
                it
            }
        }
    }

    override suspend fun deleteById(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun insertAll(motorcycles: List<MotorcycleEntity>) {
        items.value = items.value + motorcycles
        val maxId = motorcycles.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextId) nextId = maxId + 1
    }

    override suspend fun deleteAll() {
        items.value = emptyList()
    }
}

private class FakeOdometerDao : OdometerDao {
    private var nextId = 1L
    private val entries = MutableStateFlow<List<OdometerEntryEntity>>(emptyList())

    override fun observeForMotorcycle(motorcycleId: Long): Flow<List<OdometerEntryEntity>> =
        entries.map { list ->
            list.filter { it.motorcycleId == motorcycleId }
                .sortedWith(compareByDescending<OdometerEntryEntity> { it.recordedAtEpochMillis }.thenByDescending { it.id })
        }

    override suspend fun getForMotorcycle(motorcycleId: Long): List<OdometerEntryEntity> =
        entries.value
            .filter { it.motorcycleId == motorcycleId }
            .sortedWith(compareByDescending<OdometerEntryEntity> { it.recordedAtEpochMillis }.thenByDescending { it.id })

    override suspend fun getAllEntries(): List<OdometerEntryEntity> =
        entries.value.sortedWith(compareByDescending<OdometerEntryEntity> { it.recordedAtEpochMillis }.thenByDescending { it.id })

    override suspend fun insert(entry: OdometerEntryEntity): Long {
        val id = nextId++
        entries.value = entries.value + entry.copy(id = id)
        return id
    }

    override suspend fun insertAll(entries: List<OdometerEntryEntity>) {
        this.entries.value = this.entries.value + entries
        val maxId = entries.maxOfOrNull { it.id } ?: 0L
        if (maxId >= nextId) nextId = maxId + 1
    }

    override suspend fun deleteAll() {
        entries.value = emptyList()
    }
    override suspend fun deleteForMotorcycle(motorcycleId: Long) {}
}
