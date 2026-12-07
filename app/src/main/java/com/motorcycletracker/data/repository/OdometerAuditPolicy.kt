package com.motorcycletracker.data.repository

import com.motorcycletracker.data.local.entity.OdometerEntryEntity

/**
 * Reasons an odometer update or correction may be rejected by domain rules.
 */
enum class OdometerRejectionReason {
    MOTORCYCLE_NOT_FOUND,
    NEGATIVE_READING,
    DECREASE_NOT_ALLOWED,
    MISSING_CORRECTION_REASON
}

/**
 * Outcome returned after attempting to record or correct an odometer reading.
 */
sealed interface OdometerUpdateOutcome {
    data class Updated(
        val entryId: Long,
        val newOdometerKm: Int
    ) : OdometerUpdateOutcome

    data class Rejected(
        val reason: OdometerRejectionReason
    ) : OdometerUpdateOutcome
}

internal sealed interface OdometerValidationResult {
    data class Valid(val entry: OdometerEntryEntity) : OdometerValidationResult
    data class Rejected(val reason: OdometerRejectionReason) : OdometerValidationResult
}

/**
 * Enforces odometer monotonicity by default while permitting audited corrections.
 */
object OdometerAuditPolicy {
    internal fun validateNormalReading(
        motorcycleId: Long,
        currentKm: Int,
        newKm: Int,
        recordedAtEpochMillis: Long
    ): OdometerValidationResult {
        if (newKm < 0) {
            return OdometerValidationResult.Rejected(OdometerRejectionReason.NEGATIVE_READING)
        }
        if (newKm < currentKm) {
            return OdometerValidationResult.Rejected(OdometerRejectionReason.DECREASE_NOT_ALLOWED)
        }
        return OdometerValidationResult.Valid(
            OdometerEntryEntity(
                motorcycleId = motorcycleId,
                readingKm = newKm,
                recordedAtEpochMillis = recordedAtEpochMillis,
                isCorrection = false
            )
        )
    }

    internal fun validateCorrection(
        motorcycleId: Long,
        currentKm: Int,
        correctedKm: Int,
        reason: String,
        recordedAtEpochMillis: Long
    ): OdometerValidationResult {
        if (correctedKm < 0) {
            return OdometerValidationResult.Rejected(OdometerRejectionReason.NEGATIVE_READING)
        }
        val trimmedReason = reason.trim()
        if (trimmedReason.isEmpty()) {
            return OdometerValidationResult.Rejected(OdometerRejectionReason.MISSING_CORRECTION_REASON)
        }
        return OdometerValidationResult.Valid(
            OdometerEntryEntity(
                motorcycleId = motorcycleId,
                readingKm = correctedKm,
                recordedAtEpochMillis = recordedAtEpochMillis,
                isCorrection = true,
                previousReadingKm = currentKm,
                correctionReason = trimmedReason
            )
        )
    }
}
