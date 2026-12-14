package com.motorcycletracker

import com.motorcycletracker.domain.tire.TireDotCode
import com.motorcycletracker.domain.tire.TireDotCodeParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TireDotCodeParserTest {
    @Test
    fun parsesCompactAndSeparatedWeekYearFormats() {
        val expected = TireDotCode(week = 18, year = 2023)

        assertEquals(expected, TireDotCodeParser.parse("1823"))
        assertEquals(expected, TireDotCodeParser.parse("18/23"))
        assertEquals(expected, TireDotCodeParser.parse("18-23"))
        assertEquals(expected, TireDotCodeParser.parse("18/2023"))
    }

    @Test
    fun acceptsWeekAndYearBoundariesWithinTheSupportedCentury() {
        assertEquals(TireDotCode(1, 2020), TireDotCodeParser.parse("0120"))
        assertEquals(TireDotCode(53, 2021), TireDotCodeParser.parse("53/21"))
        assertEquals(TireDotCode(1, 2099), TireDotCodeParser.parse("01/2099"))
    }

    @Test
    fun rejectsInvalidWeeksAndYears() {
        listOf("0023", "5423", "18/1999", "18/2100", "182", "18/2").forEach {
            assertNull("Expected invalid DOT code: $it", TireDotCodeParser.parse(it))
        }
    }
}
