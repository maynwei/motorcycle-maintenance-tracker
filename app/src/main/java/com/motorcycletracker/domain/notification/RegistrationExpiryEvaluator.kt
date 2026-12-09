package com.motorcycletracker.domain.notification

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeParseException

enum class RegistrationExpiryStatus {
    HIDDEN,
    UPCOMING,
    EXPIRED
}

data class RegistrationExpiryEvaluation(
    val status: RegistrationExpiryStatus,
    val daysUntilExpiry: Long? = null
)

object RegistrationExpiryEvaluator {
    const val REGISTRATION_REMINDER_LEAD_DAYS = 30L

    fun evaluate(expiryDate: String?, today: LocalDate): RegistrationExpiryEvaluation {
        val parsedExpiry = expiryDate?.takeIf(::isValidIsoDate)?.let(LocalDate::parse)
            ?: return RegistrationExpiryEvaluation(RegistrationExpiryStatus.HIDDEN)
        val daysUntilExpiry = ChronoUnit.DAYS.between(today, parsedExpiry)
        val status = when {
            daysUntilExpiry < 0L -> RegistrationExpiryStatus.EXPIRED
            daysUntilExpiry <= REGISTRATION_REMINDER_LEAD_DAYS ->
                RegistrationExpiryStatus.UPCOMING
            else -> RegistrationExpiryStatus.HIDDEN
        }
        return RegistrationExpiryEvaluation(status, daysUntilExpiry)
    }

    fun isValidIsoDate(value: String): Boolean = try {
        LocalDate.parse(value)
        true
    } catch (_: DateTimeParseException) {
        false
    }
}
