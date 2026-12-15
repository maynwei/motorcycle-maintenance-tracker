package com.motorcycletracker.domain.tire

import java.time.LocalDate

data class TireDotCode(
    val week: Int,
    val year: Int
)

object TireDotCodeParser {
    private val separatedPattern = Regex("""^(\d{1,2})[/\-](\d{2}|\d{4})$""")
    private val compactPattern = Regex("""^(\d{2})(\d{2})$""")

    fun parse(value: String): TireDotCode? {
        return parse(value, LocalDate.now().year)
    }

    fun parse(value: String, currentYear: Int): TireDotCode? {
        val input = value.trim()
        val match = separatedPattern.matchEntire(input)
        val compactMatch = compactPattern.matchEntire(input)
        val weekText: String
        val yearText: String
        if (match != null) {
            weekText = match.groupValues[1]
            yearText = match.groupValues[2]
        } else if (compactMatch != null) {
            weekText = compactMatch.groupValues[1]
            yearText = compactMatch.groupValues[2]
        } else {
            return null
        }

        val week = weekText.toIntOrNull() ?: return null
        val rawYear = yearText.toIntOrNull() ?: return null
        val year = if (yearText.length == 2) 2_000 + rawYear else rawYear
        if (week !in 1..53 || year !in 2_000..2_099) return null
        if (year > currentYear) return null
        if (TireScheduleEvaluator.dotWeekStartDate(week, year) == null) return null
        return TireDotCode(week = week, year = year)
    }

    fun format(dotWeek: Int?, dotYear: Int?): String =
        if (dotWeek == null || dotYear == null) {
            ""
        } else {
            "${dotWeek.toString().padStart(2, '0')}/${(dotYear % 100).toString().padStart(2, '0')}"
        }
}
