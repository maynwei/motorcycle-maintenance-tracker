package com.motorcycletracker.domain.notification

import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

object PlateExpiryDateFormatter {
    private val monthYearPattern = Regex("(0[1-9]|1[0-2])\\.(\\d{2})")

    fun toIsoDate(monthYear: String): String? {
        val match = monthYearPattern.matchEntire(monthYear.trim()) ?: return null
        val month = match.groupValues[1].toInt()
        val year = 2_000 + match.groupValues[2].toInt()
        return YearMonth.of(year, month).atEndOfMonth().toString()
    }

    fun toMonthYear(isoDate: String?): String? {
        if (isoDate == null || !RegistrationExpiryEvaluator.isValidIsoDate(isoDate)) return null
        val date = LocalDate.parse(isoDate)
        return format(date.monthValue, date.year)
    }

    fun suggestedRenewalInput(isoDate: String?): String {
        if (isoDate == null || !RegistrationExpiryEvaluator.isValidIsoDate(isoDate)) return ""
        val renewalDate = LocalDate.parse(isoDate).plusYears(5)
        return format(renewalDate.monthValue, renewalDate.year)
    }

    private fun format(month: Int, year: Int): String =
        "%02d.%02d".format(Locale.ROOT, month, year % 100)
}
