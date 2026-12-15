package com.motorcycletracker.domain.tire

import java.util.Locale

data class TireRating(
    val code: String,
    val maxLoadKg: Int,
    val maxSpeedKmh: Int
)

object TireRatingCodeParser {
    private val codePattern = Regex("""^(\d{2,3})([A-Z])$""")
    private val loadLimitsKg = mapOf(
        "41" to 145,
        "46" to 170,
        "49" to 185,
        "62" to 265,
        "59" to 243,
        "64" to 280
    )
    private val speedLimitsKmh = mapOf(
        "J" to 100,
        "L" to 120,
        "M" to 130,
        "N" to 140,
        "P" to 150,
        "Q" to 160,
        "R" to 170,
        "S" to 180,
        "T" to 190,
        "U" to 200,
        "H" to 210,
        "V" to 240,
        "W" to 270
    )

    fun parse(code: String?): TireRating? {
        val normalized = code?.trim()?.uppercase(Locale.ROOT) ?: return null
        val match = codePattern.matchEntire(normalized) ?: return null
        val loadIndex = match.groupValues[1]
        val speedIndex = match.groupValues[2]
        val maxLoadKg = loadLimitsKg[loadIndex] ?: return null
        val maxSpeedKmh = speedLimitsKmh[speedIndex] ?: return null
        return TireRating(normalized, maxLoadKg, maxSpeedKmh)
    }

    fun fromTireSize(tireSize: String?): TireRating? =
        tireSize?.trim()?.substringAfterLast(' ')?.let(::parse)
}
