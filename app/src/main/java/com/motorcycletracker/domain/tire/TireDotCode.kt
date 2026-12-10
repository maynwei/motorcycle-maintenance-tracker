package com.motorcycletracker.domain.tire

data class TireDotCode(
    val week: Int,
    val year: Int
)

object TireDotCodeParser {
    private val pattern = Regex("""^(\d{1,2})/(\d{2}|\d{4})$""")

    fun parse(value: String): TireDotCode? {
        val match = pattern.matchEntire(value.trim()) ?: return null
        val week = match.groupValues[1].toIntOrNull() ?: return null
        val rawYear = match.groupValues[2].toIntOrNull() ?: return null
        val year = if (match.groupValues[2].length == 2) 2_000 + rawYear else rawYear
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
