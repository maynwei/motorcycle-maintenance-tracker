package com.motorcycletracker

import com.motorcycletracker.domain.notification.PlateExpiryDateFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlateExpiryDateFormatterTest {
    @Test
    fun convertsMonthYearToLastDayOfMonth() {
        assertEquals("2031-04-30", PlateExpiryDateFormatter.toIsoDate("04.31"))
        assertEquals("2028-02-29", PlateExpiryDateFormatter.toIsoDate("02.28"))
        assertEquals("2099-12-31", PlateExpiryDateFormatter.toIsoDate("12.99"))
    }

    @Test
    fun rejectsInvalidMonthYearAndFormatsStoredIsoDate() {
        assertNull(PlateExpiryDateFormatter.toIsoDate("00.27"))
        assertNull(PlateExpiryDateFormatter.toIsoDate("13.27"))
        assertNull(PlateExpiryDateFormatter.toIsoDate("6.27"))
        assertEquals("04.31", PlateExpiryDateFormatter.toMonthYear("2031-04-30"))
        assertNull(PlateExpiryDateFormatter.toMonthYear("2027-02-29"))
    }

    @Test
    fun suggestsFiveYearRenewalFromExistingExpiryWithoutInventingOne() {
        assertEquals("04.36", PlateExpiryDateFormatter.suggestedRenewalInput("2031-04-30"))
        assertEquals("", PlateExpiryDateFormatter.suggestedRenewalInput(null))
    }
}
