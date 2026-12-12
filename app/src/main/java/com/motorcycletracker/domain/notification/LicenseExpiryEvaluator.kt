package com.motorcycletracker.domain.notification

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class LicenseExpiryStatus {
    GOOD,
    DUE_SOON,
    EXPIRED,
    UNKNOWN
}

data class LicenseExpiryEvaluation(
    val status: LicenseExpiryStatus,
    val daysUntilExpiry: Long?
)

object LicenseExpiryEvaluator {
    const val REMINDER_LEAD_DAYS = 30L

    fun evaluate(expiryDate: String, today: LocalDate): LicenseExpiryEvaluation {
        if (!RegistrationExpiryEvaluator.isValidIsoDate(expiryDate)) {
            return LicenseExpiryEvaluation(LicenseExpiryStatus.UNKNOWN, null)
        }

        val daysUntilExpiry = ChronoUnit.DAYS.between(today, LocalDate.parse(expiryDate))
        val status = when {
            daysUntilExpiry < 0 -> LicenseExpiryStatus.EXPIRED
            daysUntilExpiry <= REMINDER_LEAD_DAYS -> LicenseExpiryStatus.DUE_SOON
            else -> LicenseExpiryStatus.GOOD
        }
        return LicenseExpiryEvaluation(status, daysUntilExpiry)
    }

    fun renewalDateFiveYearsLater(expiryDate: String): String {
        require(RegistrationExpiryEvaluator.isValidIsoDate(expiryDate)) {
            "License expiry date must be a valid ISO date"
        }
        return LocalDate.parse(expiryDate).plusYears(5).toString()
    }
}
