package com.motorcycletracker

import com.motorcycletracker.domain.notification.PlateExpiryDateFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlateExpiryDateFormatterTest {
    @Test
    fun convertsMonthYearToLastDayOfMonth() {
        assertEquals("2032-05-31", PlateExpiryDateFormatter.toIsoDate("05.32"))
        assertEquals("2028-02-29", PlateExpiryDateFormatter.toIsoDate("02.28"))
        assertEquals("2099-12-31", PlateExpiryDateFormatter.toIsoDate("12.99"))
    }

    @Test
    fun rejectsInvalidMonthYearAndFormatsStoredIsoDate() {
        assertNull(PlateExpiryDateFormatter.toIsoDate("00.27"))
        assertNull(PlateExpiryDateFormatter.toIsoDate("13.27"))
        assertNull(PlateExpiryDateFormatter.toIsoDate("6.27"))
        assertEquals("05.32", PlateExpiryDateFormatter.toMonthYear("2032-05-31"))
        assertNull(PlateExpiryDateFormatter.toMonthYear("2027-02-29"))
    }

    @Test
    fun suggestsFiveYearRenewalFromExistingExpiryWithoutInventingOne() {
        assertEquals("05.37", PlateExpiryDateFormatter.suggestedRenewalInput("2032-05-31"))
        assertEquals("", PlateExpiryDateFormatter.suggestedRenewalInput(null))
    }
}
