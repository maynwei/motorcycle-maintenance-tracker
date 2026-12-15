package com.motorcycletracker

import com.motorcycletracker.domain.tire.TireDotCode
import com.motorcycletracker.domain.tire.TireDotCodeParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TireDotCodeParserTest {
    @Test
    fun parsesCompactAndSeparatedWeekYearFormats() {
        val expected = TireDotCode(week = 7, year = 2021)

        assertEquals(expected, TireDotCodeParser.parse("0721"))
        assertEquals(expected, TireDotCodeParser.parse("07/21"))
        assertEquals(expected, TireDotCodeParser.parse("07-21"))
        assertEquals(expected, TireDotCodeParser.parse("07/2021"))
    }

    @Test
    fun acceptsWeekAndYearBoundariesWithinTheSupportedCentury() {
        assertEquals(TireDotCode(1, 2020), TireDotCodeParser.parse("0120"))
        assertEquals(TireDotCode(53, 2021), TireDotCodeParser.parse("53/21"))
        assertEquals(TireDotCode(1, 2099), TireDotCodeParser.parse("01/2099", 2099))
    }

    @Test
    fun rejectsInvalidWeeksAndYears() {
        listOf("0023", "5423", "18/1999", "18/2100", "182", "18/2").forEach {
            assertNull("Expected invalid DOT code: $it", TireDotCodeParser.parse(it))
        }
        assertNull(TireDotCodeParser.parse("07/2099", 2026))
    }
}
