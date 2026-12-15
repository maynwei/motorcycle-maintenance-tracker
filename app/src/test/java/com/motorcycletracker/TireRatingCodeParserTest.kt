package com.motorcycletracker

import com.motorcycletracker.domain.tire.TireRatingCodeParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TireRatingCodeParserTest {
    @Test
    fun parsesKnownLoadAndSpeedRatingsFromCodeAndTireSize() {
        assertEquals(
            Triple("64H", 280, 210),
            TireRatingCodeParser.parse("64H")?.toTriple()
        )
        assertEquals(
            Triple("59J", 243, 100),
            TireRatingCodeParser.fromTireSize("100/90-12 59J")?.toTriple()
        )
        assertEquals(
            Triple("64J", 280, 100),
            TireRatingCodeParser.fromTireSize("110/90-12 64J")?.toTriple()
        )
        assertEquals(
            Triple("46P", 170, 150),
            TireRatingCodeParser.parse("46P")?.toTriple()
        )
        assertEquals(
            Triple("41P", 145, 150),
            TireRatingCodeParser.fromTireSize("2.75-17 41P")?.toTriple()
        )
        assertEquals(
            Triple("49P", 185, 150),
            TireRatingCodeParser.fromTireSize("90/90-17 49P")?.toTriple()
        )
        assertEquals(
            Triple("62S", 265, 180),
            TireRatingCodeParser.fromTireSize("130/70-17 62S")?.toTriple()
        )
    }

    @Test
    fun hidesUnknownOrMalformedRatings() {
        assertNull(TireRatingCodeParser.parse("47S"))
        assertNull(TireRatingCodeParser.parse("46Z"))
        assertNull(TireRatingCodeParser.parse("110/70-17"))
        assertNull(TireRatingCodeParser.fromTireSize("110/70-17"))
        assertNull(TireRatingCodeParser.fromTireSize(null))
    }

    private fun com.motorcycletracker.domain.tire.TireRating.toTriple() =
        Triple(code, maxLoadKg, maxSpeedKmh)
}
