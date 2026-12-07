package com.motorcycletracker.data.repository

import androidx.room.withTransaction
import com.motorcycletracker.data.local.AppDatabase
import com.motorcycletracker.data.local.dao.MotorcycleDao
import com.motorcycletracker.data.local.dao.OdometerDao
import com.motorcycletracker.data.local.entity.MotorcycleEntity
import com.motorcycletracker.data.local.entity.OdometerEntryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Abstraction for executing database operations atomically, testable without Room runtime.
 */
interface TransactionRunner {
    suspend fun <T> runInTransaction(block: suspend () -> T): T
}

class RoomTransactionRunner(
    private val database: AppDatabase
) : TransactionRunner {
    override suspend fun <T> runInTransaction(block: suspend () -> T): T =
        database.withTransaction(block)
}

data class NewMotorcycleInput(
    val name: String,
    val brand: String,
    val model: String,
    val year: Int? = null,
    val variant: String? = null,
    val isVariantConfirmed: Boolean = false,
    val initialOdometerKm: Int,
    val hasUnknownServiceHistory: Boolean = true,
    val notes: String? = null
)

interface GarageRepository {
    fun observeMotorcycles(): Flow<List<MotorcycleEntity>>
    fun observeMotorcycle(motorcycleId: Long): Flow<MotorcycleEntity?>
    fun observeOdometerHistory(motorcycleId: Long): Flow<List<OdometerEntryEntity>>

    suspend fun addMotorcycle(
        input: NewMotorcycleInput,
        recordedAtEpochMillis: Long = System.currentTimeMillis()
    ): Long

    suspend fun recordOdometerReading(
        motorcycleId: Long,
        newKm: Int,
        recordedAtEpochMillis: Long = System.currentTimeMillis()
    ): OdometerUpdateOutcome

    suspend fun correctOdometerReading(
        motorcycleId: Long,
        correctedKm: Int,
        reason: String,
        recordedAtEpochMillis: Long = System.currentTimeMillis()
    ): OdometerUpdateOutcome
}

/**
 * Local-first repository backing motorcycle profiles and audited odometer history.
 */
class LocalGarageRepository(
    private val motorcycleDao: MotorcycleDao,
    private val odometerDao: OdometerDao,
    private val transactionRunner: TransactionRunner
) : GarageRepository {

    override fun observeMotorcycles(): Flow<List<MotorcycleEntity>> =
        motorcycleDao.observeAll()

    override fun observeMotorcycle(motorcycleId: Long): Flow<MotorcycleEntity?> =
        motorcycleDao.observeById(motorcycleId)

    override fun observeOdometerHistory(motorcycleId: Long): Flow<List<OdometerEntryEntity>> =
        odometerDao.observeForMotorcycle(motorcycleId)

    override suspend fun addMotorcycle(
        input: NewMotorcycleInput,
        recordedAtEpochMillis: Long
    ): Long {
        val trimmedName = input.name.trim()
        val trimmedBrand = input.brand.trim()
        val trimmedModel = input.model.trim()
        require(trimmedName.isNotEmpty()) { "Motorcycle name must not be blank" }
        require(trimmedBrand.isNotEmpty()) { "Motorcycle brand must not be blank" }
        require(trimmedModel.isNotEmpty()) { "Motorcycle model must not be blank" }
        require(input.initialOdometerKm >= 0) { "Initial odometer must not be negative" }

        return transactionRunner.runInTransaction {
            val motorcycleId = motorcycleDao.insert(
                MotorcycleEntity(
                    name = trimmedName,
                    brand = trimmedBrand,
                    model = trimmedModel,
                    year = input.year,
                    variant = input.variant?.trim()?.ifEmpty { null },
                    isVariantConfirmed = input.isVariantConfirmed,
                    currentOdometerKm = input.initialOdometerKm,
                    hasUnknownServiceHistory = input.hasUnknownServiceHistory,
                    notes = input.notes?.trim()?.ifEmpty { null },
                    createdAtEpochMillis = recordedAtEpochMillis,
                    updatedAtEpochMillis = recordedAtEpochMillis
                )
            )
            odometerDao.insert(
                OdometerEntryEntity(
                    motorcycleId = motorcycleId,
                    readingKm = input.initialOdometerKm,
                    recordedAtEpochMillis = recordedAtEpochMillis,
                    isCorrection = false
                )
            )
            motorcycleId
        }
    }

    override suspend fun recordOdometerReading(
        motorcycleId: Long,
        newKm: Int,
        recordedAtEpochMillis: Long
    ): OdometerUpdateOutcome = applyOdometerUpdate(motorcycleId, recordedAtEpochMillis) { currentKm ->
        OdometerAuditPolicy.validateNormalReading(
            motorcycleId = motorcycleId,
            currentKm = currentKm,
            newKm = newKm,
            recordedAtEpochMillis = recordedAtEpochMillis
        )
    }

    override suspend fun correctOdometerReading(
        motorcycleId: Long,
        correctedKm: Int,
        reason: String,
        recordedAtEpochMillis: Long
    ): OdometerUpdateOutcome = applyOdometerUpdate(motorcycleId, recordedAtEpochMillis) { currentKm ->
        OdometerAuditPolicy.validateCorrection(
            motorcycleId = motorcycleId,
            currentKm = currentKm,
            correctedKm = correctedKm,
            reason = reason,
            recordedAtEpochMillis = recordedAtEpochMillis
        )
    }

    private suspend inline fun applyOdometerUpdate(
        motorcycleId: Long,
        recordedAtEpochMillis: Long,
        crossinline validate: (currentKm: Int) -> OdometerValidationResult
    ): OdometerUpdateOutcome = transactionRunner.runInTransaction {
        val motorcycle = motorcycleDao.getById(motorcycleId)
            ?: return@runInTransaction OdometerUpdateOutcome.Rejected(
                OdometerRejectionReason.MOTORCYCLE_NOT_FOUND
            )

        when (val result = validate(motorcycle.currentOdometerKm)) {
            is OdometerValidationResult.Rejected ->
                OdometerUpdateOutcome.Rejected(result.reason)

            is OdometerValidationResult.Valid -> {
                val entryId = odometerDao.insert(result.entry)
                motorcycleDao.updateCurrentOdometer(
                    id = motorcycleId,
                    newOdometerKm = result.entry.readingKm,
                    updatedAtEpochMillis = recordedAtEpochMillis
                )
                OdometerUpdateOutcome.Updated(
                    entryId = entryId,
                    newOdometerKm = result.entry.readingKm
                )
            }
        }
    }
}
