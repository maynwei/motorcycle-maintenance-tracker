package com.motorcycletracker

import com.motorcycletracker.domain.tire.TireDotCode
import com.motorcycletracker.domain.tire.TireDotCodeParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TireDotCodeParserTest {
    @Test
    fun parsesCompactAndSeparatedWeekYearFormats() {
        val expected = TireDotCode(week = 35, year = 2025)

        assertEquals(expected, TireDotCodeParser.parse("3525"))
        assertEquals(expected, TireDotCodeParser.parse("35/25"))
        assertEquals(expected, TireDotCodeParser.parse("35-25"))
        assertEquals(expected, TireDotCodeParser.parse("35/2025"))
    }

    @Test
    fun acceptsWeekAndYearBoundariesWithinTheSupportedCentury() {
        assertEquals(TireDotCode(1, 2020), TireDotCodeParser.parse("0120"))
        assertEquals(TireDotCode(53, 2021), TireDotCodeParser.parse("53/21"))
        assertEquals(TireDotCode(1, 2099), TireDotCodeParser.parse("01/2099"))
    }

    @Test
    fun rejectsInvalidWeeksAndYears() {
        listOf("0025", "5425", "35/1999", "35/2100", "352", "35/2").forEach {
            assertNull("Expected invalid DOT code: $it", TireDotCodeParser.parse(it))
        }
    }
}
